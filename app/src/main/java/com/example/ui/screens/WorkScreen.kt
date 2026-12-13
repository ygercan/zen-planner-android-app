package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.TaskCategory
import com.example.ui.components.*
import com.example.ui.theme.ZenTheme
import com.example.util.DateUtils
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
    val todayIso = DateUtils.getTodayIso()
    var filterWeek by remember { mutableStateOf(false) }

    val allWork = uiState.planner.tasks.filter { it.category == TaskCategory.WORK }
    val carryover = allWork.filter { it.carryover && !it.done }
    val weekIsoSet = uiState.weekDays.map { it.iso }.toSet()
    val focusTasks = if (filterWeek) {
        allWork.filter { !it.carryover && weekIsoSet.contains(it.dueDate) }
    } else {
        allWork.filter { !it.carryover && it.dueDate == uiState.selectedDateIso }
    }
    val upcoming = allWork.filter { !it.carryover && it.dueDate > todayIso && !focusTasks.contains(it) }
    val doneCount = focusTasks.count { it.done }
    val pct = if (focusTasks.isEmpty()) 0 else (doneCount * 100) / focusTasks.size

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("work_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Pastel Glass Work Focus Hero
        item(key = "work_hero") {
            ZenCard(accentGlow = colors.accentWork, showDotGrid = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "İŞ AKIŞI",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkMuted
                        )
                        Text(
                            text = "$doneCount / ${focusTasks.size} tamamlandı",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.inkPrimary
                        )
                    }
                    Surface(shape = CircleShape, color = colors.pastelSage) {
                        Text(
                            text = "%$pct",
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
                        label = "Seçili Gün",
                        selected = !filterWeek,
                        onClick = { filterWeek = false },
                        activeColor = colors.accentWork,
                        activeTextColor = Color.White
                    )
                    ZenPillButton(
                        label = "Bu Hafta",
                        selected = filterWeek,
                        onClick = { filterWeek = true },
                        activeColor = colors.accentWork,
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
                        title = "Devreden Görevler",
                        badgeText = "${carryover.size}",
                        accent = colors.accentFitness,
                        softAccent = colors.pastelAmber
                    )
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        carryover.forEach { task ->
                            ZenSwipeRow(
                                itemKey = "carry_${task.id}",
                                completeAccent = colors.accentWork,
                                onSwipeComplete = { viewModel.moveCarryoverToToday(task.id) },
                                onSwipeDelete = {
                                    viewModel.deleteTask(task.id)
                                    onDeletedWithUndo("Devreden görev silindi")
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
                                        label = "Bugüne Al",
                                        selected = true,
                                        onClick = { viewModel.moveCarryoverToToday(task.id) },
                                        activeColor = colors.accentWork,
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
                    title = if (filterWeek) "Haftalık İş Görevleri" else "Odak Görevleri",
                    badgeText = "${focusTasks.size}",
                    accent = colors.accentWork,
                    softAccent = colors.pastelSage
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Sağa kaydır tamamla • Sola kaydır sil • Uzun bas düzenle",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkMuted
                )
                Spacer(Modifier.height(10.dp))
                if (focusTasks.isEmpty()) {
                    ZenEmptyState(
                        icon = Icons.Outlined.WorkOutline,
                        title = "İş listen tertemiz",
                        subtitle = "Sağ alttaki + butonuyla hemen görev ekle",
                        accentColor = colors.accentWork,
                        actionLabel = "Görev Ekle",
                        onAction = onQuickAdd
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        focusTasks.forEach { task ->
                            SwipeableTaskRow(
                                task = task,
                                accent = colors.accentWork,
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

        // Upcoming Tasks
        if (upcoming.isNotEmpty()) {
            item(key = "work_upcoming") {
                ZenCard(accentGlow = colors.accentWater) {
                    SectionHeaderRow(
                        title = "Yaklaşan Görevler",
                        badgeText = "${upcoming.size}",
                        accent = colors.accentWater,
                        softAccent = colors.pastelSky
                    )
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        upcoming.forEach { task ->
                            SwipeableTaskRow(
                                task = task,
                                accent = colors.accentWater,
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
}
