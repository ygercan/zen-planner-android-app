package com.example.util

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object CurrencyUtils {
    private val trLocale = Locale("tr", "TR")

    fun roundCurrency(value: Double): Double {
        if (!value.isFinite()) return 0.0
        return (value * 100.0).roundToLong() / 100.0
    }

    fun parseTryInput(raw: String): Double? {
        val cleaned = raw.trim().replace("₺", "").replace(" ", "")
        if (cleaned.isEmpty()) return null
        val normalized = if (cleaned.contains(",")) {
            cleaned.replace(".", "").replace(",", ".")
        } else {
            cleaned
        }
        val num = normalized.toDoubleOrNull() ?: return null
        if (!num.isFinite()) return null
        return roundCurrency(num)
    }

    fun formatTry(amount: Double): String {
        val rounded = roundCurrency(amount)
        val absVal = abs(rounded)
        val hasCents = ((absVal * 100.0).roundToLong() % 100L) != 0L
        val nf = NumberFormat.getNumberInstance(trLocale).apply {
            minimumFractionDigits = if (hasCents) 2 else 0
            maximumFractionDigits = if (hasCents) 2 else 0
        }
        val formatted = nf.format(absVal)
        return if (rounded < 0) "-₺$formatted" else "₺$formatted"
    }

    fun formatTRY(amount: Double): String = formatTry(amount)

    fun formatTryInput(amount: Double): String {
        val rounded = roundCurrency(amount)
        val hasCents = ((abs(rounded) * 100.0).roundToLong() % 100L) != 0L
        return if (hasCents) {
            String.format(Locale.US, "%.2f", rounded).replace(".", ",")
        } else {
            rounded.roundToLong().toString()
        }
    }
}
