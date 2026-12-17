package com.example.domain

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

data class CurrencySpec(
    val code: String,
    val symbol: String,
    val label: String
)

object SupportedCurrencies {
    val all = listOf(
        CurrencySpec("USD", "$", "US Dollar ($)"),
        CurrencySpec("EUR", "€", "Euro (€)"),
        CurrencySpec("GBP", "£", "British Pound (£)"),
        CurrencySpec("NGN", "₦", "Nigerian Naira (₦)"),
        CurrencySpec("CAD", "CA$", "Canadian Dollar (CA$)"),
        CurrencySpec("AUD", "A$", "Australian Dollar (A$)"),
        CurrencySpec("INR", "₹", "Indian Rupee (₹)"),
        CurrencySpec("JPY", "¥", "Japanese Yen (¥)"),
        CurrencySpec("CHF", "CHF ", "Swiss Franc (CHF)")
    )

    fun symbolFor(code: String): String =
        all.firstOrNull { it.code == code }?.symbol ?: "$"
}

object MoneyFormatters {

    fun formatCents(
        cents: Long,
        currencyCode: String,
        hidden: Boolean = false,
        showPlusSign: Boolean = false
    ): String {
        if (hidden) return "${SupportedCurrencies.symbolFor(currencyCode)}••••"
        val symbol = SupportedCurrencies.symbolFor(currencyCode)
        val absCents = abs(cents)
        val whole = absCents / 100.0
        val symbols = DecimalFormatSymbols(Locale.US)
        val pattern = if (currencyCode == "JPY") "#,##0" else "#,##0.00"
        val formatted = DecimalFormat(pattern, symbols).format(whole)
        val prefix = when {
            cents < 0 -> "-"
            showPlusSign && cents > 0 -> "+"
            else -> ""
        }
        return "$prefix$symbol$formatted"
    }

    fun formatCompactCents(cents: Long, currencyCode: String): String {
        val symbol = SupportedCurrencies.symbolFor(currencyCode)
        val value = abs(cents) / 100.0
        val sign = if (cents < 0) "-" else ""
        return when {
            value >= 1_000_000 -> String.format(Locale.US, "%s%s%.1fM", sign, symbol, value / 1_000_000.0)
            value >= 1_000 -> String.format(Locale.US, "%s%s%.1fk", sign, symbol, value / 1_000.0)
            else -> String.format(Locale.US, "%s%s%.0f", sign, symbol, value)
        }
    }

    fun parseAmountToCents(input: String): Long? {
        val normalized = input.trim().replace(",", "")
        if (normalized.isEmpty()) return null
        val doubleVal = normalized.toDoubleOrNull() ?: return null
        if (doubleVal <= 0.0 || doubleVal > 999_999_999.0) return null
        return kotlin.math.round(doubleVal * 100.0).toLong()
    }

    fun centsToInputString(cents: Long): String {
        val whole = cents / 100
        val rem = abs(cents % 100)
        return String.format(Locale.US, "%d.%02d", whole, rem)
    }
}

object DateUtils {

    fun currentYearMonth(): String {
        val cal = Calendar.getInstance()
        return String.format(
            Locale.US,
            "%04d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1
        )
    }

    fun yearMonthFromTimestamp(timestampMillis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        return String.format(
            Locale.US,
            "%04d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1
        )
    }

    fun shiftYearMonth(yearMonth: String, deltaMonths: Int): String {
        val (year, month) = parseYearMonth(yearMonth)
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, deltaMonths)
        }
        return String.format(
            Locale.US,
            "%04d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1
        )
    }

    fun formatYearMonthFull(yearMonth: String): String {
        val (year, month) = parseYearMonth(yearMonth)
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
    }

    fun formatYearMonthShort(yearMonth: String): String {
        val (year, month) = parseYearMonth(yearMonth)
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return SimpleDateFormat("MMM", Locale.getDefault()).format(cal.time)
    }

    fun daysInMonth(yearMonth: String): Int {
        val (year, month) = parseYearMonth(yearMonth)
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun dayOfMonth(timestampMillis: Long): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        return cal.get(Calendar.DAY_OF_MONTH)
    }

    fun remainingDaysInMonth(yearMonth: String): Int {
        val totalDays = daysInMonth(yearMonth)
        val currentYm = currentYearMonth()
        return when {
            yearMonth > currentYm -> totalDays
            yearMonth < currentYm -> 0
            else -> {
                val today = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
                (totalDays - today + 1).coerceAtLeast(1)
            }
        }
    }

    fun formatDateLabel(timestampMillis: Long): String {
        val targetCal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        val todayCal = Calendar.getInstance()
        val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }

        return when {
            isSameDay(targetCal, todayCal) -> "Today"
            isSameDay(targetCal, yesterdayCal) -> "Yesterday"
            else -> SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()).format(Date(timestampMillis))
        }
    }

    fun formatDateShort(timestampMillis: Long): String =
        SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(timestampMillis))

    fun formatIsoDate(timestampMillis: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(timestampMillis))

    fun formatTime(timestampMillis: Long): String =
        SimpleDateFormat("HH:mm", Locale.US).format(Date(timestampMillis))

    private fun isSameDay(a: Calendar, b: Calendar): Boolean =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

    private fun parseYearMonth(yearMonth: String): Pair<Int, Int> {
        val parts = yearMonth.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 12) ?: 1
        return y to m
    }
}
