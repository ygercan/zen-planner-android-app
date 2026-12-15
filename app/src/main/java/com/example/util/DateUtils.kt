package com.example.util

import com.example.model.WeekDayInfo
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

    fun formatIsoDate(cal: Calendar): String {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun getTodayIso(): String = formatIsoDate(Calendar.getInstance(TimeZone.getDefault()))

    fun parseIsoDate(iso: String): Calendar {
        val parts = iso.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val m = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
        val d = parts.getOrNull(2)?.toIntOrNull() ?: 1
        return GregorianCalendar(TimeZone.getDefault()).apply {
            set(y, m, d, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    fun addDays(iso: String, delta: Int): String {
        val cal = parseIsoDate(iso)
        cal.add(Calendar.DAY_OF_MONTH, delta)
        return formatIsoDate(cal)
    }

    /** 0 = Pazartesi .. 6 = Pazar */
    fun getDayOfWeekIndex(iso: String): Int {
        val cal = parseIsoDate(iso)
        val calDay = cal.get(Calendar.DAY_OF_WEEK) // 1=Sun, 2=Mon .. 7=Sat
        return (calDay + 5) % 7
    }

    fun formatShortDayLabel(iso: String): String {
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
        val m = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
        val cal = Calendar.getInstance().apply {
            clear()
            set(y, m, 1, 12, 0, 0)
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
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, monthIndex0, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /** Offset (0..6) where 0=Pzt..6=Paz for the 1st day of the given month */
    fun getFirstDayOffset(year: Int, monthIndex0: Int): Int {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, monthIndex0, 1)
        }
        return (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
    }

    val DAY_NAMES_SHORT: List<String> get() = DAYS_SHORT_TR

    fun parseIsoCalendar(iso: String): Calendar = parseIsoDate(iso)

    fun formatTurkishLongDate(iso: String): String {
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
