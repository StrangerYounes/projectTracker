package com.unes.projecttracker.ui.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyUtilsTest {

    @Test
    fun parseAmountToMinorUnits_usd() {
        assertEquals(12345L, MoneyUtils.parseAmountToMinorUnits("123.45", "USD"))
        assertEquals(10000L, MoneyUtils.parseAmountToMinorUnits("100", "USD"))
        assertEquals(5L, MoneyUtils.parseAmountToMinorUnits("0.05", "USD"))
    }

    @Test
    fun parseAmountToMinorUnits_jpy() {
        // JPY has 0 fraction digits
        assertEquals(1000L, MoneyUtils.parseAmountToMinorUnits("1000", "JPY"))
        assertEquals(1000L, MoneyUtils.parseAmountToMinorUnits("1000.49", "JPY")) // rounding half up
    }

    @Test
    fun parseAmountToMinorUnits_invalid() {
        assertNull(MoneyUtils.parseAmountToMinorUnits("abc", "USD"))
        assertNull(MoneyUtils.parseAmountToMinorUnits("", "USD"))
        assertNull(MoneyUtils.parseAmountToMinorUnits("  ", "USD"))
    }

    @Test
    fun formatAmount_usd() {
        val formatted = MoneyUtils.formatAmount(12345L, "USD")
        assert(formatted.contains("123.45"))
    }

    @Test
    fun formatAmount_jpy() {
        val formatted = MoneyUtils.formatAmount(1000L, "JPY")
        assert(formatted.contains("1,000") || formatted.contains("1000"))
    }
}
