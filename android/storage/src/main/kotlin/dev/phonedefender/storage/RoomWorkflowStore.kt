package dev.phonedefender.storage

import androidx.room.withTransaction
import dev.phonedefender.core.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import java.util.concurrent.ConcurrentHashMap

/** Share a store/database per application process. Multi-process dispatch is not supported. */
class RoomWorkflowStore(private val database: WorkflowDatabase) : WorkflowStore {
    override val operationMutex = locks.computeIfAbsent(database.openHelper.databaseName ?: "memory") { Mutex() }

    override suspend fun snapshot(): WorkflowSnapshot = guarded {
        database.withTransaction { read() }
    }

    override suspend fun <T> transaction(block: (WorkflowSnapshot) -> StoreChange<T>): T = guarded {
        database.withTransaction {
            val before = read()
            val change = block(before)
            SnapshotCodec.checkChange(before, change.snapshot)
            val appended = change.snapshot.incidents.flatMap { (id, incident) ->
                val oldEvents = before.incidents[id]?.timeline.orEmpty()
                require(incident.timeline.take(oldEvents.size) == oldEvents) { "Timeline must be append-only" }
                incident.timeline.drop(oldEvents.size).map { TimelineRow(id, it.sequence, it.state.name, it.detail) }
            }
            val next = change.snapshot.copy(revision = before.revision + 1)
            val json = SnapshotCodec.encode(next)
            require(json.length <= 16 * 1024 * 1024) { "Workflow retention limit reached" }
            database.workflow().save(SnapshotRow(revision = next.revision, json = json))
            if (appended.isNotEmpty()) database.workflow().append(appended)
            change.result
        }
    }

    private suspend fun read(): WorkflowSnapshot {
        val row = database.workflow().load() ?: return WorkflowSnapshot()
        return SnapshotCodec.decode(row.json).also { require(it.revision == row.revision) }
    }
    private suspend fun <T> guarded(block: suspend () -> T): T {
        try { return block() }
        catch (e: CancellationException) { throw e }
        catch (e: StorageException) { throw e }
        catch (e: Exception) { throw StorageException("Android workflow transaction failed", e) }
    }
    private companion object { val locks = ConcurrentHashMap<String, Mutex>() }
}
