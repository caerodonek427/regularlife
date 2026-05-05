package com.wanglei.regularlife.scheduler

import com.wanglei.regularlife.data.entity.RepeatType
import com.wanglei.regularlife.data.entity.Task
import java.util.Calendar

object RepeatCalculator {

    /**
     * 根据任务的重复配置，基于 [fromTime] 计算下一次触发时间。
     * 返回 null 表示不再重复（RepeatType.NONE）。
     */
    fun nextTriggerTime(task: Task, fromTime: Long = task.triggerTime): Long? {
        return when (task.repeatType) {
            RepeatType.NONE -> null
            RepeatType.DAILY -> addDays(fromTime, task.repeatInterval.coerceAtLeast(1))
            RepeatType.WEEKLY -> nextWeekly(task, fromTime)
            RepeatType.MONTHLY -> addMonths(fromTime, task.repeatInterval.coerceAtLeast(1))
            RepeatType.YEARLY -> addYears(fromTime, task.repeatInterval.coerceAtLeast(1))
            RepeatType.CUSTOM -> addDays(fromTime, task.repeatInterval.coerceAtLeast(1))
        }
    }

    private fun nextWeekly(task: Task, fromTime: Long): Long {
        val days = parseWeekDays(task.repeatDays)
        if (days.isEmpty()) {
            return addDays(fromTime, 7 * task.repeatInterval.coerceAtLeast(1))
        }
        val cal = Calendar.getInstance().apply { timeInMillis = fromTime }
        for (offset in 1..14) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
            val weekday = toWeekdayNumber(cal.get(Calendar.DAY_OF_WEEK))
            if (days.contains(weekday)) return cal.timeInMillis
        }
        return addDays(fromTime, 7)
    }

    /**
     * 解析 "1,3,5" 格式的字符串为星期集合（1=周一，7=周日）。
     */
    fun parseWeekDays(raw: String): Set<Int> =
        raw.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..7 }
            .toSet()

    private fun toWeekdayNumber(calendarDay: Int): Int = when (calendarDay) {
        Calendar.MONDAY -> 1
        Calendar.TUESDAY -> 2
        Calendar.WEDNESDAY -> 3
        Calendar.THURSDAY -> 4
        Calendar.FRIDAY -> 5
        Calendar.SATURDAY -> 6
        Calendar.SUNDAY -> 7
        else -> 1
    }

    private fun addDays(time: Long, days: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = time
            add(Calendar.DAY_OF_YEAR, days)
        }
        return cal.timeInMillis
    }

    private fun addMonths(time: Long, months: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = time
            add(Calendar.MONTH, months)
        }
        return cal.timeInMillis
    }

    private fun addYears(time: Long, years: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = time
            add(Calendar.YEAR, years)
        }
        return cal.timeInMillis
    }
}
