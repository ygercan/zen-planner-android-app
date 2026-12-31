package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.HabitBadgeId
import com.example.model.HabitStreakEngine
import com.example.model.PlannerState
import com.example.util.DateUtils
import com.example.util.forAppLanguage
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.util.Calendar
import kotlin.math.abs

enum class ReminderTargetType {
    TASK,
    HABIT,
    EVENT
}

data class ReminderPayload(
    val targetType: ReminderTargetType,
    val targetItemId: String?,
    val title: String,
    val body: String
)

data class ScheduledReminderInfo(
    val id: String,
    val targetType: ReminderTargetType,
    val itemId: String?,
    val title: String,
    val timeText: String,
    val triggerAtMillis: Long,
    val isDailySummary: Boolean
)

data class ReminderSyncEvent(
    val message: String,
    val unlockedBadges: List<HabitBadgeId> = emptyList()
)

object ReminderSyncBus {
    private val _events = MutableSharedFlow<ReminderSyncEvent>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    fun emit(event: ReminderSyncEvent) {
        _events.tryEmit(event)
    }
}

object ReminderNotificationHelper {
    const val CHANNEL_ID = "zen_planner_reminders_v2"
    const val ACTION_FIRE_REMINDER = "com.example.action.FIRE_REMINDER"
    const val ACTION_QUICK_COMPLETE = "com.example.action.QUICK_COMPLETE"
    const val ACTION_SNOOZE = "com.example.action.SNOOZE_REMINDER"

    const val EXTRA_TARGET_TYPE = "extra_target_type"
    const val EXTRA_ITEM_ID = "extra_item_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

    private const val PREFS_ALARMS = "zen_planner_alarm_registry"
    private const val KEY_ACTIVE_CODES = "active_alarm_request_codes"
    private const val DAILY_TASK_ALARM_CODE = 10_001
    private const val DAILY_HABIT_ALARM_CODE = 10_002
    private const val SNOOZE_MINUTES = 15

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_desc)
                enableVibration(true)
                enableLights(true)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun openNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    fun formatHourMinute(hour: Int, minute: Int): String {
        return "%02d:%02d".format(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
    }

    fun parseHourMinute(raw: String?): Pair<Int, Int>? {
        val clean = raw?.trim() ?: return null
        val parts = clean.split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val min = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || min !in 0..59) return null
        return hour to min
    }

    fun computeNextDailyTriggerMillis(
        hour: Int,
        minute: Int,
        skipToday: Boolean = false,
        nowMillis: Long = System.currentTimeMillis(),
        minLeadMillis: Long = 2_000L
    ): Long {
        val target = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (skipToday || timeInMillis <= nowMillis + minLeadMillis) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return target.timeInMillis
    }

    fun computeTaskTriggerMillis(
        dueDateIso: String,
        carryover: Boolean,
        hour: Int,
        minute: Int,
        nowMillis: Long = System.currentTimeMillis(),
        minLeadMillis: Long = 2_000L
    ): Long {
        if (!carryover) {
            val parts = dueDateIso.split("-")
            if (parts.size == 3) {
                val y = parts[0].toIntOrNull()
                val m = parts[1].toIntOrNull()
                val d = parts[2].toIntOrNull()
                if (y != null && m != null && d != null) {
                    val dueCal = Calendar.getInstance().apply {
                        set(Calendar.YEAR, y)
                        set(Calendar.MONTH, m - 1)
                        set(Calendar.DAY_OF_MONTH, d)
                        set(Calendar.HOUR_OF_DAY, hour)
                        set(Calendar.MINUTE, minute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    if (dueCal.timeInMillis > nowMillis + minLeadMillis) {
                        return dueCal.timeInMillis
                    }
                }
            }
        }
        return computeNextDailyTriggerMillis(hour, minute, skipToday = false, nowMillis = nowMillis, minLeadMillis = minLeadMillis)
    }

    fun computeEventTriggerMillis(
        dateIso: String,
        hour: Int,
        minute: Int,
        nowMillis: Long = System.currentTimeMillis(),
        minLeadMillis: Long = 2_000L
    ): Long? {
        val parts = dateIso.split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m - 1)
            set(Calendar.DAY_OF_MONTH, d)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return if (cal.timeInMillis > nowMillis + minLeadMillis) cal.timeInMillis else null
    }

    fun formatRemainingTime(
        context: Context,
        triggerAtMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val diff = triggerAtMillis - nowMillis
        if (diff <= 0L) return context.getString(R.string.notif_now)
        val totalMinutes = ((diff + 59_999L) / 60_000L).toInt()
        if (totalMinutes <= 1) return context.getString(R.string.notif_in_1m)
        if (totalMinutes < 60) return context.getString(R.string.notif_in_m, totalMinutes)

        val hours = totalMinutes / 60
        val remMins = totalMinutes % 60
        if (hours < 24) {
            return if (remMins == 0) {
                context.getString(R.string.notif_in_h, hours)
            } else {
                context.getString(R.string.notif_in_hm, hours, remMins)
            }
        }

        val targetCal = Calendar.getInstance().apply { timeInMillis = triggerAtMillis }
        val tomorrowCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, 1)
        }
        val timeLabel = formatHourMinute(
            targetCal.get(Calendar.HOUR_OF_DAY),
            targetCal.get(Calendar.MINUTE)
        )
        if (targetCal.get(Calendar.YEAR) == tomorrowCal.get(Calendar.YEAR) &&
            targetCal.get(Calendar.DAY_OF_YEAR) == tomorrowCal.get(Calendar.DAY_OF_YEAR)
        ) {
            return context.getString(R.string.notif_tomorrow, timeLabel)
        }

        val days = (diff / 86_400_000L).toInt().coerceAtLeast(1)
        return context.getString(R.string.notif_in_days, days, timeLabel)
    }

    fun getUpcomingScheduledReminders(
        context: Context,
        state: PlannerState,
        nowMillis: Long = System.currentTimeMillis()
    ): List<ScheduledReminderInfo> {
        if (!state.remindersEnabled) return emptyList()
        val lctx = context.forAppLanguage(state.appLanguage)
        val todayIso = DateUtils.getTodayIso()
        val weekDays = DateUtils.getWeekDays(todayIso)
        val result = mutableListOf<ScheduledReminderInfo>()

        parseHourMinute(state.dailyTaskReminderTime)?.let { (h, m) ->
            val trigger = computeNextDailyTriggerMillis(h, m, skipToday = false, nowMillis = nowMillis)
            result.add(
                ScheduledReminderInfo(
                    id = "daily_task",
                    targetType = ReminderTargetType.TASK,
                    itemId = null,
                    title = lctx.getString(R.string.notif_daily_task_title),
                    timeText = state.dailyTaskReminderTime,
                    triggerAtMillis = trigger,
                    isDailySummary = true
                )
            )
        }

        parseHourMinute(state.dailyHabitReminderTime)?.let { (h, m) ->
            val allHabitsDoneToday = state.habits.isNotEmpty() && state.habits.all { habit ->
                HabitStreakEngine.effectiveDateSet(habit, weekDays).contains(todayIso)
            }
            val trigger = computeNextDailyTriggerMillis(h, m, skipToday = allHabitsDoneToday, nowMillis = nowMillis)
            result.add(
                ScheduledReminderInfo(
                    id = "daily_habit",
                    targetType = ReminderTargetType.HABIT,
                    itemId = null,
                    title = lctx.getString(R.string.notif_daily_habit_title),
                    timeText = state.dailyHabitReminderTime,
                    triggerAtMillis = trigger,
                    isDailySummary = true
                )
            )
        }

        state.tasks.forEach { task ->
            val parsed = if (!task.done) parseHourMinute(task.reminderTime) else null
            if (parsed != null) {
                val trigger = computeTaskTriggerMillis(
                    dueDateIso = task.dueDate,
                    carryover = task.carryover,
                    hour = parsed.first,
                    minute = parsed.second,
                    nowMillis = nowMillis
                )
                result.add(
                    ScheduledReminderInfo(
                        id = "task_${task.id}",
                        targetType = ReminderTargetType.TASK,
                        itemId = task.id,
                        title = task.title,
                        timeText = task.reminderTime.orEmpty(),
                        triggerAtMillis = trigger,
                        isDailySummary = false
                    )
                )
            }
        }

        state.habits.forEach { habit ->
            val parsed = parseHourMinute(habit.reminderTime)
            if (parsed != null) {
                val doneToday = HabitStreakEngine.effectiveDateSet(habit, weekDays).contains(todayIso)
                val trigger = computeNextDailyTriggerMillis(
                    hour = parsed.first,
                    minute = parsed.second,
                    skipToday = doneToday,
                    nowMillis = nowMillis
                )
                result.add(
                    ScheduledReminderInfo(
                        id = "habit_${habit.id}",
                        targetType = ReminderTargetType.HABIT,
                        itemId = habit.id,
                        title = habit.name,
                        timeText = habit.reminderTime.orEmpty(),
                        triggerAtMillis = trigger,
                        isDailySummary = false
                    )
                )
            }
        }

        state.events.forEach { event ->
            val parsed = parseHourMinute(event.reminderTime)
            if (parsed != null) {
                val trigger = computeEventTriggerMillis(
                    dateIso = event.date,
                    hour = parsed.first,
                    minute = parsed.second,
                    nowMillis = nowMillis
                )
                if (trigger != null) {
                    result.add(
                        ScheduledReminderInfo(
                            id = "event_${event.id}",
                            targetType = ReminderTargetType.EVENT,
                            itemId = event.id,
                            title = event.title,
                            timeText = event.reminderTime.orEmpty(),
                            triggerAtMillis = trigger,
                            isDailySummary = false
                        )
                    )
                }
            }
        }

        return result.sortedBy { it.triggerAtMillis }
    }

    fun syncAlarms(
        context: Context,
        state: PlannerState,
        minLeadMillis: Long = 2_000L
    ) {
        val appContext = context.applicationContext
        val lctx = appContext.forAppLanguage(state.appLanguage)
        ensureChannel(lctx)
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val prefs = appContext.getSharedPreferences(PREFS_ALARMS, Context.MODE_PRIVATE)
        val previousCodes = prefs.getStringSet(KEY_ACTIVE_CODES, emptySet())
            ?.mapNotNull { it.toIntOrNull() }
            ?.toSet()
            ?: emptySet()

        if (!state.remindersEnabled) {
            previousCodes.forEach { code -> cancelAlarm(appContext, alarmManager, code) }
            cancelAlarm(appContext, alarmManager, DAILY_TASK_ALARM_CODE)
            cancelAlarm(appContext, alarmManager, DAILY_HABIT_ALARM_CODE)
            prefs.edit().remove(KEY_ACTIVE_CODES).apply()
            return
        }

        val nowMillis = System.currentTimeMillis()
        val todayIso = DateUtils.getTodayIso()
        val weekDays = DateUtils.getWeekDays(todayIso)
        val activeCodes = mutableSetOf<Int>()

        // 1. Daily task summary alarm
        parseHourMinute(state.dailyTaskReminderTime)?.let { (h, m) ->
            activeCodes.add(DAILY_TASK_ALARM_CODE)
            scheduleAlarm(
                context = appContext,
                alarmManager = alarmManager,
                requestCode = DAILY_TASK_ALARM_CODE,
                triggerAtMillis = computeNextDailyTriggerMillis(h, m, skipToday = false, nowMillis = nowMillis, minLeadMillis = minLeadMillis),
                targetType = ReminderTargetType.TASK,
                itemId = null,
                title = lctx.getString(R.string.notif_daily_task_title),
                body = lctx.getString(R.string.notif_daily_task_fallback_body)
            )
        }

        // 2. Daily habit streak protection alarm
        parseHourMinute(state.dailyHabitReminderTime)?.let { (h, m) ->
            val allHabitsDoneToday = state.habits.isNotEmpty() && state.habits.all { habit ->
                HabitStreakEngine.effectiveDateSet(habit, weekDays).contains(todayIso)
            }
            activeCodes.add(DAILY_HABIT_ALARM_CODE)
            scheduleAlarm(
                context = appContext,
                alarmManager = alarmManager,
                requestCode = DAILY_HABIT_ALARM_CODE,
                triggerAtMillis = computeNextDailyTriggerMillis(h, m, skipToday = allHabitsDoneToday, nowMillis = nowMillis, minLeadMillis = minLeadMillis),
                targetType = ReminderTargetType.HABIT,
                itemId = null,
                title = lctx.getString(R.string.notif_daily_habit_title),
                body = lctx.getString(R.string.notif_daily_habit_fallback_body)
            )
        }

        // 3. Individual task reminders (respects dueDate + exact time)
        state.tasks.forEach { task ->
            val code = requestCodeFor("task", task.id)
            val parsed = if (!task.done) parseHourMinute(task.reminderTime) else null
            if (parsed != null) {
                activeCodes.add(code)
                scheduleAlarm(
                    context = appContext,
                    alarmManager = alarmManager,
                    requestCode = code,
                    triggerAtMillis = computeTaskTriggerMillis(
                        dueDateIso = task.dueDate,
                        carryover = task.carryover,
                        hour = parsed.first,
                        minute = parsed.second,
                        nowMillis = nowMillis,
                        minLeadMillis = minLeadMillis
                    ),
                    targetType = ReminderTargetType.TASK,
                    itemId = task.id,
                    title = lctx.getString(R.string.notif_task_title_at, task.reminderTime.orEmpty()),
                    body = task.title
                )
            }
        }

        // 4. Individual habit reminders (skips today if already checked off)
        state.habits.forEach { habit ->
            val code = requestCodeFor("habit", habit.id)
            val parsed = parseHourMinute(habit.reminderTime)
            if (parsed != null) {
                val doneToday = HabitStreakEngine.effectiveDateSet(habit, weekDays).contains(todayIso)
                activeCodes.add(code)
                scheduleAlarm(
                    context = appContext,
                    alarmManager = alarmManager,
                    requestCode = code,
                    triggerAtMillis = computeNextDailyTriggerMillis(
                        hour = parsed.first,
                        minute = parsed.second,
                        skipToday = doneToday,
                        nowMillis = nowMillis,
                        minLeadMillis = minLeadMillis
                    ),
                    targetType = ReminderTargetType.HABIT,
                    itemId = habit.id,
                    title = lctx.getString(R.string.notif_habit_title_at, habit.reminderTime.orEmpty()),
                    body = habit.name
                )
            }
        }

        // 5. Timed calendar event reminders (future dates/times only)
        state.events.forEach { event ->
            val parsed = parseHourMinute(event.reminderTime)
            if (parsed != null) {
                val trigger = computeEventTriggerMillis(
                    dateIso = event.date,
                    hour = parsed.first,
                    minute = parsed.second,
                    nowMillis = nowMillis,
                    minLeadMillis = minLeadMillis
                )
                if (trigger != null) {
                    val code = requestCodeFor("event", event.id)
                    activeCodes.add(code)
                    scheduleAlarm(
                        context = appContext,
                        alarmManager = alarmManager,
                        requestCode = code,
                        triggerAtMillis = trigger,
                        targetType = ReminderTargetType.EVENT,
                        itemId = event.id,
                        title = lctx.getString(R.string.notif_event_title_at, event.reminderTime.orEmpty()),
                        body = event.title
                    )
                }
            }
        }

        // Cancel any previously registered alarms that are no longer active (deleted or completed)
        (previousCodes - activeCodes).forEach { staleCode ->
            cancelAlarm(appContext, alarmManager, staleCode)
        }
        prefs.edit().putStringSet(KEY_ACTIVE_CODES, activeCodes.map { it.toString() }.toSet()).apply()
    }

    fun scheduleSnooze(
        context: Context,
        targetType: ReminderTargetType,
        itemId: String?,
        title: String,
        body: String,
        minutes: Int = SNOOZE_MINUTES
    ) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = System.currentTimeMillis() + minutes * 60_000L
        val code = requestCodeFor("snooze_${targetType.name}", itemId ?: title)
        scheduleAlarm(
            context = appContext,
            alarmManager = alarmManager,
            requestCode = code,
            triggerAtMillis = triggerAt,
            targetType = targetType,
            itemId = itemId,
            title = title,
            body = body
        )
    }

    private fun scheduleAlarm(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        triggerAtMillis: Long,
        targetType: ReminderTargetType,
        itemId: String?,
        title: String,
        body: String
    ) {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_FIRE_REMINDER
            putExtra(EXTRA_TARGET_TYPE, targetType.name)
            putExtra(EXTRA_ITEM_ID, itemId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_NOTIFICATION_ID, requestCode)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (canScheduleExactAlarms(context)) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    private fun cancelAlarm(context: Context, alarmManager: AlarmManager, requestCode: Int) {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_FIRE_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    fun buildDailyNotificationPayload(
        context: Context,
        state: PlannerState,
        targetType: ReminderTargetType
    ): ReminderPayload? {
        val todayIso = DateUtils.getTodayIso()
        val weekDays = DateUtils.getWeekDays(todayIso)
        return when (targetType) {
            ReminderTargetType.TASK -> {
                val pendingToday = state.tasks.filter { !it.done && !it.carryover && it.dueDate == todayIso }
                val pendingAny = state.tasks.filter { !it.done }
                val focusList = pendingToday.ifEmpty { pendingAny }
                val topTask = focusList.firstOrNull()
                if (topTask != null) {
                    val countLabel = if (focusList.size == 1) {
                        context.getString(R.string.notif_pending_task_one)
                    } else {
                        context.getString(R.string.notif_pending_task_many, focusList.size)
                    }
                    ReminderPayload(
                        targetType = ReminderTargetType.TASK,
                        targetItemId = topTask.id,
                        title = context.getString(R.string.notif_daily_task_active_title, countLabel),
                        body = topTask.title
                    )
                } else {
                    ReminderPayload(
                        targetType = ReminderTargetType.TASK,
                        targetItemId = null,
                        title = context.getString(R.string.notif_daily_check_empty_title),
                        body = context.getString(R.string.notif_daily_check_empty_body)
                    )
                }
            }
            ReminderTargetType.HABIT -> {
                val pendingHabits = state.habits.filter { h ->
                    !HabitStreakEngine.effectiveDateSet(h, weekDays).contains(todayIso)
                }
                val topHabit = pendingHabits.firstOrNull()
                if (topHabit != null) {
                    val stats = HabitStreakEngine.computeStats(topHabit, todayIso, weekDays)
                    val detail = if (stats.currentStreak > 0) {
                        context.getString(R.string.notif_habit_streak_cta, topHabit.name, stats.currentStreak)
                    } else {
                        topHabit.name
                    }
                    val countLabel = if (pendingHabits.size == 1) {
                        context.getString(R.string.notif_pending_habit_one)
                    } else {
                        context.getString(R.string.notif_pending_habit_many, pendingHabits.size)
                    }
                    ReminderPayload(
                        targetType = ReminderTargetType.HABIT,
                        targetItemId = topHabit.id,
                        title = context.getString(R.string.notif_daily_habit_active_title, countLabel),
                        body = detail
                    )
                } else if (state.habits.isEmpty()) {
                    ReminderPayload(
                        targetType = ReminderTargetType.HABIT,
                        targetItemId = null,
                        title = context.getString(R.string.notif_habit_empty_title),
                        body = context.getString(R.string.notif_habit_empty_body)
                    )
                } else {
                    // All habits are already completed for today — no unnecessary notification
                    null
                }
            }
            ReminderTargetType.EVENT -> null
        }
    }

    fun showSystemNotification(
        context: Context,
        notificationId: Int,
        targetType: ReminderTargetType,
        itemId: String?,
        title: String,
        body: String
    ): Boolean {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return false

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            notificationId + 50_000,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_zen_reminder)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)
            .setAutoCancel(true)
            .setContentIntent(openPending)

        if (!itemId.isNullOrBlank() && targetType != ReminderTargetType.EVENT) {
            val completeIntent = Intent(context, ReminderReceiver::class.java).apply {
                action = ACTION_QUICK_COMPLETE
                putExtra(EXTRA_TARGET_TYPE, targetType.name)
                putExtra(EXTRA_ITEM_ID, itemId)
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            }
            val completePending = PendingIntent.getBroadcast(
                context,
                notificationId + 100_000,
                completeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val actionText = if (targetType == ReminderTargetType.TASK) {
                context.getString(R.string.notif_action_complete)
            } else {
                context.getString(R.string.notif_action_mark_today)
            }
            builder.addAction(0, actionText, completePending)
        }

        val snoozeIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_SNOOZE
            putExtra(EXTRA_TARGET_TYPE, targetType.name)
            putExtra(EXTRA_ITEM_ID, itemId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        val snoozePending = PendingIntent.getBroadcast(
            context,
            notificationId + 200_000,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        builder.addAction(0, context.getString(R.string.notif_action_snooze), snoozePending)

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun requestCodeFor(prefix: String, id: String): Int {
        return 20_000 + (abs("$prefix:$id".hashCode()) % 60_000)
    }
}
