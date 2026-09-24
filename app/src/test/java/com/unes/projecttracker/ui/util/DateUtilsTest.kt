package com.unes.projecttracker.ui.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.TimeZone

class DateUtilsTest {

    private val timezones = listOf(
        TimeZone.getTimeZone("UTC"),
        TimeZone.getTimeZone("America/Los_Angeles"),
        TimeZone.getTimeZone("Asia/Tokyo"),
        TimeZone.getTimeZone("Asia/Beirut")
    )

    @Test
    fun testPickerMillisToEpochDayAndRoundTrip() {
        val testEpochDays = listOf(0L, 1L, 19500L, -1L, -100L)
        for (epochDay in testEpochDays) {
            val millis = DateUtils.epochDayToMillis(epochDay)
            val convertedEpochDay = DateUtils.millisToEpochDay(millis)
            assertEquals("Round trip failed for epochDay $epochDay", epochDay, convertedEpochDay)
        }
    }

    @Test
    fun testPickerMillisNearMidnight() {
        assertEquals(0L, DateUtils.millisToEpochDay(0L))
        assertEquals(0L, DateUtils.millisToEpochDay(86399999L))
        assertEquals(1L, DateUtils.millisToEpochDay(86400000L))
        assertEquals(1L, DateUtils.millisToEpochDay(172799999L))
        
        assertEquals(-1L, DateUtils.millisToEpochDay(-1L))
        assertEquals(-1L, DateUtils.millisToEpochDay(-86400000L))
        assertEquals(-2L, DateUtils.millisToEpochDay(-86400001L))
    }

    @Test
    fun testFormatDateUnderMultipleTimezones() {
        val originalTz = TimeZone.getDefault()
        try {
            for (tz in timezones) {
                TimeZone.setDefault(tz)
                val epochDay = 20454L // Jan 01, 2026
                val formatted = DateUtils.formatDate(epochDay)
                assertEquals("Failed in timezone ${tz.id}", "Jan 01, 2026", formatted)
            }
        } finally {
            TimeZone.setDefault(originalTz)
        }
    }

    @Test
    fun testTodayAndYesterdayLabels() {
        val originalTz = TimeZone.getDefault()
        try {
            for (tz in timezones) {
                TimeZone.setDefault(tz)
                val todayEpochDay = DateUtils.getCurrentEpochDay()
                assertEquals("Today", DateUtils.formatDate(todayEpochDay))
                assertEquals("Yesterday", DateUtils.formatDate(todayEpochDay - 1))
            }
        } finally {
            TimeZone.setDefault(originalTz)
        }
    }
}
