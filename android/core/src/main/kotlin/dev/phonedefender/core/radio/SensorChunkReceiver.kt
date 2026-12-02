package dev.phonedefender.core.radio

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.selects.onTimeout
import kotlinx.coroutines.selects.select

/** Idle wakeup competes atomically with receipt; it must not cancel a selected byte chunk. */
@OptIn(ExperimentalCoroutinesApi::class)
suspend fun receiveSensorChunk(chunks: ReceiveChannel<ByteArray>, idleMillis: Long = 500): ByteArray? {
    require(idleMillis > 0)
    return select {
        chunks.onReceive { it }
        onTimeout(idleMillis) { null }
    }
}
