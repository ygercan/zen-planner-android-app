package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.WorkoutEntry
import com.example.model.WorkoutType
import com.example.ui.components.*
import com.example.ui.theme.ZenTheme
import com.example.viewmodel.PlannerUiState
import com.example.viewmodel.PlannerViewModel

@Composable
fun FitnessScreen(
    uiState: PlannerUiState,
    viewModel: PlannerViewModel,
    onLongPress: (LongPressItem) -> Unit,
    onDeletedWithUndo: (String) -> Unit,
    onQuickAdd: () -> Unit
) {
    val colors = ZenTheme.colors
    val workouts = uiState.planner.workouts
    val doneWorkouts = workouts.filter { it.done }
    val totalMin = doneWorkouts.sumOf { it.durationMin }
    val goal = uiState.planner.weeklyWorkoutGoal
    val pct = uiState.metrics.fitnessPct
    val deletedWorkoutMsg = stringResource(R.string.fitness_undo_workout)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("fitness_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "fitness_hero") {
            ZenCard(accentGlow = colors.accentFitness, showDotGrid = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.fitness_eyebrow),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkMuted
                        )
                        Text(
                            text = stringResource(R.string.fitness_done_summary, doneWorkouts.size, goal),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.inkPrimary
                        )
                        Text(
                            text = stringResource(R.string.fitness_total_min, totalMin),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkMuted
                        )
                    }
                    Surface(shape = CircleShape, color = colors.pastelAmber) {
                        Text(
                            text = stringResource(R.string.today_pct_badge, pct),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.accentFitness,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                ZenProgressBar(percentage = pct, accentColor = colors.accentFitness)
            }
        }

        item(key = "fitness_list") {
            ZenCard(accentGlow = colors.accentFitness) {
                SectionHeaderRow(
                    title = stringResource(R.string.fitness_log_title),
                    badgeText = "${workouts.size}",
                    accent = colors.accentFitness,
                    softAccent = colors.pastelAmber
                )
                Spacer(Modifier.height(10.dp))
                if (workouts.isEmpty()) {
                    ZenEmptyState(
                        icon = Icons.Outlined.FitnessCenter,
                        title = stringResource(R.string.fitness_empty_title),
                        subtitle = stringResource(R.string.fitness_empty_sub),
                        accentColor = colors.accentFitness,
                        actionLabel = stringResource(R.string.fitness_add_cta),
                        onAction = onQuickAdd
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        workouts.forEach { entry ->
                            SwipeableWorkoutRow(
                                entry = entry,
                                onToggle = { viewModel.toggleWorkout(entry.id) },
                                onDelete = {
                                    viewModel.deleteWorkout(entry.id)
                                    onDeletedWithUndo(deletedWorkoutMsg)
                                },
                                onLongClick = { onLongPress(LongPressItem.Workout(entry)) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SwipeableWorkoutRow(
    entry: WorkoutEntry,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = ZenTheme.colors
    val typeAccent = when (entry.type) {
        WorkoutType.KUVVET -> colors.accentFitness
        WorkoutType.KARDIYO -> colors.accentPrivate
        WorkoutType.MOBILITE -> colors.accentSelfCare
    }
    ZenSwipeRow(
        itemKey = "worko_${entry.id}",
        isCompleted = entry.done,
        completeAccent = colors.accentFitness,
        onSwipeComplete = onToggle,
        onSwipeDelete = onDelete,
        onClick = onToggle,
        onLongClick = onLongClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surfaceSoft.copy(alpha = 0.85f))
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ZenCheckbox(
                checked = entry.done,
                accentColor = colors.accentFitness,
                onClick = onToggle,
                circular = true
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.activity,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Medium,
                        textDecoration = if (entry.done) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (entry.done) colors.inkMuted else colors.inkPrimary
                )
                Text(
                    text = stringResource(R.string.fitness_duration_min, entry.durationMin),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkMuted
                )
            }
            Surface(shape = CircleShape, color = typeAccent.copy(alpha = 0.16f)) {
                Text(
                    text = stringResource(entry.type.labelRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = typeAccent,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }
    }
}
