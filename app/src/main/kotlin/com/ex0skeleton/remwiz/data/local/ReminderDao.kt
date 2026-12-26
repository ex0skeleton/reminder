package com.ex0skeleton.remwiz.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.ex0skeleton.remwiz.data.model.ReminderEntity
import com.ex0skeleton.remwiz.data.model.ReminderStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {
  @Query("SELECT * FROM reminders WHERE status = :status ORDER BY triggerAtMillis ASC")
  fun observeByStatusAsc(status: ReminderStatus = ReminderStatus.ACTIVE): Flow<List<ReminderEntity>>

  @Query("SELECT * FROM reminders WHERE status = :status ORDER BY completedAtMillis DESC, createdAtMillis DESC")
  fun observeFinished(status: ReminderStatus = ReminderStatus.FINISHED): Flow<List<ReminderEntity>>

  @Query("SELECT * FROM reminders WHERE status = 'ACTIVE' ORDER BY triggerAtMillis ASC")
  suspend fun getActiveSync(): List<ReminderEntity>

  @Query("SELECT * FROM reminders WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): ReminderEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: ReminderEntity): Long

  @Update
  suspend fun update(entity: ReminderEntity)

  @Query("DELETE FROM reminders WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM reminders WHERE status = 'FINISHED'")
  suspend fun clearFinished()
}
