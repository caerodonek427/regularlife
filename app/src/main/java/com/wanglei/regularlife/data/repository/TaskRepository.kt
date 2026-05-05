package com.wanglei.regularlife.data.repository

import com.wanglei.regularlife.data.dao.TaskDao
import com.wanglei.regularlife.data.entity.Task
import kotlinx.coroutines.flow.Flow
import java.util.Calendar

class TaskRepository(private val dao: TaskDao) {

    fun observeActive(): Flow<List<Task>> = dao.observeActive()

    fun observeToday(): Flow<List<Task>> {
        val (start, end) = todayRange()
        return dao.observeToday(start, end)
    }

    fun observeCompleted(limit: Int = 100): Flow<List<Task>> =
        dao.observeCompleted(limit)

    suspend fun findById(id: Long): Task? = dao.findById(id)

    suspend fun findAllActive(): List<Task> = dao.findAllActive()

    suspend fun insert(task: Task): Long = dao.insert(task)

    suspend fun update(task: Task) = dao.update(task)

    suspend fun delete(task: Task) = dao.delete(task)

    suspend fun deleteById(id: Long) = dao.deleteById(id)

    suspend fun markCompleted(id: Long) = dao.markCompleted(id)

    suspend fun updateTriggerTime(id: Long, newTime: Long) =
        dao.updateTriggerTime(id, newTime)

    suspend fun todayCompletionRate(): Float {
        val (start, end) = todayRange()
        val due = dao.countDueInRange(start, end)
        if (due == 0) return 0f
        val done = dao.countCompletedInRange(start, end)
        return done.toFloat() / due
    }

    private fun todayRange(): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        val end = start + 24 * 60 * 60 * 1000L
        return start to end
    }
}
