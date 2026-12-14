package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.data.PlannerRepository
import com.example.model.HabitStreakEngine
import com.example.util.DateUtils
import com.example.widget.ZenQuickWidgetProvider

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val targetTypeName = intent.getStringExtra(ReminderNotificationHelper.EXTRA_TARGET_TYPE)
        val targetType = runCatching { ReminderTargetType.valueOf(targetTypeName.orEmpty()) }
            .getOrDefault(ReminderTargetType.TASK)
        val itemId = intent.getStringExtra(ReminderNotificationHelper.EXTRA_ITEM_ID)
        val notificationId = intent.getIntExtra(ReminderNotificationHelper.EXTRA_NOTIFICATION_ID, 10_001)

        when (action) {
            ReminderNotificationHelper.ACTION_FIRE_REMINDER -> {
                val repo = PlannerRepository(context.applicationContext)
                val state = repo.loadState()
                if (!state.remindersEnabled) return

                val todayIso = DateUtils.getTodayIso()
                val weekDays = DateUtils.getWeekDays(todayIso)

                val resolved = if (itemId.isNullOrBlank()) {
                    ReminderNotificationHelper.buildSimulatedPush(state, targetType, null)
                } else {
                    val customTitle = intent.getStringExtra(ReminderNotificationHelper.EXTRA_TITLE)
                        ?: if (targetType == ReminderTargetType.TASK) "Görev Hatırlatıcısı" else "Alışkanlık Hatırlatıcısı"
                    val customBody = intent.getStringExtra(ReminderNotificationHelper.EXTRA_BODY) ?: ""
                    // Skip firing if already completed
                    val alreadyDone = when (targetType) {
                        ReminderTargetType.TASK -> state.tasks.firstOrNull { it.id == itemId }?.done == true
                        ReminderTargetType.HABIT -> state.habits.firstOrNull { it.id == itemId }?.let {
                            HabitStreakEngine.effectiveDateSet(it, weekDays).contains(todayIso)
                        } == true
                    }
                    if (alreadyDone) return
                    SimulatedPushReminder(
                        id = "alarm_$notificationId",
                        targetType = targetType,
                        targetItemId = itemId,
                        title = customTitle,
                        subtitle = customBody,
                        timeLabel = "",
                        actionLabel = if (targetType == ReminderTargetType.TASK) "Tamamla" else "İşaretle"
                    )
                }

                ReminderNotificationHelper.showSystemNotification(
                    context = context,
                    notificationId = notificationId,
                    targetType = targetType,
                    itemId = resolved.targetItemId,
                    title = if (itemId.isNullOrBlank()) resolved.subtitle else resolved.title,
                    body = if (itemId.isNullOrBlank()) resolved.title else resolved.subtitle
                )

                // Re-schedule next day's cycle
                ReminderNotificationHelper.syncAlarms(context.applicationContext, state)
            }

            ReminderNotificationHelper.ACTION_QUICK_COMPLETE -> {
                if (itemId.isNullOrBlank()) return
                val repo = PlannerRepository(context.applicationContext)
                val state = repo.loadState()
                val todayIso = DateUtils.getTodayIso()
                val weekDays = DateUtils.getWeekDays(todayIso)
                val todayIdx = DateUtils.getDayOfWeekIndex(todayIso)

                when (targetType) {
                    ReminderTargetType.TASK -> {
                        val updatedTasks = state.tasks.map { t ->
                            if (t.id == itemId) t.copy(done = true) else t
                        }
                        val updatedState = state.copy(tasks = updatedTasks)
                        repo.saveState(updatedState)
                        ReminderNotificationHelper.syncAlarms(context.applicationContext, updatedState)
                        ZenQuickWidgetProvider.refreshAllWidgets(context.applicationContext, updatedState)
                        ReminderSyncBus.emit(ReminderSyncEvent("Görev bildirimden tamamlandı ✓"))
                    }
                    ReminderTargetType.HABIT -> {
                        val updatedHabits = state.habits.map { h ->
                            if (h.id == itemId) {
                                val dates = HabitStreakEngine.effectiveDateSet(h, weekDays).toMutableSet()
                                dates.add(todayIso)
                                val syncedDays = weekDays.mapIndexed { idx, info ->
                                    if (idx == todayIdx) true else dates.contains(info.iso)
                                }
                                val temp = h.copy(days = syncedDays, completedDates = dates.sorted())
                                val stats = HabitStreakEngine.computeStats(temp, todayIso, weekDays)
                                temp.copy(bestStreak = maxOf(h.bestStreak, stats.bestStreak))
                            } else h
                        }
                        val prevUnlocked = state.unlockedHabitBadges.toSet()
                        val earnedNow = HabitStreakEngine.evaluateEarnedBadges(updatedHabits, todayIso)
                        val freshBadges = earnedNow.filter { !prevUnlocked.contains(it.storageKey) }
                        val updatedState = state.copy(
                            habits = updatedHabits,
                            unlockedHabitBadges = (state.unlockedHabitBadges + freshBadges.map { it.storageKey }).distinct()
                        )
                        repo.saveState(updatedState)
                        ReminderNotificationHelper.syncAlarms(context.applicationContext, updatedState)
                        ZenQuickWidgetProvider.refreshAllWidgets(context.applicationContext, updatedState)
                        ReminderSyncBus.emit(
                            ReminderSyncEvent(
                                message = "Alışkanlık bildirimden işaretlendi ✓",
                                unlockedBadges = freshBadges
                            )
                        )
                    }
                }

                NotificationManagerCompat.from(context).cancel(notificationId)
            }

            ReminderNotificationHelper.ACTION_SNOOZE -> {
                val title = intent.getStringExtra(ReminderNotificationHelper.EXTRA_TITLE) ?: "Zen Hatırlatıcı"
                val body = intent.getStringExtra(ReminderNotificationHelper.EXTRA_BODY) ?: ""
                ReminderNotificationHelper.scheduleSnooze(
                    context = context.applicationContext,
                    targetType = targetType,
                    itemId = itemId,
                    title = title,
                    body = body,
                    minutes = 15
                )
                NotificationManagerCompat.from(context).cancel(notificationId)
                ReminderSyncBus.emit(ReminderSyncEvent("Hatırlatıcı 15 dk ertelendi"))
            }
        }
    }
}
