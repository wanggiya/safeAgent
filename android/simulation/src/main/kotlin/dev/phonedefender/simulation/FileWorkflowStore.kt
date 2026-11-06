package dev.phonedefender.simulation

import dev.phonedefender.core.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.nio.file.StandardOpenOption.*
import java.util.concurrent.ConcurrentHashMap

/** JVM validation adapter, NOT the Android database. Reopens state on every transaction. */
class FileWorkflowStore(file: Path) : WorkflowStore {
    private val path = file.toAbsolutePath().normalize()
    private val locks = registry.computeIfAbsent(path) { Locks() }
    override val operationMutex get() = locks.operation

    override suspend fun snapshot(): WorkflowSnapshot = access { read() }
    override suspend fun <T> transaction(block: (WorkflowSnapshot) -> StoreChange<T>): T = access {
        val before = read()
        val change = block(before)
        SnapshotCodec.checkChange(before, change.snapshot)
        val encoded = SnapshotCodec.encode(change.snapshot.copy(revision = before.revision + 1)).toByteArray(Charsets.UTF_8)
        require(encoded.size <= MAX_BYTES) { "Workflow snapshot retention limit reached" }
        val pending = path.resolveSibling(path.fileName.toString() + ".pending")
        FileChannel.open(pending, CREATE, WRITE, TRUNCATE_EXISTING).use { channel ->
            val buffer = ByteBuffer.wrap(encoded)
            while (buffer.hasRemaining()) channel.write(buffer)
            channel.force(true)
        }
        // If the filesystem cannot atomically replace, fail rather than risk half a state file.
        Files.move(pending, path, ATOMIC_MOVE, REPLACE_EXISTING)
        change.result
    }

    private fun read(): WorkflowSnapshot {
        if (!Files.exists(path)) return WorkflowSnapshot()
        require(Files.size(path) <= MAX_BYTES) { "Oversized workflow store" }
        return SnapshotCodec.decode(Files.readString(path))
    }

    private suspend fun <T> access(block: () -> T): T = withContext(Dispatchers.IO) {
        locks.transaction.withLock {
            try {
                Files.createDirectories(path.parent)
                FileChannel.open(path.resolveSibling(path.fileName.toString() + ".lock"), CREATE, WRITE).use { channel ->
                    channel.lock().use { block() }
                }
            } catch (e: StorageException) { throw e }
            catch (e: Exception) { throw StorageException("Workflow storage operation failed", e) }
        }
    }

    private class Locks { val operation = Mutex(); val transaction = Mutex() }
    private companion object {
        const val MAX_BYTES = 16 * 1024 * 1024
        val registry = ConcurrentHashMap<Path, Locks>()
    }
}
