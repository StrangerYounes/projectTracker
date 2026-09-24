package com.unes.projecttracker.ui.util

import java.util.Currency
import java.util.Locale

data class CurrencyOption(
    val code: String,
    val displayName: String,
    val symbol: String
)

object CurrencyUtils {
    private val COMMON_CURRENCY_CODES = listOf(
        "USD", "EUR", "GBP", "JPY", "CAD", "AUD", "CHF", "CNY", "INR", "BRL"
    )

    val defaultCurrencyCode: String = "USD"

    val allCurrencyOptions: List<CurrencyOption> by lazy {
        val availableCurrencies = runCatching {
            Currency.getAvailableCurrencies()
        }.getOrDefault(emptySet())

        val commonOptions = COMMON_CURRENCY_CODES.mapNotNull { code ->
            runCatching {
                val currency = Currency.getInstance(code)
                CurrencyOption(
                    code = currency.currencyCode,
                    displayName = "${currency.currencyCode} - ${currency.getDisplayName(Locale.getDefault())}",
                    symbol = currency.getSymbol(Locale.getDefault())
                )
            }.getOrNull()
        }

        val remainingOptions = availableCurrencies
            .filterNot { COMMON_CURRENCY_CODES.contains(it.currencyCode) }
            .map { currency ->
                CurrencyOption(
                    code = currency.currencyCode,
                    displayName = "${currency.currencyCode} - ${currency.getDisplayName(Locale.getDefault())}",
                    symbol = currency.getSymbol(Locale.getDefault())
                )
            }
            .sortedBy { it.code }

        commonOptions + remainingOptions
    }

    fun getCurrencySymbol(code: String): String {
        return runCatching {
            Currency.getInstance(code.uppercase()).getSymbol(Locale.getDefault())
        }.getOrDefault(code)
    }
}
