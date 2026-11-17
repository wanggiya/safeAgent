package dev.phonedefender.app.sensor

import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/** Owns a blocking USB read and its close operation. Android/USB handles stay in app. */
internal class QueuedSensorReader(
    private val read: (ByteArray) -> Int,
    private val close: () -> Unit,
    private val onData: (ByteArray) -> Unit
) {
    private val started = AtomicBoolean(false)
    private val stopping = AtomicBoolean(false)
    private val readerDone = CountDownLatch(1)
    private val closeDone = CountDownLatch(1)
    private val error = AtomicReference<Exception?>(null)
    val failure: Exception? get() = error.get()

    fun start() {
        check(!stopping.get())
        check(started.compareAndSet(false, true))
        if (!active.compareAndSet(null, this)) {
            readerDone.countDown()
            throw IOException("Previous USB reader has not closed")
        }
        Thread({
            try {
                val buffer = ByteArray(2048)
                while (!stopping.get()) {
                    val count = read(buffer)
                    if (count !in 0..buffer.size) throw IOException("Invalid USB read length")
                    if (count > 0) onData(buffer.copyOf(count))
                }
            } catch (e: Exception) {
                if (!stopping.get()) error.compareAndSet(null, e)
            } finally {
                readerDone.countDown(); releaseIfClosed()
            }
        }, "sensor-usb-read").apply { isDaemon = true; start() }
    }

    /** Close unblocks requestWait; never join a blocked read before closing its connection. */
    fun stop(timeoutMillis: Long = 2000): Boolean {
        require(timeoutMillis in 1..10000)
        if (stopping.compareAndSet(false, true)) {
            if (!started.get()) readerDone.countDown()
            Thread({
                try { close() } catch (e: Exception) { error.compareAndSet(null, e) }
                finally { closeDone.countDown(); releaseIfClosed() }
            }, "sensor-usb-close").apply { isDaemon = true; start() }
        }
        val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMillis)
        fun await(latch: CountDownLatch): Boolean {
            if (latch.count == 0L) return true
            return latch.await((deadline - System.nanoTime()).coerceAtLeast(0), TimeUnit.NANOSECONDS)
        }
        val finished = await(closeDone) && await(readerDone)
        if (finished) releaseIfClosed()
        return finished
    }

    private fun releaseIfClosed() {
        if (readerDone.count == 0L && closeDone.count == 0L) active.compareAndSet(this, null)
    }

    companion object {
        // If a vendor close/read stalls, prevent replacement readers from accumulating.
        private val active = AtomicReference<QueuedSensorReader?>(null)
        val available: Boolean get() = active.get() == null
    }
}
