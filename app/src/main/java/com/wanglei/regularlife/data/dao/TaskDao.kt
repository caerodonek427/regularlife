package com.wanglei.regularlife.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.wanglei.regularlife.data.entity.Task
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {

    @Query("SELECT * FROM tasks ORDER BY triggerTime ASC")
    fun observeAll(): Flow<List<Task>>

    @Query("""
        SELECT * FROM tasks
        WHERE isCompleted = 0
        ORDER BY triggerTime ASC
    """)
    fun observeActive(): Flow<List<Task>>

    @Query("""
        SELECT * FROM tasks
        WHERE triggerTime >= :dayStart
          AND triggerTime < :dayEnd
        ORDER BY triggerTime ASC
    """)
    fun observeToday(dayStart: Long, dayEnd: Long): Flow<List<Task>>

    @Query("""
        SELECT * FROM tasks
        WHERE isCompleted = 1
        ORDER BY completedAt DESC
        LIMIT :limit
    """)
    fun observeCompleted(limit: Int = 100): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun findById(id: Long): Task?

    @Query("SELECT * FROM tasks WHERE isEnabled = 1 AND isCompleted = 0")
    suspend fun findAllActive(): List<Task>

    @Insert
    suspend fun insert(task: Task): Long

    @Update
    suspend fun update(task: Task)

    @Delete
    suspend fun delete(task: Task)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("""
        UPDATE tasks
        SET isCompleted = 1, completedAt = :time
        WHERE id = :id
    """)
    suspend fun markCompleted(id: Long, time: Long = System.currentTimeMillis())

    @Query("UPDATE tasks SET triggerTime = :newTime WHERE id = :id")
    suspend fun updateTriggerTime(id: Long, newTime: Long)

    @Query("""
        SELECT COUNT(*) FROM tasks
        WHERE isCompleted = 1
          AND completedAt >= :start
          AND completedAt < :end
    """)
    suspend fun countCompletedInRange(start: Long, end: Long): Int

    @Query("""
        SELECT COUNT(*) FROM tasks
        WHERE triggerTime >= :start
          AND triggerTime < :end
    """)
    suspend fun countDueInRange(start: Long, end: Long): Int
}
