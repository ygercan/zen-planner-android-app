package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.R
import com.example.data.PlannerRepository
import com.example.data.SeedData
import com.example.model.*
import com.example.notifications.ReminderNotificationHelper
import com.example.notifications.ReminderSyncBus
import com.example.update.ApkPrecheckResult
import com.example.update.AppUpdateManager
import com.example.update.InstallEvent
import com.example.update.InstallLaunchResult
import com.example.update.UpdateInstallBus
import com.example.update.UpdateState
import com.example.util.CurrencyUtils
import com.example.util.DateUtils
import com.example.util.forAppLanguage
import com.example.util.resolveLocale
import com.example.util.systemPreferredLocale
import com.example.widget.ZenQuickWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

data class PlannerUiState(
    val planner: PlannerState = SeedData.createEmptyState(),
    val activeTab: TabId = TabId.TODAY,
    val todayIso: String = DateUtils.getTodayIso(),
    val selectedDateIso: String = DateUtils.getTodayIso(),
    val weekDays: List<WeekDayInfo> = DateUtils.getWeekDays(DateUtils.getTodayIso()),
    val dayMetrics: List<PlannerMetrics> = emptyList(),
    val metrics: PlannerMetrics = PlannerMetrics(),
    val currentDayLog: DayLog = DayLog()
)

class PlannerViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = PlannerRepository(application.applicationContext)
    private val systemLocale: Locale = systemPreferredLocale(application.applicationContext)

    private var lastKnownTodayIso: String = DateUtils.getTodayIso()

    private val _uiState = MutableStateFlow(
        buildUiState(
            state = repository.loadState(),
            activeTab = TabId.TODAY,
            selectedDateIso = lastKnownTodayIso,
            todayIso = lastKnownTodayIso
        )
    )
    val uiState: StateFlow<PlannerUiState> = _uiState.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateState: StateFlow<UpdateState> = _updateState.asStateFlow()

    private val _updateBannerDismissed = MutableStateFlow(false)
    val updateBannerDismissed: StateFlow<Boolean> = _updateBannerDismissed.asStateFlow()

    private val _badgeCelebrationQueue = MutableStateFlow<List<HabitBadgeId>>(emptyList())
    val badgeCelebrationQueue: StateFlow<List<HabitBadgeId>> = _badgeCelebrationQueue.asStateFlow()

    private val _reminderFeedback = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val reminderFeedback: SharedFlow<String> = _reminderFeedback.asSharedFlow()

    private val persistenceDispatcher = Dispatchers.IO.limitedParallelism(1)
    private var lastUndoSnapshot: PlannerState? = null

    private fun localizedContext(state: PlannerState = _uiState.value.planner): Context =
        getApplication<Application>().forAppLanguage(state.appLanguage)

    init {
        val initialPlanner = _uiState.value.planner
        ReminderNotificationHelper.syncAlarms(getApplication(), initialPlanner)
        ZenQuickWidgetProvider.refreshAllWidgets(getApplication(), initialPlanner)
        if (initialPlanner.autoCheckUpdates && effectiveGithubRepo(initialPlanner).isNotBlank()) {
            checkForUpdates(silent = true)
        }
        viewModelScope.launch {
            while (isActive) {
                delay(60_000L)
                syncCurrentDateIfNeeded()
            }
        }
        viewModelScope.launch {
            ReminderSyncBus.events.collect { event ->
                reloadFromDisk()
                if (event.unlockedBadges.isNotEmpty()) {
                    _badgeCelebrationQueue.update { it + event.unlockedBadges }
                }
                _reminderFeedback.tryEmit(event.message)
            }
        }
        viewModelScope.launch {
            UpdateInstallBus.events.collect { event ->
                when (event) {
                    is InstallEvent.NeedsConfirmation -> Unit
                    is InstallEvent.Succeeded -> {
                        _updateState.value = UpdateState.UpToDate(BuildConfig.VERSION_NAME)
                        _reminderFeedback.tryEmit(localizedContext().getString(R.string.upd_install_succeeded_toast))
                    }
                    is InstallEvent.Failed -> {
                        val currentRelease = when (val curr = _updateState.value) {
                            is UpdateState.ReadyToInstall -> curr.release
                            is UpdateState.NeedsInstallPermission -> curr.release
                            is UpdateState.Available -> curr.release
                            is UpdateState.Error -> curr.release
                            else -> null
                        }
                        _updateState.value = UpdateState.Error(event.userMessage, currentRelease)
                    }
                }
            }
        }
    }

    fun syncCurrentDateIfNeeded() {
        val actualToday = DateUtils.getTodayIso()
        val previousToday = lastKnownTodayIso
        if (actualToday == previousToday) return
        lastKnownTodayIso = actualToday

        _uiState.update { curr ->
            val nextSelected = if (curr.selectedDateIso == previousToday) actualToday else curr.selectedDateIso
            buildUiState(
                state = curr.planner,
                activeTab = curr.activeTab,
                selectedDateIso = nextSelected,
                todayIso = actualToday
            )
        }
        val latestPlanner = _uiState.value.planner
        viewModelScope.launch(persistenceDispatcher) {
            ReminderNotificationHelper.syncAlarms(getApplication(), latestPlanner)
            ZenQuickWidgetProvider.refreshAllWidgets(getApplication(), latestPlanner)
        }
    }

    fun reloadFromDisk() {
        val fresh = repository.loadState()
        val actualToday = DateUtils.getTodayIso()
        val previousToday = lastKnownTodayIso
        val dayChanged = actualToday != previousToday
        if (dayChanged) {
            lastKnownTodayIso = actualToday
        }
        _uiState.update { curr ->
            val nextSelected = if (dayChanged && curr.selectedDateIso == previousToday) {
                actualToday
            } else {
                curr.selectedDateIso
            }
            buildUiState(
                state = fresh,
                activeTab = curr.activeTab,
                selectedDateIso = nextSelected,
                todayIso = actualToday
            )
        }
        if (dayChanged) {
            viewModelScope.launch(persistenceDispatcher) {
                ReminderNotificationHelper.syncAlarms(getApplication(), fresh)
                ZenQuickWidgetProvider.refreshAllWidgets(getApplication(), fresh)
            }
        }
    }

    private fun effectiveGithubRepo(state: PlannerState = _uiState.value.planner): String {
        return state.githubRepo.trim().ifEmpty { BuildConfig.DEFAULT_GITHUB_REPO }
    }

    private fun uid(prefix: String): String = "$prefix-${UUID.randomUUID().toString().take(8)}"

    private fun buildUiState(
        state: PlannerState,
        activeTab: TabId,
        selectedDateIso: String,
        todayIso: String = DateUtils.getTodayIso()
    ): PlannerUiState {
        val normalizedModules = repository.normalizeModules(state.modules)
        val cleanState = state.copy(modules = normalizedModules)
        val resolvedTab = if (normalizedModules.any { it.id == activeTab && it.enabled }) {
            activeTab
        } else {
            normalizedModules.firstOrNull { it.enabled }?.id ?: TabId.TODAY
        }
        val effectiveLocale = cleanState.appLanguage.resolveLocale(systemLocale)
        val weekDays = DateUtils.getWeekDays(selectedDateIso, effectiveLocale)
        val dayIdx = DateUtils.getDayOfWeekIndex(selectedDateIso)
        val dayMetrics = weekDays.mapIndexed { idx, info -> computeDayMetrics(cleanState, info.iso, idx, weekDays) }
        val metrics = dayMetrics.getOrElse(dayIdx) { PlannerMetrics() }
        val currentDayLog = getDayLog(cleanState, selectedDateIso)
        return PlannerUiState(
            planner = cleanState,
            activeTab = resolvedTab,
            todayIso = todayIso,
            selectedDateIso = selectedDateIso,
            weekDays = weekDays,
            dayMetrics = dayMetrics,
            metrics = metrics,
            currentDayLog = currentDayLog
        )
    }

    private fun getDayLog(state: PlannerState, iso: String): DayLog {
        return state.dayLogs[iso] ?: DayLog()
    }

    private fun calcPct(done: Int, total: Int): Int {
        if (total <= 0) return 0
        return ((done.toDouble() / total.toDouble()) * 100.0).roundToInt()
    }

    private fun computeDayMetrics(
        state: PlannerState,
        iso: String,
        dayIdx: Int,
        weekDays: List<WeekDayInfo>
    ): PlannerMetrics {
        val log = getDayLog(state, iso)
        val enabledTabs = state.modules.filter { it.enabled }.map { it.id }.toSet()
        val dayTasks = state.tasks.filter { !it.carryover && it.dueDate == iso }
        val workTasks = dayTasks.filter { it.category == TaskCategory.WORK }
        val privateTasks = dayTasks.filter { it.category == TaskCategory.PRIVATE }

        val workPct = calcPct(workTasks.count { it.done }, workTasks.size)
        val privatePct = calcPct(privateTasks.count { it.done }, privateTasks.size)
        val tasksPct = calcPct(dayTasks.count { it.done }, dayTasks.size)
        val selfCarePct = calcPct(
            state.routineSteps.count { log.doneRoutineIds.contains(it.id) },
            state.routineSteps.size
        )
        val doneWorkouts = state.workouts.count { it.done }
        val fitnessPct = minOf(100, calcPct(doneWorkouts, state.weeklyWorkoutGoal))
        val schedulePct = calcPct(
            state.schedule.count { log.doneScheduleIds.contains(it.id) },
            state.schedule.size
        )
        val waterPct = minOf(100, calcPct(log.waterGlasses, state.waterGoal))
        val trackerPct = calcPct(
            state.trackerChecks.count { log.doneTrackerIds.contains(it.id) },
            state.trackerChecks.size
        )
        val habitsPct = calcPct(
            state.habits.count { HabitStreakEngine.effectiveDateSet(it, weekDays).contains(iso) },
            state.habits.size
        )

        val parts = mutableListOf<Pair<Int, Double>>()
        if (dayTasks.isNotEmpty()) parts.add(tasksPct to 0.35)
        if (state.schedule.isNotEmpty()) parts.add(schedulePct to 0.20)
        if (TabId.HABITS in enabledTabs && state.habits.isNotEmpty()) parts.add(habitsPct to 0.20)
        if (TabId.SELFCARE in enabledTabs && state.routineSteps.isNotEmpty()) parts.add(selfCarePct to 0.15)
        if (state.trackerChecks.isNotEmpty()) parts.add(trackerPct to 0.10)
        if (log.waterGlasses > 0 || parts.isEmpty()) parts.add(waterPct to 0.10)

        val totalW = parts.sumOf { it.second }
        val dailyPct = if (totalW > 0.0) {
            (parts.sumOf { it.first * it.second } / totalW).roundToInt()
        } else 0

        return PlannerMetrics(
            workPct = workPct,
            privatePct = privatePct,
            selfCarePct = selfCarePct,
            fitnessPct = fitnessPct,
            dailyPct = dailyPct,
            tasksPct = tasksPct,
            schedulePct = schedulePct,
            habitsPct = habitsPct,
            waterPct = waterPct
        )
    }

    private fun mutate(
        newTab: TabId? = null,
        newDateIso: String? = null,
        saveUndoSnapshot: Boolean = false,
        transform: (PlannerState) -> PlannerState
    ) {
        val actualToday = DateUtils.getTodayIso()
        val previousToday = lastKnownTodayIso
        val dayChanged = actualToday != previousToday
        if (dayChanged) {
            lastKnownTodayIso = actualToday
        }
        _uiState.update { current ->
            if (saveUndoSnapshot) {
                lastUndoSnapshot = current.planner
            }
            val updatedState = transform(current.planner)
            viewModelScope.launch(persistenceDispatcher) {
                repository.saveState(updatedState)
                ReminderNotificationHelper.syncAlarms(getApplication(), updatedState)
                ZenQuickWidgetProvider.refreshAllWidgets(getApplication(), updatedState)
            }
            val resolvedSelected = newDateIso ?: if (dayChanged && current.selectedDateIso == previousToday) {
                actualToday
            } else {
                current.selectedDateIso
            }
            buildUiState(
                state = updatedState,
                activeTab = newTab ?: current.activeTab,
                selectedDateIso = resolvedSelected,
                todayIso = actualToday
            )
        }
    }

    fun undoLastDelete(): Boolean {
        val snapshot = lastUndoSnapshot ?: return false
        lastUndoSnapshot = null
        mutate { snapshot }
        return true
    }

    private fun mutateCurrentDayLog(transform: (DayLog) -> DayLog) {
        val iso = _uiState.value.selectedDateIso
        mutate { state ->
            val current = getDayLog(state, iso)
            val next = transform(current)
            state.copy(dayLogs = state.dayLogs + (iso to next))
        }
    }

    // Navigation & Date
    fun setActiveTab(tab: TabId) {
        val actualToday = DateUtils.getTodayIso()
        val previousToday = lastKnownTodayIso
        val dayChanged = actualToday != previousToday
        if (dayChanged) {
            lastKnownTodayIso = actualToday
        }
        _uiState.update { curr ->
            val nextSelected = if (dayChanged && curr.selectedDateIso == previousToday) {
                actualToday
            } else {
                curr.selectedDateIso
            }
            buildUiState(curr.planner, tab, nextSelected, actualToday)
        }
    }

    fun setSelectedDateIso(iso: String) {
        mutate(newDateIso = iso) { it.copy(selectedDayIndex = DateUtils.getDayOfWeekIndex(iso)) }
    }

    fun goToToday() {
        val today = DateUtils.getTodayIso()
        lastKnownTodayIso = today
        mutate(newDateIso = today) { it.copy(selectedDayIndex = DateUtils.getDayOfWeekIndex(today)) }
    }

    fun shiftDay(deltaDays: Int) {
        val nextIso = DateUtils.addDays(_uiState.value.selectedDateIso, deltaDays)
        setSelectedDateIso(nextIso)
    }

    fun shiftWeek(deltaWeeks: Int) {
        val nextIso = DateUtils.addDays(_uiState.value.selectedDateIso, deltaWeeks * 7)
        setSelectedDateIso(nextIso)
    }

    fun setThemeMode(mode: ThemeMode) {
        mutate { it.copy(themeMode = mode) }
    }

    fun setAppLanguage(language: AppLanguage) {
        mutate { it.copy(appLanguage = language) }
    }

    fun setCurrencyCode(code: String) {
        val locale = _uiState.value.planner.appLanguage.resolveLocale(systemLocale)
        val resolved = AppCurrency.fromCodeOrDefault(code, locale).code
        mutate { it.copy(currencyCode = resolved) }
    }

    // Tasks
    fun toggleTask(id: String) {
        mutate { s -> s.copy(tasks = s.tasks.map { if (it.id == id) it.copy(done = !it.done) else it }) }
    }

    fun addTask(
        title: String,
        category: TaskCategory,
        priority: TaskPriority = TaskPriority.MEDIUM,
        dueDate: String = _uiState.value.selectedDateIso,
        reminderTime: String? = null
    ) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val cleanReminder = reminderTime?.trim()?.takeIf { ReminderNotificationHelper.parseHourMinute(it) != null }
        mutate { s ->
            s.copy(tasks = listOf(Task(uid("t"), clean, category, priority, false, dueDate, reminderTime = cleanReminder)) + s.tasks)
        }
    }

    fun updateTask(
        id: String,
        title: String? = null,
        priority: TaskPriority? = null,
        dueDate: String? = null,
        reminderTime: String? = null,
        clearReminder: Boolean = false
    ) {
        val cleanReminder = reminderTime?.trim()?.takeIf { ReminderNotificationHelper.parseHourMinute(it) != null }
        mutate { s ->
            s.copy(tasks = s.tasks.map {
                if (it.id == id) it.copy(
                    title = title?.trim()?.takeIf { t -> t.isNotEmpty() } ?: it.title,
                    priority = priority ?: it.priority,
                    dueDate = dueDate ?: it.dueDate,
                    reminderTime = if (clearReminder) null else (cleanReminder ?: it.reminderTime)
                ) else it
            })
        }
    }

    fun deleteTask(id: String) {
        mutate(saveUndoSnapshot = true) { s -> s.copy(tasks = s.tasks.filterNot { it.id == id }) }
    }

    fun cycleTaskPriority(id: String) {
        mutate { s ->
            s.copy(tasks = s.tasks.map {
                if (it.id == id) {
                    val nextPriority = when (it.priority) {
                        TaskPriority.LOW -> TaskPriority.MEDIUM
                        TaskPriority.MEDIUM -> TaskPriority.HIGH
                        TaskPriority.HIGH -> TaskPriority.LOW
                    }
                    it.copy(priority = nextPriority)
                } else it
            })
        }
    }

    fun moveCarryoverToToday(id: String) {
        val today = DateUtils.getTodayIso()
        mutate { s ->
            s.copy(tasks = s.tasks.map {
                if (it.id == id) it.copy(carryover = false, dueDate = today) else it
            })
        }
    }

    // Schedule
    fun toggleSchedule(id: String) {
        mutateCurrentDayLog { log ->
            val next = if (log.doneScheduleIds.contains(id)) log.doneScheduleIds - id else log.doneScheduleIds + id
            log.copy(doneScheduleIds = next)
        }
    }

    fun addSchedule(time: String, title: String, duration: String = "45 dk") {
        val clean = title.trim()
        if (clean.isEmpty()) return
        mutate { s ->
            val list = (s.schedule + ScheduleBlock(uid("s"), time, clean, duration)).sortedBy { it.time }
            s.copy(schedule = list)
        }
    }

    fun updateSchedule(id: String, time: String, title: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        mutate { s ->
            val list = s.schedule.map { if (it.id == id) it.copy(time = time, title = clean) else it }.sortedBy { it.time }
            s.copy(schedule = list)
        }
    }

    fun deleteSchedule(id: String) {
        mutate(saveUndoSnapshot = true) { s -> s.copy(schedule = s.schedule.filterNot { it.id == id }) }
    }

    // Trackers, Water & Mood
    fun toggleTrackerCheck(id: String) {
        mutateCurrentDayLog { log ->
            val next = if (log.doneTrackerIds.contains(id)) log.doneTrackerIds - id else log.doneTrackerIds + id
            log.copy(doneTrackerIds = next)
        }
    }

    fun addTrackerCheck(label: String) {
        val clean = label.trim()
        if (clean.isEmpty()) return
        mutate { s -> s.copy(trackerChecks = s.trackerChecks + TrackerCheck(uid("tr"), clean)) }
    }

    fun updateTrackerCheck(id: String, label: String) {
        val clean = label.trim()
        if (clean.isEmpty()) return
        mutate { s -> s.copy(trackerChecks = s.trackerChecks.map { if (it.id == id) it.copy(label = clean) else it }) }
    }

    fun deleteTrackerCheck(id: String) {
        mutate(saveUndoSnapshot = true) { s -> s.copy(trackerChecks = s.trackerChecks.filterNot { it.id == id }) }
    }

    fun changeWater(delta: Int) {
        mutateCurrentDayLog { log ->
            log.copy(waterGlasses = (log.waterGlasses + delta).coerceIn(0, 16))
        }
    }

    fun setMood(mood: MoodLevel) {
        mutateCurrentDayLog { log -> log.copy(mood = mood) }
    }

    // Calendar Events
    fun addEvent(
        date: String,
        title: String,
        category: EventCategory,
        reminderTime: String? = null
    ) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val cleanReminder = reminderTime?.trim()?.takeIf { it.isNotEmpty() }
        mutate { s ->
            val list = (s.events + CalendarEvent(uid("e"), date, clean, category, true, cleanReminder))
                .sortedWith(compareBy<CalendarEvent>({ it.date }, { it.reminderTime ?: "99:99" }))
            s.copy(events = list)
        }
    }

    fun updateEvent(
        id: String,
        title: String,
        category: EventCategory,
        date: String,
        reminderTime: String? = null,
        clearReminder: Boolean = false
    ) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        mutate { s ->
            val list = s.events.map {
                if (it.id == id) {
                    val nextReminder = if (clearReminder) {
                        null
                    } else {
                        reminderTime?.trim()?.takeIf { r -> r.isNotEmpty() } ?: it.reminderTime
                    }
                    it.copy(title = clean, category = category, date = date, reminderTime = nextReminder)
                } else {
                    it
                }
            }.sortedWith(compareBy<CalendarEvent>({ it.date }, { it.reminderTime ?: "99:99" }))
            s.copy(events = list)
        }
    }

    fun clearEventReminder(id: String) {
        val event = _uiState.value.planner.events.firstOrNull { it.id == id } ?: return
        updateEvent(
            id = id,
            title = event.title,
            category = event.category,
            date = event.date,
            clearReminder = true
        )
    }

    fun deleteEvent(id: String) {
        mutate(saveUndoSnapshot = true) { s -> s.copy(events = s.events.filterNot { it.id == id }) }
    }

    // Groceries
    fun toggleGrocery(id: String) {
        mutate { s -> s.copy(groceries = s.groceries.map { if (it.id == id) it.copy(done = !it.done) else it }) }
    }

    fun addGrocery(listId: GroceryListId, name: String, category: GroceryCategory) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        mutate { s ->
            s.copy(groceries = listOf(GroceryItem(uid("g"), listId, clean, category, false)) + s.groceries)
        }
    }

    fun updateGrocery(id: String, name: String, category: GroceryCategory) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        mutate { s ->
            s.copy(groceries = s.groceries.map { if (it.id == id) it.copy(name = clean, category = category) else it })
        }
    }

    fun deleteGrocery(id: String) {
        mutate(saveUndoSnapshot = true) { s -> s.copy(groceries = s.groceries.filterNot { it.id == id }) }
    }

    // Self Care Routine
    fun toggleRoutineStep(id: String) {
        val iso = _uiState.value.selectedDateIso
        val isToday = iso == DateUtils.getTodayIso()
        mutate { s ->
            val curr = getDayLog(s, iso)
            val exists = curr.doneRoutineIds.contains(id)
            val nextIds = if (exists) curr.doneRoutineIds - id else curr.doneRoutineIds + id
            s.copy(
                routineSteps = if (isToday) {
                    s.routineSteps.map { if (it.id == id) it.copy(done = !exists) else it }
                } else s.routineSteps,
                dayLogs = s.dayLogs + (iso to curr.copy(doneRoutineIds = nextIds))
            )
        }
    }

    fun addRoutineStep(period: RoutinePeriod, name: String, tag: RoutineTag, productNote: String?) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val note = productNote?.trim()?.takeIf { it.isNotEmpty() }
        mutate { s ->
            s.copy(routineSteps = s.routineSteps + RoutineStep(uid("r"), period, clean, tag, false, note))
        }
    }

    fun updateRoutineStep(id: String, name: String, tag: RoutineTag, productNote: String?) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val note = productNote?.trim()?.takeIf { it.isNotEmpty() }
        mutate { s ->
            s.copy(routineSteps = s.routineSteps.map {
                if (it.id == id) it.copy(name = clean, tag = tag, productNote = note) else it
            })
        }
    }

    fun deleteRoutineStep(id: String) {
        mutate(saveUndoSnapshot = true) { s -> s.copy(routineSteps = s.routineSteps.filterNot { it.id == id }) }
    }

    // Fitness
    fun toggleWorkout(id: String) {
        mutate { s -> s.copy(workouts = s.workouts.map { if (it.id == id) it.copy(done = !it.done) else it }) }
    }

    fun addWorkout(activity: String, type: WorkoutType, durationMin: Int) {
        val clean = activity.trim()
        if (clean.isEmpty()) return
        mutate { s ->
            s.copy(
                workouts = listOf(
                    WorkoutEntry(uid("w"), DateUtils.getTodayIso(), clean, type, durationMin.coerceIn(5, 240), true)
                ) + s.workouts
            )
        }
    }

    fun updateWorkout(id: String, activity: String, type: WorkoutType, durationMin: Int) {
        val clean = activity.trim()
        if (clean.isEmpty()) return
        mutate { s ->
            s.copy(workouts = s.workouts.map {
                if (it.id == id) it.copy(activity = clean, type = type, durationMin = durationMin.coerceIn(5, 240)) else it
            })
        }
    }

    fun deleteWorkout(id: String) {
        mutate(saveUndoSnapshot = true) { s -> s.copy(workouts = s.workouts.filterNot { it.id == id }) }
    }

    // Habits
    fun toggleHabitDay(habitId: String, dayIdx: Int) {
        val todayIso = DateUtils.getTodayIso()
        val weekDays = DateUtils.getWeekDays(todayIso)
        val targetIso = weekDays.getOrNull(dayIdx)?.iso ?: todayIso

        var newlyUnlocked: List<HabitBadgeId> = emptyList()

        mutate { s ->
            val updatedHabits = s.habits.map { h ->
                if (h.id == habitId) {
                    val dates = HabitStreakEngine.effectiveDateSet(h, weekDays).toMutableSet()
                    val nowChecked = if (dates.contains(targetIso)) {
                        dates.remove(targetIso)
                        false
                    } else {
                        dates.add(targetIso)
                        true
                    }
                    val syncedDays = weekDays.mapIndexed { idx, info ->
                        if (idx == dayIdx) nowChecked else dates.contains(info.iso)
                    }
                    val tempHabit = h.copy(
                        days = syncedDays,
                        completedDates = dates.sorted()
                    )
                    val stats = HabitStreakEngine.computeStats(tempHabit, todayIso, weekDays)
                    tempHabit.copy(bestStreak = maxOf(h.bestStreak, stats.bestStreak))
                } else h
            }

            val previouslyUnlocked = s.unlockedHabitBadges.toSet()
            val earnedNow = HabitStreakEngine.evaluateEarnedBadges(updatedHabits, todayIso)
            val freshBadges = earnedNow.filter { !previouslyUnlocked.contains(it.storageKey) }
            newlyUnlocked = freshBadges

            val mergedUnlocked = (s.unlockedHabitBadges + freshBadges.map { it.storageKey }).distinct()
            s.copy(
                habits = updatedHabits,
                unlockedHabitBadges = mergedUnlocked
            )
        }

        if (newlyUnlocked.isNotEmpty()) {
            _badgeCelebrationQueue.update { current -> current + newlyUnlocked }
        }
    }

    fun dismissCurrentBadgeCelebration() {
        _badgeCelebrationQueue.update { current ->
            if (current.isEmpty()) emptyList() else current.drop(1)
        }
    }

    fun previewBadgeCelebration(badge: HabitBadgeId) {
        _badgeCelebrationQueue.update { current ->
            if (current.contains(badge)) current else current + badge
        }
    }

    fun addHabit(name: String, reminderTime: String? = null) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val cleanReminder = reminderTime?.trim()?.takeIf { ReminderNotificationHelper.parseHourMinute(it) != null }
        mutate { s -> s.copy(habits = s.habits + HabitItem(uid("h"), clean, List(7) { false }, reminderTime = cleanReminder)) }
    }

    fun updateHabit(id: String, name: String, reminderTime: String? = null, clearReminder: Boolean = false) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val cleanReminder = reminderTime?.trim()?.takeIf { ReminderNotificationHelper.parseHourMinute(it) != null }
        mutate { s ->
            s.copy(habits = s.habits.map {
                if (it.id == id) it.copy(
                    name = clean,
                    reminderTime = if (clearReminder) null else (cleanReminder ?: it.reminderTime)
                ) else it
            })
        }
    }

    fun deleteHabit(id: String) {
        mutate(saveUndoSnapshot = true) { s -> s.copy(habits = s.habits.filterNot { it.id == id }) }
    }

    // Notes
    fun createNote(): String {
        val id = uid("n")
        mutate { s ->
            val ctx = localizedContext(s)
            s.copy(
                notes = listOf(
                    NotePage(
                        id,
                        ctx.getString(R.string.notes_untitled),
                        "",
                        NoteFontFamily.SANS,
                        ctx.getString(R.string.notes_just_now)
                    )
                ) + s.notes
            )
        }
        return id
    }

    fun updateNote(id: String, title: String? = null, content: String? = null, fontFamily: NoteFontFamily? = null) {
        mutate { s ->
            val justNow = localizedContext(s).getString(R.string.notes_just_now)
            s.copy(notes = s.notes.map {
                if (it.id == id) it.copy(
                    title = title ?: it.title,
                    content = content ?: it.content,
                    fontFamily = fontFamily ?: it.fontFamily,
                    updatedAt = justNow
                ) else it
            })
        }
    }

    fun deleteNote(id: String) {
        mutate(saveUndoSnapshot = true) { s -> s.copy(notes = s.notes.filterNot { it.id == id }) }
    }

    // Finance
    fun addExpense(title: String, amount: Double, category: ExpenseCategory, date: String) {
        val clean = title.trim()
        val amt = CurrencyUtils.roundCurrency(amount)
        if (clean.isEmpty() || amt <= 0.0) return
        mutate { s -> s.copy(expenses = listOf(ExpenseItem(uid("ex"), date, clean, category, amt)) + s.expenses) }
    }

    fun updateExpense(id: String, title: String, amount: Double, category: ExpenseCategory) {
        val clean = title.trim()
        val amt = CurrencyUtils.roundCurrency(amount)
        if (clean.isEmpty() || amt <= 0.0) return
        mutate { s ->
            s.copy(expenses = s.expenses.map {
                if (it.id == id) it.copy(title = clean, amount = amt, category = category) else it
            })
        }
    }

    fun deleteExpense(id: String) {
        mutate(saveUndoSnapshot = true) { s -> s.copy(expenses = s.expenses.filterNot { it.id == id }) }
    }

    fun addIncome(title: String, amount: Double, category: IncomeCategory, date: String) {
        val clean = title.trim()
        val amt = CurrencyUtils.roundCurrency(amount)
        if (clean.isEmpty() || amt <= 0.0) return
        mutate { s -> s.copy(incomes = listOf(IncomeItem(uid("inc"), date, clean, category, amt)) + s.incomes) }
    }

    fun updateIncome(id: String, title: String, amount: Double, category: IncomeCategory) {
        val clean = title.trim()
        val amt = CurrencyUtils.roundCurrency(amount)
        if (clean.isEmpty() || amt <= 0.0) return
        mutate { s ->
            s.copy(incomes = s.incomes.map {
                if (it.id == id) it.copy(title = clean, amount = amt, category = category) else it
            })
        }
    }

    fun deleteIncome(id: String) {
        mutate(saveUndoSnapshot = true) { s -> s.copy(incomes = s.incomes.filterNot { it.id == id }) }
    }

    fun toggleBill(id: String) {
        mutate { s -> s.copy(bills = s.bills.map { if (it.id == id) it.copy(paid = !it.paid) else it }) }
    }

    fun addBill(name: String, amount: Double, dueDay: Int) {
        val clean = name.trim()
        val amt = CurrencyUtils.roundCurrency(amount)
        if (clean.isEmpty() || amt <= 0.0) return
        mutate { s -> s.copy(bills = s.bills + BillItem(uid("b"), clean, amt, dueDay.coerceIn(1, 31), false)) }
    }

    fun updateBill(id: String, name: String, amount: Double, dueDay: Int) {
        val clean = name.trim()
        val amt = CurrencyUtils.roundCurrency(amount)
        if (clean.isEmpty() || amt <= 0.0) return
        mutate { s ->
            s.copy(bills = s.bills.map {
                if (it.id == id) it.copy(name = clean, amount = amt, dueDay = dueDay.coerceIn(1, 31)) else it
            })
        }
    }

    fun deleteBill(id: String) {
        mutate(saveUndoSnapshot = true) { s -> s.copy(bills = s.bills.filterNot { it.id == id }) }
    }

    fun setFinanceTargets(monthlyBudget: Double, monthlyIncome: Double) {
        mutate { s ->
            s.copy(
                monthlyBudget = maxOf(0.0, CurrencyUtils.roundCurrency(monthlyBudget)),
                monthlyIncome = maxOf(0.0, CurrencyUtils.roundCurrency(monthlyIncome))
            )
        }
    }

    // Modules, Goals & Settings
    fun toggleModuleEnabled(id: TabId) {
        if (id == TabId.TODAY) return
        val currentState = _uiState.value
        val currentModules = repository.normalizeModules(currentState.planner.modules)
        val target = currentModules.firstOrNull { it.id == id } ?: return
        if (target.enabled && currentModules.count { it.enabled } <= 1) return

        val nextModules = repository.normalizeModules(
            currentModules.map {
                if (it.id == id) {
                    val nextEnabled = !it.enabled
                    it.copy(
                        enabled = nextEnabled,
                        showInBottomBar = if (nextEnabled) it.showInBottomBar else false
                    )
                } else {
                    it
                }
            }
        )
        val fallbackTab = if (target.enabled && currentState.activeTab == id) {
            if (nextModules.any { it.id == TabId.TODAY && it.enabled }) {
                TabId.TODAY
            } else {
                nextModules.firstOrNull { it.enabled }?.id
            }
        } else {
            null
        }
        mutate(newTab = fallbackTab) { s ->
            val list = repository.normalizeModules(s.modules)
            val t = list.firstOrNull { it.id == id } ?: return@mutate s
            if (t.enabled && list.count { it.enabled } <= 1) return@mutate s
            repository.normalizeModules(
                list.map {
                    if (it.id == id) {
                        val nextEnabled = !it.enabled
                        it.copy(
                            enabled = nextEnabled,
                            showInBottomBar = if (nextEnabled) it.showInBottomBar else false
                        )
                    } else {
                        it
                    }
                }
            ).let { updated -> s.copy(modules = updated) }
        }
    }

    fun applyCoreModulesPreset() {
        mutate(newTab = TabId.TODAY) { s ->
            val updated = repository.normalizeModules(s.modules).map { mod ->
                val isCore = mod.id in SeedData.CORE_TABS
                mod.copy(enabled = isCore, showInBottomBar = isCore)
            }
            s.copy(modules = updated, coreModulesMigrated = true)
        }
    }

    fun enableAllModules() {
        mutate { s ->
            val updated = repository.normalizeModules(s.modules).map { mod ->
                mod.copy(enabled = true)
            }
            s.copy(modules = updated, coreModulesMigrated = true)
        }
    }

    fun setGoals(waterGoal: Int, weeklyWorkoutGoal: Int) {
        mutate { s ->
            s.copy(
                waterGoal = waterGoal.coerceIn(1, 16),
                weeklyWorkoutGoal = weeklyWorkoutGoal.coerceIn(1, 14)
            )
        }
    }

    fun setDaylightWindow(startMinutes: Int, endMinutes: Int) {
        val safeStart = startMinutes.coerceIn(240, 660)
        val safeEnd = endMinutes.coerceIn(safeStart + 240, 1380)
        mutate { s ->
            s.copy(
                dayStartMinutes = safeStart,
                dayEndMinutes = safeEnd
            )
        }
    }

    fun toggleFinanceCardOnToday() {
        mutate { s -> s.copy(showFinanceCardOnToday = !s.showFinanceCardOnToday) }
    }

    fun exportJsonString(): String = repository.exportJson(_uiState.value.planner)

    fun importJsonString(raw: String): Boolean {
        val parsed = repository.importJson(raw) ?: return false
        mutate(newDateIso = DateUtils.getTodayIso()) { parsed }
        return true
    }

    fun clearAllData() {
        val empty = SeedData.createEmptyState()
        mutate(newDateIso = DateUtils.getTodayIso()) { prev ->
            empty.copy(
                themeMode = prev.themeMode,
                modules = prev.modules,
                waterGoal = prev.waterGoal,
                weeklyWorkoutGoal = prev.weeklyWorkoutGoal,
                dayStartMinutes = prev.dayStartMinutes,
                dayEndMinutes = prev.dayEndMinutes,
                showFinanceCardOnToday = prev.showFinanceCardOnToday,
                githubRepo = prev.githubRepo,
                autoCheckUpdates = prev.autoCheckUpdates,
                remindersEnabled = prev.remindersEnabled,
                dailyTaskReminderTime = prev.dailyTaskReminderTime,
                dailyHabitReminderTime = prev.dailyHabitReminderTime,
                appLanguage = prev.appLanguage,
                currencyCode = prev.currencyCode,
                coreModulesMigrated = true
            )
        }
    }

    // Local Reminders & Push Simulation
    fun toggleRemindersEnabled() {
        mutate { s -> s.copy(remindersEnabled = !s.remindersEnabled) }
    }

    fun setDailyTaskReminderTime(time: String) {
        if (ReminderNotificationHelper.parseHourMinute(time) == null) return
        mutate { s -> s.copy(dailyTaskReminderTime = time) }
    }

    fun setDailyHabitReminderTime(time: String) {
        if (ReminderNotificationHelper.parseHourMinute(time) == null) return
        mutate { s -> s.copy(dailyHabitReminderTime = time) }
    }

    fun clearTaskReminder(id: String) {
        updateTask(id = id, clearReminder = true)
    }

    fun clearHabitReminder(id: String) {
        val habit = _uiState.value.planner.habits.firstOrNull { it.id == id } ?: return
        updateHabit(id = id, name = habit.name, clearReminder = true)
    }

    fun resyncAlarmsNow() {
        val currentState = _uiState.value.planner
        viewModelScope.launch(persistenceDispatcher) {
            ReminderNotificationHelper.syncAlarms(getApplication(), currentState)
        }
    }

    // GitHub Releases Auto-Update
    fun setGithubRepo(raw: String): Boolean {
        if (raw.isBlank()) {
            mutate { s -> s.copy(githubRepo = "") }
            _updateState.value = UpdateState.Idle
            return true
        }
        val valid = AppUpdateManager.validateRepoSlug(raw) ?: return false
        mutate { s -> s.copy(githubRepo = valid) }
        _updateState.value = UpdateState.Idle
        _updateBannerDismissed.value = false
        return true
    }

    fun toggleAutoCheckUpdates() {
        mutate { s -> s.copy(autoCheckUpdates = !s.autoCheckUpdates) }
    }

    fun dismissUpdateBanner() {
        _updateBannerDismissed.value = true
    }

    fun checkForUpdates(silent: Boolean = false) {
        val repo = effectiveGithubRepo()
        if (repo.isEmpty()) {
            if (!silent) _updateState.value = UpdateState.NotConfigured
            return
        }
        if (_updateState.value is UpdateState.Checking || _updateState.value is UpdateState.Downloading) return

        viewModelScope.launch {
            if (!silent) {
                _updateState.value = UpdateState.Checking
            }
            val result = AppUpdateManager.checkLatestRelease(localizedContext(), repo, BuildConfig.VERSION_NAME)
            if (silent) {
                if (result is UpdateState.Available) {
                    _updateBannerDismissed.value = false
                    _updateState.value = result
                }
            } else {
                if (result is UpdateState.Available) {
                    _updateBannerDismissed.value = false
                }
                _updateState.value = result
            }
        }
    }

    fun downloadAndInstallUpdate(context: Context) {
        val release = when (val curr = _updateState.value) {
            is UpdateState.Available -> curr.release
            is UpdateState.ReadyToInstall -> curr.release
            is UpdateState.NeedsInstallPermission -> curr.release
            is UpdateState.Error -> curr.release ?: return
            else -> return
        }
        viewModelScope.launch {
            _updateState.value = UpdateState.Downloading(release, 0f, 0L, release.apkSizeBytes)
            val result = AppUpdateManager.downloadApk(
                context = localizedContext(),
                release = release
            ) { pct, downloaded, total ->
                _updateState.value = UpdateState.Downloading(release, pct, downloaded, total)
            }
            result.fold(
                onSuccess = { file ->
                    launchVerifiedInstall(context, release, file)
                },
                onFailure = { err ->
                    _updateState.value = UpdateState.Error(
                        err.message ?: localizedContext().getString(R.string.upd_download_failed),
                        release
                    )
                }
            )
        }
    }

    fun installDownloadedUpdate(context: Context) {
        val (release, file) = when (val curr = _updateState.value) {
            is UpdateState.ReadyToInstall -> curr.release to curr.apkFile
            is UpdateState.NeedsInstallPermission -> curr.release to curr.apkFile
            else -> return
        }
        viewModelScope.launch {
            launchVerifiedInstall(context, release, file)
        }
    }

    private suspend fun launchVerifiedInstall(
        context: Context,
        release: com.example.update.ReleaseInfo,
        file: java.io.File
    ) {
        val lctx = localizedContext()
        when (val check = AppUpdateManager.verifyDownloadedApk(context.applicationContext, file)) {
            is ApkPrecheckResult.SignatureMismatch -> {
                _updateState.value = UpdateState.Error(
                    lctx.getString(R.string.upd_sig_mismatch, check.installedShort, check.apkShort),
                    release
                )
                return
            }
            is ApkPrecheckResult.VersionDowngrade -> {
                _updateState.value = UpdateState.Error(
                    lctx.getString(R.string.upd_version_downgrade, check.apkCode, check.installedCode),
                    release
                )
                return
            }
            is ApkPrecheckResult.PackageMismatch -> {
                _updateState.value = UpdateState.Error(
                    lctx.getString(R.string.upd_package_mismatch, check.apkPackage),
                    release
                )
                return
            }
            ApkPrecheckResult.Ok -> Unit
        }

        _updateState.value = UpdateState.ReadyToInstall(release, file)
        when (AppUpdateManager.launchApkInstaller(context, file)) {
            InstallLaunchResult.LAUNCHED -> {
                _updateState.value = UpdateState.ReadyToInstall(release, file)
            }
            InstallLaunchResult.NEEDS_PERMISSION -> {
                _updateState.value = UpdateState.NeedsInstallPermission(release, file)
                AppUpdateManager.openUnknownSourcesSettings(context)
            }
            InstallLaunchResult.FAILED -> {
                _updateState.value = UpdateState.Error(
                    lctx.getString(R.string.upd_installer_launch_failed),
                    release
                )
            }
        }
    }
}
