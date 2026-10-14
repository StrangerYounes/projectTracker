package com.unes.projecttracker.data.model

import com.unes.projecttracker.ui.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Test

class SpendingBucketsTest {
    // 2026-01-05 is a Monday.
    private val monday = 20_458L

    @Test
    fun weekStart_isMonday() {
        assertEquals(monday, DateUtils.weekStart(monday))
        assertEquals(monday, DateUtils.weekStart(monday + 6))
        assertEquals(monday + 7, DateUtils.weekStart(monday + 7))
        assertEquals("2026-01-05", DateUtils.formatIso(monday))
    }

    @Test
    fun weeks_areContiguousWithZeroGaps() {
        val daily = listOf(DailyTotal(monday + 1, 100), DailyTotal(monday + 2, 50), DailyTotal(monday + 15, 7))
        val buckets = SpendingBuckets.build(daily, TimeGrouping.WEEK)
        assertEquals(listOf(150L, 0L, 7L), buckets.map { it.totalSpent })
        assertEquals(listOf(monday, monday + 7, monday + 14), buckets.map { it.startDay })
    }

    @Test
    fun months_spanTheRequestedRange() {
        val jan10 = monday + 5
        val daily = listOf(DailyTotal(jan10, 10))
        val start = DateUtils.monthStart(jan10)
        val end = DateUtils.addMonths(start, 2) // March 1
        val buckets = SpendingBuckets.build(daily, TimeGrouping.MONTH, start, end)
        assertEquals(3, buckets.size)
        assertEquals(listOf(10L, 0L, 0L), buckets.map { it.totalSpent })
        assertEquals("2026-02-01", DateUtils.formatIso(buckets[1].startDay))
    }

    @Test
    fun cumulative_runningTotal() {
        val daily = listOf(DailyTotal(1, 5), DailyTotal(3, 10), DailyTotal(4, 1))
        assertEquals(listOf(5L, 15L, 16L), SpendingBuckets.cumulative(daily).map { it.totalSpent })
    }

    @Test
    fun hugeDailyRange_isCapped() {
        val daily = listOf(DailyTotal(0, 1), DailyTotal(2_000, 1))
        assertEquals(SpendingBuckets.MAX_BUCKETS, SpendingBuckets.build(daily, TimeGrouping.DAY).size)
    }
}
