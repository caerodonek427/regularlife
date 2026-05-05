package com.wanglei.regularlife.ui.edit

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wanglei.regularlife.ReminderApp
import com.wanglei.regularlife.data.entity.Priority
import com.wanglei.regularlife.data.entity.RepeatType
import com.wanglei.regularlife.data.entity.Task
import com.wanglei.regularlife.data.repository.TaskRepository
import com.wanglei.regularlife.scheduler.AlarmScheduler
import com.wanglei.regularlife.scheduler.RepeatCalculator
import com.wanglei.regularlife.widget.TodayWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class EditUiState(
    val id: Long = 0L,
    val title: String = "",
    val notes: String = "",
    val triggerTime: Long = System.currentTimeMillis() + 60 * 60 * 1000L,
    val repeatType: RepeatType = RepeatType.NONE,
    val weekDays: Set<Int> = emptySet(),
    val priority: Priority = Priority.NORMAL,
    val soundEnabled: Boolean = true,
    val vibrateEnabled: Boolean = true,
    val advanceMinutes: Int = 0,
    val category: String = "默认",
    val colorArgb: Int = 0xFF2196F3.toInt(),
    val isCompleted: Boolean = false,
    val isEnabled: Boolean = true,
    val loading: Boolean = false,
    val saved: Boolean = false
)

class TaskEditViewModel(app: Application) : AndroidViewModel(app) {

    private val repository: TaskRepository = (app as ReminderApp).repository
    private val scheduler = AlarmScheduler(app)

    private val _state = MutableStateFlow(EditUiState())
    val state = _state.asStateFlow()

    val categorySuggestions = repository.observeActive().map { list ->
        list.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun load(taskId: Long) {
        if (taskId <= 0L) return
        _state.value = _state.value.copy(loading = true)
        viewModelScope.launch(Dispatchers.IO) {
            val task = repository.findById(taskId)
            if (task != null) {
                _state.value = EditUiState(
                    id = task.id,
                    title = task.title,
                    notes = task.notes,
                    triggerTime = task.triggerTime,
                    repeatType = task.repeatType,
                    weekDays = RepeatCalculator.parseWeekDays(task.repeatDays),
                    priority = task.priority,
                    soundEnabled = task.soundEnabled,
                    vibrateEnabled = task.vibrateEnabled,
                    advanceMinutes = task.advanceMinutes,
                    category = task.category,
                    colorArgb = task.colorArgb,
                    isCompleted = task.isCompleted,
                    isEnabled = task.isEnabled,
                    loading = false
                )
            } else {
                _state.value = _state.value.copy(loading = false)
            }
        }
    }

    fun update(transform: EditUiState.() -> EditUiState) {
        _state.value = _state.value.transform()
    }

    fun save() {
        val s = _state.value
        if (s.title.isBlank()) return
        viewModelScope.launch {
            val task = Task(
                id = s.id,
                title = s.title.trim(),
                notes = s.notes.trim(),
                triggerTime = s.triggerTime,
                repeatType = s.repeatType,
                repeatDays = s.weekDays.sorted().joinToString(","),
                repeatInterval = 1,
                priority = s.priority,
                soundEnabled = s.soundEnabled,
                vibrateEnabled = s.vibrateEnabled,
                advanceMinutes = s.advanceMinutes,
                isCompleted = s.isCompleted,
                isEnabled = s.isEnabled,
                category = s.category,
                colorArgb = s.colorArgb
            )

            val saved = withContext(Dispatchers.IO) {
                if (task.id == 0L) {
                    val newId = repository.insert(task)
                    task.copy(id = newId)
                } else {
                    repository.update(task)
                    task
                }
            }

            scheduler.cancel(saved.id)
            if (saved.isEnabled && !saved.isCompleted) scheduler.schedule(saved)

            TodayWidgetProvider.notifyDataChanged(getApplication())
            _state.value = _state.value.copy(id = saved.id, saved = true)
        }
    }
}
