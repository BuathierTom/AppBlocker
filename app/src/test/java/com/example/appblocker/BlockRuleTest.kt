package com.example.appblocker

import com.example.appblocker.data.BlockRule
import com.example.appblocker.data.durationLabel
import com.example.appblocker.data.endsAt
import com.example.appblocker.data.formatTime
import com.example.appblocker.data.isBlocking
import com.example.appblocker.data.isWithinSchedule
import com.example.appblocker.data.startsAt
import com.example.appblocker.data.toEpochMillis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class BlockRuleTest {

    private fun rule(start: Int, end: Int, unblockedUntilMillis: Long = 0L) = BlockRule(
        id = "id",
        packageName = "com.example.target",
        appLabel = "Target",
        startMinuteOfDay = start,
        endMinuteOfDay = end,
        unblockedUntilMillis = unblockedUntilMillis
    )

    @Test
    fun sameDayWindowMatchesOnlyInsideRange() {
        val subject = rule(9 * 60, 17 * 60)

        assertFalse(subject.isWithinSchedule(8 * 60 + 59))
        assertTrue(subject.isWithinSchedule(9 * 60))
        assertTrue(subject.isWithinSchedule(16 * 60 + 59))
        assertFalse(subject.isWithinSchedule(17 * 60))
    }

    @Test
    fun overnightWindowWrapsAroundMidnight() {
        val subject = rule(22 * 60, 7 * 60)

        assertTrue(subject.isWithinSchedule(23 * 60))
        assertTrue(subject.isWithinSchedule(0))
        assertTrue(subject.isWithinSchedule(6 * 60 + 59))
        assertFalse(subject.isWithinSchedule(7 * 60))
        assertFalse(subject.isWithinSchedule(12 * 60))
    }

    @Test
    fun identicalBoundsBlockTheWholeDay() {
        val subject = rule(8 * 60, 8 * 60)

        assertTrue(subject.isWithinSchedule(0))
        assertTrue(subject.isWithinSchedule(8 * 60))
        assertTrue(subject.isWithinSchedule(23 * 60 + 59))
        assertEquals("24h", subject.durationLabel())
    }

    @Test
    fun endsAtRollsOverToNextDayForOvernightWindow() {
        val subject = rule(22 * 60, 7 * 60)
        val now = LocalDateTime.of(2026, 8, 28, 23, 30)

        val end = subject.endsAt(now)

        assertEquals(LocalDateTime.of(2026, 8, 29, 7, 0), end)
        assertEquals("07:00", end.formatTime())
    }

    @Test
    fun startsAtReturnsNextOccurrence() {
        val subject = rule(22 * 60, 7 * 60)
        val now = LocalDateTime.of(2026, 8, 28, 12, 0)

        assertEquals(LocalDateTime.of(2026, 8, 28, 22, 0), subject.startsAt(now))
    }

    @Test
    fun unblockedRuleStopsBlockingUntilEndOfWindow() {
        val now = LocalDateTime.of(2026, 8, 28, 23, 30)
        val subject = rule(22 * 60, 7 * 60)
        val unblocked = subject.copy(unblockedUntilMillis = subject.endsAt(now).toEpochMillis())

        assertTrue(subject.isBlocking(now))
        assertFalse(unblocked.isBlocking(now))
        assertTrue(unblocked.isBlocking(LocalDateTime.of(2026, 8, 29, 22, 30)))
    }

    @Test
    fun disabledRuleNeverBlocks() {
        val now = LocalDateTime.of(2026, 8, 28, 23, 30)

        assertFalse(rule(22 * 60, 7 * 60).copy(enabled = false).isBlocking(now))
    }

    @Test
    fun durationLabelFormatsHoursAndMinutes() {
        assertEquals("9h", rule(22 * 60, 7 * 60).durationLabel())
        assertEquals("8h30", rule(9 * 60, 17 * 60 + 30).durationLabel())
        assertEquals("45min", rule(9 * 60, 9 * 60 + 45).durationLabel())
    }
}
