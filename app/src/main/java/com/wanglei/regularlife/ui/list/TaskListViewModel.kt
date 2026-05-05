package com.wanglei.regularlife.ui.list

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wanglei.regularlife.ReminderApp
import com.wanglei.regularlife.data.entity.Priority
import com.wanglei.regularlife.data.entity.Task
import com.wanglei.regularlife.data.repository.TaskRepository
import com.wanglei.regularlife.notification.NotificationHelper
import com.wanglei.regularlife.scheduler.AlarmScheduler
import com.wanglei.regularlife.widget.TodayWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TodayStats(
    val total: Int = 0,
    val completed: Int = 0,
    val pending: Int = 0,
    val rate: Float = 0f
)

data class ListFilter(
    val query: String = "",
    val category: String? = null,
    val priority: Priority? = null
)

class TaskListViewModel(app: Application) : AndroidViewModel(app) {

    private val repository: TaskRepository = (app as ReminderApp).repository
    private val scheduler = AlarmScheduler(app)
    private val notifier = NotificationHelper(app)

    private val _filter = MutableStateFlow(ListFilter())
    val filter = _filter.asStateFlow()

    private val rawActive = repository.observeActive()
    private val rawToday = repository.observeToday()
    private val rawCompleted = repository.observeCompleted()

    val activeTasks = combine(rawActive, _filter) { list, f -> applyFilter(list, f) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val todayTasks = combine(rawToday, _filter) { list, f -> applyFilter(list, f) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val completedTasks = combine(rawCompleted, _filter) { list, f -> applyFilter(list, f) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val todayStats = rawToday.map { list ->
        val completed = list.count { it.isCompleted }
        val total = list.size
        val pending = total - completed
        TodayStats(
            total = total,
            completed = completed,
            pending = pending,
            rate = if (total == 0) 0f else completed.toFloat() / total
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayStats())

    val categories = rawActive.map { list ->
        list.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setQuery(q: String) { _filter.value = _filter.value.copy(query = q) }
    fun setCategory(c: String?) { _filter.value = _filter.value.copy(category = c) }
    fun setPriority(p: Priority?) { _filter.value = _filter.value.copy(priority = p) }
    fun clearFilters() { _filter.value = ListFilter() }

    private fun applyFilter(list: List<Task>, f: ListFilter): List<Task> {
        val q = f.query.trim()
        return list.asSequence()
            .filter { q.isEmpty() || it.title.contains(q, ignoreCase = true) || it.notes.contains(q, ignoreCase = true) }
            .filter { f.category == null || it.category == f.category }
            .filter { f.priority == null || it.priority == f.priority }
            .toList()
    }

    fun complete(task: Task) = viewModelScope.launch(Dispatchers.IO) {
        repository.markCompleted(task.id)
        scheduler.cancel(task.id)
        notifier.cancel(task.id)
        TodayWidgetProvider.notifyDataChanged(getApplication())
    }

    fun delete(task: Task) = viewModelScope.launch(Dispatchers.IO) {
        scheduler.cancel(task.id)
        notifier.cancel(task.id)
        repository.deleteById(task.id)
        TodayWidgetProvider.notifyDataChanged(getApplication())
    }

    fun toggleEnabled(task: Task) = viewModelScope.launch(Dispatchers.IO) {
        val updated = task.copy(isEnabled = !task.isEnabled)
        repository.update(updated)
        if (updated.isEnabled) scheduler.schedule(updated) else scheduler.cancel(task.id)
        TodayWidgetProvider.notifyDataChanged(getApplication())
    }
}
