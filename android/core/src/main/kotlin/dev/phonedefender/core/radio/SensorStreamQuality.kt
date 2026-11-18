package dev.phonedefender.core.radio

import java.util.concurrent.atomic.AtomicLong

data class SensorByteSnapshot(
    val read: Long = 0, val enqueued: Long = 0, val delivered: Long = 0,
    val enqueueRejected: Long = 0, val undeliveredActive: Long = 0, val discardedClosing: Long = 0
) {
    val pending get() = (enqueued - delivered - undeliveredActive - discardedClosing).coerceAtLeast(0)
    fun report() = "SerialAPI bytes=$read, enqueued=$enqueued, delivered=$delivered, enqueueRejected=$enqueueRejected, " +
        "undeliveredWhileActive=$undeliveredActive, discardedOnClose=$discardedClosing, pendingEstimate=$pending"
}

/** Producer and channel-cancellation callbacks may run on different threads. */
class SensorByteAccounting {
    private val read = AtomicLong(); private val enqueued = AtomicLong(); private val delivered = AtomicLong()
    private val rejected = AtomicLong(); private val active = AtomicLong(); private val closing = AtomicLong()
    fun read(count: Int) { require(count >= 0); read.addAndGet(count.toLong()) }
    fun enqueued(count: Int) { require(count >= 0); enqueued.addAndGet(count.toLong()) }
    fun delivered(count: Int) { require(count >= 0); delivered.addAndGet(count.toLong()) }
    fun enqueueRejected(count: Int) { require(count >= 0); rejected.addAndGet(count.toLong()) }
    fun undelivered(count: Int, sessionClosing: Boolean) {
        require(count >= 0); (if (sessionClosing) closing else active).addAndGet(count.toLong())
    }
    fun snapshot() = SensorByteSnapshot(read.get(), enqueued.get(), delivered.get(), rejected.get(), active.get(), closing.get())
}

data class SensorFrameSnapshot(
    val inputBytes: Long = 0, val completeRows: Long = 0, val payloadBytes: Long = 0,
    val delimiterBytes: Long = 0, val oversizedDiscardBytes: Long = 0,
    val partialDiscardBytes: Long = 0, val pendingBytes: Int = 0, val discardingOversize: Boolean = false
) {
    val balanced get() = inputBytes == payloadBytes + delimiterBytes + oversizedDiscardBytes + partialDiscardBytes + pendingBytes
    fun report() = "Framer input=$inputBytes, rows=$completeRows, payload=$payloadBytes, delimiters=$delimiterBytes, " +
        "oversizeDiscard=$oversizedDiscardBytes, partialDiscard=$partialDiscardBytes, pending=$pendingBytes, " +
        "discardingOversize=$discardingOversize, balanced=$balanced"
}

@kotlinx.serialization.Serializable
enum class StreamQuality { WAITING, NO_ANOMALIES_OBSERVED, DEGRADED }
@kotlinx.serialization.Serializable
enum class StreamIssue { REJECTED_ROWS, MISSING_SEQUENCE, SEQUENCE_GAPS, DUPLICATE_SEQUENCE, OLDER_SEQUENCE, UPTIME_ROLLBACK, PHONE_QUEUE_LOSS }
@kotlinx.serialization.Serializable
data class StreamQualitySnapshot(val state: StreamQuality = StreamQuality.WAITING, val issues: Set<StreamIssue> = emptySet()) {
    fun report() = "$state issues=${issues.joinToString()} (since this connection opened; not a security verdict)"
}

fun assessStreamQuality(telemetry: SensorTelemetrySnapshot, rejectedRows: Long, bytes: SensorByteSnapshot): StreamQualitySnapshot {
    val issues = buildSet {
        if (rejectedRows > 0) add(StreamIssue.REJECTED_ROWS)
        if (telemetry.missingSequence > 0) add(StreamIssue.MISSING_SEQUENCE)
        if (telemetry.sequenceGaps > 0) add(StreamIssue.SEQUENCE_GAPS)
        if (telemetry.duplicateSequence > 0) add(StreamIssue.DUPLICATE_SEQUENCE)
        if (telemetry.olderSequence > 0) add(StreamIssue.OLDER_SEQUENCE)
        if (telemetry.clockRollbacks > 0) add(StreamIssue.UPTIME_ROLLBACK)
        if (bytes.enqueueRejected > 0 || bytes.undeliveredActive > 0) add(StreamIssue.PHONE_QUEUE_LOSS)
    }
    return StreamQualitySnapshot(if (issues.isNotEmpty()) StreamQuality.DEGRADED
        else if (telemetry.samples > 0) StreamQuality.NO_ANOMALIES_OBSERVED else StreamQuality.WAITING, issues)
}

enum class SyntaxStage { PREFLIGHT, JSON_PARSER, VALIDATION }
enum class BoundaryKind { OBJECT, ARRAY, OTHER, EMPTY }

/** Counts and booleans only: never retain bytes, field values, exception text or content hashes. */
data class SensorSyntaxShape(
    val bytes: Int, val first: BoundaryKind, val last: BoundaryKind,
    val objectBalance: Int, val arrayBalance: Int, val unclosedString: Boolean,
    val danglingEscape: Boolean, val rawStringControls: Int
) {
    companion object {
        fun inspect(input: ByteArray): SensorSyntaxShape {
            require(input.size <= SensorEvent.MAX_LINE_BYTES)
            var first: Int? = null; var last: Int? = null
            var quoted = false; var escaped = false; var objects = 0; var arrays = 0; var controls = 0
            input.forEach { byte ->
                val c = byte.toInt() and 255
                if (c != 9 && c != 10 && c != 13 && c != 32) { if (first == null) first = c; last = c }
                if (quoted) {
                    if (c < 32) controls++
                    if (escaped) escaped = false
                    else if (c == 92) escaped = true
                    else if (c == 34) quoted = false
                } else when (c) {
                    34 -> quoted = true
                    123 -> objects++
                    125 -> objects--
                    91 -> arrays++
                    93 -> arrays--
                }
            }
            fun boundary(c: Int?) = when (c) {
                null -> BoundaryKind.EMPTY
                123, 125 -> BoundaryKind.OBJECT
                91, 93 -> BoundaryKind.ARRAY
                else -> BoundaryKind.OTHER
            }
            return SensorSyntaxShape(input.size, boundary(first), boundary(last), objects, arrays, quoted, escaped, controls)
        }
    }
}
