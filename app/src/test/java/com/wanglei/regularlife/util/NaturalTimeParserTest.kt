package com.wanglei.regularlife.util

import com.wanglei.regularlife.data.entity.RepeatType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class NaturalTimeParserTest {

    private fun baseNow(): Long {
        // 固定时间基准：2026-04-20 10:00:00 周一
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.APRIL, 20, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    private fun expectedMillis(
        year: Int, month: Int, day: Int, hour: Int, minute: Int
    ): Long {
        val cal = Calendar.getInstance().apply {
            set(year, month, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    @Test
    fun `明天早上8点开会`() {
        val r = NaturalTimeParser.parse("明天早上8点开会", baseNow())
        assertEquals("开会", r.title)
        assertEquals(expectedMillis(2026, Calendar.APRIL, 21, 8, 0), r.triggerTime)
        assertEquals(RepeatType.NONE, r.repeatType)
    }

    @Test
    fun `今天下午3点吃药`() {
        val r = NaturalTimeParser.parse("今天下午3点吃药", baseNow())
        assertEquals("吃药", r.title)
        assertEquals(expectedMillis(2026, Calendar.APRIL, 20, 15, 0), r.triggerTime)
    }

    @Test
    fun `后天晚上9点跑步`() {
        val r = NaturalTimeParser.parse("后天晚上9点跑步", baseNow())
        assertEquals("跑步", r.title)
        assertEquals(expectedMillis(2026, Calendar.APRIL, 22, 21, 0), r.triggerTime)
    }

    @Test
    fun `下周三下午3点面试`() {
        val r = NaturalTimeParser.parse("下周三下午3点面试", baseNow())
        assertEquals("面试", r.title)
        // 2026-04-20 是周一，下周三 = 04-29
        assertEquals(expectedMillis(2026, Calendar.APRIL, 29, 15, 0), r.triggerTime)
    }

    @Test
    fun `每周一三五晚上9点跑步`() {
        val r = NaturalTimeParser.parse("每周一三五晚上9点跑步", baseNow())
        assertEquals("跑步", r.title)
        assertEquals(RepeatType.WEEKLY, r.repeatType)
        assertEquals(setOf(1, 3, 5), r.weekDays)
    }

    @Test
    fun `每天早上7点喝水`() {
        val r = NaturalTimeParser.parse("每天早上7点喝水", baseNow())
        assertEquals("喝水", r.title)
        assertEquals(RepeatType.DAILY, r.repeatType)
    }

    @Test
    fun `每月1号交房租`() {
        val r = NaturalTimeParser.parse("每月1号交房租", baseNow())
        assertEquals("交房租", r.title)
        assertEquals(RepeatType.MONTHLY, r.repeatType)
    }

    @Test
    fun `提醒我明天8点半开会`() {
        val r = NaturalTimeParser.parse("提醒我明天8点半开会", baseNow())
        assertEquals("开会", r.title)
        assertEquals(expectedMillis(2026, Calendar.APRIL, 21, 8, 30), r.triggerTime)
    }

    @Test
    fun `9比30形式`() {
        val r = NaturalTimeParser.parse("明天9:30体检", baseNow())
        assertEquals("体检", r.title)
        assertEquals(expectedMillis(2026, Calendar.APRIL, 21, 9, 30), r.triggerTime)
    }

    @Test
    fun `无时间纯标题默认1小时后`() {
        val r = NaturalTimeParser.parse("买菜", baseNow())
        assertEquals("买菜", r.title)
        assertEquals(baseNow() + 60 * 60 * 1000L, r.triggerTime)
    }

    @Test
    fun `空字符串兜底`() {
        val r = NaturalTimeParser.parse("", baseNow())
        assertEquals("", r.title)
        assertEquals(baseNow() + 60 * 60 * 1000L, r.triggerTime)
    }

    @Test
    fun `5月1日下午2点出门`() {
        val r = NaturalTimeParser.parse("5月1日下午2点出门", baseNow())
        assertEquals("出门", r.title)
        assertEquals(expectedMillis(2026, Calendar.MAY, 1, 14, 0), r.triggerTime)
    }

    @Test
    fun `凌晨1点处理`() {
        val r = NaturalTimeParser.parse("明天凌晨1点处理", baseNow())
        assertTrue(r.title.isNotEmpty())
        assertEquals(expectedMillis(2026, Calendar.APRIL, 21, 1, 0), r.triggerTime)
    }

    @Test
    fun `只写日期默认9点`() {
        val r = NaturalTimeParser.parse("明天团建", baseNow())
        assertEquals("团建", r.title)
        assertEquals(expectedMillis(2026, Calendar.APRIL, 21, 9, 0), r.triggerTime)
    }

    @Test
    fun `每年10月1日国庆`() {
        val r = NaturalTimeParser.parse("每年10月1日国庆", baseNow())
        assertEquals("国庆", r.title)
        assertEquals(RepeatType.YEARLY, r.repeatType)
    }
}
