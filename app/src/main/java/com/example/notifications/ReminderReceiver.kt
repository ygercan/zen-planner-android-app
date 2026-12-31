package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.R
import com.example.data.PlannerRepository
import com.example.model.HabitStreakEngine
import com.example.util.DateUtils
import com.example.util.forAppLanguage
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
                val appContext = context.applicationContext
                val repo = PlannerRepository(appContext)
                val state = repo.loadState()
                if (!state.remindersEnabled) return
                val lctx = appContext.forAppLanguage(state.appLanguage)

                val todayIso = DateUtils.getTodayIso()
                val weekDays = DateUtils.getWeekDays(todayIso)

                val payload = if (itemId.isNullOrBlank()) {
                    ReminderNotificationHelper.buildDailyNotificationPayload(lctx, state, targetType)
                } else {
                    val customTitle = intent.getStringExtra(ReminderNotificationHelper.EXTRA_TITLE)
                        ?: when (targetType) {
                            ReminderTargetType.TASK -> lctx.getString(R.string.notif_daily_task_title)
                            ReminderTargetType.HABIT -> lctx.getString(R.string.notif_daily_habit_title)
                            ReminderTargetType.EVENT -> lctx.getString(R.string.notif_event_fallback_title)
                        }
                    val customBody = intent.getStringExtra(ReminderNotificationHelper.EXTRA_BODY) ?: ""

                    val alreadyDoneOrDeleted = when (targetType) {
                        ReminderTargetType.TASK -> {
                            val task = state.tasks.firstOrNull { it.id == itemId }
                            task == null || task.done
                        }
                        ReminderTargetType.HABIT -> {
                            val habit = state.habits.firstOrNull { it.id == itemId }
                            habit == null || HabitStreakEngine.effectiveDateSet(habit, weekDays).contains(todayIso)
                        }
                        ReminderTargetType.EVENT -> {
                            state.events.none { it.id == itemId }
                        }
                    }
                    if (alreadyDoneOrDeleted) null else ReminderPayload(
                        targetType = targetType,
                        targetItemId = itemId,
                        title = customTitle,
                        body = customBody
                    )
                }

                if (payload != null) {
                    ReminderNotificationHelper.showSystemNotification(
                        context = lctx,
                        notificationId = notificationId,
                        targetType = payload.targetType,
                        itemId = payload.targetItemId,
                        title = payload.title,
                        body = payload.body
                    )
                }

                // Re-schedule next day's exact alarm cycle with a 65s guard so it never double-fires in the same minute
                ReminderNotificationHelper.syncAlarms(appContext, state, minLeadMillis = 65_000L)
            }

            ReminderNotificationHelper.ACTION_QUICK_COMPLETE -> {
                if (itemId.isNullOrBlank()) return
                val appContext = context.applicationContext
                val repo = PlannerRepository(appContext)
                val state = repo.loadState()
                val lctx = appContext.forAppLanguage(state.appLanguage)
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
                        ReminderNotificationHelper.syncAlarms(appContext, updatedState)
                        ZenQuickWidgetProvider.refreshAllWidgets(appContext, updatedState)
                        ReminderSyncBus.emit(
                            ReminderSyncEvent(lctx.getString(R.string.notif_done_task_toast))
                        )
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
                        ReminderNotificationHelper.syncAlarms(appContext, updatedState)
                        ZenQuickWidgetProvider.refreshAllWidgets(appContext, updatedState)
                        ReminderSyncBus.emit(
                            ReminderSyncEvent(
                                message = lctx.getString(R.string.notif_done_habit_toast),
                                unlockedBadges = freshBadges
                            )
                        )
                    }
                    ReminderTargetType.EVENT -> Unit
                }

                NotificationManagerCompat.from(context).cancel(notificationId)
            }

            ReminderNotificationHelper.ACTION_SNOOZE -> {
                val appContext = context.applicationContext
                val state = PlannerRepository(appContext).loadState()
                val lctx = appContext.forAppLanguage(state.appLanguage)
                val title = intent.getStringExtra(ReminderNotificationHelper.EXTRA_TITLE)
                    ?: lctx.getString(R.string.notif_default_title)
                val body = intent.getStringExtra(ReminderNotificationHelper.EXTRA_BODY) ?: ""
                ReminderNotificationHelper.scheduleSnooze(
                    context = appContext,
                    targetType = targetType,
                    itemId = itemId,
                    title = title,
                    body = body,
                    minutes = 15
                )
                NotificationManagerCompat.from(context).cancel(notificationId)
                ReminderSyncBus.emit(ReminderSyncEvent(lctx.getString(R.string.notif_snoozed_toast)))
            }
        }
    }
}
