package com.example.model

import androidx.annotation.StringRes
import com.example.R
import kotlinx.serialization.Serializable
import java.util.Locale

@Serializable
enum class AppLanguage(@StringRes val labelRes: Int) {
    SYSTEM(R.string.lang_system),
    EN(R.string.lang_english),
    TR(R.string.lang_turkish)
}

@Serializable
enum class AppCurrency(
    val code: String,
    val symbol: String,
    @StringRes val labelRes: Int
) {
    TRY("TRY", "₺", R.string.currency_try),
    USD("USD", "$", R.string.currency_usd),
    EUR("EUR", "€", R.string.currency_eur),
    GBP("GBP", "£", R.string.currency_gbp);

    companion object {
        private val EUROZONE_COUNTRIES = setOf(
            "AT", "BE", "HR", "CY", "EE", "FI", "FR", "DE", "GR", "IE",
            "IT", "LV", "LT", "LU", "MT", "NL", "PT", "SK", "SI", "ES"
        )

        fun defaultForLocale(locale: Locale = Locale.getDefault()): AppCurrency {
            val country = locale.country.uppercase(Locale.US)
            val lang = locale.language.lowercase(Locale.US)
            return when {
                country == "TR" || lang == "tr" -> TRY
                country == "GB" || country == "UK" -> GBP
                country in EUROZONE_COUNTRIES -> EUR
                else -> USD
            }
        }

        fun fromCodeOrDefault(code: String?, locale: Locale = Locale.getDefault()): AppCurrency {
            val clean = code?.trim()?.uppercase(Locale.US)
            return entries.firstOrNull { it.code == clean } ?: defaultForLocale(locale)
        }
    }
}

@Serializable
enum class TabId(
    val defaultLabel: String,
    @StringRes val labelRes: Int
) {
    TODAY("Bugün", R.string.tab_today),
    WORK("Görevler", R.string.tab_tasks),
    CALENDAR("Takvim", R.string.tab_calendar),
    GROCERIES("Alışveriş", R.string.tab_groceries),
    SELFCARE("Bakım", R.string.tab_selfcare),
    FITNESS("Spor", R.string.tab_fitness),
    HABITS("Alışkanlıklar", R.string.tab_habits),
    NOTES("Notlar", R.string.tab_notes),
    FINANCE("Finans", R.string.tab_finance)
}

@Serializable
enum class TaskCategory { WORK, PRIVATE }

@Serializable
enum class TaskPriority(
    val label: String,
    @StringRes val labelRes: Int
) {
    HIGH("Yüksek", R.string.prio_high),
    MEDIUM("Orta", R.string.prio_medium),
    LOW("Düşük", R.string.prio_low)
}

@Serializable
data class Task(
    val id: String,
    val title: String,
    val category: TaskCategory,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val done: Boolean = false,
    val dueDate: String,
    val carryover: Boolean = false,
    val reminderTime: String? = null
)

@Serializable
data class ScheduleBlock(
    val id: String,
    val time: String,
    val title: String,
    val duration: String = "45 dk",
    val done: Boolean = false,
    val tag: String? = null
)

@Serializable
data class TrackerCheck(
    val id: String,
    val label: String,
    val done: Boolean = false
)

@Serializable
enum class EventCategory(
    val label: String,
    @StringRes val labelRes: Int
) {
    WORK("İş", R.string.ev_work),
    PRIVATE("Özel", R.string.ev_private),
    FITNESS("Spor", R.string.ev_fitness),
    SELFCARE("Bakım", R.string.ev_selfcare)
}

@Serializable
data class CalendarEvent(
    val id: String,
    val date: String,
    val title: String,
    val category: EventCategory,
    val highlight: Boolean = false,
    val reminderTime: String? = null
)

@Serializable
enum class GroceryListId(
    val label: String,
    @StringRes val labelRes: Int
) {
    WEEKLY("Haftalık Market", R.string.groc_list_weekly),
    ESSENTIALS("Temel Ev İhtiyaçları", R.string.groc_list_essentials)
}

@Serializable
enum class GroceryCategory(
    val label: String,
    @StringRes val labelRes: Int
) {
    MARKET("Market", R.string.groc_cat_market),
    EV("Ev", R.string.groc_cat_home)
}

@Serializable
data class GroceryItem(
    val id: String,
    val listId: GroceryListId,
    val name: String,
    val category: GroceryCategory,
    val done: Boolean = false
)

@Serializable
enum class RoutinePeriod(
    val label: String,
    @StringRes val labelRes: Int
) {
    MORNING("Sabah Bakımı", R.string.routine_morning),
    NIGHT("Akşam Bakımı", R.string.routine_night),
    OTHER("Ekstra & Takviye", R.string.routine_other)
}

@Serializable
enum class RoutineTag(
    val label: String,
    @StringRes val labelRes: Int
) {
    TEMIZLE("Temizle", R.string.routine_tag_cleanse),
    SERUM("Serum", R.string.routine_tag_serum),
    NEMLENDIR("Nemlendir", R.string.routine_tag_moisturize),
    SPF("SPF", R.string.routine_tag_spf),
    TAKVIYE("Takviye", R.string.routine_tag_supplement)
}

@Serializable
data class RoutineStep(
    val id: String,
    val period: RoutinePeriod,
    val name: String,
    val tag: RoutineTag,
    val done: Boolean = false,
    val productNote: String? = null
)

@Serializable
enum class WorkoutType(
    val label: String,
    @StringRes val labelRes: Int
) {
    KUVVET("Kuvvet", R.string.workout_strength),
    KARDIYO("Kardiyo", R.string.workout_cardio),
    MOBILITE("Mobilite", R.string.workout_mobility)
}

@Serializable
data class WorkoutEntry(
    val id: String,
    val date: String,
    val activity: String,
    val type: WorkoutType,
    val durationMin: Int,
    val done: Boolean = false
)

@Serializable
data class HabitItem(
    val id: String,
    val name: String,
    val days: List<Boolean> = List(7) { false },
    val completedDates: List<String> = emptyList(),
    val bestStreak: Int = 0,
    val reminderTime: String? = null
)

@Serializable
enum class NoteFontFamily(
    val label: String,
    @StringRes val labelRes: Int
) {
    SANS("Sans", R.string.note_font_sans),
    SERIF("Serif", R.string.note_font_serif),
    MONO("Mono", R.string.note_font_mono)
}

@Serializable
data class NotePage(
    val id: String,
    val title: String,
    val content: String,
    val fontFamily: NoteFontFamily = NoteFontFamily.SANS,
    val updatedAt: String = ""
)

@Serializable
enum class IncomeCategory(
    val label: String,
    @StringRes val labelRes: Int
) {
    MAAS("Maaş", R.string.inc_salary),
    FREELANCE("Freelance", R.string.inc_freelance),
    YATIRIM("Yatırım", R.string.inc_investment),
    EK_GELIR("Ek Gelir", R.string.inc_extra),
    DIGER("Diğer", R.string.inc_other)
}

@Serializable
data class IncomeItem(
    val id: String,
    val date: String,
    val title: String,
    val category: IncomeCategory,
    val amount: Double
)

@Serializable
enum class ExpenseCategory(
    val label: String,
    @StringRes val labelRes: Int
) {
    MARKET("Market", R.string.exp_groceries),
    YEME_ICME("Yeme-İçme", R.string.exp_dining),
    ULASIM("Ulaşım", R.string.exp_transport),
    KISISEL("Kişisel", R.string.exp_personal),
    FATURALAR("Faturalar", R.string.exp_bills)
}

@Serializable
data class ExpenseItem(
    val id: String,
    val date: String,
    val title: String,
    val category: ExpenseCategory,
    val amount: Double
)

@Serializable
data class BillItem(
    val id: String,
    val name: String,
    val amount: Double,
    val dueDay: Int,
    val paid: Boolean = false
)

@Serializable
enum class MoodLevel(
    val label: String,
    @StringRes val labelRes: Int
) {
    LOW("Düşük", R.string.mood_low),
    MID("Orta", R.string.mood_mid),
    HIGH("Yüksek", R.string.mood_high)
}

@Serializable
enum class ThemeMode(
    val label: String,
    @StringRes val labelRes: Int
) {
    SYSTEM("Sistem", R.string.theme_system),
    LIGHT("Açık", R.string.theme_light),
    DARK("Koyu", R.string.theme_dark)
}

@Serializable
data class ModuleConfig(
    val id: TabId,
    val label: String,
    val enabled: Boolean = true,
    val showInBottomBar: Boolean? = null
)

@Serializable
data class DayLog(
    val waterGlasses: Int = 0,
    val mood: MoodLevel = MoodLevel.MID,
    val doneScheduleIds: List<String> = emptyList(),
    val doneRoutineIds: List<String> = emptyList(),
    val doneTrackerIds: List<String> = emptyList()
)

@Serializable
data class PlannerState(
    val tasks: List<Task> = emptyList(),
    val schedule: List<ScheduleBlock> = emptyList(),
    val trackerChecks: List<TrackerCheck> = emptyList(),
    val waterGlasses: Int = 0,
    val waterGoal: Int = 8,
    val mood: MoodLevel = MoodLevel.MID,
    val events: List<CalendarEvent> = emptyList(),
    val groceries: List<GroceryItem> = emptyList(),
    val routineSteps: List<RoutineStep> = emptyList(),
    val workouts: List<WorkoutEntry> = emptyList(),
    val weeklyWorkoutGoal: Int = 5,
    val habits: List<HabitItem> = emptyList(),
    val notes: List<NotePage> = emptyList(),
    val expenses: List<ExpenseItem> = emptyList(),
    val incomes: List<IncomeItem> = emptyList(),
    val bills: List<BillItem> = emptyList(),
    val monthlyBudget: Double = 28000.0,
    val monthlyIncome: Double = 65000.0,
    val selectedDayIndex: Int = 0,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dayLogs: Map<String, DayLog> = emptyMap(),
    val modules: List<ModuleConfig> = emptyList(),
    val showFinanceCardOnToday: Boolean = false,
    val githubRepo: String = "",
    val autoCheckUpdates: Boolean = true,
    val unlockedHabitBadges: List<String> = emptyList(),
    val remindersEnabled: Boolean = true,
    val dailyTaskReminderTime: String = "09:30",
    val dailyHabitReminderTime: String = "20:30",
    val dayStartMinutes: Int = 390,
    val dayEndMinutes: Int = 1170,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val currencyCode: String = "",
    val coreModulesMigrated: Boolean = false
)

data class PlannerMetrics(
    val workPct: Int = 0,
    val privatePct: Int = 0,
    val selfCarePct: Int = 0,
    val fitnessPct: Int = 0,
    val dailyPct: Int = 0,
    val tasksPct: Int = 0,
    val schedulePct: Int = 0,
    val habitsPct: Int = 0,
    val waterPct: Int = 0
)

data class WeekDayInfo(
    val short: String,
    val full: String,
    val dateLabel: String,
    val iso: String
)
