package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
    val todayIso = DateUtils.getTodayIso()
    val selectedIso = uiState.selectedDateIso

    val dayTasks = planner.tasks.filter { !it.carryover && it.dueDate == selectedIso }
    val workTasks = dayTasks.filter { it.category == TaskCategory.WORK }
    val privateTasks = dayTasks.filter { it.category == TaskCategory.PRIVATE }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("today_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Swipeable Week Strip + Pastel Frosted Hero Balance Card
        item(key = "hero_swipe_section") {
            SwipeDateContainer(
                targetState = selectedIso,
                onSwipePrevious = { viewModel.shiftDay(-1) },
                onSwipeNext = { viewModel.shiftDay(1) }
            ) { currentIso ->
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Week Day Strip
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
                                if (currentIso != todayIso) {
                                    Surface(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.goToToday()
                                        },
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

                    // Frosted Dot-Grid Hero Balance Card
                    ZenCard(
                        padding = PaddingValues(18.dp),
                        accentGlow = colors.accentWork,
                        showDotGrid = true
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "GÜNLÜK DENGE",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                                    color = colors.inkMuted
                                )
                                Text(
                                    text = "%${uiState.metrics.dailyPct}",
                                    style = MaterialTheme.typography.displayLarge,
                                    color = colors.inkPrimary
                                )
                                Text(
                                    text = "← Gün değiştirmek için kaydır →",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkMuted
                                )
                            }
                            ZenStonesCanvas(percentage = uiState.metrics.dailyPct)
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MiniStatChip("İş", uiState.metrics.workPct, colors.accentWork, colors.pastelSage, Modifier.weight(1f)) {
                                onNavigate(TabId.WORK)
                            }
                            MiniStatChip("Özel", uiState.metrics.privatePct, colors.accentPrivate, colors.pastelPeach, Modifier.weight(1f)) {}
                            MiniStatChip("Bakım", uiState.metrics.selfCarePct, colors.accentSelfCare, colors.pastelLavender, Modifier.weight(1f)) {
                                onNavigate(TabId.SELFCARE)
                            }
                            MiniStatChip("Spor", uiState.metrics.fitnessPct, colors.accentFitness, colors.pastelAmber, Modifier.weight(1f)) {
                                onNavigate(TabId.FITNESS)
                            }
                        }
                    }
                }
            }
        }

        // Water & Mood Pastel Dual Row
        item(key = "water_mood_row") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Water Card
                ZenCard(
                    modifier = Modifier.weight(1f),
                    padding = PaddingValues(15.dp),
                    accentGlow = colors.accentWater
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
                            Icon(Icons.Outlined.WaterDrop, null, tint = colors.accentWater, modifier = Modifier.size(18.dp))
                            Text("Su", style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
                        }
                        Text(
                            text = "${log.waterGlasses}/${planner.waterGoal}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.accentWater
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    ZenProgressBar(
                        percentage = ((log.waterGlasses.toFloat() / planner.waterGoal.coerceAtLeast(1)) * 100).toInt(),
                        accentColor = colors.accentWater
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.changeWater(-1)
                            },
                            modifier = Modifier.weight(1f).height(40.dp).testTag("water_minus_btn"),
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surfaceSoft
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Remove, "Su azalt", tint = colors.inkPrimary, modifier = Modifier.size(18.dp))
                            }
                        }
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.changeWater(1)
                            },
                            modifier = Modifier.weight(1f).height(40.dp).testTag("water_plus_btn"),
                            shape = RoundedCornerShape(14.dp),
                            color = colors.pastelSky
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Add, "Su ekle", tint = colors.accentWater, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // Mood Card
                ZenCard(
                    modifier = Modifier.weight(1f),
                    padding = PaddingValues(15.dp),
                    accentGlow = colors.accentSelfCare
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Outlined.Mood, null, tint = colors.accentSelfCare, modifier = Modifier.size(18.dp))
                        Text("Ruh Hali", style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
                    }
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                modifier = Modifier.fillMaxWidth().height(30.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) moodColor else colors.surfaceSoft
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = mood.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) Color.White else colors.inkMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Work Tasks Card
        item(key = "work_tasks_card") {
            ZenCard(accentGlow = colors.accentWork) {
                SectionHeaderRow(
                    title = "İş Görevleri",
                    badgeText = "${workTasks.count { it.done }}/${workTasks.size}",
                    accent = colors.accentWork,
                    softAccent = colors.pastelSage,
                    actionText = "Tümü",
                    onAction = { onNavigate(TabId.WORK) }
                )
                Spacer(Modifier.height(10.dp))
                if (workTasks.isEmpty()) {
                    CompactEmptyHintRow(
                        icon = Icons.Outlined.TaskAlt,
                        text = "Bugün için iş görevi yok",
                        accent = colors.accentWork,
                        onAction = onQuickAdd
                    )
                } else {
                    CollapsibleTaskList(
                        tasks = workTasks,
                        accent = colors.accentWork,
                        viewModel = viewModel,
                        onDeletedWithUndo = onDeletedWithUndo,
                        onLongPress = onLongPress
                    )
                }
            }
        }

        // Private Tasks Card
        item(key = "private_tasks_card") {
            ZenCard(accentGlow = colors.accentPrivate) {
                SectionHeaderRow(
                    title = "Özel Görevler",
                    badgeText = "${privateTasks.count { it.done }}/${privateTasks.size}",
                    accent = colors.accentPrivate,
                    softAccent = colors.pastelPeach
                )
                Spacer(Modifier.height(10.dp))
                if (privateTasks.isEmpty()) {
                    CompactEmptyHintRow(
                        icon = Icons.Outlined.FavoriteBorder,
                        text = "Özel görev listesi ferah",
                        accent = colors.accentPrivate,
                        onAction = onQuickAdd
                    )
                } else {
                    CollapsibleTaskList(
                        tasks = privateTasks,
                        accent = colors.accentPrivate,
                        viewModel = viewModel,
                        onDeletedWithUndo = onDeletedWithUndo,
                        onLongPress = onLongPress
                    )
                }
            }
        }

        // Daily Schedule Card
        item(key = "schedule_card") {
            ZenCard(accentGlow = colors.accentWater) {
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
            ZenCard(accentGlow = colors.accentSelfCare) {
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
                    modifier = Modifier.clickable { onNavigate(TabId.FINANCE) }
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
    tasks: List<TaskItem>,
    accent: Color,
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
                Icon(Icons.Outlined.TaskAlt, null, tint = accent, modifier = Modifier.size(16.dp))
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
                    accent = accent,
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
                            accent = accent,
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
