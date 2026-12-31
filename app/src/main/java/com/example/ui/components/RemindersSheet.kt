package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Remove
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.model.EventCategory
import com.example.notifications.ReminderNotificationHelper
import com.example.notifications.ReminderTargetType
import com.example.notifications.ScheduledReminderInfo
import com.example.ui.theme.ZenTheme
import com.example.viewmodel.PlannerUiState
import com.example.viewmodel.PlannerViewModel
import kotlinx.coroutines.delay
import java.util.Calendar

val REMINDER_TIME_PRESETS = listOf("09:00", "13:00", "18:00", "20:30", "21:30")

@Composable
fun InlineTimePickerPanel(
    initialTime: String?,
    title: String,
    accentColor: Color,
    onConfirm: (String) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZenTheme.colors
    val haptic = LocalHapticFeedback.current
    val defaultPair = remember(initialTime) {
        ReminderNotificationHelper.parseHourMinute(initialTime) ?: run {
            val cal = Calendar.getInstance().apply { add(Calendar.MINUTE, 5) }
            cal.get(Calendar.HOUR_OF_DAY) to ((cal.get(Calendar.MINUTE) / 5) * 5)
        }
    }
    var hour by remember(initialTime) { mutableIntStateOf(defaultPair.first) }
    var minute by remember(initialTime) { mutableIntStateOf(defaultPair.second) }
    val previewFormatted = ReminderNotificationHelper.formatHourMinute(hour, minute)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.cardSolid,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accentColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = previewFormatted,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                REMINDER_TIME_PRESETS.forEach { preset ->
                    ZenPillButton(
                        label = preset,
                        selected = previewFormatted == preset,
                        onClick = {
                            ReminderNotificationHelper.parseHourMinute(preset)?.let { (h, m) ->
                                hour = h
                                minute = m
                            }
                        },
                        activeColor = accentColor,
                        activeTextColor = Color.White
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TimeStepperColumn(
                    label = stringResource(R.string.rem_hour),
                    valueText = "%02d".format(hour),
                    accentColor = accentColor,
                    onDecrement = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        hour = (hour + 23) % 24
                    },
                    onIncrement = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        hour = (hour + 1) % 24
                    },
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = ":",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.inkMuted
                )
                TimeStepperColumn(
                    label = stringResource(R.string.rem_minute),
                    valueText = "%02d".format(minute),
                    accentColor = accentColor,
                    onDecrement = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        minute = (minute + 55) % 60
                    },
                    onIncrement = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        minute = (minute + 5) % 60
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Text(stringResource(R.string.action_cancel), color = colors.inkMuted)
                }
                Button(
                    onClick = { onConfirm(previewFormatted) },
                    modifier = Modifier
                        .weight(1.3f)
                        .height(46.dp)
                        .testTag("time_picker_confirm_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = Color.White
                    )
                ) {
                    Text(stringResource(R.string.action_apply), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TimeStepperColumn(
    label: String,
    valueText: String,
    accentColor: Color,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZenTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceSoft)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.inkMuted
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalIconButton(
                onClick = onDecrement,
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = accentColor.copy(alpha = 0.14f),
                    contentColor = accentColor
                )
            ) {
                Icon(
                    imageVector = Icons.Outlined.Remove,
                    contentDescription = stringResource(R.string.cd_decrease),
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = colors.inkPrimary
            )
            FilledTonalIconButton(
                onClick = onIncrement,
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = accentColor.copy(alpha = 0.14f),
                    contentColor = accentColor
                )
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.cd_increase),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun ReminderTimePickerRow(
    selectedTime: String?,
    accentColor: Color,
    onSelectTime: (String?) -> Unit
) {
    val colors = ZenTheme.colors
    var showCustomPicker by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    text = stringResource(R.string.rem_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.inkMuted
                )
            }
            if (!selectedTime.isNullOrBlank()) {
                Text(
                    text = stringResource(R.string.rem_status_time, selectedTime),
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
                label = stringResource(R.string.rem_off),
                selected = selectedTime == null,
                onClick = {
                    showCustomPicker = false
                    onSelectTime(null)
                }
            )
            ZenPillButton(
                label = if (selectedTime != null && selectedTime !in REMINDER_TIME_PRESETS) {
                    "$selectedTime ✎"
                } else {
                    stringResource(R.string.rem_pick_time)
                },
                selected = showCustomPicker || (selectedTime != null && selectedTime !in REMINDER_TIME_PRESETS),
                onClick = { showCustomPicker = !showCustomPicker },
                activeColor = accentColor,
                activeTextColor = Color.White
            )
            REMINDER_TIME_PRESETS.forEach { preset ->
                ZenPillButton(
                    label = preset,
                    selected = selectedTime == preset,
                    onClick = {
                        showCustomPicker = false
                        onSelectTime(preset)
                    },
                    activeColor = accentColor,
                    activeTextColor = Color.White
                )
            }
        }

        AnimatedVisibility(visible = showCustomPicker) {
            InlineTimePickerPanel(
                initialTime = selectedTime,
                title = stringResource(R.string.rem_picker_title),
                accentColor = accentColor,
                onConfirm = { picked ->
                    onSelectTime(picked)
                    showCustomPicker = false
                },
                onCancel = { showCustomPicker = false }
            )
        }
    }
}

private sealed interface ActiveTimePickerTarget {
    data object DailyTask : ActiveTimePickerTarget
    data object DailyHabit : ActiveTimePickerTarget
    data class TaskItem(val id: String, val title: String, val current: String?) : ActiveTimePickerTarget
    data class HabitItem(val id: String, val name: String, val current: String?) : ActiveTimePickerTarget
    data class EventItem(
        val id: String,
        val title: String,
        val category: EventCategory,
        val date: String,
        val current: String?
    ) : ActiveTimePickerTarget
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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

    val upcomingReminders = remember(context, state, nowMillis) {
        ReminderNotificationHelper.getUpcomingScheduledReminders(context, state, nowMillis)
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
        sheetState = sheetState,
        scrimColor = Color.Black.copy(alpha = 0.44f),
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
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 16.dp),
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
                            text = stringResource(R.string.rem_title),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.inkPrimary
                        )
                        Text(
                            text = stringResource(R.string.rem_subtitle),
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
                                    text = stringResource(R.string.rem_perm_title),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.inkPrimary
                                )
                            }
                            Text(
                                text = stringResource(
                                    if (permDeniedOnce || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                                        R.string.rem_perm_settings_desc
                                    } else {
                                        R.string.rem_perm_allow_desc
                                    }
                                ),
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
                                    .height(48.dp)
                                    .testTag("request_notification_perm_btn")
                            ) {
                                Icon(
                                    imageVector = if (permDeniedOnce) Icons.Outlined.Settings else Icons.Outlined.NotificationsActive,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(
                                        if (permDeniedOnce || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                                            R.string.rem_perm_settings_btn
                                        } else {
                                            R.string.rem_perm_allow_btn
                                        }
                                    ),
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
                                    text = stringResource(R.string.rem_exact_title),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.inkPrimary
                                )
                            }
                            Text(
                                text = stringResource(R.string.rem_exact_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkPrimary
                            )
                            OutlinedButton(
                                onClick = { ReminderNotificationHelper.openExactAlarmSettings(context) },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, colors.accentWater.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .testTag("open_exact_alarm_settings_btn")
                            ) {
                                Icon(Icons.Outlined.Schedule, null, tint = colors.accentWater, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.rem_exact_open_btn),
                                    color = colors.accentWater,
                                    fontWeight = FontWeight.SemiBold
                                )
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
                                    text = stringResource(
                                        when {
                                            !state.remindersEnabled -> R.string.rem_status_off
                                            !hasNotifPerm -> R.string.rem_status_waiting_perm
                                            canExactAlarm -> R.string.rem_status_exact_active
                                            else -> R.string.rem_status_standard_active
                                        }
                                    ),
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
                                        text = stringResource(R.string.rem_alarm_count_badge, upcomingReminders.size),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.accentWork,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        if (state.remindersEnabled && nextAlarm != null) {
                            val remaining = ReminderNotificationHelper.formatRemainingTime(context, nextAlarm.triggerAtMillis, nowMillis)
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
                                        text = stringResource(R.string.rem_next_at, nextAlarm.timeText),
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
                                text = stringResource(R.string.rem_disabled_hint),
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
                                    Text(
                                        text = stringResource(R.string.rem_daily_tasks_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.inkPrimary
                                    )
                                    if (dailyTaskInfo != null) {
                                        Text(
                                            text = ReminderNotificationHelper.formatRemainingTime(context, dailyTaskInfo.triggerAtMillis, nowMillis),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.inkMuted
                                        )
                                    }
                                }
                            }
                            Surface(
                                onClick = {
                                    pickerTarget = if (pickerTarget == ActiveTimePickerTarget.DailyTask) null else ActiveTimePickerTarget.DailyTask
                                },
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
                                label = stringResource(R.string.rem_custom_time_btn),
                                selected = pickerTarget == ActiveTimePickerTarget.DailyTask ||
                                    state.dailyTaskReminderTime !in listOf("08:30", "09:30", "11:00", "14:00", "17:00"),
                                onClick = {
                                    pickerTarget = if (pickerTarget == ActiveTimePickerTarget.DailyTask) null else ActiveTimePickerTarget.DailyTask
                                },
                                activeColor = colors.accentWork,
                                activeTextColor = Color.White
                            )
                            listOf("08:30", "09:30", "11:00", "14:00", "17:00").forEach { preset ->
                                ZenPillButton(
                                    label = preset,
                                    selected = state.dailyTaskReminderTime == preset,
                                    onClick = {
                                        pickerTarget = null
                                        viewModel.setDailyTaskReminderTime(preset)
                                    },
                                    activeColor = colors.accentWork,
                                    activeTextColor = Color.White
                                )
                            }
                        }
                        AnimatedVisibility(visible = pickerTarget == ActiveTimePickerTarget.DailyTask) {
                            InlineTimePickerPanel(
                                initialTime = state.dailyTaskReminderTime,
                                title = stringResource(R.string.rem_picker_daily_task),
                                accentColor = colors.accentWork,
                                onConfirm = { formatted ->
                                    viewModel.setDailyTaskReminderTime(formatted)
                                    nowMillis = System.currentTimeMillis()
                                    pickerTarget = null
                                },
                                onCancel = { pickerTarget = null }
                            )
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
                                    Text(
                                        text = stringResource(R.string.rem_daily_habits_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.inkPrimary
                                    )
                                    if (dailyHabitInfo != null) {
                                        Text(
                                            text = ReminderNotificationHelper.formatRemainingTime(context, dailyHabitInfo.triggerAtMillis, nowMillis),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.inkMuted
                                        )
                                    }
                                }
                            }
                            Surface(
                                onClick = {
                                    pickerTarget = if (pickerTarget == ActiveTimePickerTarget.DailyHabit) null else ActiveTimePickerTarget.DailyHabit
                                },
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
                                label = stringResource(R.string.rem_custom_time_btn),
                                selected = pickerTarget == ActiveTimePickerTarget.DailyHabit ||
                                    state.dailyHabitReminderTime !in listOf("19:00", "20:30", "21:30", "22:00"),
                                onClick = {
                                    pickerTarget = if (pickerTarget == ActiveTimePickerTarget.DailyHabit) null else ActiveTimePickerTarget.DailyHabit
                                },
                                activeColor = colors.accentFitness,
                                activeTextColor = Color.White
                            )
                            listOf("19:00", "20:30", "21:30", "22:00").forEach { preset ->
                                ZenPillButton(
                                    label = preset,
                                    selected = state.dailyHabitReminderTime == preset,
                                    onClick = {
                                        pickerTarget = null
                                        viewModel.setDailyHabitReminderTime(preset)
                                    },
                                    activeColor = colors.accentFitness,
                                    activeTextColor = Color.White
                                )
                            }
                        }
                        AnimatedVisibility(visible = pickerTarget == ActiveTimePickerTarget.DailyHabit) {
                            InlineTimePickerPanel(
                                initialTime = state.dailyHabitReminderTime,
                                title = stringResource(R.string.rem_picker_daily_habit),
                                accentColor = colors.accentFitness,
                                onConfirm = { formatted ->
                                    viewModel.setDailyHabitReminderTime(formatted)
                                    nowMillis = System.currentTimeMillis()
                                    pickerTarget = null
                                },
                                onCancel = { pickerTarget = null }
                            )
                        }
                    }
                }

                // 6. Active Individual Scheduled Reminders (Sorted by real trigger time)
                if (customReminders.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.rem_custom_section_count, customReminders.size),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.inkPrimary
                        )
                        customReminders.forEach { info ->
                            val isTask = info.targetType == ReminderTargetType.TASK
                            val isEvent = info.targetType == ReminderTargetType.EVENT
                            val accent = when (info.targetType) {
                                ReminderTargetType.TASK -> colors.accentWork
                                ReminderTargetType.HABIT -> colors.accentFitness
                                ReminderTargetType.EVENT -> colors.accentWater
                            }
                            val rowTargetSelected = when (val t = pickerTarget) {
                                is ActiveTimePickerTarget.TaskItem -> isTask && t.id == info.itemId
                                is ActiveTimePickerTarget.HabitItem -> info.targetType == ReminderTargetType.HABIT && t.id == info.itemId
                                is ActiveTimePickerTarget.EventItem -> isEvent && t.id == info.itemId
                                else -> false
                            }
                            ScheduledReminderRow(
                                info = info,
                                remainingText = ReminderNotificationHelper.formatRemainingTime(context, info.triggerAtMillis, nowMillis),
                                accent = accent,
                                onEditTime = {
                                    val id = info.itemId ?: return@ScheduledReminderRow
                                    pickerTarget = when {
                                        rowTargetSelected -> null
                                        isTask -> ActiveTimePickerTarget.TaskItem(id, info.title, info.timeText)
                                        isEvent -> {
                                            val ev = state.events.firstOrNull { it.id == id } ?: return@ScheduledReminderRow
                                            ActiveTimePickerTarget.EventItem(ev.id, ev.title, ev.category, ev.date, info.timeText)
                                        }
                                        else -> ActiveTimePickerTarget.HabitItem(id, info.title, info.timeText)
                                    }
                                },
                                onRemove = {
                                    val id = info.itemId ?: return@ScheduledReminderRow
                                    if (rowTargetSelected) pickerTarget = null
                                    when (info.targetType) {
                                        ReminderTargetType.TASK -> viewModel.clearTaskReminder(id)
                                        ReminderTargetType.HABIT -> viewModel.clearHabitReminder(id)
                                        ReminderTargetType.EVENT -> viewModel.clearEventReminder(id)
                                    }
                                }
                            )
                            AnimatedVisibility(visible = rowTargetSelected) {
                                val currentTarget = pickerTarget
                                InlineTimePickerPanel(
                                    initialTime = info.timeText,
                                    title = info.title,
                                    accentColor = accent,
                                    onConfirm = { formatted ->
                                        when (currentTarget) {
                                            is ActiveTimePickerTarget.TaskItem ->
                                                viewModel.updateTask(id = currentTarget.id, reminderTime = formatted)
                                            is ActiveTimePickerTarget.HabitItem ->
                                                viewModel.updateHabit(id = currentTarget.id, name = currentTarget.name, reminderTime = formatted)
                                            is ActiveTimePickerTarget.EventItem ->
                                                viewModel.updateEvent(
                                                    id = currentTarget.id,
                                                    title = currentTarget.title,
                                                    category = currentTarget.category,
                                                    date = currentTarget.date,
                                                    reminderTime = formatted
                                                )
                                            else -> Unit
                                        }
                                        nowMillis = System.currentTimeMillis()
                                        pickerTarget = null
                                    },
                                    onCancel = { pickerTarget = null }
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.rem_custom_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted
                    )
                }
            }

            HorizontalDivider(color = colors.border.copy(alpha = 0.65f))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.pillActiveBg,
                        contentColor = colors.pillActiveText
                    )
                ) {
                    Text(stringResource(R.string.action_close), fontWeight = FontWeight.Bold)
                }
            }
        }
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
        IconButton(onClick = onEditTime, modifier = Modifier.size(40.dp)) {
            Icon(
                imageVector = Icons.Outlined.AccessTime,
                contentDescription = stringResource(R.string.rem_edit_time_desc),
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }
        IconButton(onClick = onRemove, modifier = Modifier.size(40.dp)) {
            Icon(
                imageVector = Icons.Outlined.NotificationsOff,
                contentDescription = stringResource(R.string.rem_remove_desc),
                tint = colors.inkMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
