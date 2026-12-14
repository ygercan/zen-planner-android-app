package com.example.notifications

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.PlannerRepository
import com.example.widget.ZenQuickWidgetProvider

/**
 * Reschedules all exact/local reminder alarms and refreshes widgets after device reboot,
 * app update, clock/timezone changes, or exact-alarm permission changes.
 */
class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val supported = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED

        if (!supported) return

        val appContext = context.applicationContext
        val state = PlannerRepository(appContext).loadState()
        ReminderNotificationHelper.syncAlarms(appContext, state)
        ZenQuickWidgetProvider.refreshAllWidgets(appContext, state)
    }
}
