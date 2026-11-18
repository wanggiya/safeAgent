package dev.phonedefender.app.sensor

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.usb.UsbManager
import android.net.ConnectivityManager
import android.net.wifi.WifiInfo
import android.os.*
import com.hoho.android.usbserial.driver.UsbSerialProber
import com.hoho.android.usbserial.driver.UsbSerialPort
import dev.phonedefender.app.MainActivity
import dev.phonedefender.app.R
import dev.phonedefender.core.radio.*
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.serialization.json.*

/** No automatic boot start. User-started and process-local, with bounded connection-local state. */
class SensorService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private val recoveryTracker = SensorRecoveryTracker()
    private val reportStore by lazy { SensorReportStore(this) }
    override fun onBind(intent: Intent?) = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == STOP) { stopSelf(); return START_NOT_STICKY }
        if (job?.isActive == true) return START_NOT_STICKY
        val manager = getSystemService(UsbManager::class.java)
        if (SensorUsb.devices(this).none { manager.hasPermission(it) }) {
            SensorStatusStore.transition("USB permission required — tap Connect", false)
            stopSelf(); return START_NOT_STICKY
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "USB sensor connection", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(this, 1, Intent(this, SensorService::class.java).setAction(STOP), PendingIntent.FLAG_IMMUTABLE)
        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_sensor).setContentTitle("Live radio sensor")
            .setContentText("Connection active or waiting. Open app for sensor status.")
            .setContentIntent(open).setOngoing(true).addAction(Notification.Action.Builder(null, "Stop", stop).build()).build()
        try {
            if (Build.VERSION.SDK_INT >= 29) startForeground(42, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
            else startForeground(42, notification)
        } catch (_: RuntimeException) {
            SensorStatusStore.transition("Sensor could not start — reconnect and tap Connect", false)
            stopSelf(); return START_NOT_STICKY
        }
        job = scope.launch {
            try { while (isActive) {
                val devices = SensorUsb.devices(this@SensorService)
                val device = devices.singleOrNull()
                if (device == null || !manager.hasPermission(device)) {
                    val message = if (devices.isEmpty()) "Sensor offline — waiting for reconnect"
                        else if (devices.size > 1) "Connect only one ESP32 sensor"
                        else "USB permission required — open app and tap Connect"
                    if (SensorStatusStore.state.value.message != message) {
                        SensorStatusStore.transition(message, true)
                        reportStore.save(SensorStatusStore.report())
                    }
                    delay(1500); continue
                }
                try {
                    readConnection(manager, device)
                } catch (cancelled: CancellationException) { throw cancelled
                } catch (failure: Exception) {
                    SensorStatusStore.update { it.copy(interruptions = it.interruptions + 1) }
                    val reason = if (!manager.deviceList.containsKey(device.deviceName)) "USB disconnected"
                        else (failure as? StreamFailure)?.reason ?: "USB I/O failed (device still listed)"
                    SensorStatusStore.transition("Sensor offline — $reason; retrying", true)
                    reportStore.save(SensorStatusStore.report())
                }
                if (!QueuedSensorReader.available) {
                    SensorStatusStore.transition("Sensor offline — USB shutdown incomplete; reader restart blocked", false)
                    stopSelf(); break
                }
                delay(1500)
            } } finally { withContext(NonCancellable) { reportStore.save(SensorStatusStore.report()) } }
        }
        return START_NOT_STICKY
    }

    private suspend fun readConnection(manager: UsbManager, device: android.hardware.usb.UsbDevice) = coroutineScope {
        if (!QueuedSensorReader.available) throw StreamFailure("previous USB reader still closing")
        SensorStatusStore.transition("Connecting to sensor", true)
        val driver = UsbSerialProber.getDefaultProber().probeDevice(device) ?: throw IOException("Unsupported CDC")
        val port = driver.ports.firstOrNull() ?: throw IOException("No CDC port")
        val connection = manager.openDevice(device) ?: throw IOException("Open failed")
        val accounting = SensorByteAccounting()
        val closing = AtomicBoolean(false)
        val sessionJob = coroutineContext[Job]!!
        val chunks = Channel<ByteArray>(32, onUndeliveredElement = {
            accounting.undelivered(it.size, closing.get() || !sessionJob.isActive)
        }) // At most 64 KiB queued; overflow ends this session.
        val rules = RadioRules()
        val telemetry = SensorTelemetry()
        var managedReader: QueuedSensorReader? = null
        try {
            port.open(connection)
            port.setParameters(115200, UsbSerialPort.DATABITS_8, UsbSerialPort.STOPBITS_1, UsbSerialPort.PARITY_NONE)
            port.dtr = true // CDC firmware uses host DTR to enable its output; never toggle RTS/reset.
            val channel = currentChannel()
            val command = buildJsonObject {
                put("cmd", "set_channel_mode"); put("mode", if (channel == null) "hop" else "fixed")
                if (channel != null) put("ch", channel)
            }.toString() + "\n"
            port.write(command.toByteArray(Charsets.UTF_8), 1000)
            recoveryTracker.beginConnection()
            SensorStatusStore.update { it.copy(connections = it.connections + 1,
                telemetry = SensorTelemetrySnapshot(), telemetryConnection = it.connections + 1,
                byteAccounting = SensorByteSnapshot(), framing = SensorFrameSnapshot(), quality = StreamQualitySnapshot(),
                channelMode = if (channel == null) "Hopping requested" else "Fixed channel $channel requested") }
            SensorStatusStore.transition("USB connected — waiting for valid sensor events", true)
            val sessionId = SensorStatusStore.state.value.connections
            SensorStatusStore.note("Connection $sessionId opened")
            var lastValid = SystemClock.elapsedRealtime()
            var lastPublish = 0L
            var lastSave = 0L
            var accepted = 0L; var rejected = 0L; var findings = 0L
            val rejectionCounts = mutableMapOf<SensorRejection, Long>()
            val validationFailures = mutableMapOf<SensorValidationFailure, Long>()
            val findingCounts = mutableMapOf<SensorFindingKind, Long>()
            val announcedReasons = mutableSetOf<Pair<SensorRejection, SensorValidationFailure?>>()
            val announcedFindings = mutableSetOf<SensorFindingKind>()
            var lastRejection: String? = null
            var lastFinding: String? = null
            val numericFindings = mutableListOf<String>()
            var sessionRejected = 0L
            var lastQuality = StreamQuality.WAITING
            val syntaxShapes = mutableListOf<String>()
            val syntaxStages = mutableMapOf<SyntaxStage, Long>()
            lateinit var framer: SensorLineFramer
            fun reject(reason: SensorRejection, detail: SensorValidationFailure? = null, bytes: Int? = null) {
                rejected++; sessionRejected++; rules.reset()
                rejectionCounts[reason] = (rejectionCounts[reason] ?: 0) + 1
                if (detail != null) validationFailures[detail] = (validationFailures[detail] ?: 0) + 1
                val label = reason.name + (detail?.let { "/${it.name}" } ?: "") + (bytes?.let { " bytes=$it" } ?: "")
                lastRejection = "$label at ${SystemClock.elapsedRealtime()} ms (connection $sessionId)"
                if (announcedReasons.add(reason to detail)) SensorStatusStore.note("Connection $sessionId: rejected $label")
            }
            fun publish() {
                val valid = accepted; val bad = rejected; val found = findings
                val reasons = rejectionCounts.toMap(); val last = lastRejection
                val failures = validationFailures.toMap(); val kinds = findingCounts.toMap(); val latestFinding = lastFinding
                val numeric = numericFindings.toList(); val stats = telemetry.snapshot
                val byteStats = accounting.snapshot(); val frameStats = framer.snapshot
                val quality = assessStreamQuality(stats, sessionRejected, byteStats)
                val shapes = syntaxShapes.toList(); val stages = syntaxStages.toMap()
                SensorStatusStore.update { old ->
                    old.copy(events = old.events + valid, rejected = old.rejected + bad,
                        findings = old.findings + found, streaming = old.running && (old.streaming || valid > 0),
                        rejectionCounts = (old.rejectionCounts.keys + reasons.keys).associateWith {
                            (old.rejectionCounts[it] ?: 0) + (reasons[it] ?: 0)
                        }, lastRejection = last ?: old.lastRejection,
                        validationFailures = (old.validationFailures.keys + failures.keys).associateWith {
                            (old.validationFailures[it] ?: 0) + (failures[it] ?: 0)
                        }, findingCounts = (old.findingCounts.keys + kinds.keys).associateWith {
                            (old.findingCounts[it] ?: 0) + (kinds[it] ?: 0)
                        }, lastFinding = latestFinding ?: old.lastFinding,
                        telemetry = stats, telemetryConnection = sessionId,
                        numericFindings = (old.numericFindings + numeric).takeLast(20),
                        byteAccounting = byteStats, framing = frameStats, quality = quality,
                        syntaxShapes = (old.syntaxShapes + shapes).takeLast(20),
                        syntaxStages = (old.syntaxStages.keys + stages.keys).associateWith {
                            (old.syntaxStages[it] ?: 0) + (stages[it] ?: 0)
                        },
                        message = if (old.running && valid > 0) "Live sensor events received" else old.message)
                }
                accepted = 0; rejected = 0; findings = 0; rejectionCounts.clear(); lastRejection = null
                validationFailures.clear(); findingCounts.clear(); lastFinding = null
                numericFindings.clear()
                syntaxShapes.clear(); syntaxStages.clear()
                if (quality.state != lastQuality) {
                    SensorStatusStore.note("Connection $sessionId: quality=${quality.state}")
                    lastQuality = quality.state
                }
            }
            framer = SensorLineFramer(onLine = { line ->
                val decoded = SensorEvent.decodeDetailed(line)
                val event = (decoded as? SensorDecodeResult.Valid)?.event
                if (decoded is SensorDecodeResult.Rejected) {
                    reject(decoded.reason, decoded.detail, line.size)
                    if (decoded.detail == SensorValidationFailure.JSON_SYNTAX) {
                        val stage = decoded.syntaxStage
                        if (stage != null) syntaxStages[stage] = (syntaxStages[stage] ?: 0) + 1
                        syntaxShapes += "${SystemClock.elapsedRealtime()} ms connection $sessionId stage=$stage ${SensorSyntaxShape.inspect(line)}"
                        if (syntaxShapes.size > 20) syntaxShapes.removeAt(0)
                    }
                }
                else if (event?.src != "esp32") reject(SensorRejection.UNEXPECTED_SOURCE, bytes = line.size)
                else {
                    accepted++
                    telemetry.observe(event)
                    if (event.type == "ack" && (event.data["what"] as? JsonPrimitive)?.contentOrNull == "set_channel_mode") {
                        val actual = (event.data["detail"] as? JsonPrimitive)?.contentOrNull
                        val expected = if (channel == null) "hop" else "fixed"
                        SensorStatusStore.update { it.copy(channelMode = if (actual == expected)
                            if (channel == null) "Hopping acknowledged by sensor" else "Fixed channel $channel acknowledged by sensor"
                            else "Unexpected mode acknowledgement") }
                    }
                    val detected = rules.feed(event)
                    findings += detected.size
                    detected.forEach { finding ->
                        val kind = SensorFindingKind.from(finding.kind)
                        findingCounts[kind] = (findingCounts[kind] ?: 0) + 1
                        lastFinding = "${kind.name} at ${SystemClock.elapsedRealtime()} ms (connection $sessionId)"
                        val findingQuality = assessStreamQuality(telemetry.snapshot, sessionRejected, accounting.snapshot())
                        dev.phonedefender.app.findings.RadioFindings.record(this@SensorService, finding,
                            ObservationSource.LIVE, sessionId, SystemClock.elapsedRealtime(), findingQuality)
                        numericFindings += "${SystemClock.elapsedRealtime()} ms connection $sessionId: ${NumericFindingEvidence.from(finding).report()} quality=${findingQuality.state}"
                        if (numericFindings.size > 20) numericFindings.removeAt(0)
                        if (announcedFindings.add(kind)) SensorStatusStore.note("Connection $sessionId: heuristic ${kind.name}")
                    }
                    lastValid = SystemClock.elapsedRealtime()
                    val liveTransition = recoveryTracker.firstValidEvent()
                    if (liveTransition != null) {
                        val recovered = liveTransition == SensorRecoveryTracker.LiveTransition.RECOVERED
                        SensorStatusStore.update { it.copy(liveSessions = it.liveSessions + 1,
                            recoveries = it.recoveries + if (recovered) 1 else 0) }
                        SensorStatusStore.transition("Live sensor events received", true, true)
                        SensorStatusStore.note("Connection $sessionId: ${if (recovered) "recovered valid events" else "initial valid events"}")
                    }
                }
            }, onRejected = { reject(it) })
            val reader = QueuedSensorReader(
                read = { port.read(it, 0) }, // Pinned driver queues UsbRequest and waits without a read timeout.
                close = { try { port.close() } finally { connection.close() } },
                onData = { bytes ->
                    accounting.read(bytes.size)
                    if (chunks.trySend(bytes).isSuccess) accounting.enqueued(bytes.size)
                    else if (closing.get() || !sessionJob.isActive) accounting.undelivered(bytes.size, true)
                    else { accounting.enqueueRejected(bytes.size); throw StreamFailure("input queue overflow") }
                }
            )
            managedReader = reader
            try {
                reader.start()
                while (isActive) {
                    receiveSensorChunk(chunks)?.let { accounting.delivered(it.size); framer.accept(it) }
                    reader.failure?.let { throw (it as? StreamFailure ?: StreamFailure("queued USB read failed")) }
                    if (!manager.deviceList.containsKey(device.deviceName)) throw StreamFailure("USB detached")
                    val now = SystemClock.elapsedRealtime()
                    if (now - lastValid > 15000) throw StreamFailure("no valid events for 15 seconds")
                    if (now - lastPublish >= 500) {
                        publish(); lastPublish = now
                    }
                    if (now - lastSave >= 30000) {
                        reportStore.save(SensorStatusStore.report()); lastSave = now
                    }
                }
            } finally {
                // Native read is not coroutine-cancellable: close it before waiting, with bounded teardown.
                closing.set(true)
                withContext(NonCancellable) {
                    val stopped = reader.stop()
                    chunks.cancel(); framer.reset()
                    publish()
                    val byteStats = accounting.snapshot()
                    val closed = "Connection $sessionId closed at ${SystemClock.elapsedRealtime()} ms; rejectedRows=$sessionRejected; " +
                        "${telemetry.snapshot.report()}; ${byteStats.report()}; ${framer.snapshot.report()}; " +
                        assessStreamQuality(telemetry.snapshot, sessionRejected, byteStats).report()
                    SensorStatusStore.update { it.copy(closedSessions = (it.closedSessions + closed).takeLast(8)) }
                    if (!stopped) {
                        SensorStatusStore.transition("Sensor offline — USB shutdown incomplete; reader restart blocked", false)
                        stopSelf()
                    }
                    reportStore.save(SensorStatusStore.report())
                }
            }
        } finally {
            closing.set(true); chunks.cancel(); rules.reset(); recoveryTracker.endConnection()
            if (managedReader == null) { runCatching { port.close() }; connection.close() }
            withContext(NonCancellable) { dev.phonedefender.app.findings.RadioFindings.flush() }
        }
    }

    @Suppress("DEPRECATION")
    private fun currentChannel(): Int? {
        if (Build.VERSION.SDK_INT < 29) return null
        return try {
        val cm = getSystemService(ConnectivityManager::class.java)
        val info = cm.getNetworkCapabilities(cm.activeNetwork)?.transportInfo as? WifiInfo
        val frequency = info?.frequency ?: 0
        if (frequency in 2412..2462 && (frequency - 2407) % 5 == 0) (frequency - 2407) / 5 else null
        } catch (_: SecurityException) { null }
    }

    override fun onDestroy() {
        SensorStatusStore.transition("Sensor offline — stopped", false)
        scope.cancel()
        super.onDestroy()
    }
    companion object {
        const val STOP = "dev.phonedefender.app.STOP_SENSOR"
        private const val CHANNEL = "usb-sensor"
    }
    private class StreamFailure(val reason: String) : IOException()
}
