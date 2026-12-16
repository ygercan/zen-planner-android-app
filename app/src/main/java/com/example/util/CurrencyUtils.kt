package com.example.util

import com.example.model.AppCurrency
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object CurrencyUtils {
    private val trLocale: Locale = Locale.forLanguageTag("tr-TR")

    fun roundCurrency(value: Double): Double {
        if (!value.isFinite()) return 0.0
        return (value * 100.0).roundToLong() / 100.0
    }

    fun parseInput(raw: String, locale: Locale = Locale.getDefault()): Double? {
        val cleaned = raw.trim()
            .replace("₺", "")
            .replace("$", "")
            .replace("€", "")
            .replace("£", "")
            .replace(" ", "")
        if (cleaned.isEmpty()) return null

        val lastComma = cleaned.lastIndexOf(',')
        val lastDot = cleaned.lastIndexOf('.')
        val normalized = when {
            lastComma >= 0 && lastDot >= 0 -> {
                if (lastComma > lastDot) {
                    cleaned.replace(".", "").replace(",", ".")
                } else {
                    cleaned.replace(",", "")
                }
            }
            lastComma >= 0 -> {
                val commaCount = cleaned.count { it == ',' }
                val digitsAfter = cleaned.length - lastComma - 1
                val treatAsThousands = commaCount > 1 || (digitsAfter == 3 && locale.language != "tr")
                if (treatAsThousands) cleaned.replace(",", "") else cleaned.replace(",", ".")
            }
            lastDot >= 0 -> {
                val dotCount = cleaned.count { it == '.' }
                val digitsAfter = cleaned.length - lastDot - 1
                val treatAsThousands = dotCount > 1 || (digitsAfter == 3 && locale.language == "tr")
                if (treatAsThousands) cleaned.replace(".", "") else cleaned
            }
            else -> cleaned
        }
        val num = normalized.toDoubleOrNull() ?: return null
        if (!num.isFinite()) return null
        return roundCurrency(num)
    }

    fun format(
        amount: Double,
        currency: AppCurrency,
        locale: Locale = Locale.getDefault()
    ): String {
        val rounded = roundCurrency(amount)
        val absVal = abs(rounded)
        val hasCents = ((absVal * 100.0).roundToLong() % 100L) != 0L
        val nf = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = if (hasCents) 2 else 0
            maximumFractionDigits = if (hasCents) 2 else 0
        }
        val formatted = nf.format(absVal)
        return if (rounded < 0) "-${currency.symbol}$formatted" else "${currency.symbol}$formatted"
    }

    fun formatInput(amount: Double, locale: Locale = Locale.getDefault()): String {
        val rounded = roundCurrency(amount)
        val hasCents = ((abs(rounded) * 100.0).roundToLong() % 100L) != 0L
        return if (hasCents) {
            val base = String.format(Locale.US, "%.2f", rounded)
            if (locale.language == "tr") base.replace(".", ",") else base
        } else {
            rounded.roundToLong().toString()
        }
    }

    fun quickAmountPresets(currency: AppCurrency): List<Int> = when (currency) {
        AppCurrency.TRY -> listOf(100, 250, 500, 1000)
        AppCurrency.USD, AppCurrency.EUR, AppCurrency.GBP -> listOf(10, 25, 50, 100)
    }

    fun parseTryInput(raw: String): Double? = parseInput(raw, trLocale)

    fun formatTry(amount: Double): String = format(amount, AppCurrency.TRY, trLocale)

    fun formatTRY(amount: Double): String = formatTry(amount)

    fun formatTryInput(amount: Double): String = formatInput(amount, trLocale)
}
