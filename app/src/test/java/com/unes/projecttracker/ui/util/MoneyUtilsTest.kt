package com.unes.projecttracker.ui.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class MoneyUtilsTest {
    private val us = Locale.US
    private val de = Locale.GERMANY

    @Test
    fun parseAmountToMinorUnits_usd() {
        assertEquals(12345L, MoneyUtils.parseAmountToMinorUnits("123.45", "USD", us))
        assertEquals(10000L, MoneyUtils.parseAmountToMinorUnits("100", "USD", us))
        assertEquals(5L, MoneyUtils.parseAmountToMinorUnits("0.05", "USD", us))
    }

    @Test
    fun parseAmountToMinorUnits_jpyRoundsHalfUp() {
        assertEquals(1000L, MoneyUtils.parseAmountToMinorUnits("1000", "JPY", us))
        assertEquals(1000L, MoneyUtils.parseAmountToMinorUnits("1000.49", "JPY", us))
        assertEquals(1001L, MoneyUtils.parseAmountToMinorUnits("1000.5", "JPY", us))
    }

    @Test
    fun parseAmountToMinorUnits_invalid() {
        assertNull(MoneyUtils.parseAmountToMinorUnits("abc", "USD", us))
        assertNull(MoneyUtils.parseAmountToMinorUnits("", "USD", us))
        assertNull(MoneyUtils.parseAmountToMinorUnits("  ", "USD", us))
        assertNull(MoneyUtils.parseAmountToMinorUnits("1..2", "USD", us))
        assertNull(MoneyUtils.parseAmountToMinorUnits("5/0", "USD", us))
    }

    @Test
    fun expressions() {
        assertEquals(15550L, MoneyUtils.parseAmountToMinorUnits("120+35.5", "USD", us))
        assertEquals(13500L, MoneyUtils.parseAmountToMinorUnits("3*45", "USD", us))
        assertEquals(13500L, MoneyUtils.parseAmountToMinorUnits("3x45", "USD", us))
        assertEquals(3333L, MoneyUtils.parseAmountToMinorUnits("100/3", "USD", us))
        assertEquals(2000L, MoneyUtils.parseAmountToMinorUnits("(5+5)*2", "USD", us))
        assertEquals(500L, MoneyUtils.parseAmountToMinorUnits("10 - 5", "USD", us))
        assertTrue(AmountExpression.isExpression("1+2"))
        assertFalse(AmountExpression.isExpression("12.5"))
        assertFalse(AmountExpression.isExpression("-5"))
    }

    @Test
    fun separators() {
        assertEquals(1250L, MoneyUtils.parseAmountToMinorUnits("12,5", "USD", us)) // lone comma = decimal
        assertEquals(150000L, MoneyUtils.parseAmountToMinorUnits("1,500", "USD", us)) // grouping in US
        assertEquals(150L, MoneyUtils.parseAmountToMinorUnits("1,500", "USD", de)) // decimal in DE
        assertEquals(123456L, MoneyUtils.parseAmountToMinorUnits("1,234.56", "USD", us))
        assertEquals(123456L, MoneyUtils.parseAmountToMinorUnits("1.234,56", "USD", de))
    }

    @Test
    fun formatting() {
        assertEquals("$123.45", MoneyUtils.formatAmount(12345L, "USD", us))
        assertEquals("¥1,000", MoneyUtils.formatAmount(1000L, "JPY", Locale.JAPAN).replace('￥', '¥'))
        assertEquals("$1,200", MoneyUtils.formatAmountShort(120000L, "USD", us))
        assertEquals("$1,200.50", MoneyUtils.formatAmountShort(120050L, "USD", us))
        assertEquals("$1.2K", MoneyUtils.formatCompact(120000L, "USD", us))
        assertEquals("$45K", MoneyUtils.formatCompact(4_500_000L, "USD", us))
        assertEquals("1234.50", MoneyUtils.toPlainString(123450L, "USD"))
        assertEquals("1500", MoneyUtils.toPlainString(1500L, "JPY"))
    }
}
