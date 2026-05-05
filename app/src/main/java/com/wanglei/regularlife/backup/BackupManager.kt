package com.wanglei.regularlife.backup

import android.content.Context
import android.net.Uri
import com.wanglei.regularlife.data.entity.Priority
import com.wanglei.regularlife.data.entity.RepeatType
import com.wanglei.regularlife.data.entity.Task
import com.wanglei.regularlife.data.repository.TaskRepository
import com.wanglei.regularlife.scheduler.AlarmScheduler
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class BackupEnvelope(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val tasks: List<BackupTask>
)

@Serializable
data class BackupTask(
    val title: String,
    val notes: String = "",
    val triggerTime: Long,
    val createdAt: Long = System.currentTimeMillis(),
    val repeatType: String = "NONE",
    val repeatDays: String = "",
    val repeatInterval: Int = 1,
    val priority: String = "NORMAL",
    val soundEnabled: Boolean = true,
    val vibrateEnabled: Boolean = true,
    val advanceMinutes: Int = 0,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val isEnabled: Boolean = true,
    val category: String = "默认",
    val colorArgb: Int = 0xFF2196F3.toInt()
) {
    fun toEntity(): Task = Task(
        id = 0L,
        title = title,
        notes = notes,
        triggerTime = triggerTime,
        createdAt = createdAt,
        repeatType = runCatching { RepeatType.valueOf(repeatType) }.getOrDefault(RepeatType.NONE),
        repeatDays = repeatDays,
        repeatInterval = repeatInterval,
        priority = runCatching { Priority.valueOf(priority) }.getOrDefault(Priority.NORMAL),
        soundEnabled = soundEnabled,
        vibrateEnabled = vibrateEnabled,
        advanceMinutes = advanceMinutes,
        isCompleted = isCompleted,
        completedAt = completedAt,
        isEnabled = isEnabled,
        category = category,
        colorArgb = colorArgb
    )

    companion object {
        fun fromEntity(t: Task): BackupTask = BackupTask(
            title = t.title,
            notes = t.notes,
            triggerTime = t.triggerTime,
            createdAt = t.createdAt,
            repeatType = t.repeatType.name,
            repeatDays = t.repeatDays,
            repeatInterval = t.repeatInterval,
            priority = t.priority.name,
            soundEnabled = t.soundEnabled,
            vibrateEnabled = t.vibrateEnabled,
            advanceMinutes = t.advanceMinutes,
            isCompleted = t.isCompleted,
            completedAt = t.completedAt,
            isEnabled = t.isEnabled,
            category = t.category,
            colorArgb = t.colorArgb
        )
    }
}

class BackupManager(
    private val context: Context,
    private val repository: TaskRepository
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    suspend fun export(uri: Uri): Int {
        val active = repository.findAllActive()
        val envelope = BackupEnvelope(tasks = active.map(BackupTask::fromEntity))
        val text = json.encodeToString(BackupEnvelope.serializer(), envelope)
        context.contentResolver.openOutputStream(uri, "w")?.use { out ->
            out.write(text.toByteArray(Charsets.UTF_8))
        } ?: error("cannot open output stream")
        return active.size
    }

    suspend fun import(uri: Uri, replaceAll: Boolean = false): Int {
        val text = context.contentResolver.openInputStream(uri)?.use { input ->
            input.readBytes().toString(Charsets.UTF_8)
        } ?: error("cannot open input stream")
        val envelope = json.decodeFromString(BackupEnvelope.serializer(), text)

        val scheduler = AlarmScheduler(context)
        if (replaceAll) {
            repository.findAllActive().forEach { scheduler.cancel(it.id) }
        }

        var count = 0
        envelope.tasks.forEach { bt ->
            val task = bt.toEntity()
            val id = repository.insert(task)
            val scheduled = task.copy(id = id)
            if (scheduled.isEnabled && !scheduled.isCompleted) scheduler.schedule(scheduled)
            count++
        }
        return count
    }
}
