package dev.phonedefender.core.radio

import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.test.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class, InternalCoroutinesApi::class)
class SensorChunkReceiverTest {
    /** Delay callbacks run on virtual time while dispatch of the consumer is deliberately held. */
    private class HeldDispatcher(private val clock: TestDispatcher) : CoroutineDispatcher(), Delay {
        private val pending = ArrayDeque<Runnable>()
        override fun dispatch(context: CoroutineContext, block: Runnable) { pending.addLast(block) }
        override fun scheduleResumeAfterDelay(timeMillis: Long, continuation: CancellableContinuation<Unit>) =
            (clock as Delay).scheduleResumeAfterDelay(timeMillis, continuation)
        override fun invokeOnTimeout(timeMillis: Long, block: Runnable, context: CoroutineContext): DisposableHandle =
            (clock as Delay).invokeOnTimeout(timeMillis, block, context)
        fun resumeAll() { while (pending.isNotEmpty()) pending.removeFirst().run() }
    }

    @Test fun `old timeout loses selected chunk but idle select preserves it under dispatch delay`() = runTest {
        val clock = StandardTestDispatcher(testScheduler)
        val oldDispatcher = HeldDispatcher(clock)
        var oldLost = 0; var oldResult: ByteArray? = null
        val oldQueue = Channel<ByteArray>(32, onUndeliveredElement = { oldLost++ })
        val oldJob = launch(oldDispatcher, start = CoroutineStart.UNDISPATCHED) {
            oldResult = withTimeoutOrNull(500) { oldQueue.receive() }
        }
        assertTrue(oldQueue.trySend(byteArrayOf(42)).isSuccess)
        testScheduler.advanceTimeBy(501)
        oldDispatcher.resumeAll()
        assertTrue(oldJob.isCompleted); assertNull(oldResult); assertEquals(1, oldLost)

        val fixedDispatcher = HeldDispatcher(clock)
        var fixedLost = 0; var fixedResult: ByteArray? = null
        val fixedQueue = Channel<ByteArray>(32, onUndeliveredElement = { fixedLost++ })
        val fixedJob = launch(fixedDispatcher, start = CoroutineStart.UNDISPATCHED) {
            fixedResult = receiveSensorChunk(fixedQueue)
        }
        assertTrue(fixedQueue.trySend(byteArrayOf(42)).isSuccess)
        testScheduler.advanceTimeBy(501)
        fixedDispatcher.resumeAll()
        assertTrue(fixedJob.isCompleted); assertArrayEquals(byteArrayOf(42), fixedResult)
        assertEquals(0, fixedLost)
        oldQueue.cancel(); fixedQueue.cancel()
    }

    @Test fun `idle wakeup leaves next chunk available and does not reset partial line`() = runTest {
        val queue = Channel<ByteArray>(32)
        val rows = mutableListOf<String>()
        val framer = SensorLineFramer({ rows += it.toString(Charsets.UTF_8) }, { fail("Unexpected rejection") })
        framer.accept("prefix".toByteArray())
        var idleResult: ByteArray? = byteArrayOf(1)
        val waiting = launch { idleResult = receiveSensorChunk(queue) }
        runCurrent(); advanceTimeBy(501); runCurrent()
        assertTrue(waiting.isCompleted); assertNull(idleResult)
        queue.send("suffix\n".toByteArray())
        framer.accept(receiveSensorChunk(queue)!!)
        assertEquals(listOf("prefixsuffix"), rows)
        queue.cancel()
    }
}
