package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.ZenTheme
import com.example.util.CurrencyUtils
import com.example.util.DateUtils
import com.example.viewmodel.PlannerUiState
import com.example.viewmodel.PlannerViewModel

private enum class TodayTaskFilter(val label: String) {
    ALL("Tümü"),
    WORK("İş"),
    PRIVATE("Özel")
}

private fun parseScheduleMinutes(raw: String): Int? {
    val parts = raw.trim().split(":")
    if (parts.size != 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h * 60 + m
}

@Composable
fun TodayScreen(
    uiState: PlannerUiState,
    viewModel: PlannerViewModel,
    onNavigate: (TabId) -> Unit,
    onLongPress: (LongPressItem) -> Unit,
    onDeletedWithUndo: (String) -> Unit,
    onQuickAdd: () -> Unit
) {
    val colors = ZenTheme.colors
    val haptic = LocalHapticFeedback.current
    val planner = uiState.planner
    val log = uiState.currentDayLog
    val todayIso = uiState.todayIso
    val selectedIso = uiState.selectedDateIso

    var taskFilter by remember { mutableStateOf(TodayTaskFilter.ALL) }

    val dayTasks = planner.tasks.filter { !it.carryover && it.dueDate == selectedIso }
    val workTasks = dayTasks.filter { it.category == TaskCategory.WORK }
    val privateTasks = dayTasks.filter { it.category == TaskCategory.PRIVATE }
    val filteredTasks = when (taskFilter) {
        TodayTaskFilter.ALL -> dayTasks
        TodayTaskFilter.WORK -> workTasks
        TodayTaskFilter.PRIVATE -> privateTasks
    }

    val uncompletedScheduleSorted = remember(planner.schedule, log.doneScheduleIds) {
        planner.schedule
            .filterNot { log.doneScheduleIds.contains(it.id) }
            .sortedBy { parseScheduleMinutes(it.time) ?: Int.MAX_VALUE }
    }
    val nowMinute = currentMinuteOfDay()
    val nextSchedule = remember(uncompletedScheduleSorted, selectedIso, todayIso, nowMinute) {
        if (selectedIso == todayIso) {
            uncompletedScheduleSorted.firstOrNull { block ->
                val mins = parseScheduleMinutes(block.time)
                mins != null && mins >= (nowMinute - 45)
            } ?: uncompletedScheduleSorted.firstOrNull()
        } else {
            uncompletedScheduleSorted.firstOrNull()
        }
    }

    val topPriorityTasks = remember(dayTasks) {
        dayTasks
            .filter { !it.done }
            .sortedWith(
                compareBy<Task>(
                    {
                        when (it.priority) {
                            TaskPriority.HIGH -> 0
                            TaskPriority.MEDIUM -> 1
                            TaskPriority.LOW -> 2
                        }
                    },
                    { it.reminderTime?.takeIf { t -> t.isNotBlank() } ?: "99:99" }
                )
            )
            .take(3)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("today_screen"),
        contentPadding = PaddingValues(bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Full-bleed Embedded Sky Backdrop Header + Quick Domain Chips
        item(key = "embedded_sky_header") {
            Column(modifier = Modifier.fillMaxWidth()) {
                DayArcHeroSection(
                    dailyPct = uiState.metrics.dailyPct,
                    dayStartMinutes = planner.dayStartMinutes,
                    dayEndMinutes = planner.dayEndMinutes
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniStatChip("İş", uiState.metrics.workPct, colors.accentWork, colors.pastelSage, Modifier.weight(1f)) {
                        onNavigate(TabId.WORK)
                    }
                    MiniStatChip("Özel", uiState.metrics.privatePct, colors.accentPrivate, colors.pastelPeach, Modifier.weight(1f)) {
                        taskFilter = TodayTaskFilter.PRIVATE
                    }
                    MiniStatChip("Bakım", uiState.metrics.selfCarePct, colors.accentSelfCare, colors.pastelLavender, Modifier.weight(1f)) {
                        onNavigate(TabId.SELFCARE)
                    }
                    MiniStatChip("Spor", uiState.metrics.fitnessPct, colors.accentFitness, colors.pastelAmber, Modifier.weight(1f)) {
                        onNavigate(TabId.FITNESS)
                    }
                }
            }
        }

        // 2. Swipeable Week Day Strip
        item(key = "week_strip_section") {
            SwipeDateContainer(
                targetState = selectedIso,
                onSwipePrevious = { viewModel.shiftDay(-1) },
                onSwipeNext = { viewModel.shiftDay(1) },
                modifier = Modifier.padding(horizontal = 16.dp)
            ) { currentIso ->
                ZenCard(padding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.shiftWeek(-1)
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Filled.ChevronLeft, "Önceki hafta", tint = colors.inkMuted)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = DateUtils.formatTurkishLongDate(currentIso),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.inkPrimary
                            )
                            if (currentIso == todayIso) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.pastelSage
                                ) {
                                    Text(
                                        text = "Bugün",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.accentWork,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            } else {
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.goToToday()
                                    },
                                    shape = CircleShape,
                                    color = colors.pastelAmber
                                ) {
                                    Text(
                                        text = "Bugüne Dön ↺",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.solarAmber,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.shiftWeek(1)
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Filled.ChevronRight, "Sonraki hafta", tint = colors.inkMuted)
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        uiState.weekDays.forEachIndexed { idx, day ->
                            val selected = day.iso == currentIso
                            val isToday = day.iso == todayIso
                            val pct = uiState.dayMetrics.getOrNull(idx)?.dailyPct ?: 0
                            val dayBg = when {
                                selected -> colors.pillActiveBg
                                isToday -> colors.pastelSage
                                else -> colors.surfaceSoft.copy(alpha = 0.7f)
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(dayBg)
                                    .then(
                                        when {
                                            isToday && selected -> Modifier.border(
                                                width = 1.5.dp,
                                                color = colors.accentWork,
                                                shape = RoundedCornerShape(16.dp)
                                            )
                                            isToday -> Modifier.border(
                                                width = 1.2.dp,
                                                color = colors.accentWork.copy(alpha = 0.65f),
                                                shape = RoundedCornerShape(16.dp)
                                            )
                                            else -> Modifier
                                        }
                                    )
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.setSelectedDateIso(day.iso)
                                    }
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = day.short,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (selected) colors.pillActiveText.copy(alpha = 0.8f) else colors.inkMuted
                                )
                                Text(
                                    text = day.dateLabel.substringBefore(" "),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) colors.pillActiveText else colors.inkPrimary
                                )
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                pct >= 70 -> colors.accentWork
                                                pct > 0 -> colors.accentFitness
                                                else -> Color.Transparent
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Action-First Now / Next Focus Card
        item(key = "now_next_focus_card") {
            val focusCount = (if (nextSchedule != null) 1 else 0) + topPriorityTasks.size
            val badgeText = when {
                focusCount > 0 -> "$focusCount odak"
                dayTasks.isNotEmpty() || planner.schedule.isNotEmpty() -> "Tamamlandı"
                else -> "Ferah"
            }
            ZenCard(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .testTag("now_next_focus_card"),
                accentGlow = colors.solarAmber
            ) {
                SectionHeaderRow(
                    title = "Şimdi / Sıradaki",
                    badgeText = badgeText,
                    accent = colors.solarAmber,
                    softAccent = colors.pastelAmber
                )
                Spacer(Modifier.height(10.dp))

                if (nextSchedule == null && topPriorityTasks.isEmpty()) {
                    if (dayTasks.isEmpty() && planner.schedule.isEmpty()) {
                        CompactEmptyHintRow(
                            icon = Icons.Outlined.WbTwilight,
                            text = "Günün sakin. İlk odak adımını ekle",
                            accent = colors.solarAmber,
                            onAction = onQuickAdd
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.pastelSage.copy(alpha = if (colors.isDark) 0.4f else 0.7f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.TaskAlt, null, tint = colors.accentWork, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Bugünkü odak adımlarının tamamı bitti",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = colors.inkPrimary
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (nextSchedule != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.pastelSky.copy(alpha = if (colors.isDark) 0.32f else 0.58f))
                                    .border(1.dp, colors.accentWater.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.toggleSchedule(nextSchedule.id)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.cardSolid.copy(alpha = 0.85f)
                                ) {
                                    Text(
                                        text = nextSchedule.time,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.accentWater,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = nextSchedule.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${nextSchedule.duration} • Sıradaki blok",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkMuted
                                    )
                                }
                                ZenCheckbox(
                                    checked = false,
                                    accentColor = colors.accentWater,
                                    onClick = { viewModel.toggleSchedule(nextSchedule.id) },
                                    circular = true
                                )
                            }
                        }

                        topPriorityTasks.forEach { task ->
                            val isWork = task.category == TaskCategory.WORK
                            val taskAccent = if (isWork) colors.accentWork else colors.accentPrivate
                            val categorySoft = if (isWork) colors.pastelSage else colors.pastelPeach
                            val prioColor = when (task.priority) {
                                TaskPriority.HIGH -> colors.accentPrivate
                                TaskPriority.MEDIUM -> colors.accentFitness
                                TaskPriority.LOW -> colors.inkMuted
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.surfaceSoft.copy(alpha = 0.85f))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.toggleTask(task.id)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ZenCheckbox(
                                    checked = false,
                                    accentColor = taskAccent,
                                    onClick = { viewModel.toggleTask(task.id) }
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(shape = CircleShape, color = categorySoft) {
                                            Text(
                                                text = if (isWork) "İş" else "Özel",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                                color = taskAccent,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (!task.reminderTime.isNullOrBlank()) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Alarm,
                                                    contentDescription = null,
                                                    tint = taskAccent,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Text(
                                                    text = task.reminderTime,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = taskAccent
                                                )
                                            }
                                        }
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = prioColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = task.priority.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = prioColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Compact Single-Card Water & Mood Strip
        item(key = "water_mood_strip") {
            ZenCard(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .testTag("water_mood_strip"),
                padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                accentGlow = colors.accentWater
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.WaterDrop, null, tint = colors.accentWater, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Su ${log.waterGlasses}/${planner.waterGoal}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.inkPrimary
                    )
                    ZenProgressBar(
                        percentage = ((log.waterGlasses.toFloat() / planner.waterGoal.coerceAtLeast(1)) * 100).toInt(),
                        accentColor = colors.accentWater,
                        modifier = Modifier.weight(1f),
                        height = 6.dp
                    )
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.changeWater(-1)
                        },
                        modifier = Modifier.size(34.dp).testTag("water_minus_btn"),
                        shape = RoundedCornerShape(11.dp),
                        color = colors.surfaceSoft
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Remove, "Su azalt", tint = colors.inkPrimary, modifier = Modifier.size(16.dp))
                        }
                    }
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.changeWater(1)
                        },
                        modifier = Modifier.size(34.dp).testTag("water_plus_btn"),
                        shape = RoundedCornerShape(11.dp),
                        color = colors.pastelSky
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Add, "Su ekle", tint = colors.accentWater, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 10.dp),
                    color = colors.border.copy(alpha = 0.5f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Outlined.Mood, null, tint = colors.accentSelfCare, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Ruh Hali",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.inkPrimary
                        )
                    }
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MoodLevel.entries.forEach { mood ->
                            val selected = log.mood == mood
                            val moodColor = when (mood) {
                                MoodLevel.LOW -> colors.accentPrivate
                                MoodLevel.MID -> colors.accentFitness
                                MoodLevel.HIGH -> colors.accentWork
                            }
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.setMood(mood)
                                },
                                modifier = Modifier.weight(1f).height(30.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) moodColor else colors.surfaceSoft
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = mood.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) Color.White else colors.inkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Unified Filtered Tasks Card (Tümü | İş | Özel)
        item(key = "unified_tasks_card") {
            val activeAccent = when (taskFilter) {
                TodayTaskFilter.PRIVATE -> colors.accentPrivate
                else -> colors.accentWork
            }
            val activeSoft = when (taskFilter) {
                TodayTaskFilter.PRIVATE -> colors.pastelPeach
                else -> colors.pastelSage
            }
            ZenCard(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .testTag("unified_tasks_card"),
                accentGlow = activeAccent
            ) {
                SectionHeaderRow(
                    title = "Günün Görevleri",
                    badgeText = "${filteredTasks.count { it.done }}/${filteredTasks.size}",
                    accent = activeAccent,
                    softAccent = activeSoft,
                    actionText = "Plan",
                    onAction = { onNavigate(TabId.WORK) }
                )
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceSoft)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TodayTaskFilter.entries.forEach { filter ->
                        val selected = taskFilter == filter
                        val filterCount = when (filter) {
                            TodayTaskFilter.ALL -> dayTasks.size
                            TodayTaskFilter.WORK -> workTasks.size
                            TodayTaskFilter.PRIVATE -> privateTasks.size
                        }
                        val pillAccent = when (filter) {
                            TodayTaskFilter.PRIVATE -> colors.accentPrivate
                            else -> colors.accentWork
                        }
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                taskFilter = filter
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("today_task_filter_${filter.name.lowercase()}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) pillAccent else Color.Transparent
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 7.dp, horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${filter.label} ($filterCount)",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) Color.White else colors.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (filteredTasks.isEmpty()) {
                    CompactEmptyHintRow(
                        icon = if (taskFilter == TodayTaskFilter.PRIVATE) Icons.Outlined.FavoriteBorder else Icons.Outlined.TaskAlt,
                        text = when (taskFilter) {
                            TodayTaskFilter.ALL -> "Bugün için görev yok"
                            TodayTaskFilter.WORK -> "Bugün için iş görevi yok"
                            TodayTaskFilter.PRIVATE -> "Özel görev listesi ferah"
                        },
                        accent = activeAccent,
                        onAction = onQuickAdd
                    )
                } else {
                    CollapsibleTaskList(
                        tasks = filteredTasks,
                        accentForTask = { task ->
                            if (task.category == TaskCategory.WORK) colors.accentWork else colors.accentPrivate
                        },
                        summaryAccent = activeAccent,
                        viewModel = viewModel,
                        onDeletedWithUndo = onDeletedWithUndo,
                        onLongPress = onLongPress
                    )
                }
            }
        }

        // Daily Schedule Card
        item(key = "schedule_card") {
            ZenCard(modifier = Modifier.padding(horizontal = 16.dp), accentGlow = colors.accentWater) {
                SectionHeaderRow(
                    title = "Günlük Program",
                    badgeText = "${planner.schedule.count { log.doneScheduleIds.contains(it.id) }}/${planner.schedule.size}",
                    accent = colors.accentWater,
                    softAccent = colors.pastelSky
                )
                Spacer(Modifier.height(10.dp))
                if (planner.schedule.isEmpty()) {
                    CompactEmptyHintRow(
                        icon = Icons.Outlined.Schedule,
                        text = "Zaman bloğu eklenmedi",
                        accent = colors.accentWater,
                        onAction = onQuickAdd
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        planner.schedule.forEach { block ->
                            val isDone = log.doneScheduleIds.contains(block.id)
                            ZenSwipeRow(
                                itemKey = "sched_${block.id}",
                                isCompleted = isDone,
                                completeAccent = colors.accentWater,
                                onSwipeComplete = { viewModel.toggleSchedule(block.id) },
                                onSwipeDelete = {
                                    viewModel.deleteSchedule(block.id)
                                    onDeletedWithUndo("Program bloğu silindi")
                                },
                                onClick = { viewModel.toggleSchedule(block.id) },
                                onLongClick = { onLongPress(LongPressItem.ScheduleItem(block)) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(colors.surfaceSoft.copy(alpha = 0.85f))
                                        .padding(horizontal = 12.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isDone) colors.subtle else colors.pastelSky
                                    ) {
                                        Text(
                                            text = block.time,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isDone) colors.inkMuted else colors.accentWater,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = block.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                                            ),
                                            color = if (isDone) colors.inkMuted else colors.inkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = block.duration,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.inkMuted
                                        )
                                    }
                                    ZenCheckbox(
                                        checked = isDone,
                                        accentColor = colors.accentWater,
                                        onClick = { viewModel.toggleSchedule(block.id) },
                                        circular = true
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Daily Trackers Card
        item(key = "trackers_card") {
            ZenCard(modifier = Modifier.padding(horizontal = 16.dp), accentGlow = colors.accentSelfCare) {
                SectionHeaderRow(
                    title = "Günlük Takipçiler",
                    badgeText = "${planner.trackerChecks.count { log.doneTrackerIds.contains(it.id) }}/${planner.trackerChecks.size}",
                    accent = colors.accentSelfCare,
                    softAccent = colors.pastelLavender
                )
                Spacer(Modifier.height(10.dp))
                if (planner.trackerChecks.isEmpty()) {
                    CompactEmptyHintRow(
                        icon = Icons.Outlined.CheckCircle,
                        text = "Günlük takipçi eklenmedi",
                        accent = colors.accentSelfCare,
                        onAction = onQuickAdd
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        planner.trackerChecks.forEach { tr ->
                            val isDone = log.doneTrackerIds.contains(tr.id)
                            ZenSwipeRow(
                                itemKey = "tr_${tr.id}",
                                isCompleted = isDone,
                                completeAccent = colors.accentSelfCare,
                                onSwipeComplete = { viewModel.toggleTrackerCheck(tr.id) },
                                onSwipeDelete = {
                                    viewModel.deleteTrackerCheck(tr.id)
                                    onDeletedWithUndo("Takipçi silindi")
                                },
                                onClick = { viewModel.toggleTrackerCheck(tr.id) },
                                onLongClick = { onLongPress(LongPressItem.TrackerItem(tr)) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(colors.surfaceSoft.copy(alpha = 0.85f))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ZenCheckbox(
                                        checked = isDone,
                                        accentColor = colors.accentSelfCare,
                                        onClick = { viewModel.toggleTrackerCheck(tr.id) },
                                        circular = true
                                    )
                                    Text(
                                        text = tr.label,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                                        ),
                                        color = if (isDone) colors.inkMuted else colors.inkPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Optional Finance Card on Today
        if (planner.showFinanceCardOnToday) {
            item(key = "finance_today_card") {
                val monthKey = DateUtils.getMonthKey(selectedIso)
                val monthExp = planner.expenses.filter { it.date.startsWith(monthKey) }.sumOf { it.amount }
                val monthInc = planner.incomes.filter { it.date.startsWith(monthKey) }.sumOf { it.amount }
                ZenCard(
                    accentGlow = colors.accentFinance,
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .clickable { onNavigate(TabId.FINANCE) }
                ) {
                    SectionHeaderRow(
                        title = "Aylık Finans Özeti",
                        badgeText = "Detay",
                        accent = colors.accentFinance,
                        softAccent = colors.pastelSage
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Gelir", style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                            Text(
                                CurrencyUtils.formatTRY(monthInc),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.accentWork
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Gider", style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                            Text(
                                CurrencyUtils.formatTRY(monthExp),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.accentPrivate
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactEmptyHintRow(
    icon: ImageVector,
    text: String,
    accent: Color,
    onAction: (() -> Unit)? = null
) {
    val colors = ZenTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceSoft.copy(alpha = 0.65f))
            .then(if (onAction != null) Modifier.clickable(onClick = onAction) else Modifier)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent.copy(alpha = 0.8f),
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkMuted,
            modifier = Modifier.weight(1f)
        )
        if (onAction != null) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "Ekle",
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun CollapsibleTaskList(
    tasks: List<Task>,
    accentForTask: (Task) -> Color,
    summaryAccent: Color,
    viewModel: PlannerViewModel,
    onDeletedWithUndo: (String) -> Unit,
    onLongPress: (LongPressItem) -> Unit
) {
    val colors = ZenTheme.colors
    val activeTasks = tasks.filter { !it.done }
    val doneTasks = tasks.filter { it.done }
    var showCompleted by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (activeTasks.isEmpty() && doneTasks.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surfaceSoft.copy(alpha = 0.6f))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Outlined.TaskAlt, null, tint = summaryAccent, modifier = Modifier.size(16.dp))
                Text(
                    text = "Tüm görevler tamamlandı",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = colors.inkMuted
                )
            }
        } else {
            activeTasks.forEach { task ->
                SwipeableTaskRow(
                    task = task,
                    accent = accentForTask(task),
                    onToggle = { viewModel.toggleTask(task.id) },
                    onDelete = {
                        viewModel.deleteTask(task.id)
                        onDeletedWithUndo("Görev silindi")
                    },
                    onLongClick = { onLongPress(LongPressItem.TaskItem(task)) }
                )
            }
        }

        if (doneTasks.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showCompleted = !showCompleted }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Tamamlananlar (${doneTasks.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.inkMuted
                )
                Icon(
                    imageVector = if (showCompleted) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = colors.inkMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
            AnimatedVisibility(visible = showCompleted) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    doneTasks.forEach { task ->
                        SwipeableTaskRow(
                            task = task,
                            accent = accentForTask(task),
                            onToggle = { viewModel.toggleTask(task.id) },
                            onDelete = {
                                viewModel.deleteTask(task.id)
                                onDeletedWithUndo("Görev silindi")
                            },
                            onLongClick = { onLongPress(LongPressItem.TaskItem(task)) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStatChip(
    label: String,
    pct: Int,
    accent: Color,
    pastelBg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = ZenTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = pastelBg.copy(alpha = if (colors.isDark) 0.9f else 0.85f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "%$pct",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = colors.inkMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SectionHeaderRow(
    title: String,
    badgeText: String,
    accent: Color,
    softAccent: Color,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    val colors = ZenTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.inkPrimary
            )
            Surface(shape = CircleShape, color = softAccent) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        if (actionText != null && onAction != null) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun SwipeableTaskRow(
    task: Task,
    accent: Color,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = ZenTheme.colors
    val prioColor = when (task.priority) {
        TaskPriority.HIGH -> colors.accentPrivate
        TaskPriority.MEDIUM -> colors.accentFitness
        TaskPriority.LOW -> colors.inkMuted
    }
    ZenSwipeRow(
        itemKey = "task_${task.id}",
        isCompleted = task.done,
        completeAccent = accent,
        onSwipeComplete = onToggle,
        onSwipeDelete = onDelete,
        onClick = onToggle,
        onLongClick = onLongClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surfaceSoft.copy(alpha = 0.85f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ZenCheckbox(
                checked = task.done,
                accentColor = accent,
                onClick = onToggle
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (task.done) colors.inkMuted else colors.inkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!task.reminderTime.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Alarm,
                            contentDescription = "Hatırlatıcı saati",
                            tint = if (task.done) colors.inkMuted else accent,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = task.reminderTime,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if (task.done) colors.inkMuted else accent
                        )
                    }
                }
            }
            Surface(
                shape = CircleShape,
                color = prioColor.copy(alpha = 0.14f)
            ) {
                Text(
                    text = task.priority.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = prioColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}
