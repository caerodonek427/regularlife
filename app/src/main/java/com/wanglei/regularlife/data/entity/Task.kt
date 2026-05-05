package com.wanglei.regularlife.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val title: String,
    val notes: String = "",

    val triggerTime: Long,
    val createdAt: Long = System.currentTimeMillis(),

    val repeatType: RepeatType = RepeatType.NONE,
    val repeatDays: String = "",
    val repeatInterval: Int = 1,

    val priority: Priority = Priority.NORMAL,
    val soundEnabled: Boolean = true,
    val vibrateEnabled: Boolean = true,
    val advanceMinutes: Int = 0,

    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val isEnabled: Boolean = true,

    val category: String = "默认",
    val colorArgb: Int = 0xFF2196F3.toInt()
)

enum class RepeatType {
    NONE, DAILY, WEEKLY, MONTHLY, YEARLY, CUSTOM
}

enum class Priority {
    LOW, NORMAL, HIGH, URGENT
}
