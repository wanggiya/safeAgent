package dev.phonedefender.storage

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// Version-one baseline: one atomic authorization snapshot plus separately queryable audit events.
// Normalize large evidence tables when retention/query requirements warrant it.
@Entity(tableName = "workflow_snapshot")
data class SnapshotRow(@PrimaryKey val id: Int = 1, val revision: Long, val json: String)

@Entity(tableName = "timeline", primaryKeys = ["incidentId", "sequence"])
data class TimelineRow(val incidentId: String, val sequence: Int, val state: String, val detail: String)

@Dao
interface WorkflowDao {
    @Query("SELECT * FROM workflow_snapshot WHERE id = 1")
    suspend fun load(): SnapshotRow?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(row: SnapshotRow)
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun append(events: List<TimelineRow>)
    @Query("SELECT * FROM timeline WHERE incidentId = :incidentId ORDER BY sequence")
    suspend fun timeline(incidentId: String): List<TimelineRow>
}

@Database(entities = [SnapshotRow::class, TimelineRow::class, RadioHistoryRow::class], version = 2, exportSchema = true)
abstract class WorkflowDatabase : RoomDatabase() {
    abstract fun workflow(): WorkflowDao
    abstract fun radioHistory(): RadioHistoryDao

    companion object {
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `radio_history` (`epoch` TEXT NOT NULL, `observationId` INTEGER NOT NULL, `source` TEXT NOT NULL, `firstSavedAt` INTEGER NOT NULL, `lastSavedAt` INTEGER NOT NULL, `payload` TEXT NOT NULL, PRIMARY KEY(`epoch`, `observationId`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_radio_history_source_lastSavedAt` ON `radio_history` (`source`, `lastSavedAt`)")
            }
        }
        fun open(context: Context, name: String = "workflow.db"): WorkflowDatabase =
            Room.databaseBuilder(context.applicationContext, WorkflowDatabase::class.java, name)
                // No destructive fallback: missing migrations must fail rather than reset budgets.
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
