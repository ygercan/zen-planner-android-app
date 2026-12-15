package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.TaskCategory
import com.example.ui.components.*
import com.example.ui.theme.ZenTheme
import com.example.viewmodel.PlannerUiState
import com.example.viewmodel.PlannerViewModel

@Composable
fun WorkScreen(
    uiState: PlannerUiState,
    viewModel: PlannerViewModel,
    onLongPress: (LongPressItem) -> Unit,
    onDeletedWithUndo: (String) -> Unit,
    onQuickAdd: () -> Unit
) {
    val colors = ZenTheme.colors
    val todayIso = uiState.todayIso
    var filterWeek by remember { mutableStateOf(false) }
    var categoryFilter by remember { mutableStateOf<TaskCategory?>(null) }

    val matchingTasks = uiState.planner.tasks.filter { task ->
        categoryFilter == null || task.category == categoryFilter
    }
    val carryover = matchingTasks.filter { it.carryover && !it.done }
    val weekIsoSet = uiState.weekDays.map { it.iso }.toSet()
    val focusTasks = if (filterWeek) {
        matchingTasks.filter { !it.carryover && weekIsoSet.contains(it.dueDate) }
    } else {
        matchingTasks.filter { !it.carryover && it.dueDate == uiState.selectedDateIso }
    }
    val upcoming = matchingTasks.filter { !it.carryover && it.dueDate > todayIso && !focusTasks.contains(it) }
    val doneCount = focusTasks.count { it.done }
    val pct = if (focusTasks.isEmpty()) 0 else (doneCount * 100) / focusTasks.size

    val deletedTaskMsg = stringResource(R.string.today_undo_task)
    val deletedCarryoverMsg = stringResource(R.string.tasks_undo_carryover)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("work_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Pastel Glass Tasks Focus Hero
        item(key = "work_hero") {
            ZenCard(accentGlow = colors.accentWork, showDotGrid = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.tasks_eyebrow),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkMuted
                        )
                        Text(
                            text = stringResource(R.string.tasks_done_summary, doneCount, focusTasks.size),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.inkPrimary
                        )
                    }
                    Surface(shape = CircleShape, color = colors.pastelSage) {
                        Text(
                            text = stringResource(R.string.today_pct_badge, pct),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.accentWork,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                ZenProgressBar(percentage = pct, accentColor = colors.accentWork)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ZenPillButton(
                        label = stringResource(R.string.tasks_scope_day),
                        selected = !filterWeek,
                        onClick = { filterWeek = false },
                        activeColor = colors.accentWork,
                        activeTextColor = Color.White
                    )
                    ZenPillButton(
                        label = stringResource(R.string.tasks_scope_week),
                        selected = filterWeek,
                        onClick = { filterWeek = true },
                        activeColor = colors.accentWork,
                        activeTextColor = Color.White
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ZenPillButton(
                        label = stringResource(R.string.task_cat_all),
                        selected = categoryFilter == null,
                        onClick = { categoryFilter = null },
                        activeColor = colors.accentWork,
                        activeTextColor = Color.White
                    )
                    ZenPillButton(
                        label = stringResource(R.string.task_cat_work),
                        selected = categoryFilter == TaskCategory.WORK,
                        onClick = { categoryFilter = TaskCategory.WORK },
                        activeColor = colors.accentWork,
                        activeTextColor = Color.White
                    )
                    ZenPillButton(
                        label = stringResource(R.string.task_cat_private),
                        selected = categoryFilter == TaskCategory.PRIVATE,
                        onClick = { categoryFilter = TaskCategory.PRIVATE },
                        activeColor = colors.accentPrivate,
                        activeTextColor = Color.White
                    )
                }
            }
        }

        // Carryover Tasks Card
        if (carryover.isNotEmpty()) {
            item(key = "work_carryover") {
                ZenCard(accentGlow = colors.accentFitness) {
                    SectionHeaderRow(
                        title = stringResource(R.string.tasks_carryover_title),
                        badgeText = "${carryover.size}",
                        accent = colors.accentFitness,
                        softAccent = colors.pastelAmber
                    )
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        carryover.forEach { task ->
                            val rowAccent = if (task.category == TaskCategory.WORK) colors.accentWork else colors.accentPrivate
                            ZenSwipeRow(
                                itemKey = "carry_${task.id}",
                                completeAccent = rowAccent,
                                onSwipeComplete = { viewModel.moveCarryoverToToday(task.id) },
                                onSwipeDelete = {
                                    viewModel.deleteTask(task.id)
                                    onDeletedWithUndo(deletedCarryoverMsg)
                                },
                                onLongClick = { onLongPress(LongPressItem.TaskItem(task)) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(colors.surfaceSoft.copy(alpha = 0.85f))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.inkPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                                    )
                                    ZenPillButton(
                                        label = stringResource(R.string.tasks_move_today),
                                        selected = true,
                                        onClick = { viewModel.moveCarryoverToToday(task.id) },
                                        activeColor = rowAccent,
                                        activeTextColor = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Active Focus Tasks
        item(key = "work_focus_list") {
            ZenCard(accentGlow = colors.accentWork) {
                SectionHeaderRow(
                    title = stringResource(
                        if (filterWeek) R.string.tasks_focus_list_week else R.string.tasks_focus_list_day
                    ),
                    badgeText = "${focusTasks.size}",
                    accent = colors.accentWork,
                    softAccent = colors.pastelSage
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.tasks_gesture_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkMuted
                )
                Spacer(Modifier.height(10.dp))
                if (focusTasks.isEmpty()) {
                    ZenEmptyState(
                        icon = Icons.Outlined.TaskAlt,
                        title = stringResource(R.string.tasks_empty_title),
                        subtitle = stringResource(R.string.tasks_empty_sub),
                        accentColor = colors.accentWork,
                        actionLabel = stringResource(R.string.tasks_add_cta),
                        onAction = onQuickAdd
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        focusTasks.forEach { task ->
                            val rowAccent = if (task.category == TaskCategory.WORK) colors.accentWork else colors.accentPrivate
                            SwipeableTaskRow(
                                task = task,
                                accent = rowAccent,
                                onToggle = { viewModel.toggleTask(task.id) },
                                onDelete = {
                                    viewModel.deleteTask(task.id)
                                    onDeletedWithUndo(deletedTaskMsg)
                                },
                                onLongClick = { onLongPress(LongPressItem.TaskItem(task)) }
                            )
                        }
                    }
                }
            }
        }

        // Upcoming Tasks
        if (upcoming.isNotEmpty()) {
            item(key = "work_upcoming") {
                ZenCard(accentGlow = colors.accentWater) {
                    SectionHeaderRow(
                        title = stringResource(R.string.tasks_upcoming_title),
                        badgeText = "${upcoming.size}",
                        accent = colors.accentWater,
                        softAccent = colors.pastelSky
                    )
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        upcoming.forEach { task ->
                            val rowAccent = if (task.category == TaskCategory.WORK) colors.accentWork else colors.accentPrivate
                            SwipeableTaskRow(
                                task = task,
                                accent = rowAccent,
                                onToggle = { viewModel.toggleTask(task.id) },
                                onDelete = {
                                    viewModel.deleteTask(task.id)
                                    onDeletedWithUndo(deletedTaskMsg)
                                },
                                onLongClick = { onLongPress(LongPressItem.TaskItem(task)) }
                            )
                        }
                    }
                }
            }
        }
    }
}
