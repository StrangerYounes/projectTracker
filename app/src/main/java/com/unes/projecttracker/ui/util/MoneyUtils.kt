package com.unes.projecttracker.ui.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

object MoneyUtils {

    fun fractionDigits(currencyCode: String): Int =
        runCatching { Currency.getInstance(currencyCode.uppercase()).defaultFractionDigits }
            .getOrDefault(2)
            .coerceAtLeast(0)

    /**
     * Parses user input into minor units using the currency's fraction digits
     * (2 for USD, 0 for JPY). Accepts simple arithmetic such as "120+35.5" or "3*45".
     * Returns null when the input is empty or invalid.
     */
    fun parseAmountToMinorUnits(input: String, currencyCode: String, locale: Locale = Locale.getDefault()): Long? {
        val value = AmountExpression.evaluate(input, locale) ?: return null
        return toMinorUnits(value, currencyCode)
    }

    fun toMinorUnits(value: BigDecimal, currencyCode: String): Long? = try {
        value.movePointRight(fractionDigits(currencyCode)).setScale(0, RoundingMode.HALF_UP).longValueExact()
    } catch (e: ArithmeticException) {
        null
    }

    fun toDecimal(amountMinor: Long, currencyCode: String): BigDecimal =
        BigDecimal(amountMinor).movePointLeft(fractionDigits(currencyCode))

    /** "1234.50" — locale independent, for CSV and other machine-readable output. */
    fun toPlainString(amountMinor: Long, currencyCode: String): String =
        toDecimal(amountMinor, currencyCode).toPlainString()

    /** Value to pre-fill an amount field with, without trailing zero decimals ("12.5", "40"). */
    fun toInputString(amountMinor: Long, currencyCode: String): String {
        val plain = toDecimal(amountMinor, currencyCode).stripTrailingZeros().toPlainString()
        val separator = DecimalFormatSymbols.getInstance().decimalSeparator
        return if (separator == '.') plain else plain.replace('.', separator)
    }

    fun symbol(currencyCode: String, locale: Locale = Locale.getDefault()): String =
        runCatching { Currency.getInstance(currencyCode.uppercase()).getSymbol(locale) }.getOrDefault(currencyCode)

    /** Full amount, e.g. "$1,234.50" / "¥286,600". */
    fun formatAmount(amountMinor: Long, currencyCode: String, locale: Locale = Locale.getDefault()): String {
        return try {
            val currency = Currency.getInstance(currencyCode.uppercase())
            val digits = currency.defaultFractionDigits.coerceAtLeast(0)
            val format = NumberFormat.getCurrencyInstance(locale).apply {
                this.currency = currency
                minimumFractionDigits = digits
                maximumFractionDigits = digits
            }
            format.format(BigDecimal(amountMinor).movePointLeft(digits))
        } catch (e: Exception) {
            "$amountMinor $currencyCode"
        }
    }

    /** Amount without decimals when they are zero: "$1,200" rather than "$1,200.00". */
    fun formatAmountShort(amountMinor: Long, currencyCode: String, locale: Locale = Locale.getDefault()): String {
        val digits = fractionDigits(currencyCode)
        val unit = BigDecimal.TEN.pow(digits).toLong()
        if (unit <= 1 || amountMinor % unit != 0L) return formatAmount(amountMinor, currencyCode, locale)
        return try {
            val format = NumberFormat.getCurrencyInstance(locale).apply {
                currency = Currency.getInstance(currencyCode.uppercase())
                minimumFractionDigits = 0
                maximumFractionDigits = 0
            }
            format.format(amountMinor / unit)
        } catch (e: Exception) {
            formatAmount(amountMinor, currencyCode, locale)
        }
    }

    /** Compact amount for chart axes and tight spaces: "$1.2K", "¥45M". */
    fun formatCompact(amountMinor: Long, currencyCode: String, locale: Locale = Locale.getDefault()): String {
        val value = toDecimal(amountMinor, currencyCode).toDouble()
        val abs = kotlin.math.abs(value)
        val (scaled, suffix) = when {
            abs >= 1_000_000_000 -> value / 1_000_000_000 to "B"
            abs >= 1_000_000 -> value / 1_000_000 to "M"
            abs >= 1_000 -> value / 1_000 to "K"
            else -> return formatAmountShort(Math.round(value * BigDecimal.TEN.pow(fractionDigits(currencyCode)).toDouble()), currencyCode, locale)
        }
        val number = NumberFormat.getNumberInstance(locale).apply {
            maximumFractionDigits = if (kotlin.math.abs(scaled) < 10) 1 else 0
        }.format(scaled)
        return symbol(currencyCode, locale) + number + suffix
    }
}

/**
 * Evaluates the small arithmetic language accepted by amount fields:
 * numbers, + - * / (also × ÷ x), parentheses. Decimal comma is accepted when it is the
 * locale's decimal separator, or when it is the only separator in a number ("12,5").
 */
object AmountExpression {

    fun evaluate(input: String, locale: Locale = Locale.getDefault()): BigDecimal? {
        val normalized = normalize(input, locale) ?: return null
        if (normalized.isEmpty()) return null
        return try {
            val parser = Parser(normalized)
            val result = parser.parseExpression()
            if (parser.pos != normalized.length) null else result
        } catch (e: Exception) {
            null
        }
    }

    /** True when the input contains an operator, i.e. is more than a plain number. */
    fun isExpression(input: String): Boolean {
        val t = input.trim()
        if (t.isEmpty()) return false
        return t.drop(1).any { it in "+-*/×÷xX" } || t.contains('(')
    }

    private fun normalize(input: String, locale: Locale): String? {
        val decimalIsComma = DecimalFormatSymbols.getInstance(locale).decimalSeparator == ','
        val text = input.trim()
            .replace('×', '*').replace('x', '*').replace('X', '*').replace('÷', '/')
            .replace(" ", "").replace(" ", "").replace(" ", "")
        if (text.isEmpty()) return ""
        // Normalize each number token separately so "1,234.5+2,5" style input is handled.
        val out = StringBuilder()
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (c.isDigit() || c == '.' || c == ',') {
                val start = i
                while (i < text.length && (text[i].isDigit() || text[i] == '.' || text[i] == ',')) i++
                out.append(normalizeNumber(text.substring(start, i), decimalIsComma) ?: return null)
            } else {
                if (c !in "+-*/()") return null
                out.append(c)
                i++
            }
        }
        return out.toString()
    }

    private fun normalizeNumber(token: String, decimalIsComma: Boolean): String? {
        val hasDot = '.' in token
        val commas = token.count { it == ',' }
        val result = when {
            hasDot && commas > 0 -> {
                // Both present: whichever comes last is the decimal separator.
                if (token.lastIndexOf(',') > token.lastIndexOf('.')) token.replace(".", "").replace(',', '.')
                else token.replace(",", "")
            }
            commas == 1 && (decimalIsComma || !Regex("\\d{1,3},\\d{3}").matches(token)) -> token.replace(',', '.')
            commas > 0 -> token.replace(",", "") // grouping separators
            else -> token
        }
        return if (result.count { it == '.' } > 1) null else result
    }

    private class Parser(private val s: String) {
        var pos = 0

        fun parseExpression(): BigDecimal {
            var value = parseTerm()
            while (pos < s.length && (s[pos] == '+' || s[pos] == '-')) {
                val op = s[pos++]
                val rhs = parseTerm()
                value = if (op == '+') value + rhs else value - rhs
            }
            return value
        }

        private fun parseTerm(): BigDecimal {
            var value = parseFactor()
            while (pos < s.length && (s[pos] == '*' || s[pos] == '/')) {
                val op = s[pos++]
                val rhs = parseFactor()
                value = if (op == '*') value * rhs else value.divide(rhs, 10, RoundingMode.HALF_UP)
            }
            return value
        }

        private fun parseFactor(): BigDecimal {
            if (pos < s.length && s[pos] == '-') {
                pos++
                return parseFactor().negate()
            }
            if (pos < s.length && s[pos] == '(') {
                pos++
                val v = parseExpression()
                require(pos < s.length && s[pos] == ')')
                pos++
                return v
            }
            val start = pos
            while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
            require(pos > start)
            return BigDecimal(s.substring(start, pos))
        }
    }
}
