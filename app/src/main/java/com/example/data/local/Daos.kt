package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
  @Query("SELECT * FROM projects ORDER BY isActive DESC, createdAt DESC")
  fun observeAll(): Flow<List<ProjectEntity>>

  @Query("SELECT * FROM projects ORDER BY isActive DESC, createdAt DESC")
  suspend fun getAllOnce(): List<ProjectEntity>

  @Query("SELECT * FROM projects WHERE isActive = 1 LIMIT 1")
  fun observeActive(): Flow<ProjectEntity?>

  @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): ProjectEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: ProjectEntity): Long

  @Update
  suspend fun update(entity: ProjectEntity)

  @Query("DELETE FROM projects WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("UPDATE projects SET isActive = 0")
  suspend fun clearActiveFlags()

  @Query("UPDATE projects SET isActive = 1 WHERE id = :id")
  suspend fun markActive(id: Long)

  @Transaction
  suspend fun setActiveProject(id: Long) {
    clearActiveFlags()
    markActive(id)
  }
}

@Dao
interface FollowUpMessageDao {
  @Query("SELECT * FROM follow_up_messages ORDER BY isDefault DESC, updatedAt DESC")
  fun observeAll(): Flow<List<FollowUpMessageEntity>>

  @Query("SELECT * FROM follow_up_messages ORDER BY isDefault DESC, updatedAt DESC")
  suspend fun getAllOnce(): List<FollowUpMessageEntity>

  @Query("SELECT * FROM follow_up_messages WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): FollowUpMessageEntity?

  @Query("SELECT * FROM follow_up_messages WHERE isDefault = 1 LIMIT 1")
  suspend fun getDefaultOnce(): FollowUpMessageEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: FollowUpMessageEntity): Long

  @Update
  suspend fun update(entity: FollowUpMessageEntity)

  @Query("DELETE FROM follow_up_messages WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("UPDATE follow_up_messages SET isDefault = 0")
  suspend fun clearDefaultFlags()

  @Query("UPDATE follow_up_messages SET isDefault = 1, updatedAt = :now WHERE id = :id")
  suspend fun markDefault(id: Long, now: Long)

  @Query("UPDATE follow_up_messages SET usageCount = usageCount + 1, updatedAt = :now WHERE id = :id")
  suspend fun incrementUsage(id: Long, now: Long)

  @Transaction
  suspend fun setDefaultMessage(id: Long, now: Long) {
    clearDefaultFlags()
    markDefault(id, now)
  }
}

@Dao
interface ScheduleDao {
  @Query("SELECT * FROM follow_up_schedules ORDER BY updatedAt DESC")
  fun observeAll(): Flow<List<ScheduleEntity>>

  @Query("SELECT * FROM follow_up_schedules ORDER BY updatedAt DESC")
  suspend fun getAllOnce(): List<ScheduleEntity>

  @Query("SELECT * FROM follow_up_schedules WHERE projectId = :projectId LIMIT 1")
  suspend fun getByProjectId(projectId: Long): ScheduleEntity?

  @Query("SELECT * FROM follow_up_schedules WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): ScheduleEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: ScheduleEntity): Long

  @Query("DELETE FROM follow_up_schedules WHERE id = :id")
  suspend fun deleteById(id: Long)
}

@Dao
interface ActivityHistoryDao {
  @Query("SELECT * FROM activity_history ORDER BY timestamp DESC LIMIT 200")
  fun observeRecent(): Flow<List<ActivityHistoryEntity>>

  @Query("SELECT * FROM activity_history WHERE projectId = :projectId ORDER BY timestamp DESC LIMIT 100")
  fun observeByProject(projectId: Long): Flow<List<ActivityHistoryEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: ActivityHistoryEntity): Long

  @Query("DELETE FROM activity_history WHERE projectId = :projectId")
  suspend fun clearForProject(projectId: Long)

  @Query("DELETE FROM activity_history")
  suspend fun clearAll()
}
