package com.example.util

import android.os.Build
import androidx.annotation.RequiresApi
import com.example.model.WeekDayInfo
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

object DateUtils {
    val DAYS_SHORT_TR = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")
    val DAYS_FULL_TR = listOf(
        "Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi", "Pazar"
    )
    val MONTHS_SHORT_TR = listOf(
        "Oca", "Şub", "Mar", "Nis", "May", "Haz",
        "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara"
    )
    val MONTHS_FULL_TR = listOf(
        "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
        "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"
    )

    @RequiresApi(Build.VERSION_CODES.O)
    private fun parseLocalDateApi26(iso: String): LocalDate {
        val parts = iso.trim().split("-")
        val today = LocalDate.now(ZoneId.systemDefault())
        if (parts.size != 3) return today
        return runCatching {
            val y = parts[0].toInt()
            val m = parts[1].toInt().coerceIn(1, 12)
            val d = parts[2].toInt().coerceIn(1, 31)
            val maxDay = LocalDate.of(y, m, 1).lengthOfMonth()
            LocalDate.of(y, m, d.coerceAtMost(maxDay))
        }.getOrElse { today }
    }

    fun formatIsoDate(cal: Calendar): String {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun getTodayIso(): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return LocalDate.now(ZoneId.systemDefault()).format(DateTimeFormatter.ISO_LOCAL_DATE)
        }
        return formatIsoDate(Calendar.getInstance(TimeZone.getDefault()))
    }

    fun parseIsoDate(iso: String): Calendar {
        val parts = iso.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val m = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
        val d = parts.getOrNull(2)?.toIntOrNull() ?: 1
        return GregorianCalendar(TimeZone.getDefault()).apply {
            clear()
            set(y, m, d, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    fun addDays(iso: String, delta: Int): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return parseLocalDateApi26(iso)
                .plusDays(delta.toLong())
                .format(DateTimeFormatter.ISO_LOCAL_DATE)
        }
        val cal = parseIsoDate(iso)
        cal.add(Calendar.DAY_OF_MONTH, delta)
        return formatIsoDate(cal)
    }

    /** 0 = Pazartesi .. 6 = Pazar */
    fun getDayOfWeekIndex(iso: String): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return parseLocalDateApi26(iso).dayOfWeek.value - 1
        }
        val cal = parseIsoDate(iso)
        val calDay = cal.get(Calendar.DAY_OF_WEEK) // 1=Sun, 2=Mon .. 7=Sat
        return (calDay + 5) % 7
    }

    fun formatShortDayLabel(iso: String): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val date = parseLocalDateApi26(iso)
            val monthIdx = (date.monthValue - 1).coerceIn(0, 11)
            return "${date.dayOfMonth} ${MONTHS_SHORT_TR[monthIdx]}"
        }
        val cal = parseIsoDate(iso)
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val monthIdx = cal.get(Calendar.MONTH).coerceIn(0, 11)
        return "$day ${MONTHS_SHORT_TR[monthIdx]}"
    }

    fun getWeekDays(anchorIso: String): List<WeekDayInfo> {
        val monOffset = -getDayOfWeekIndex(anchorIso)
        val mondayIso = addDays(anchorIso, monOffset)
        return (0..6).map { i ->
            val iso = addDays(mondayIso, i)
            WeekDayInfo(
                short = DAYS_SHORT_TR[i],
                full = DAYS_FULL_TR[i],
                dateLabel = formatShortDayLabel(iso),
                iso = iso
            )
        }
    }

    fun getWeekRangeLabel(weekDays: List<WeekDayInfo>): String {
        if (weekDays.isEmpty()) return ""
        return "${weekDays.first().dateLabel} – ${weekDays.last().dateLabel}"
    }

    fun getMonthKey(iso: String): String = if (iso.length >= 7) iso.substring(0, 7) else "2026-01"

    fun shiftMonthKey(monthKey: String, delta: Int): String {
        val parts = monthKey.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val m = (parts.getOrNull(1)?.toIntOrNull() ?: 1).coerceIn(1, 12)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val shifted = LocalDate.of(y, m, 1).plusMonths(delta.toLong())
            return String.format(Locale.US, "%04d-%02d", shifted.year, shifted.monthValue)
        }
        val cal = GregorianCalendar(TimeZone.getDefault()).apply {
            clear()
            set(y, m - 1, 1, 12, 0, 0)
            add(Calendar.MONTH, delta)
        }
        return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    fun formatMonthLabel(monthKey: String): String {
        val parts = monthKey.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val m = ((parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1).coerceIn(0, 11)
        return "${MONTHS_FULL_TR[m]} $y"
    }

    fun getDaysInMonth(year: Int, monthIndex0: Int): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val m = (monthIndex0 + 1).coerceIn(1, 12)
            return LocalDate.of(year, m, 1).lengthOfMonth()
        }
        val cal = GregorianCalendar(TimeZone.getDefault()).apply {
            clear()
            set(year, monthIndex0, 1, 12, 0, 0)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /** Offset (0..6) where 0=Pzt..6=Paz for the 1st day of the given month */
    fun getFirstDayOffset(year: Int, monthIndex0: Int): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val m = (monthIndex0 + 1).coerceIn(1, 12)
            return LocalDate.of(year, m, 1).dayOfWeek.value - 1
        }
        val cal = GregorianCalendar(TimeZone.getDefault()).apply {
            clear()
            set(year, monthIndex0, 1, 12, 0, 0)
        }
        return (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
    }

    val DAY_NAMES_SHORT: List<String> get() = DAYS_SHORT_TR

    fun parseIsoCalendar(iso: String): Calendar = parseIsoDate(iso)

    fun formatTurkishLongDate(iso: String): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val date = parseLocalDateApi26(iso)
            val monthIdx = (date.monthValue - 1).coerceIn(0, 11)
            val dayIdx = (date.dayOfWeek.value - 1).coerceIn(0, 6)
            return "${date.dayOfMonth} ${MONTHS_FULL_TR[monthIdx]}, ${DAYS_FULL_TR[dayIdx]}"
        }
        val cal = parseIsoDate(iso)
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val monthIdx = cal.get(Calendar.MONTH).coerceIn(0, 11)
        val dayIdx = getDayOfWeekIndex(iso).coerceIn(0, 6)
        return "$day ${MONTHS_FULL_TR[monthIdx]}, ${DAYS_FULL_TR[dayIdx]}"
    }

    fun formatMonthYearTitle(year: Int, monthIndex0: Int): String {
        return "${MONTHS_FULL_TR[monthIndex0.coerceIn(0, 11)]} $year"
    }

    fun getMonthGrid(year: Int, monthIndex0: Int): List<String?> {
        val offset = getFirstDayOffset(year, monthIndex0)
        val daysInMonth = getDaysInMonth(year, monthIndex0)
        val cells = mutableListOf<String?>()
        repeat(offset) { cells.add(null) }
        for (d in 1..daysInMonth) {
            cells.add(String.format(Locale.US, "%04d-%02d-%02d", year, monthIndex0 + 1, d))
        }
        while (cells.size % 7 != 0) {
            cells.add(null)
        }
        return cells
    }
}
