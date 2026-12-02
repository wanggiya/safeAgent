package dev.phonedefender.app.sensor

import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.*
import org.junit.Test

/** SIMULATION: real threads on Android, fake transport. No USB/hardware claim. */
class QueuedSensorReaderTest {
    private fun await(latch: CountDownLatch) = assertTrue(latch.await(2, TimeUnit.SECONDS))

    @Test fun blockedReadIsClosedBeforeJoinAndCloseIsIdempotent() {
        val entered = CountDownLatch(1); val release = CountDownLatch(1); val closes = AtomicInteger()
        val reader = QueuedSensorReader(
            read = { entered.countDown(); release.await(); throw IOException("closed fixture") },
            close = { closes.incrementAndGet(); release.countDown() }, onData = { fail("No data expected") })
        try {
            reader.start(); await(entered)
            assertTrue(reader.stop()); assertTrue(reader.stop())
            assertEquals(1, closes.get()); assertTrue(QueuedSensorReader.available)
            assertNull(reader.failure)
        } finally { release.countDown(); reader.stop() }
    }

    @Test fun chunksAreCopiedBeforeBufferReuseAndReadFailureIsExposed() {
        val delivered = mutableListOf<ByteArray>(); val done = CountDownLatch(1); val calls = AtomicInteger()
        val reader = QueuedSensorReader(
            read = { buffer -> when (calls.incrementAndGet()) {
                1 -> { buffer[0] = 1; buffer[1] = 2; 2 }
                2 -> { buffer[0] = 3; 1 }
                else -> { done.countDown(); throw IOException("synthetic read failure") }
            } }, close = {}, onData = { synchronized(delivered) { delivered += it } })
        try {
            reader.start(); await(done)
            val end = System.nanoTime() + TimeUnit.SECONDS.toNanos(2)
            while (reader.failure == null && System.nanoTime() < end) Thread.yield()
            assertTrue(reader.failure is IOException)
            assertTrue(reader.stop())
            synchronized(delivered) {
                assertEquals(2, delivered.size)
                assertArrayEquals(byteArrayOf(1, 2), delivered[0]); assertArrayEquals(byteArrayOf(3), delivered[1])
            }
        } finally { reader.stop() }
    }

    @Test fun stalledCloseHasBoundedWaitAndBlocksReplacementUntilReleased() {
        val entered = CountDownLatch(1); val releaseRead = CountDownLatch(1); val releaseClose = CountDownLatch(1)
        val reader = QueuedSensorReader(
            read = { entered.countDown(); releaseRead.await(); 0 },
            close = { releaseClose.await(); releaseRead.countDown() }, onData = {})
        var replacement: QueuedSensorReader? = null
        try {
            reader.start(); await(entered)
            assertFalse(reader.stop(50)); assertFalse(QueuedSensorReader.available)
            val second = QueuedSensorReader(read = { 0 }, close = {}, onData = {})
            replacement = second
            try { second.start(); fail("Stalled reader must retain its lease") } catch (_: IOException) { }
            assertTrue(second.stop())
            assertFalse(QueuedSensorReader.available)
            releaseClose.countDown(); assertTrue(reader.stop())
            assertTrue(QueuedSensorReader.available)
        } finally { releaseClose.countDown(); releaseRead.countDown(); replacement?.stop(); reader.stop() }
    }

    @Test fun invalidReadLengthIsReportedAndDoesNotDeliverBytes() {
        val entered = CountDownLatch(1); val reader = QueuedSensorReader(
            read = { entered.countDown(); 2049 }, close = {}, onData = { fail("Invalid data delivered") })
        try {
            reader.start(); await(entered)
            // Poll only for this deterministic fake's completion; no transport timeout is introduced.
            val end = System.nanoTime() + TimeUnit.SECONDS.toNanos(2)
            while (reader.failure == null && System.nanoTime() < end) Thread.yield()
            assertTrue(reader.failure is IOException)
            assertTrue(reader.stop()); assertTrue(QueuedSensorReader.available)
        } finally { reader.stop() }
    }

    @Test fun stoppingBeforeStartClosesResourceAndPreventsReuse() {
        val closes = AtomicInteger()
        val reader = QueuedSensorReader(read = { fail("Must not read"); 0 },
            close = { closes.incrementAndGet() }, onData = {})
        assertTrue(reader.stop()); assertTrue(reader.stop())
        assertEquals(1, closes.get())
        try { reader.start(); fail("Closed reader cannot restart") } catch (_: IllegalStateException) { }
        assertTrue(QueuedSensorReader.available)
    }
}
