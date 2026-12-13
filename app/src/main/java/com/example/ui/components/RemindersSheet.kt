package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notifications.ReminderNotificationHelper
import com.example.notifications.ReminderTargetType
import com.example.notifications.SimulatedPushReminder
import com.example.ui.theme.ZenTheme
import com.example.viewmodel.PlannerUiState
import com.example.viewmodel.PlannerViewModel

val REMINDER_TIME_PRESETS = listOf("09:00", "13:00", "18:00", "20:30", "21:30")

@Composable
fun ReminderTimePickerRow(
    selectedTime: String?,
    accentColor: Color,
    onSelectTime: (String?) -> Unit
) {
    val colors = ZenTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
}

@Composable
fun SimulatedPushBanner(
    push: SimulatedPushReminder?,
    onQuickComplete: () -> Unit,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZenTheme.colors
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(push?.id) {
        if (push != null) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    AnimatedVisibility(
        visible = push != null,
        enter = slideInVertically(
            initialOffsetY = { -it - 40 },
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
        ) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it - 40 }) + fadeOut(),
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        if (push == null) return@AnimatedVisibility
        val isHabit = push.targetType == ReminderTargetType.HABIT
        val accent = if (isHabit) colors.accentFitness else colors.accentWork
        val pastelBg = if (isHabit) colors.pastelAmber else colors.pastelSage

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .shadow(
                    elevation = 20.dp,
                    shape = RoundedCornerShape(26.dp),
                    ambientColor = accent.copy(alpha = 0.35f),
                    spotColor = accent.copy(alpha = 0.35f)
                )
                .testTag("simulated_push_banner"),
            shape = RoundedCornerShape(26.dp),
            color = colors.dockGlass,
            border = BorderStroke(
                width = 1.2.dp,
                brush = Brush.linearGradient(listOf(accent.copy(alpha = 0.65f), colors.cardRimLight))
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(pastelBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isHabit) Icons.Filled.LocalFireDepartment else Icons.Filled.NotificationsActive,
                            contentDescription = "Hatırlatıcı",
                            tint = accent,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Zen Planner • ${push.timeLabel}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent
                            )
                            Surface(shape = CircleShape, color = pastelBg) {
                                Text(
                                    text = "Hatırlatıcı",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Text(
                            text = push.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = push.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Filled.Close, "Kapat", tint = colors.inkMuted, modifier = Modifier.size(16.dp))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (push.targetItemId != null) {
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onQuickComplete()
                            },
                            modifier = Modifier
                                .weight(1.3f)
                                .height(40.dp)
                                .testTag("push_quick_complete_btn"),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Filled.Check, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(push.actionLabel, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSnooze()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("push_snooze_btn"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Icon(Icons.Outlined.Snooze, null, tint = colors.inkMuted, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("15 dk Ertele", style = MaterialTheme.typography.labelMedium, color = colors.inkPrimary)
                    }
                }
            }
        }
    }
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
    val haptic = LocalHapticFeedback.current
    val state = uiState.planner

    var hasNotifPerm by remember {
        mutableStateOf(ReminderNotificationHelper.hasNotificationPermission(context))
    }
    var permDeniedHint by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
        permDeniedHint = !granted
    }

    val scheduledTasks = state.tasks.filter { !it.done && !it.reminderTime.isNullOrBlank() }
    val scheduledHabits = state.habits.filter { !it.reminderTime.isNullOrBlank() }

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hatırlatıcılar & Alarmlar",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.inkPrimary
                    )
                    Text(
                        text = "Görev ve alışkanlıklar için yerel bildirimler",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted
                    )
                }
                Switch(
                    checked = state.remindersEnabled,
                    onCheckedChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.toggleRemindersEnabled()
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.cardSolid,
                        checkedTrackColor = colors.accentWork
                    ),
                    modifier = Modifier.testTag("reminders_master_switch")
                )
            }

            // Android 13+ Notification Permission Card
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPerm) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.pastelAmber,
                    border = BorderStroke(1.dp, colors.accentFitness.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (permDeniedHint) {
                                "Sistem bildirimi izni verilmedi. Uygulama içi bildirim simülasyonu yine de çalışır; sistem bildirimi için Ayarlar'dan izin verebilirsiniz."
                            } else {
                                "Arka plan alarmları ve bildirim çubuğundan tek dokunuşla tamamlama için bildirim izni verin."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkPrimary
                        )
                        Button(
                            onClick = { permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accentFitness, contentColor = Color.White),
                            modifier = Modifier.testTag("request_notification_perm_btn")
                        ) {
                            Icon(Icons.Outlined.NotificationsActive, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Bildirim İzni Ver")
                        }
                    }
                }
            }

            // Daily Task Reminder Card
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.TaskAlt, null, tint = colors.accentWork, modifier = Modifier.size(18.dp))
                            Text("Günlük Görev Hatırlatıcısı", style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
                        }
                        Text(
                            text = state.dailyTaskReminderTime,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.accentWork
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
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
                    Button(
                        onClick = {
                            onDismiss()
                            viewModel.triggerReminderSimulation(ReminderTargetType.TASK)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("simulate_task_push_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accentWork, contentColor = Color.White)
                    ) {
                        Icon(Icons.Outlined.NotificationsActive, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Görev Bildirimi Simüle Et", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Daily Habit Streak Reminder Card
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.LocalFireDepartment, null, tint = colors.accentFitness, modifier = Modifier.size(18.dp))
                            Text("Alışkanlık Serisi Hatırlatıcısı", style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
                        }
                        Text(
                            text = state.dailyHabitReminderTime,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.accentFitness
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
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
                    Button(
                        onClick = {
                            onDismiss()
                            viewModel.triggerReminderSimulation(ReminderTargetType.HABIT)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("simulate_habit_push_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accentFitness, contentColor = Color.White)
                    ) {
                        Icon(Icons.Filled.LocalFireDepartment, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Alışkanlık Bildirimi Simüle Et", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Custom Per-Item Scheduled Reminders
            if (scheduledTasks.isNotEmpty() || scheduledHabits.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Özel Saatli Hatırlatıcılar",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.inkPrimary
                    )
                    scheduledTasks.forEach { task ->
                        ScheduledReminderRow(
                            title = task.title,
                            time = task.reminderTime.orEmpty(),
                            accent = colors.accentWork,
                            onTest = {
                                onDismiss()
                                viewModel.triggerReminderSimulation(ReminderTargetType.TASK, task.id)
                            },
                            onRemove = { viewModel.clearTaskReminder(task.id) }
                        )
                    }
                    scheduledHabits.forEach { habit ->
                        ScheduledReminderRow(
                            title = habit.name,
                            time = habit.reminderTime.orEmpty(),
                            accent = colors.accentFitness,
                            onTest = {
                                onDismiss()
                                viewModel.triggerReminderSimulation(ReminderTargetType.HABIT, habit.id)
                            },
                            onRemove = { viewModel.clearHabitReminder(habit.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduledReminderRow(
    title: String,
    time: String,
    accent: Color,
    onTest: () -> Unit,
    onRemove: () -> Unit
) {
    val colors = ZenTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceSoft)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(shape = CircleShape, color = accent.copy(alpha = 0.16f)) {
            Text(
                text = time,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onTest, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Outlined.NotificationsActive, "Bildirimi test et", tint = accent, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onRemove, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Outlined.NotificationsOff, "Hatırlatıcıyı kaldır", tint = colors.inkMuted, modifier = Modifier.size(18.dp))
        }
    }
}
