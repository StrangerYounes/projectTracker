package com.unes.projecttracker.ui.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

object MoneyUtils {
    /**
     * Parses a user input amount string (e.g., "123.45" or "1000") into minor units (Long)
     * using the currency's fraction digits (e.g. 2 for USD, 0 for JPY).
     * Returns null if parsing fails.
     */
    fun parseAmountToMinorUnits(input: String, currencyCode: String): Long? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        val normalized = if (!trimmed.contains('.') && trimmed.count { it == ',' } == 1) {
            trimmed.replace(',', '.')
        } else {
            trimmed
        }
        return try {
            val currency = Currency.getInstance(currencyCode.uppercase())
            val fractionDigits = currency.defaultFractionDigits.coerceAtLeast(0)
            val bigDecimal = BigDecimal(normalized)
            val scaled = bigDecimal.movePointRight(fractionDigits)
            scaled.setScale(0, RoundingMode.HALF_UP).longValueExact()
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Formats an amount in minor units (Long) into a display string according to the currency.
     */
    fun formatAmount(amountMinor: Long, currencyCode: String, locale: Locale = Locale.getDefault()): String {
        return try {
            val currency = Currency.getInstance(currencyCode.uppercase())
            val fractionDigits = currency.defaultFractionDigits.coerceAtLeast(0)
            val bigDecimal = BigDecimal(amountMinor).movePointLeft(fractionDigits)
            
            val format = NumberFormat.getNumberInstance(locale).apply {
                minimumFractionDigits = fractionDigits
                maximumFractionDigits = fractionDigits
            }
            val formattedNumber = format.format(bigDecimal)
            val symbol = currency.getSymbol(locale)
            "$symbol$formattedNumber"
        } catch (e: Exception) {
            amountMinor.toString()
        }
    }
}
