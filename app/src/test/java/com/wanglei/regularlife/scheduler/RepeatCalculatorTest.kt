package com.wanglei.regularlife.scheduler

import com.wanglei.regularlife.data.entity.RepeatType
import com.wanglei.regularlife.data.entity.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class RepeatCalculatorTest {

    private fun taskAt(year: Int, month: Int, day: Int, hour: Int = 9, minute: Int = 0): Task {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, month, day, hour, minute, 0)
        }
        return Task(id = 1, title = "t", triggerTime = cal.timeInMillis)
    }

    @Test fun noneReturnsNull() {
        val t = taskAt(2026, Calendar.APRIL, 20).copy(repeatType = RepeatType.NONE)
        assertNull(RepeatCalculator.nextTriggerTime(t))
    }

    @Test fun dailyAddsOneDay() {
        val t = taskAt(2026, Calendar.APRIL, 20).copy(repeatType = RepeatType.DAILY, repeatInterval = 1)
        val next = RepeatCalculator.nextTriggerTime(t)!!
        val cal = Calendar.getInstance().apply { timeInMillis = next }
        assertEquals(21, cal.get(Calendar.DAY_OF_MONTH))
    }

    @Test fun dailyInterval3() {
        val t = taskAt(2026, Calendar.APRIL, 20).copy(repeatType = RepeatType.DAILY, repeatInterval = 3)
        val next = RepeatCalculator.nextTriggerTime(t)!!
        val cal = Calendar.getInstance().apply { timeInMillis = next }
        assertEquals(23, cal.get(Calendar.DAY_OF_MONTH))
    }

    @Test fun weeklyPickNextSelectedDay() {
        val monday = taskAt(2026, Calendar.APRIL, 20).copy(
            repeatType = RepeatType.WEEKLY,
            repeatDays = "1,3,5"
        )
        val next = RepeatCalculator.nextTriggerTime(monday)!!
        val cal = Calendar.getInstance().apply { timeInMillis = next }
        assertEquals(22, cal.get(Calendar.DAY_OF_MONTH))
        assertEquals(Calendar.WEDNESDAY, cal.get(Calendar.DAY_OF_WEEK))
    }

    @Test fun weeklyEmptyDaysFallsBackToWeek() {
        val t = taskAt(2026, Calendar.APRIL, 20).copy(
            repeatType = RepeatType.WEEKLY,
            repeatDays = ""
        )
        val next = RepeatCalculator.nextTriggerTime(t)!!
        assertTrue(next > t.triggerTime + 6 * 24 * 3600_000L)
    }

    @Test fun monthlyAddsMonth() {
        val t = taskAt(2026, Calendar.APRIL, 20).copy(repeatType = RepeatType.MONTHLY)
        val next = RepeatCalculator.nextTriggerTime(t)!!
        val cal = Calendar.getInstance().apply { timeInMillis = next }
        assertEquals(Calendar.MAY, cal.get(Calendar.MONTH))
    }

    @Test fun yearlyAddsYear() {
        val t = taskAt(2026, Calendar.APRIL, 20).copy(repeatType = RepeatType.YEARLY)
        val next = RepeatCalculator.nextTriggerTime(t)!!
        val cal = Calendar.getInstance().apply { timeInMillis = next }
        assertEquals(2027, cal.get(Calendar.YEAR))
    }

    @Test fun parseWeekDaysValid() {
        assertEquals(setOf(1, 3, 5), RepeatCalculator.parseWeekDays("1,3,5"))
    }

    @Test fun parseWeekDaysIgnoresInvalid() {
        assertEquals(setOf(2, 6), RepeatCalculator.parseWeekDays("0,2,6,8,x"))
    }
}
