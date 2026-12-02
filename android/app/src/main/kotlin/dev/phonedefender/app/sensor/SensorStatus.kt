package dev.phonedefender.app.sensor

import android.os.SystemClock
import dev.phonedefender.core.radio.SensorRejection
import dev.phonedefender.core.radio.SensorValidationFailure
import dev.phonedefender.core.radio.SensorFindingKind
import dev.phonedefender.core.radio.SensorTelemetrySnapshot
import dev.phonedefender.core.radio.SensorByteSnapshot
import dev.phonedefender.core.radio.SensorFrameSnapshot
import dev.phonedefender.core.radio.StreamQualitySnapshot
import dev.phonedefender.core.radio.SyntaxStage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class SensorStatus(
    val message: String = "Sensor offline",
    val running: Boolean = false,
    val streaming: Boolean = false,
    val events: Long = 0,
    val rejected: Long = 0,
    val findings: Long = 0,
    val connections: Long = 0,
    val interruptions: Long = 0,
    val liveSessions: Long = 0,
    val recoveries: Long = 0,
    val rejectionCounts: Map<SensorRejection, Long> = emptyMap(),
    val lastRejection: String = "None",
    val validationFailures: Map<SensorValidationFailure, Long> = emptyMap(),
    val findingCounts: Map<SensorFindingKind, Long> = emptyMap(),
    val lastFinding: String = "None",
    val telemetry: SensorTelemetrySnapshot = SensorTelemetrySnapshot(),
    val telemetryConnection: Long = 0,
    val numericFindings: List<String> = emptyList(),
    val byteAccounting: SensorByteSnapshot = SensorByteSnapshot(),
    val framing: SensorFrameSnapshot = SensorFrameSnapshot(),
    val quality: StreamQualitySnapshot = StreamQualitySnapshot(),
    val syntaxShapes: List<String> = emptyList(),
    val syntaxStages: Map<SyntaxStage, Long> = emptyMap(),
    val closedSessions: List<String> = emptyList(),
    val channelMode: String = "Not configured",
    val transitions: List<String> = emptyList()
)

/** Process-local aggregate diagnostics only; no SSIDs, MACs, raw events or model calls. */
object SensorStatusStore {
    private val mutable = MutableStateFlow(SensorStatus())
    val state = mutable.asStateFlow()
    fun update(change: (SensorStatus) -> SensorStatus) = mutable.update(change)
    fun transition(message: String, running: Boolean, streaming: Boolean = false) = update {
        it.copy(message = message, running = running, streaming = streaming,
            transitions = (it.transitions + "${SystemClock.elapsedRealtime()} ms: $message").takeLast(256))
    }
    fun note(message: String) = update {
        it.copy(transitions = (it.transitions + "${SystemClock.elapsedRealtime()} ms: $message").takeLast(256))
    }
    fun report(): String = state.value.let {
        "A2 live USB diagnostics v7 (counters process-local; saved snapshot available; no protection/enforcement)\n" +
            "Receive strategy=select; idle wakeup does not cancel selected chunks\nUSB read strategy=queued UsbRequest (experimental); close before bounded reader shutdown\n" +
            "Report phone uptime ms=${SystemClock.elapsedRealtime()}\n" +
            "${it.message}\nEvents=${it.events}, rejected=${it.rejected}, findings=${it.findings}\n" +
            "Connections=${it.connections}, interruptions=${it.interruptions}\n" +
            "Live sessions=${it.liveSessions}, successful recoveries=${it.recoveries}\n" +
            "Rejections by category=${it.rejectionCounts.entries.sortedBy { entry -> entry.key.name }.joinToString { entry -> "${entry.key}=${entry.value}" }}\n" +
            "Last rejection=${it.lastRejection}\n" +
            "Validation failures=${it.validationFailures.entries.sortedBy { entry -> entry.key.name }.joinToString { entry -> "${entry.key}=${entry.value}" }}\n" +
            "Findings by type=${it.findingCounts.entries.sortedBy { entry -> entry.key.name }.joinToString { entry -> "${entry.key}=${entry.value}" }}\n" +
            "Last finding=${it.lastFinding}\nFindings are heuristics, not confirmed attacks.\n" +
            "Numeric telemetry for current/last connection ${it.telemetryConnection}:\n${it.telemetry.report()}\n" +
            "Session data quality=${it.quality.report()}\n${it.byteAccounting.report()}\n${it.framing.report()}\n" +
            "Byte counts start at Android serial API; balanced counters cannot prove sensor/USB delivery. Queue snapshots are concurrent.\n" +
            "Syntax stages=${it.syntaxStages.entries.sortedBy { entry -> entry.key.name }.joinToString { entry -> "${entry.key}=${entry.value}" }}\n" +
            "Recent syntax shapes (max 20; no content):\n${it.syntaxShapes.joinToString("\n")}\n" +
            "Closed-session accounting (max 8; see transitions for close reason):\n${it.closedSessions.joinToString("\n")}\n" +
            "Recent numeric finding evidence (max 20):\n${it.numericFindings.joinToString("\n")}\n" +
            "Recoveries count returns to valid events within a service run; not a reliability guarantee.\n" +
            "Mode=${it.channelMode}\n" + it.transitions.joinToString("\n")
    }
}
