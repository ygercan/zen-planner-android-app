package com.example.util

import android.os.Build
import androidx.annotation.RequiresApi
import com.example.model.WeekDayInfo
import java.text.DateFormatSymbols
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

    val DAYS_SHORT_EN = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val DAYS_FULL_EN = listOf(
        "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
    )
    val MONTHS_SHORT_EN = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )
    val MONTHS_FULL_EN = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    fun shortDayNames(locale: Locale = Locale.getDefault()): List<String> {
        val lang = locale.language.lowercase(Locale.US)
        if (lang == "tr") return DAYS_SHORT_TR
        if (lang == "en") return DAYS_SHORT_EN
        val raw = DateFormatSymbols(locale).shortWeekdays
        // Calendar indices: 2=Mon..7=Sat, 1=Sun
        return listOf(raw[2], raw[3], raw[4], raw[5], raw[6], raw[7], raw[1]).map {
            it.ifBlank { DAYS_SHORT_EN[0] }
        }
    }

    fun fullDayNames(locale: Locale = Locale.getDefault()): List<String> {
        val lang = locale.language.lowercase(Locale.US)
        if (lang == "tr") return DAYS_FULL_TR
        if (lang == "en") return DAYS_FULL_EN
        val raw = DateFormatSymbols(locale).weekdays
        return listOf(raw[2], raw[3], raw[4], raw[5], raw[6], raw[7], raw[1]).map {
            it.ifBlank { DAYS_FULL_EN[0] }
        }
    }

    fun shortMonthNames(locale: Locale = Locale.getDefault()): List<String> {
        val lang = locale.language.lowercase(Locale.US)
        if (lang == "tr") return MONTHS_SHORT_TR
        if (lang == "en") return MONTHS_SHORT_EN
        val raw = DateFormatSymbols(locale).shortMonths
        return (0..11).map { i -> raw.getOrNull(i)?.takeIf { it.isNotBlank() } ?: MONTHS_SHORT_EN[i] }
    }

    fun fullMonthNames(locale: Locale = Locale.getDefault()): List<String> {
        val lang = locale.language.lowercase(Locale.US)
        if (lang == "tr") return MONTHS_FULL_TR
        if (lang == "en") return MONTHS_FULL_EN
        val raw = DateFormatSymbols(locale).months
        return (0..11).map { i -> raw.getOrNull(i)?.takeIf { it.isNotBlank() } ?: MONTHS_FULL_EN[i] }
    }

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

    /** 0 = Monday/Pazartesi .. 6 = Sunday/Pazar */
    fun getDayOfWeekIndex(iso: String): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return parseLocalDateApi26(iso).dayOfWeek.value - 1
        }
        val cal = parseIsoDate(iso)
        val calDay = cal.get(Calendar.DAY_OF_WEEK) // 1=Sun, 2=Mon .. 7=Sat
        return (calDay + 5) % 7
    }

    fun formatShortDayLabel(iso: String, locale: Locale = Locale.getDefault()): String {
        val months = shortMonthNames(locale)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val date = parseLocalDateApi26(iso)
            val monthIdx = (date.monthValue - 1).coerceIn(0, 11)
            return if (locale.language.lowercase(Locale.US) == "tr") {
                "${date.dayOfMonth} ${months[monthIdx]}"
            } else {
                "${months[monthIdx]} ${date.dayOfMonth}"
            }
        }
        val cal = parseIsoDate(iso)
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val monthIdx = cal.get(Calendar.MONTH).coerceIn(0, 11)
        return if (locale.language.lowercase(Locale.US) == "tr") {
            "$day ${months[monthIdx]}"
        } else {
            "${months[monthIdx]} $day"
        }
    }

    fun getWeekDays(anchorIso: String, locale: Locale = Locale.getDefault()): List<WeekDayInfo> {
        val shortNames = shortDayNames(locale)
        val fullNames = fullDayNames(locale)
        val monOffset = -getDayOfWeekIndex(anchorIso)
        val mondayIso = addDays(anchorIso, monOffset)
        return (0..6).map { i ->
            val iso = addDays(mondayIso, i)
            WeekDayInfo(
                short = shortNames[i],
                full = fullNames[i],
                dateLabel = formatShortDayLabel(iso, locale),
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

    fun formatMonthLabel(monthKey: String, locale: Locale = Locale.getDefault()): String {
        val parts = monthKey.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val m = ((parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1).coerceIn(0, 11)
        return "${fullMonthNames(locale)[m]} $y"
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

    /** Offset (0..6) where 0=Mon..6=Sun for the 1st day of the given month */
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

    fun formatLongDate(iso: String, locale: Locale = Locale.getDefault()): String {
        val isTr = locale.language.lowercase(Locale.US) == "tr"
        val fullMonths = fullMonthNames(locale)
        val shortMonths = shortMonthNames(locale)
        val fullDays = fullDayNames(locale)
        val shortDays = shortDayNames(locale)
        val day: Int
        val monthIdx: Int
        val dayIdx: Int
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val date = parseLocalDateApi26(iso)
            day = date.dayOfMonth
            monthIdx = (date.monthValue - 1).coerceIn(0, 11)
            dayIdx = (date.dayOfWeek.value - 1).coerceIn(0, 6)
        } else {
            val cal = parseIsoDate(iso)
            day = cal.get(Calendar.DAY_OF_MONTH)
            monthIdx = cal.get(Calendar.MONTH).coerceIn(0, 11)
            dayIdx = getDayOfWeekIndex(iso).coerceIn(0, 6)
        }
        return if (isTr) {
            "$day ${fullMonths[monthIdx]}, ${fullDays[dayIdx]}"
        } else {
            "${shortDays[dayIdx]}, ${shortMonths[monthIdx]} $day"
        }
    }

    fun formatTurkishLongDate(iso: String, locale: Locale = Locale.getDefault()): String =
        formatLongDate(iso, locale)

    fun formatMonthYearTitle(year: Int, monthIndex0: Int, locale: Locale = Locale.getDefault()): String {
        return "${fullMonthNames(locale)[monthIndex0.coerceIn(0, 11)]} $year"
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
