package com.wanglei.regularlife.util

import com.wanglei.regularlife.data.entity.RepeatType
import java.util.Calendar

/**
 * 中文自然语言 → 任务草稿解析器。
 *
 * 支持短语：
 *  - 日期：今天 / 明天 / 后天 / 大后天 / 下周X / 本周X / X月X日 / X年X月X日
 *  - 时间：上午|下午|晚上|凌晨 N点[N分]? / HH:mm / N点半
 *  - 重复：每天 / 每周X / 每周一三五 / 每月N号 / 每年N月N日
 *  - 未识别到时间时默认 now + 1 小时
 *  - 未识别到纯净标题时保留原句（去掉已识别的时间/日期/重复短语）
 */
object NaturalTimeParser {

    data class ParsedDraft(
        val title: String,
        val triggerTime: Long,
        val repeatType: RepeatType = RepeatType.NONE,
        val weekDays: Set<Int> = emptySet()
    )

    private val weekdayMap = mapOf(
        "一" to 1, "二" to 2, "三" to 3, "四" to 4,
        "五" to 5, "六" to 6, "日" to 7, "天" to 7
    )

    private val periodHourOffset = mapOf(
        "凌晨" to 0,
        "早上" to 0,
        "上午" to 0,
        "中午" to 12,
        "下午" to 12,
        "晚上" to 12,
        "傍晚" to 12,
        "夜里" to 12,
        "夜间" to 12
    )

    fun parse(raw: String, now: Long = System.currentTimeMillis()): ParsedDraft {
        val text = raw.trim()
        if (text.isEmpty()) {
            return ParsedDraft(title = "", triggerTime = now + HOUR)
        }

        val consumed = StringBuilder()
        fun consume(token: String) { if (token.isNotEmpty()) consumed.append(token).append('|') }

        // 1) 日期
        val (dateMillis, dateTokens) = parseDate(text, now)
        dateTokens.forEach { consume(it) }

        // 2) 重复
        val (repeatType, weekDays, repeatTokens) = parseRepeat(text)
        repeatTokens.forEach { consume(it) }

        // 3) 时间
        val (hour, minute, timeTokens) = parseTime(text)
        timeTokens.forEach { consume(it) }

        // 4) 合成 triggerTime
        val finalMillis = if (hour != null) {
            DateUtils.combineDateTime(dateMillis, hour, minute ?: 0)
        } else if (dateTokens.isNotEmpty()) {
            // 明确了日期但没给时间 → 默认 9:00
            DateUtils.combineDateTime(dateMillis, 9, 0)
        } else {
            now + HOUR
        }

        // 5) 清洗标题
        val title = cleanupTitle(text, consumed.toString().split('|').filter { it.isNotEmpty() })

        return ParsedDraft(
            title = title,
            triggerTime = finalMillis,
            repeatType = repeatType,
            weekDays = weekDays
        )
    }

    // ---------- 日期 ----------

    private fun parseDate(text: String, now: Long): Pair<Long, List<String>> {
        val tokens = mutableListOf<String>()
        val base = DateUtils.startOfDay(now)

        when {
            text.contains("大后天") -> { tokens += "大后天"; return base + 3 * DAY to tokens }
            text.contains("后天") -> { tokens += "后天"; return base + 2 * DAY to tokens }
            text.contains("明天") -> { tokens += "明天"; return base + DAY to tokens }
            text.contains("今天") -> { tokens += "今天"; return base to tokens }
        }

        // "下周一" / "下周三" / "本周五"
        val nextWeekMatch = Regex("(下周|本周|这周)([一二三四五六日天])").find(text)
        if (nextWeekMatch != null) {
            tokens += nextWeekMatch.value
            val weekday = weekdayMap[nextWeekMatch.groupValues[2]] ?: 1
            val addWeek = if (nextWeekMatch.groupValues[1] == "下周") 7 else 0
            val cal = Calendar.getInstance().apply { timeInMillis = base }
            val today = toWeekdayNumber(cal.get(Calendar.DAY_OF_WEEK))
            var diff = weekday - today
            if (diff <= 0 && addWeek == 0) diff += 7
            return base + (diff + addWeek).toLong() * DAY to tokens
        }

        // "5月1日" / "2026年5月1日"
        val fullDate = Regex("(?:(\\d{4})年)?(\\d{1,2})月(\\d{1,2})[日号]").find(text)
        if (fullDate != null) {
            tokens += fullDate.value
            val cal = Calendar.getInstance().apply { timeInMillis = base }
            fullDate.groupValues[1].toIntOrNull()?.let { cal.set(Calendar.YEAR, it) }
            cal.set(Calendar.MONTH, fullDate.groupValues[2].toInt() - 1)
            cal.set(Calendar.DAY_OF_MONTH, fullDate.groupValues[3].toInt())
            // 如果没指定年且日期已过，顺延到明年
            if (fullDate.groupValues[1].isEmpty() && cal.timeInMillis < base) {
                cal.add(Calendar.YEAR, 1)
            }
            return cal.timeInMillis to tokens
        }

        return base to tokens
    }

    // ---------- 时间 ----------

    private data class TimeResult(val hour: Int?, val minute: Int?, val tokens: List<String>)

    private fun parseTime(text: String): TimeResult {
        val tokens = mutableListOf<String>()

        // HH:mm 形式
        val hhmm = Regex("(\\d{1,2}):(\\d{2})").find(text)
        if (hhmm != null) {
            tokens += hhmm.value
            return TimeResult(hhmm.groupValues[1].toInt(), hhmm.groupValues[2].toInt(), tokens)
        }

        // 周期词 + 数字
        val period = periodHourOffset.keys.firstOrNull { text.contains(it) }
        val offset = period?.let { periodHourOffset[it] ?: 0 } ?: 0

        // N点[N分] / N点半
        val pointMin = Regex("(\\d{1,2})点(半|(\\d{1,2})分?)?").find(text)
        if (pointMin != null) {
            tokens += pointMin.value
            period?.let { tokens += it }
            var h = pointMin.groupValues[1].toInt()
            val m = when {
                pointMin.groupValues[2] == "半" -> 30
                pointMin.groupValues[3].isNotEmpty() -> pointMin.groupValues[3].toInt()
                else -> 0
            }
            if (offset > 0 && h < 12) h += offset
            if (period == "凌晨" && h == 12) h = 0
            return TimeResult(h.coerceIn(0, 23), m, tokens)
        }

        return TimeResult(null, null, tokens)
    }

    // ---------- 重复 ----------

    private data class RepeatResult(
        val type: RepeatType,
        val weekDays: Set<Int>,
        val tokens: List<String>
    )

    private fun parseRepeat(text: String): RepeatResult {
        val tokens = mutableListOf<String>()

        if (text.contains("每天")) {
            tokens += "每天"
            return RepeatResult(RepeatType.DAILY, emptySet(), tokens)
        }

        // 每周一三五 / 每周一 / 每周二四六
        val weeklyMatch = Regex("每周([一二三四五六日天]+)").find(text)
        if (weeklyMatch != null) {
            tokens += weeklyMatch.value
            val days = weeklyMatch.groupValues[1]
                .mapNotNull { weekdayMap[it.toString()] }
                .toSet()
            return RepeatResult(RepeatType.WEEKLY, days, tokens)
        }

        // 每月X号 / 每月X日
        if (Regex("每月\\d{1,2}[日号]").containsMatchIn(text)) {
            val m = Regex("每月\\d{1,2}[日号]").find(text)!!
            tokens += m.value
            return RepeatResult(RepeatType.MONTHLY, emptySet(), tokens)
        }

        // 每年X月X日
        if (Regex("每年\\d{1,2}月\\d{1,2}[日号]").containsMatchIn(text)) {
            val m = Regex("每年\\d{1,2}月\\d{1,2}[日号]").find(text)!!
            tokens += m.value
            return RepeatResult(RepeatType.YEARLY, emptySet(), tokens)
        }

        return RepeatResult(RepeatType.NONE, emptySet(), tokens)
    }

    // ---------- 标题清洗 ----------

    private fun cleanupTitle(raw: String, tokensToRemove: List<String>): String {
        var result = raw
        tokensToRemove.sortedByDescending { it.length }.forEach { t ->
            result = result.replace(t, " ")
        }
        // 去掉常见提醒前缀词
        listOf("提醒我", "提醒", "帮我", "记得", "别忘了", "要").forEach {
            result = result.replace(it, " ")
        }
        result = result.replace(Regex("[，。,\\.！!?？\\s]+"), " ").trim()
        return result.ifEmpty { raw.trim() }
    }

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

    private const val HOUR = 60 * 60 * 1000L
    private const val DAY = 24 * HOUR
}
