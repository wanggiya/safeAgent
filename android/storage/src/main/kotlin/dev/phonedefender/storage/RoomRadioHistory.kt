package dev.phonedefender.storage

import androidx.room.*
import dev.phonedefender.core.radio.*

@Entity(tableName = "radio_history", primaryKeys = ["epoch", "observationId"],
    indices = [Index(value = ["source", "lastSavedAt"])])
data class RadioHistoryRow(val epoch: String, val observationId: Long, val source: String,
    val firstSavedAt: Long, val lastSavedAt: Long, val payload: String)

@Dao
interface RadioHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(row: RadioHistoryRow)
    @Query("SELECT * FROM radio_history WHERE epoch = :epoch AND observationId = :id AND length(payload) <= 4096")
    suspend fun get(epoch: String, id: Long): RadioHistoryRow?
    @Query("SELECT * FROM radio_history WHERE source = :source AND length(payload) <= 4096 AND length(epoch) = 36 ORDER BY lastSavedAt DESC, epoch DESC, observationId DESC LIMIT :limit")
    suspend fun rows(source: String, limit: Int): List<RadioHistoryRow>
    @Query("SELECT COUNT(*) FROM radio_history WHERE source = :source") suspend fun count(source: String): Int
    @Query("SELECT COUNT(*) FROM radio_history WHERE source = :source AND (length(payload) > 4096 OR length(epoch) != 36)")
    suspend fun oversized(source: String): Int
    @Query("DELETE FROM radio_history WHERE source = :source AND lastSavedAt < :cutoff")
    suspend fun expire(source: String, cutoff: Long)
    @Query("DELETE FROM radio_history WHERE rowid IN (SELECT rowid FROM radio_history WHERE source = :source ORDER BY lastSavedAt DESC, epoch DESC, observationId DESC LIMIT -1 OFFSET :maximum)")
    suspend fun trim(source: String, maximum: Int)
    @Query("DELETE FROM radio_history WHERE source = 'SIMULATION'") suspend fun clearSimulation()
}

/** Independent table/transactions: never rewrite the workflow snapshot or audit timeline. */
class RoomRadioHistory(private val database: WorkflowDatabase) : RadioHistoryStore {
    override suspend fun save(epoch: String, observation: RadioObservation, nowMillis: Long) {
        require(RadioHistoryPolicy.validEpoch(epoch) && nowMillis >= 0)
        val payload = RadioHistoryCodec.encode(observation)
        database.withTransaction {
            val dao = database.radioHistory()
            val old = dao.get(epoch, observation.id)
            if (old != null) {
                val previous = decode(old)?.observation ?: error("Saved radio row is unreadable")
                require(previous.source == observation.source && previous.kind == observation.kind &&
                    previous.connection == observation.connection && previous.firstMillis == observation.firstMillis)
                if (previous.triggers > observation.triggers || previous.lastMillis > observation.lastMillis) return@withTransaction
            }
            dao.put(RadioHistoryRow(epoch, observation.id, observation.source.name,
                old?.firstSavedAt ?: nowMillis, maxOf(old?.lastSavedAt ?: 0, nowMillis), payload))
            prune(nowMillis)
        }
    }
    override suspend fun read(source: ObservationSource, nowMillis: Long, limit: Int): RadioHistoryPage {
        require(nowMillis >= 0 && limit in 1..100)
        return database.withTransaction {
            prune(nowMillis)
            val dao = database.radioHistory()
            val rows = dao.rows(source.name, limit)
            val decoded = rows.mapNotNull(::decode)
            RadioHistoryPage(decoded, dao.count(source.name), rows.size - decoded.size + dao.oversized(source.name))
        }
    }
    override suspend fun find(epoch: String, id: Long, nowMillis: Long): SavedRadioObservation? {
        if (!RadioHistoryPolicy.validEpoch(epoch) || id <= 0 || nowMillis < 0) return null
        return database.withTransaction { prune(nowMillis); database.radioHistory().get(epoch, id)?.let(::decode) }
    }
    override suspend fun clearSimulation() = database.withTransaction { database.radioHistory().clearSimulation() }
    private suspend fun prune(now: Long) {
        val dao = database.radioHistory()
        val cutoff = (now - RadioHistoryPolicy.MAX_AGE_MILLIS).coerceAtLeast(0)
        for (source in ObservationSource.entries) {
            dao.expire(source.name, cutoff)
            dao.trim(source.name, if (source == ObservationSource.LIVE) RadioHistoryPolicy.LIVE_LIMIT else RadioHistoryPolicy.SIMULATION_LIMIT)
        }
    }
    private fun decode(row: RadioHistoryRow): SavedRadioObservation? {
        if (!RadioHistoryPolicy.validEpoch(row.epoch) || row.firstSavedAt < 0 || row.lastSavedAt < row.firstSavedAt) return null
        val observation = RadioHistoryCodec.decode(row.payload) ?: return null
        if (observation.id != row.observationId || observation.source.name != row.source) return null
        return SavedRadioObservation(row.epoch, observation, row.firstSavedAt, row.lastSavedAt)
    }
}
