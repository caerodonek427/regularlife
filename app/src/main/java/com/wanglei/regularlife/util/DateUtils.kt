package com.wanglei.regularlife.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {

    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val dateTimeFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

    fun formatTime(millis: Long): String = timeFormat.format(Date(millis))

    fun formatDate(millis: Long): String = dateFormat.format(Date(millis))

    fun formatDateTime(millis: Long): String = dateTimeFormat.format(Date(millis))

    fun formatFriendly(millis: Long): String {
        val now = System.currentTimeMillis()
        val diff = millis - now
        val absDiff = kotlin.math.abs(diff)
        val minute = 60 * 1000L
        val hour = 60 * minute
        val day = 24 * hour

        return when {
            absDiff < minute -> if (diff >= 0) "即将" else "刚刚"
            absDiff < hour -> {
                val m = absDiff / minute
                if (diff >= 0) "${m}分钟后" else "${m}分钟前"
            }
            isSameDay(millis, now) -> formatTime(millis)
            isYesterday(millis, now) -> "昨天 ${formatTime(millis)}"
            isTomorrow(millis, now) -> "明天 ${formatTime(millis)}"
            absDiff < 7 * day -> {
                val weekday = weekdayName(millis)
                "$weekday ${formatTime(millis)}"
            }
            else -> formatDateTime(millis)
        }
    }

    fun startOfDay(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfDay(millis: Long): Long = startOfDay(millis) + 24 * 60 * 60 * 1000L

    fun isSameDay(a: Long, b: Long): Boolean = startOfDay(a) == startOfDay(b)

    fun isYesterday(target: Long, base: Long): Boolean =
        startOfDay(target) == startOfDay(base) - 24 * 60 * 60 * 1000L

    fun isTomorrow(target: Long, base: Long): Boolean =
        startOfDay(target) == startOfDay(base) + 24 * 60 * 60 * 1000L

    fun weekdayName(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "周一"
            Calendar.TUESDAY -> "周二"
            Calendar.WEDNESDAY -> "周三"
            Calendar.THURSDAY -> "周四"
            Calendar.FRIDAY -> "周五"
            Calendar.SATURDAY -> "周六"
            Calendar.SUNDAY -> "周日"
            else -> ""
        }
    }

    fun combineDateTime(dateMillis: Long, hour: Int, minute: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = dateMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }
}
