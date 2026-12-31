package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.PlannerRepository
import com.example.model.DayLog
import com.example.model.HabitStreakEngine
import com.example.model.PlannerState
import com.example.model.TabId
import com.example.model.TaskCategory
import com.example.notifications.ReminderNotificationHelper
import com.example.notifications.ReminderSyncBus
import com.example.notifications.ReminderSyncEvent
import com.example.util.DateUtils
import com.example.util.forAppLanguage
import com.example.util.resolveLocale
import com.example.util.systemPreferredLocale
import kotlin.math.roundToInt

class ZenQuickWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_ADD_WATER) {
            handleAddWater(context.applicationContext)
            return
        }
        super.onReceive(context, intent)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val appContext = context.applicationContext
        val state = PlannerRepository(appContext).loadState()
        val views = buildRemoteViews(appContext, state)
        appWidgetIds.forEach { widgetId ->
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    private fun handleAddWater(context: Context) {
        val repo = PlannerRepository(context)
        val state = repo.loadState()
        val todayIso = DateUtils.getTodayIso()
        val currentLog = state.dayLogs[todayIso] ?: DayLog()
        val nextGlasses = (currentLog.waterGlasses + 1).coerceIn(0, 20)
        val updatedLog = currentLog.copy(waterGlasses = nextGlasses)
        val updatedState = state.copy(
            waterGlasses = nextGlasses,
            dayLogs = state.dayLogs + (todayIso to updatedLog)
        )
        repo.saveState(updatedState)
        refreshAllWidgets(context, updatedState)
        val lctx = context.forAppLanguage(updatedState.appLanguage)
        ReminderSyncBus.emit(
            ReminderSyncEvent(
                lctx.getString(R.string.widget_water_updated_toast, nextGlasses, updatedState.waterGoal)
            )
        )
    }

    companion object {
        const val ACTION_ADD_WATER = "com.example.widget.ACTION_ADD_WATER"
        const val EXTRA_WIDGET_QUICK_ADD = "extra_widget_quick_add"

        const val QUICK_ADD_TASK = "TASK"
        const val QUICK_ADD_FINANCE = "FINANCE"
        const val QUICK_ADD_NOTE = "NOTE"
        const val QUICK_ADD_HABIT = "HABIT"

        private const val RC_OPEN_APP = 5000
        private const val RC_ADD_WATER = 5001
        private const val RC_QUICK_TASK = 5011
        private const val RC_QUICK_FINANCE = 5012
        private const val RC_QUICK_NOTE = 5013
        private const val RC_QUICK_HABIT = 5014

        fun refreshAllWidgets(context: Context, preloadedState: PlannerState? = null) {
            try {
                val appContext = context.applicationContext
                val manager = AppWidgetManager.getInstance(appContext)
                val component = ComponentName(appContext, ZenQuickWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                if (ids.isEmpty()) return

                val state = preloadedState ?: PlannerRepository(appContext).loadState()
                val views = buildRemoteViews(appContext, state)
                ids.forEach { id -> manager.updateAppWidget(id, views) }
            } catch (_: Exception) {
                // Ignore widget manager errors on unsupported launchers
            }
        }

        fun isPinSupported(context: Context): Boolean {
            return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                runCatching {
                    AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported
                }.getOrDefault(false)
        }

        fun requestPinWidget(context: Context): Boolean {
            if (!isPinSupported(context)) return false
            return try {
                val manager = AppWidgetManager.getInstance(context)
                val provider = ComponentName(context, ZenQuickWidgetProvider::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    manager.requestPinAppWidget(provider, null, null)
                } else {
                    false
                }
            } catch (_: Exception) {
                false
            }
        }

        private fun buildRemoteViews(context: Context, state: PlannerState): RemoteViews {
            val lctx = context.forAppLanguage(state.appLanguage)
            val effectiveLocale = state.appLanguage.resolveLocale(systemPreferredLocale(context))
            val views = RemoteViews(context.packageName, R.layout.widget_zen_quick)
            val todayIso = DateUtils.getTodayIso()
            val weekDays = DateUtils.getWeekDays(todayIso, effectiveLocale)
            val dayLog = state.dayLogs[todayIso] ?: DayLog()

            val todayTasks = state.tasks.filter { !it.carryover && it.dueDate == todayIso }
            val doneTasks = todayTasks.count { it.done }
            val totalTasks = todayTasks.size
            val dailyPct = computeTodayDailyPct(state, todayIso, weekDays, dayLog)

            val dateLabel = DateUtils.formatLongDate(todayIso, effectiveLocale)
            val nowMillis = System.currentTimeMillis()
            val nextRem = ReminderNotificationHelper.getUpcomingScheduledReminders(lctx, state, nowMillis)
                .firstOrNull { !it.isDailySummary && it.triggerAtMillis <= nowMillis + 86_400_000L }
            val summaryText = when {
                nextRem != null -> lctx.getString(R.string.widget_summary_next_reminder, nextRem.timeText, nextRem.title)
                totalTasks > 0 -> lctx.getString(R.string.widget_summary_with_tasks, doneTasks, totalTasks, dailyPct)
                dailyPct > 0 -> lctx.getString(R.string.widget_summary_balance, dailyPct)
                else -> lctx.getString(R.string.widget_default_summary)
            }

            views.setTextViewText(R.id.widget_date_text, dateLabel)
            views.setTextViewText(R.id.widget_summary_text, summaryText)
            views.setTextViewText(R.id.widget_water_text, "${dayLog.waterGlasses}/${state.waterGoal}")
            views.setTextViewText(R.id.widget_tile_task_label, lctx.getString(R.string.widget_tile_task))
            views.setTextViewText(R.id.widget_tile_expense_label, lctx.getString(R.string.widget_tile_expense))
            views.setTextViewText(R.id.widget_tile_note_label, lctx.getString(R.string.widget_tile_note))
            views.setTextViewText(R.id.widget_tile_habit_label, lctx.getString(R.string.widget_tile_habit))

            // Header opens Today screen cleanly
            views.setOnClickPendingIntent(
                R.id.widget_header_area,
                createOpenAppPendingIntent(context, null, RC_OPEN_APP)
            )

            // Interactive Water +1 broadcast (does not open app)
            val waterIntent = Intent(context, ZenQuickWidgetProvider::class.java).apply {
                action = ACTION_ADD_WATER
            }
            val waterPi = PendingIntent.getBroadcast(
                context,
                RC_ADD_WATER,
                waterIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_water_btn, waterPi)

            // 4 Direct Activity PendingIntents (no broadcast trampolines -> smooth Android 12+ transitions)
            views.setOnClickPendingIntent(
                R.id.widget_btn_task,
                createOpenAppPendingIntent(context, QUICK_ADD_TASK, RC_QUICK_TASK)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_expense,
                createOpenAppPendingIntent(context, QUICK_ADD_FINANCE, RC_QUICK_FINANCE)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_note,
                createOpenAppPendingIntent(context, QUICK_ADD_NOTE, RC_QUICK_NOTE)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_habit,
                createOpenAppPendingIntent(context, QUICK_ADD_HABIT, RC_QUICK_HABIT)
            )

            return views
        }

        private fun createOpenAppPendingIntent(
            context: Context,
            quickAddKind: String?,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                action = if (quickAddKind != null) {
                    "com.example.widget.QUICK_ADD_$quickAddKind"
                } else {
                    "com.example.widget.OPEN_HOME"
                }
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                if (quickAddKind != null) {
                    putExtra(EXTRA_WIDGET_QUICK_ADD, quickAddKind)
                }
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun calcPct(done: Int, total: Int): Int {
            if (total <= 0) return 0
            return ((done.toDouble() / total.toDouble()) * 100.0).roundToInt()
        }

        private fun computeTodayDailyPct(
            state: PlannerState,
            todayIso: String,
            weekDays: List<com.example.model.WeekDayInfo>,
            log: DayLog
        ): Int {
            val enabledTabs = state.modules.filter { it.enabled }.map { it.id }.toSet()
            val dayTasks = state.tasks.filter { !it.carryover && it.dueDate == todayIso }
            val tasksPct = calcPct(dayTasks.count { it.done }, dayTasks.size)
            val selfCarePct = calcPct(
                state.routineSteps.count { log.doneRoutineIds.contains(it.id) },
                state.routineSteps.size
            )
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
                state.habits.count { HabitStreakEngine.effectiveDateSet(it, weekDays).contains(todayIso) },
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
            return if (totalW > 0.0) {
                (parts.sumOf { it.first * it.second } / totalW).roundToInt()
            } else 0
        }
    }
}
