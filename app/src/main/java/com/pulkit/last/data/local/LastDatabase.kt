package com.pulkit.last.data.local

import androidx.room.*
import com.pulkit.last.domain.DailyLogs
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "activities")
internal data class ActivityEntity(
    @PrimaryKey val id: String,
    val name: String,
    val iconKey: String,
    val colorKey: String,
    val preferredIntervalDays: Int?,
    val createdAt: Long,
    val archived: Boolean = false
)

@Entity(
    tableName = "activity_logs",
    foreignKeys = [ForeignKey(
        entity = ActivityEntity::class,
        parentColumns = ["id"],
        childColumns = ["activityId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("activityId"), Index("recordedDate")]
)
internal data class ActivityLogEntity(
    @PrimaryKey val id: String,
    val activityId: String,
    val occurredAt: Long,
    val recordedDate: String,
    val recordedZoneId: String,
    val note: String?
)

internal data class CalendarMark(val recordedDate: String, val activityId: String)

internal data class BackupCounts(val active: Int, val archived: Int, val logs: Int, val textBytes: Long)

@Dao
internal interface ActivityDao {
    // Lower bound only. JSON escaping, IDs and formatting also consume capacity.
    @Query("""
        SELECT (SELECT COUNT(*) FROM activities WHERE archived = 0) AS active,
               (SELECT COUNT(*) FROM activities WHERE archived = 1) AS archived,
               (SELECT COUNT(*) FROM activity_logs) AS logs,
               COALESCE((SELECT SUM(length(CAST(name AS BLOB))) FROM activities), 0) +
               COALESCE((SELECT SUM(length(CAST(note AS BLOB))) FROM activity_logs), 0) AS textBytes
    """)
    suspend fun backupCounts(): BackupCounts

    @Query("SELECT * FROM activities ORDER BY createdAt, id")
    suspend fun allActivities(): List<ActivityEntity>

    @Query("SELECT * FROM activity_logs ORDER BY id")
    suspend fun allLogs(): List<ActivityLogEntity>

    @Query("DELETE FROM activities")
    suspend fun removeActivities()

    @Insert
    suspend fun insertActivities(rows: List<ActivityEntity>)

    @Insert
    suspend fun insertLogs(rows: List<ActivityLogEntity>)

    @Query("SELECT * FROM activities WHERE archived = :archived ORDER BY createdAt, id")
    fun observe(archived: Boolean): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM activities WHERE id = :id")
    fun observeActivity(id: String): Flow<ActivityEntity?>

    @Query("SELECT * FROM activities ORDER BY createdAt, id")
    fun calendarActivities(): Flow<List<ActivityEntity>>

    @Query("""
        SELECT DISTINCT recordedDate, activityId FROM activity_logs
        WHERE recordedDate >= :start AND recordedDate < :end
        ORDER BY recordedDate, activityId
    """)
    fun calendarMarks(start: String, end: String): Flow<List<CalendarMark>>

    @Query("SELECT * FROM activity_logs WHERE recordedDate = :date ORDER BY occurredAt DESC, id")
    fun calendarEntries(date: String): Flow<List<ActivityLogEntity>>

    @Insert
    suspend fun insert(activity: ActivityEntity)

    @Query("""
        UPDATE activities SET name = :name, iconKey = :icon, colorKey = :color,
        preferredIntervalDays = :interval WHERE id = :id
    """)
    suspend fun edit(id: String, name: String, icon: String, color: String, interval: Int?): Int

    @Query("UPDATE activities SET archived = :archived WHERE id = :id")
    suspend fun setArchived(id: String, archived: Boolean): Int

    @Query("DELETE FROM activities WHERE id = :id")
    suspend fun delete(id: String): Int

    @Query("SELECT EXISTS(SELECT 1 FROM activities WHERE id = :id AND archived = 0)")
    suspend fun isActive(id: String): Boolean

    @Insert
    suspend fun insertLog(log: ActivityLogEntity)

    @Transaction
    suspend fun logIfActive(log: ActivityLogEntity, stillValid: () -> Boolean) {
        check(isActive(log.activityId)) { "Activity is missing or archived" }
        // The external owner can disappear while Room waits for its transaction.
        check(stillValid())
        insertLog(log)
    }

    @Query("""
        UPDATE activity_logs SET occurredAt = :millis, recordedDate = :date, note = :note
        WHERE id = :logId AND activityId = :activityId AND recordedZoneId = :zone
    """)
    suspend fun editLog(logId: String, activityId: String, zone: String,
                        millis: Long, date: String, note: String?): Int

    @Query("SELECT activityId FROM activity_logs WHERE id = :logId")
    suspend fun owner(logId: String): String?

    @Query("DELETE FROM activity_logs WHERE id = :logId")
    suspend fun deleteLog(logId: String): Int

    @Query("SELECT * FROM activity_logs WHERE activityId = :activityId ORDER BY occurredAt DESC, id")
    fun observeLogs(activityId: String): Flow<List<ActivityLogEntity>>

    @Query("""
        SELECT activityId, recordedDate, MAX(occurredAt) AS latestMillis, COUNT(*) AS count
        FROM activity_logs GROUP BY activityId, recordedDate
    """)
    fun observeDays(): Flow<List<DailyLogs>>

    @Query("""
        SELECT activityId, recordedDate, MAX(occurredAt) AS latestMillis, COUNT(*) AS count
        FROM activity_logs WHERE activityId = :id GROUP BY activityId, recordedDate
    """)
    suspend fun daysFor(id: String): List<DailyLogs>
}

@Database(entities = [ActivityEntity::class, ActivityLogEntity::class], version = 1, exportSchema = true)
internal abstract class LastDatabase : RoomDatabase() {
    abstract fun activities(): ActivityDao
}
