package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.*
import com.example.ui.theme.ZenTheme
import com.example.util.DateUtils
import com.example.viewmodel.PlannerUiState
import com.example.viewmodel.PlannerViewModel

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HabitsScreen(
    uiState: PlannerUiState,
    viewModel: PlannerViewModel,
    onLongPress: (LongPressItem) -> Unit,
    onDeletedWithUndo: (String) -> Unit,
    onQuickAdd: () -> Unit
) {
    val colors = ZenTheme.colors
    val haptic = LocalHapticFeedback.current
    val habits = uiState.planner.habits
    val totalChecks = habits.sumOf { h -> h.days.count { it } }
    val maxChecks = (habits.size * 7).coerceAtLeast(1)
    val pct = if (habits.isEmpty()) 0 else (totalChecks * 100) / maxChecks
    val todayIdx = DateUtils.getDayOfWeekIndex(DateUtils.getTodayIso())

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("habits_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "habits_hero") {
            ZenCard(accentGlow = colors.accentWork, showDotGrid = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("HAFTALIK RİTİM", style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                        Text(
                            text = "$totalChecks / ${habits.size * 7} tik",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.inkPrimary
                        )
                        Text(
                            text = "Düzenlemek veya silmek için alışkanlığa uzun bas",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkMuted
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
                Spacer(Modifier.height(10.dp))
                ZenProgressBar(percentage = pct, accentColor = colors.accentWork)
            }
        }

        if (habits.isEmpty()) {
            item(key = "habits_empty") {
                ZenCard(accentGlow = colors.accentWork) {
                    ZenEmptyState(
                        icon = Icons.Outlined.AutoAwesome,
                        title = "Henüz alışkanlık yok",
                        subtitle = "+ butonundan yeni bir günlük alışkanlık başlat",
                        accentColor = colors.accentWork,
                        actionLabel = "Alışkanlık Ekle",
                        onAction = onQuickAdd
                    )
                }
            }
        } else {
            habits.forEach { habit ->
                item(key = "habit_${habit.id}") {
                    val weekCount = habit.days.count { it }
                    ZenSwipeRow(
                        itemKey = "habit_row_${habit.id}",
                        onSwipeDelete = {
                            viewModel.deleteHabit(habit.id)
                            onDeletedWithUndo("Alışkanlık silindi")
                        },
                        onLongClick = { onLongPress(LongPressItem.Habit(habit)) }
                    ) {
                        ZenCard(
                            padding = PaddingValues(16.dp),
                            accentGlow = colors.accentWork,
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.toggleHabitDay(habit.id, todayIdx)
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onLongPress(LongPressItem.Habit(habit))
                                    }
                                )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = habit.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.inkPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(shape = CircleShape, color = colors.pastelSage) {
                                    Text(
                                        text = "$weekCount / 7",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.accentWork,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DateUtils.DAY_NAMES_SHORT.forEachIndexed { idx, dayLabel ->
                                    val checked = habit.days.getOrNull(idx) == true
                                    val isToday = idx == todayIdx
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                when {
                                                    checked -> colors.accentWork
                                                    isToday -> colors.pastelSage
                                                    else -> colors.surfaceSoft
                                                }
                                            )
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                viewModel.toggleHabitDay(habit.id, idx)
                                            }
                                            .padding(vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = dayLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = if (checked) Color.White.copy(alpha = 0.9f) else colors.inkMuted
                                        )
                                        Box(
                                            modifier = Modifier.size(16.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (checked) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = "Tamamlandı",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(colors.inkMuted.copy(alpha = 0.25f))
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
