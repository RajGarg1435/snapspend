package com.rajgarg.snapspend

import com.rajgarg.snapspend.data.reminder.nextReminderTime
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderTimeTest {

    private val zone = ZoneId.of("Asia/Kolkata")

    private fun at(y: Int, m: Int, d: Int, h: Int = 0, min: Int = 0) =
        ZonedDateTime.of(y, m, d, h, min, 0, 0, zone)

    @Test
    fun dayLaterThisMonth_staysInThisMonth() {
        val result = nextReminderTime(25, at(2026, 12, 22, 10, 0))
        assertEquals(at(2026, 12, 25, 9, 0), result)
    }

    @Test
    fun dayAlreadyPassed_goesToNextMonth() {
        val result = nextReminderTime(15, at(2026, 12, 22, 10, 0))
        assertEquals(at(2027, 1, 15, 9, 0), result)
    }

    @Test
    fun sameDay_beforeNineAm_staysToday() {
        val result = nextReminderTime(22, at(2026, 12, 22, 8, 0))
        assertEquals(at(2026, 12, 22, 9, 0), result)
    }

    @Test
    fun sameDay_exactlyNineAm_goesToNextMonth() {
        // must be strictly after "now"
        val result = nextReminderTime(22, at(2026, 12, 22, 9, 0))
        assertEquals(at(2027, 1, 22, 9, 0), result)
    }

    @Test
    fun sameDay_afterNineAm_goesToNextMonth() {
        val result = nextReminderTime(22, at(2026, 12, 22, 15, 0))
        assertEquals(at(2027, 1, 22, 9, 0), result)
    }

    @Test
    fun decemberToJanuary_yearRollsOver() {
        val result = nextReminderTime(1, at(2026, 12, 31, 23, 0))
        assertEquals(2027, result.year)
        assertEquals(1, result.monthValue)
        assertEquals(1, result.dayOfMonth)
    }

    @Test
    fun day31_isCoercedTo28() {
        val result = nextReminderTime(31, at(2026, 1, 10, 12, 0))
        assertEquals(at(2026, 1, 28, 9, 0), result)
    }

    @Test
    fun day0_isCoercedTo1() {
        val result = nextReminderTime(0, at(2026, 1, 10, 12, 0))
        assertEquals(at(2026, 2, 1, 9, 0), result)
    }

    @Test
    fun day28_afterIt_goesToFebruaryWithoutCrash() {
        val result = nextReminderTime(28, at(2026, 1, 30, 12, 0))
        assertEquals(at(2026, 2, 28, 9, 0), result)
    }

    @Test
    fun result_hasZeroMinutesSecondsAndNanos() {
        val result = nextReminderTime(10, at(2026, 5, 3, 13, 47))
        assertEquals(0, result.minute)
        assertEquals(0, result.second)
        assertEquals(0, result.nano)
    }
}