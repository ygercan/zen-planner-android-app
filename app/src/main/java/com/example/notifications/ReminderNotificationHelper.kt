package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.HabitBadgeId
import com.example.model.HabitStreakEngine
import com.example.model.PlannerState
import com.example.util.DateUtils
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.util.Calendar
import kotlin.math.abs

enum class ReminderTargetType {
    TASK,
    HABIT
}

data class SimulatedPushReminder(
    val id: String,
    val targetType: ReminderTargetType,
    val targetItemId: String?,
    val title: String,
    val subtitle: String,
    val timeLabel: String,
    val actionLabel: String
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
    const val CHANNEL_ID = "zen_planner_reminders"
    const val ACTION_FIRE_REMINDER = "com.example.action.FIRE_REMINDER"
    const val ACTION_QUICK_COMPLETE = "com.example.action.QUICK_COMPLETE"
    const val ACTION_SNOOZE = "com.example.action.SNOOZE_REMINDER"

    const val EXTRA_TARGET_TYPE = "extra_target_type"
    const val EXTRA_ITEM_ID = "extra_item_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

    private const val DAILY_TASK_ALARM_CODE = 10_001
    private const val DAILY_HABIT_ALARM_CODE = 10_002
    private const val SNOOZE_MINUTES = 15

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Görev & Alışkanlık Hatırlatıcıları",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Günlük görevler ve alışkanlık serileri için yerel hatırlatıcı bildirimler"
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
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

    fun computeNextTriggerMillis(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis + 10_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return target.timeInMillis
    }

    fun syncAlarms(context: Context, state: PlannerState) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        if (!state.remindersEnabled) {
            cancelAlarm(context, alarmManager, DAILY_TASK_ALARM_CODE)
            cancelAlarm(context, alarmManager, DAILY_HABIT_ALARM_CODE)
            state.tasks.forEach { cancelAlarm(context, alarmManager, requestCodeFor("task", it.id)) }
            state.habits.forEach { cancelAlarm(context, alarmManager, requestCodeFor("habit", it.id)) }
            return
        }

        // Daily task summary alarm
        parseHourMinute(state.dailyTaskReminderTime)?.let { (h, m) ->
            scheduleAlarm(
                context = context,
                alarmManager = alarmManager,
                requestCode = DAILY_TASK_ALARM_CODE,
                triggerAtMillis = computeNextTriggerMillis(h, m),
                targetType = ReminderTargetType.TASK,
                itemId = null,
                title = "Günlük Görev Hatırlatıcısı",
                body = "Bugünkü odak görevlerini kontrol etme zamanı."
            )
        } ?: cancelAlarm(context, alarmManager, DAILY_TASK_ALARM_CODE)

        // Daily habit streak protection alarm
        parseHourMinute(state.dailyHabitReminderTime)?.let { (h, m) ->
            scheduleAlarm(
                context = context,
                alarmManager = alarmManager,
                requestCode = DAILY_HABIT_ALARM_CODE,
                triggerAtMillis = computeNextTriggerMillis(h, m),
                targetType = ReminderTargetType.HABIT,
                itemId = null,
                title = "Alışkanlık Serini Koru!",
                body = "Gün bitmeden alışkanlıklarını işaretleyip serini sürdür."
            )
        } ?: cancelAlarm(context, alarmManager, DAILY_HABIT_ALARM_CODE)

        // Individual task reminders
        state.tasks.forEach { task ->
            val code = requestCodeFor("task", task.id)
            val parsed = if (!task.done) parseHourMinute(task.reminderTime) else null
            if (parsed != null) {
                scheduleAlarm(
                    context = context,
                    alarmManager = alarmManager,
                    requestCode = code,
                    triggerAtMillis = computeNextTriggerMillis(parsed.first, parsed.second),
                    targetType = ReminderTargetType.TASK,
                    itemId = task.id,
                    title = "Görev Hatırlatıcısı • ${task.reminderTime}",
                    body = task.title
                )
            } else {
                cancelAlarm(context, alarmManager, code)
            }
        }

        // Individual habit reminders
        state.habits.forEach { habit ->
            val code = requestCodeFor("habit", habit.id)
            val parsed = parseHourMinute(habit.reminderTime)
            if (parsed != null) {
                scheduleAlarm(
                    context = context,
                    alarmManager = alarmManager,
                    requestCode = code,
                    triggerAtMillis = computeNextTriggerMillis(parsed.first, parsed.second),
                    targetType = ReminderTargetType.HABIT,
                    itemId = habit.id,
                    title = "Alışkanlık Hatırlatıcısı • ${habit.reminderTime}",
                    body = habit.name
                )
            } else {
                cancelAlarm(context, alarmManager, code)
            }
        }
    }

    fun scheduleSnooze(
        context: Context,
        targetType: ReminderTargetType,
        itemId: String?,
        title: String,
        body: String,
        minutes: Int = SNOOZE_MINUTES
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = System.currentTimeMillis() + minutes * 60_000L
        val code = requestCodeFor("snooze_${targetType.name}", itemId ?: title)
        scheduleAlarm(
            context = context,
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
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        } catch (_: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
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
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPending)

        if (!itemId.isNullOrBlank()) {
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
            val actionText = if (targetType == ReminderTargetType.TASK) "Tamamla" else "Bugünü İşaretle"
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
        builder.addAction(0, "15 dk Ertele", snoozePending)

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun buildSimulatedPush(
        state: PlannerState,
        targetType: ReminderTargetType,
        specificItemId: String? = null
    ): SimulatedPushReminder {
        val todayIso = DateUtils.getTodayIso()
        val weekDays = DateUtils.getWeekDays(todayIso)
        return when (targetType) {
            ReminderTargetType.TASK -> {
                val task = if (specificItemId != null) {
                    state.tasks.firstOrNull { it.id == specificItemId }
                } else {
                    state.tasks.firstOrNull { !it.done && it.dueDate == todayIso }
                        ?: state.tasks.firstOrNull { !it.done }
                }
                if (task != null) {
                    SimulatedPushReminder(
                        id = "sim_task_${task.id}_${System.currentTimeMillis()}",
                        targetType = ReminderTargetType.TASK,
                        targetItemId = task.id,
                        title = task.title,
                        subtitle = "Görev Hatırlatıcısı • ${task.priority.label} öncelik",
                        timeLabel = task.reminderTime ?: state.dailyTaskReminderTime,
                        actionLabel = "Tamamla"
                    )
                } else {
                    SimulatedPushReminder(
                        id = "sim_task_empty_${System.currentTimeMillis()}",
                        targetType = ReminderTargetType.TASK,
                        targetItemId = null,
                        title = "Tüm görevler tamamlandı!",
                        subtitle = "Harika gidiyorsun — yeni görev eklemek için dokun.",
                        timeLabel = state.dailyTaskReminderTime,
                        actionLabel = "Tamam"
                    )
                }
            }
            ReminderTargetType.HABIT -> {
                val habit = if (specificItemId != null) {
                    state.habits.firstOrNull { it.id == specificItemId }
                } else {
                    state.habits.firstOrNull { h ->
                        !HabitStreakEngine.effectiveDateSet(h, weekDays).contains(todayIso)
                    } ?: state.habits.firstOrNull()
                }
                if (habit != null) {
                    val stats = HabitStreakEngine.computeStats(habit, todayIso, weekDays)
                    val streakMsg = if (stats.currentStreak > 0) {
                        "${stats.currentStreak} günlük serini korumak için işaretle"
                    } else {
                        "Yeni bir seri başlatmak için harika zaman"
                    }
                    SimulatedPushReminder(
                        id = "sim_habit_${habit.id}_${System.currentTimeMillis()}",
                        targetType = ReminderTargetType.HABIT,
                        targetItemId = habit.id,
                        title = habit.name,
                        subtitle = streakMsg,
                        timeLabel = habit.reminderTime ?: state.dailyHabitReminderTime,
                        actionLabel = "İşaretle"
                    )
                } else {
                    SimulatedPushReminder(
                        id = "sim_habit_empty_${System.currentTimeMillis()}",
                        targetType = ReminderTargetType.HABIT,
                        targetItemId = null,
                        title = "Alışkanlık Zamanı",
                        subtitle = "Günlük ritmini korumak için bir alışkanlık ekle.",
                        timeLabel = state.dailyHabitReminderTime,
                        actionLabel = "Tamam"
                    )
                }
            }
        }
    }

    fun requestCodeFor(prefix: String, id: String): Int {
        return 20_000 + (abs("$prefix:$id".hashCode()) % 60_000)
    }
}
