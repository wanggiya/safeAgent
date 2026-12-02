package dev.phonedefender.app.sensor

import android.content.Context
import android.util.AtomicFile
import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** One private, bounded, atomic diagnostic snapshot; never raw sensor recordings. */
internal class SensorReportStore(context: Context, name: String = "sensor-diagnostics.txt") {
    init { require(Regex("[a-z0-9_-]+\\.txt").matches(name)) }
    private val file = AtomicFile(File(context.filesDir, name))

    suspend fun save(report: String): Boolean = withContext(Dispatchers.IO) {
        val bytes = report.toByteArray(Charsets.UTF_8)
        if (bytes.size > MAX_BYTES) return@withContext false
        mutex.withLock {
            var output: java.io.FileOutputStream? = null
            try {
                output = file.startWrite(); output.write(bytes); file.finishWrite(output); true
            } catch (_: Exception) {
                if (output != null) runCatching { file.failWrite(output) }
                false
            }
        }
    }

    suspend fun read(): String? = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                file.openRead().use { input ->
                    val bytes = ByteArray(MAX_BYTES + 1)
                    var count = 0
                    while (count < bytes.size) {
                        val read = input.read(bytes, count, bytes.size - count)
                        if (read < 0) break
                        count += read
                    }
                    if (count == 0 || count > MAX_BYTES) null
                    else Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                        .decode(ByteBuffer.wrap(bytes, 0, count)).toString()
                }
            } catch (_: Exception) { null }
        }
    }
    companion object {
        const val MAX_BYTES = 128 * 1024
        private val mutex = Mutex()
    }
}
