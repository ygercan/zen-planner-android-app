package com.example.model

import kotlinx.serialization.Serializable

@Serializable
enum class TabId(val defaultLabel: String) {
    TODAY("Bugün"),
    WORK("İş"),
    CALENDAR("Takvim"),
    GROCERIES("Alışveriş"),
    SELFCARE("Bakım"),
    FITNESS("Spor"),
    HABITS("Alışkanlıklar"),
    NOTES("Notlar"),
    FINANCE("Finans")
}

@Serializable
enum class TaskCategory { WORK, PRIVATE }

@Serializable
enum class TaskPriority(val label: String) {
    HIGH("Yüksek"),
    MEDIUM("Orta"),
    LOW("Düşük")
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
enum class EventCategory(val label: String) {
    WORK("İş"),
    PRIVATE("Özel"),
    FITNESS("Spor"),
    SELFCARE("Bakım")
}

@Serializable
data class CalendarEvent(
    val id: String,
    val date: String,
    val title: String,
    val category: EventCategory,
    val highlight: Boolean = false
)

@Serializable
enum class GroceryListId(val label: String) {
    WEEKLY("Haftalık Market"),
    ESSENTIALS("Temel Ev İhtiyaçları")
}

@Serializable
enum class GroceryCategory(val label: String) {
    MARKET("Market"),
    EV("Ev")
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
enum class RoutinePeriod(val label: String) {
    MORNING("Sabah Bakımı"),
    NIGHT("Akşam Bakımı"),
    OTHER("Ekstra & Takviye")
}

@Serializable
enum class RoutineTag(val label: String) {
    TEMIZLE("Temizle"),
    SERUM("Serum"),
    NEMLENDIR("Nemlendir"),
    SPF("SPF"),
    TAKVIYE("Takviye")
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
enum class WorkoutType(val label: String) {
    KUVVET("Kuvvet"),
    KARDIYO("Kardiyo"),
    MOBILITE("Mobilite")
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
enum class NoteFontFamily(val label: String) {
    SANS("Sans"),
    SERIF("Serif"),
    MONO("Mono")
}

@Serializable
data class NotePage(
    val id: String,
    val title: String,
    val content: String,
    val fontFamily: NoteFontFamily = NoteFontFamily.SANS,
    val updatedAt: String = "Bugün"
)

@Serializable
enum class IncomeCategory(val label: String) {
    MAAS("Maaş"),
    FREELANCE("Freelance"),
    YATIRIM("Yatırım"),
    EK_GELIR("Ek Gelir"),
    DIGER("Diğer")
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
enum class ExpenseCategory(val label: String) {
    MARKET("Market"),
    YEME_ICME("Yeme-İçme"),
    ULASIM("Ulaşım"),
    KISISEL("Kişisel"),
    FATURALAR("Faturalar")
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
enum class MoodLevel(val label: String) {
    LOW("Düşük"),
    MID("Orta"),
    HIGH("Yüksek")
}

@Serializable
enum class ThemeMode(val label: String) {
    SYSTEM("Sistem"),
    LIGHT("Açık"),
    DARK("Koyu")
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
    val dayEndMinutes: Int = 1170
)

data class PlannerMetrics(
    val workPct: Int = 0,
    val privatePct: Int = 0,
    val selfCarePct: Int = 0,
    val fitnessPct: Int = 0,
    val dailyPct: Int = 0
)

data class WeekDayInfo(
    val short: String,
    val full: String,
    val dateLabel: String,
    val iso: String
)
