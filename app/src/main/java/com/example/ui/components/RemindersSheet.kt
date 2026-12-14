package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.notifications.ReminderNotificationHelper
import com.example.notifications.ReminderTargetType
import com.example.notifications.ScheduledReminderInfo
import com.example.ui.theme.ZenTheme
import com.example.viewmodel.PlannerUiState
import com.example.viewmodel.PlannerViewModel
import kotlinx.coroutines.delay
import java.util.Calendar

val REMINDER_TIME_PRESETS = listOf("09:00", "13:00", "18:00", "20:30", "21:30")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZenTimePickerDialog(
    initialTime: String?,
    title: String,
    accentColor: Color,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ZenTheme.colors
    val defaultPair = remember(initialTime) {
        ReminderNotificationHelper.parseHourMinute(initialTime) ?: run {
            val cal = Calendar.getInstance().apply { add(Calendar.MINUTE, 5) }
            cal.get(Calendar.HOUR_OF_DAY) to cal.get(Calendar.MINUTE)
        }
    }
    val timePickerState = rememberTimePickerState(
        initialHour = defaultPair.first,
        initialMinute = defaultPair.second,
        is24Hour = true
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.sheetSurface,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.inkPrimary
            )
        },
        text = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TimePicker(
                    state = timePickerState,
                    colors = TimePickerDefaults.colors(
                        selectorColor = accentColor,
                        clockDialSelectedContentColor = Color.White,
                        timeSelectorSelectedContainerColor = accentColor.copy(alpha = 0.2f),
                        timeSelectorSelectedContentColor = accentColor
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val formatted = ReminderNotificationHelper.formatHourMinute(
                        timePickerState.hour,
                        timePickerState.minute
                    )
                    onConfirm(formatted)
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.White),
                modifier = Modifier.testTag("time_picker_confirm_btn")
            ) {
                Text("Kaydet", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal", color = colors.inkMuted)
            }
        }
    )
}

@Composable
fun ReminderTimePickerRow(
    selectedTime: String?,
    accentColor: Color,
    onSelectTime: (String?) -> Unit
) {
    val colors = ZenTheme.colors
    var showCustomPicker by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Outlined.Alarm, null, tint = accentColor, modifier = Modifier.size(16.dp))
                Text(
                    text = "Hatırlatıcı Saati",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.inkMuted
                )
            }
            if (!selectedTime.isNullOrBlank()) {
                Text(
                    text = "Bildirim: $selectedTime",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = accentColor
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ZenPillButton(
                label = "Kapalı",
                selected = selectedTime == null,
                onClick = { onSelectTime(null) }
            )
            ZenPillButton(
                label = if (selectedTime != null && selectedTime !in REMINDER_TIME_PRESETS) "$selectedTime ✎" else "Saat Seç",
                selected = selectedTime != null && selectedTime !in REMINDER_TIME_PRESETS,
                onClick = { showCustomPicker = true },
                activeColor = accentColor,
                activeTextColor = Color.White
            )
            REMINDER_TIME_PRESETS.forEach { preset ->
                ZenPillButton(
                    label = preset,
                    selected = selectedTime == preset,
                    onClick = { onSelectTime(preset) },
                    activeColor = accentColor,
                    activeTextColor = Color.White
                )
            }
        }
    }

    if (showCustomPicker) {
        ZenTimePickerDialog(
            initialTime = selectedTime,
            title = "Hatırlatıcı Saatini Seç",
            accentColor = accentColor,
            onConfirm = { picked ->
                onSelectTime(picked)
                showCustomPicker = false
            },
            onDismiss = { showCustomPicker = false }
        )
    }
}

private sealed interface ActiveTimePickerTarget {
    data object DailyTask : ActiveTimePickerTarget
    data object DailyHabit : ActiveTimePickerTarget
    data class TaskItem(val id: String, val title: String, val current: String?) : ActiveTimePickerTarget
    data class HabitItem(val id: String, val name: String, val current: String?) : ActiveTimePickerTarget
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersSheet(
    uiState: PlannerUiState,
    viewModel: PlannerViewModel,
    onDismiss: () -> Unit
) {
    val colors = ZenTheme.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val state = uiState.planner

    var hasNotifPerm by remember {
        mutableStateOf(ReminderNotificationHelper.hasNotificationPermission(context))
    }
    var canExactAlarm by remember {
        mutableStateOf(ReminderNotificationHelper.canScheduleExactAlarms(context))
    }
    var permDeniedOnce by remember { mutableStateOf(false) }
    var pickerTarget by remember { mutableStateOf<ActiveTimePickerTarget?>(null) }

    // Live clock state so remaining countdown labels track real time automatically
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.remindersEnabled) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    // Refresh real OS permission states whenever user returns from system settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPerm = ReminderNotificationHelper.hasNotificationPermission(context)
                canExactAlarm = ReminderNotificationHelper.canScheduleExactAlarms(context)
                nowMillis = System.currentTimeMillis()
                viewModel.resyncAlarmsNow()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted && ReminderNotificationHelper.hasNotificationPermission(context)
        permDeniedOnce = !granted
        if (granted) {
            viewModel.resyncAlarmsNow()
        }
    }

    val upcomingReminders = remember(state, nowMillis) {
        ReminderNotificationHelper.getUpcomingScheduledReminders(state, nowMillis)
    }
    val nextAlarm = upcomingReminders.firstOrNull()
    val customReminders = remember(upcomingReminders) {
        upcomingReminders.filter { !it.isDailySummary }
    }
    val dailyTaskInfo = remember(upcomingReminders) {
        upcomingReminders.firstOrNull { it.id == "daily_task" }
    }
    val dailyHabitInfo = remember(upcomingReminders) {
        upcomingReminders.firstOrNull { it.id == "daily_habit" }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.sheetSurface,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = colors.inkMuted.copy(alpha = 0.35f))
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header & Master Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hatırlatıcılar & Zaman Takibi",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.inkPrimary
                    )
                    Text(
                        text = "Gerçek zamanlı yerel telefon bildirimleri",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted
                    )
                }
                Switch(
                    checked = state.remindersEnabled,
                    onCheckedChange = { enabled ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.toggleRemindersEnabled()
                        if (enabled && !hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.cardSolid,
                        checkedTrackColor = colors.accentWork
                    ),
                    modifier = Modifier.testTag("reminders_master_switch")
                )
            }

            // 1. Real System Notification Permission Alert
            if (!hasNotifPerm) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.pastelAmber,
                    border = BorderStroke(1.dp, colors.accentFitness.copy(alpha = 0.38f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.NotificationsActive, null, tint = colors.accentFitness, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Telefon Bildirimi İzni Gerekli",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.inkPrimary
                            )
                        }
                        Text(
                            text = if (permDeniedOnce || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                                "Zamanı gelen hatırlatıcıların telefonda bildirim olarak görünmesi için sistem ayarlarından bildirimleri açın."
                            } else {
                                "Görev ve alışkanlık saatleri geldiğinde gerçek telefon bildirimi alabilmek için bildirim izni verin."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkPrimary
                        )
                        Button(
                            onClick = {
                                if (!permDeniedOnce && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    ReminderNotificationHelper.openNotificationSettings(context)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accentFitness, contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("request_notification_perm_btn")
                        ) {
                            Icon(
                                imageVector = if (permDeniedOnce) Icons.Outlined.Settings else Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (permDeniedOnce || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                                    "Bildirim Ayarlarını Aç"
                                } else {
                                    "Bildirim İzni Ver"
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // 2. Android 12+ Exact Alarm Permission Card
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !canExactAlarm) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.pastelSky,
                    border = BorderStroke(1.dp, colors.accentWater.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.AlarmOn, null, tint = colors.accentWater, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Dakikası Dakikasına Zamanlama",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.inkPrimary
                            )
                        }
                        Text(
                            text = "Telefon uyku modundayken bile bildirimlerin tam ayarlanan dakikada çalması için Alarmlar ve Hatırlatıcılar iznini etkinleştirin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkPrimary
                        )
                        OutlinedButton(
                            onClick = { ReminderNotificationHelper.openExactAlarmSettings(context) },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, colors.accentWater.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .testTag("open_exact_alarm_settings_btn")
                        ) {
                            Icon(Icons.Outlined.Schedule, null, tint = colors.accentWater, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Tam Zamanlı Alarm İznini Aç", color = colors.accentWater, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // 3. Live Time-Tracking Status Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = if (state.remindersEnabled && hasNotifPerm) colors.workSoft else colors.surfaceSoft,
                border = BorderStroke(
                    1.dp,
                    if (state.remindersEnabled && hasNotifPerm) colors.accentWork.copy(alpha = 0.3f) else colors.border
                ),
                modifier = Modifier.testTag("live_alarm_tracker_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (state.remindersEnabled) Icons.Outlined.CheckCircle else Icons.Outlined.NotificationsOff,
                                contentDescription = null,
                                tint = if (state.remindersEnabled && hasNotifPerm) colors.accentWork else colors.inkMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = when {
                                    !state.remindersEnabled -> "Zaman Takibi Kapalı"
                                    !hasNotifPerm -> "Bildirim İzni Bekleniyor"
                                    canExactAlarm -> "Tam Zamanlı Takip Aktif"
                                    else -> "Standart Takip Aktif"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.inkPrimary
                            )
                        }
                        if (state.remindersEnabled) {
                            Surface(
                                shape = CircleShape,
                                color = colors.accentWork.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "${upcomingReminders.size} alarm",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.accentWork,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    if (state.remindersEnabled && nextAlarm != null) {
                        val remaining = ReminderNotificationHelper.formatRemainingTime(nextAlarm.triggerAtMillis, nowMillis)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.cardSolid.copy(alpha = 0.72f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "Sıradaki Bildirim • ${nextAlarm.timeText}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.accentWork
                                )
                                Text(
                                    text = nextAlarm.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.accentWork
                            ) {
                                Text(
                                    text = remaining,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    } else if (!state.remindersEnabled) {
                        Text(
                            text = "Hatırlatıcıları açtığınızda görev ve alışkanlık saatleriniz arka planda takip edilip telefon bildirimi olarak iletilir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkMuted
                        )
                    }
                }
            }

            // 4. Daily Task Reminder Schedule Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.surfaceSoft,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.TaskAlt, null, tint = colors.accentWork, modifier = Modifier.size(18.dp))
                            Column {
                                Text("Günlük Görev Hatırlatıcısı", style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
                                if (dailyTaskInfo != null) {
                                    Text(
                                        text = ReminderNotificationHelper.formatRemainingTime(dailyTaskInfo.triggerAtMillis, nowMillis),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkMuted
                                    )
                                }
                            }
                        }
                        Surface(
                            onClick = { pickerTarget = ActiveTimePickerTarget.DailyTask },
                            shape = RoundedCornerShape(12.dp),
                            color = colors.pastelSage,
                            modifier = Modifier.testTag("pick_daily_task_time_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Outlined.AccessTime, null, tint = colors.accentWork, modifier = Modifier.size(14.dp))
                                Text(
                                    text = state.dailyTaskReminderTime,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = colors.accentWork
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ZenPillButton(
                            label = "Özel Saat",
                            selected = state.dailyTaskReminderTime !in listOf("08:30", "09:30", "11:00", "14:00", "17:00"),
                            onClick = { pickerTarget = ActiveTimePickerTarget.DailyTask },
                            activeColor = colors.accentWork,
                            activeTextColor = Color.White
                        )
                        listOf("08:30", "09:30", "11:00", "14:00", "17:00").forEach { preset ->
                            ZenPillButton(
                                label = preset,
                                selected = state.dailyTaskReminderTime == preset,
                                onClick = { viewModel.setDailyTaskReminderTime(preset) },
                                activeColor = colors.accentWork,
                                activeTextColor = Color.White
                            )
                        }
                    }
                }
            }

            // 5. Daily Habit Streak Reminder Schedule Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.surfaceSoft,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.LocalFireDepartment, null, tint = colors.accentFitness, modifier = Modifier.size(18.dp))
                            Column {
                                Text("Alışkanlık Serisi Hatırlatıcısı", style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
                                if (dailyHabitInfo != null) {
                                    Text(
                                        text = ReminderNotificationHelper.formatRemainingTime(dailyHabitInfo.triggerAtMillis, nowMillis),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkMuted
                                    )
                                }
                            }
                        }
                        Surface(
                            onClick = { pickerTarget = ActiveTimePickerTarget.DailyHabit },
                            shape = RoundedCornerShape(12.dp),
                            color = colors.pastelAmber,
                            modifier = Modifier.testTag("pick_daily_habit_time_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Outlined.AccessTime, null, tint = colors.accentFitness, modifier = Modifier.size(14.dp))
                                Text(
                                    text = state.dailyHabitReminderTime,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = colors.accentFitness
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ZenPillButton(
                            label = "Özel Saat",
                            selected = state.dailyHabitReminderTime !in listOf("19:00", "20:30", "21:30", "22:00"),
                            onClick = { pickerTarget = ActiveTimePickerTarget.DailyHabit },
                            activeColor = colors.accentFitness,
                            activeTextColor = Color.White
                        )
                        listOf("19:00", "20:30", "21:30", "22:00").forEach { preset ->
                            ZenPillButton(
                                label = preset,
                                selected = state.dailyHabitReminderTime == preset,
                                onClick = { viewModel.setDailyHabitReminderTime(preset) },
                                activeColor = colors.accentFitness,
                                activeTextColor = Color.White
                            )
                        }
                    }
                }
            }

            // 6. Active Individual Scheduled Reminders (Sorted by real trigger time)
            if (customReminders.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Özel Saatli Hatırlatıcılar (${customReminders.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.inkPrimary
                    )
                    customReminders.forEach { info ->
                        val isTask = info.targetType == ReminderTargetType.TASK
                        val accent = if (isTask) colors.accentWork else colors.accentFitness
                        ScheduledReminderRow(
                            info = info,
                            remainingText = ReminderNotificationHelper.formatRemainingTime(info.triggerAtMillis, nowMillis),
                            accent = accent,
                            onEditTime = {
                                val id = info.itemId ?: return@ScheduledReminderRow
                                pickerTarget = if (isTask) {
                                    ActiveTimePickerTarget.TaskItem(id, info.title, info.timeText)
                                } else {
                                    ActiveTimePickerTarget.HabitItem(id, info.title, info.timeText)
                                }
                            },
                            onRemove = {
                                val id = info.itemId ?: return@ScheduledReminderRow
                                if (isTask) viewModel.clearTaskReminder(id) else viewModel.clearHabitReminder(id)
                            }
                        )
                    }
                }
            }
        }
    }

    pickerTarget?.let { target ->
        val (title, initial, accent) = when (target) {
            ActiveTimePickerTarget.DailyTask -> Triple("Günlük Görev Saati", state.dailyTaskReminderTime, colors.accentWork)
            ActiveTimePickerTarget.DailyHabit -> Triple("Günlük Alışkanlık Saati", state.dailyHabitReminderTime, colors.accentFitness)
            is ActiveTimePickerTarget.TaskItem -> Triple(target.title, target.current, colors.accentWork)
            is ActiveTimePickerTarget.HabitItem -> Triple(target.name, target.current, colors.accentFitness)
        }
        ZenTimePickerDialog(
            initialTime = initial,
            title = title,
            accentColor = accent,
            onConfirm = { formatted ->
                when (target) {
                    ActiveTimePickerTarget.DailyTask -> viewModel.setDailyTaskReminderTime(formatted)
                    ActiveTimePickerTarget.DailyHabit -> viewModel.setDailyHabitReminderTime(formatted)
                    is ActiveTimePickerTarget.TaskItem -> viewModel.updateTask(id = target.id, reminderTime = formatted)
                    is ActiveTimePickerTarget.HabitItem -> viewModel.updateHabit(id = target.id, name = target.name, reminderTime = formatted)
                }
                nowMillis = System.currentTimeMillis()
                pickerTarget = null
            },
            onDismiss = { pickerTarget = null }
        )
    }
}

@Composable
private fun ScheduledReminderRow(
    info: ScheduledReminderInfo,
    remainingText: String,
    accent: Color,
    onEditTime: () -> Unit,
    onRemove: () -> Unit
) {
    val colors = ZenTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceSoft)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            onClick = onEditTime,
            shape = CircleShape,
            color = accent.copy(alpha = 0.16f)
        ) {
            Text(
                text = info.timeText,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = info.title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = colors.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = remainingText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = colors.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onEditTime, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Outlined.AccessTime, "Saati düzenle", tint = accent, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Outlined.NotificationsOff, "Hatırlatıcıyı kaldır", tint = colors.inkMuted, modifier = Modifier.size(18.dp))
        }
    }
}
