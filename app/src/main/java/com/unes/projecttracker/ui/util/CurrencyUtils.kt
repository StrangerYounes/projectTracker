package com.unes.projecttracker.ui.util

import java.util.Currency
import java.util.Locale

data class CurrencyOption(
    val code: String,
    val name: String,
    val symbol: String
) {
    val displayName: String get() = "$code - $name"
}

object CurrencyUtils {
    private val COMMON_CURRENCY_CODES = listOf(
        "USD", "EUR", "GBP", "LBP", "AED", "SAR", "JPY", "CAD", "AUD", "CHF", "CNY", "INR", "BRL", "TRY"
    )

    val defaultCurrencyCode: String
        get() = runCatching { Currency.getInstance(Locale.getDefault()).currencyCode }.getOrNull() ?: "USD"

    private fun option(currency: Currency) = CurrencyOption(
        code = currency.currencyCode,
        name = currency.getDisplayName(Locale.getDefault()),
        symbol = currency.getSymbol(Locale.getDefault())
    )

    val commonCodes: List<String> get() = COMMON_CURRENCY_CODES

    val allCurrencyOptions: List<CurrencyOption> by lazy {
        val available = runCatching { Currency.getAvailableCurrencies() }.getOrDefault(emptySet())
        val common = COMMON_CURRENCY_CODES.mapNotNull { code -> runCatching { option(Currency.getInstance(code)) }.getOrNull() }
        val rest = available.filterNot { it.currencyCode in COMMON_CURRENCY_CODES }.map(::option).sortedBy { it.code }
        common + rest
    }

    fun search(query: String): List<CurrencyOption> {
        val q = query.trim()
        if (q.isEmpty()) return allCurrencyOptions
        return allCurrencyOptions.filter {
            it.code.contains(q, ignoreCase = true) || it.name.contains(q, ignoreCase = true) || it.symbol == q
        }
    }

    fun getCurrencySymbol(code: String): String = MoneyUtils.symbol(code)

    fun displayName(code: String): String =
        runCatching { Currency.getInstance(code.uppercase()).getDisplayName(Locale.getDefault()) }.getOrDefault(code)
}
