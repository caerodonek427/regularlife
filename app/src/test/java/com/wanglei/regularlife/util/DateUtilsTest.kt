package com.wanglei.regularlife.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class DateUtilsTest {

    private fun at(year: Int, month: Int, day: Int, hour: Int = 10, minute: Int = 30): Long {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, month, day, hour, minute, 0)
        }
        return cal.timeInMillis
    }

    @Test fun startOfDayZerosTime() {
        val t = at(2026, Calendar.APRIL, 20, 15, 42)
        val start = DateUtils.startOfDay(t)
        val cal = Calendar.getInstance().apply { timeInMillis = start }
        assertEquals(0, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, cal.get(Calendar.MINUTE))
        assertEquals(0, cal.get(Calendar.SECOND))
    }

    @Test fun sameDay() {
        val a = at(2026, Calendar.APRIL, 20, 1, 0)
        val b = at(2026, Calendar.APRIL, 20, 23, 59)
        assertTrue(DateUtils.isSameDay(a, b))
    }

    @Test fun differentDay() {
        val a = at(2026, Calendar.APRIL, 20)
        val b = at(2026, Calendar.APRIL, 21)
        assertFalse(DateUtils.isSameDay(a, b))
    }

    @Test fun tomorrowAndYesterday() {
        val base = at(2026, Calendar.APRIL, 20)
        val tomorrow = at(2026, Calendar.APRIL, 21)
        val yesterday = at(2026, Calendar.APRIL, 19)
        assertTrue(DateUtils.isTomorrow(tomorrow, base))
        assertTrue(DateUtils.isYesterday(yesterday, base))
    }

    @Test fun combineDateTime() {
        val base = at(2026, Calendar.APRIL, 20, 10, 30)
        val combined = DateUtils.combineDateTime(base, 23, 45)
        val cal = Calendar.getInstance().apply { timeInMillis = combined }
        assertEquals(23, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(45, cal.get(Calendar.MINUTE))
        assertEquals(20, cal.get(Calendar.DAY_OF_MONTH))
    }

    @Test fun weekdayNameMonday() {
        val monday = at(2026, Calendar.APRIL, 20)
        assertEquals("周一", DateUtils.weekdayName(monday))
    }
}
