package dev.phonedefender.core.radio

/** Connection-local byte framing. Oversized rows are discarded through their newline. */
class SensorLineFramer(
    private val onLine: (ByteArray) -> Unit,
    private val onRejected: (SensorRejection) -> Unit
) {
    private val buffer = ByteArray(SensorEvent.MAX_LINE_BYTES)
    private var size = 0
    private var dropping = false
    private var inputBytes = 0L; private var rows = 0L; private var payload = 0L
    private var delimiters = 0L; private var oversized = 0L; private var partial = 0L
    val snapshot get() = SensorFrameSnapshot(inputBytes, rows, payload, delimiters, oversized, partial, size, dropping)

    fun reset() { partial += size; size = 0; dropping = false }

    fun accept(bytes: ByteArray, count: Int = bytes.size) {
        require(count in 0..bytes.size)
        inputBytes += count
        for (index in 0 until count) {
            val byte = bytes[index]
            if (byte == 10.toByte()) {
                rows++; delimiters++
                if (!dropping) {
                    val length = if (size > 0 && buffer[size - 1] == 13.toByte()) size - 1 else size
                    if (length != size) delimiters++
                    payload += length
                    if (length > 0) onLine(buffer.copyOf(length))
                    else onRejected(SensorRejection.EMPTY_LINE)
                }
                size = 0; dropping = false
            } else if (!dropping) {
                if (size == buffer.size) {
                    oversized += size + 1; size = 0; dropping = true; onRejected(SensorRejection.LINE_TOO_LONG)
                } else buffer[size++] = byte
            } else oversized++
        }
    }
}
