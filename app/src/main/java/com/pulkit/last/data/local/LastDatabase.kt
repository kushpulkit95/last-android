package com.pulkit.last.data.local

import androidx.room.*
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

@Dao
internal interface ActivityDao {
    @Query("SELECT * FROM activities WHERE archived = :archived ORDER BY createdAt, id")
    fun observe(archived: Boolean): Flow<List<ActivityEntity>>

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
}

@Database(entities = [ActivityEntity::class, ActivityLogEntity::class], version = 1, exportSchema = true)
internal abstract class LastDatabase : RoomDatabase() {
    abstract fun activities(): ActivityDao
}
