package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Spa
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
import com.example.model.RoutinePeriod
import com.example.model.RoutineStep
import com.example.ui.components.*
import com.example.ui.theme.ZenTheme
import com.example.viewmodel.PlannerUiState
import com.example.viewmodel.PlannerViewModel

@Composable
fun SelfCareScreen(
    uiState: PlannerUiState,
    viewModel: PlannerViewModel,
    onLongPress: (LongPressItem) -> Unit,
    onDeletedWithUndo: (String) -> Unit,
    onQuickAdd: () -> Unit
) {
    val colors = ZenTheme.colors
    val steps = uiState.planner.routineSteps
    val doneIds = uiState.currentDayLog.doneRoutineIds
    val doneCount = steps.count { doneIds.contains(it.id) }
    val pct = uiState.metrics.selfCarePct
    val deletedStepMsg = stringResource(R.string.selfcare_undo_step)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("selfcare_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "selfcare_hero") {
            ZenCard(accentGlow = colors.accentSelfCare, showDotGrid = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.selfcare_eyebrow),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkMuted
                        )
                        Text(
                            text = stringResource(R.string.selfcare_done_summary, doneCount, steps.size),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.inkPrimary
                        )
                    }
                    Surface(shape = CircleShape, color = colors.pastelLavender) {
                        Text(
                            text = stringResource(R.string.today_pct_badge, pct),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.accentSelfCare,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                ZenProgressBar(percentage = pct, accentColor = colors.accentSelfCare)
            }
        }

        RoutinePeriod.entries.forEach { period ->
            val group = steps.filter { it.period == period }
            item(key = "routine_${period.name}") {
                ZenCard(accentGlow = colors.accentSelfCare) {
                    SectionHeaderRow(
                        title = stringResource(period.labelRes),
                        badgeText = "${group.count { doneIds.contains(it.id) }}/${group.size}",
                        accent = colors.accentSelfCare,
                        softAccent = colors.pastelLavender
                    )
                    Spacer(Modifier.height(10.dp))
                    if (group.isEmpty()) {
                        ZenEmptyState(
                            icon = Icons.Outlined.Spa,
                            title = stringResource(R.string.selfcare_empty_title),
                            subtitle = stringResource(R.string.selfcare_empty_sub),
                            accentColor = colors.accentSelfCare,
                            actionLabel = stringResource(R.string.selfcare_add_cta),
                            onAction = onQuickAdd
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            group.forEach { step ->
                                val isDone = doneIds.contains(step.id)
                                SwipeableRoutineRow(
                                    step = step,
                                    isDone = isDone,
                                    onToggle = { viewModel.toggleRoutineStep(step.id) },
                                    onDelete = {
                                        viewModel.deleteRoutineStep(step.id)
                                        onDeletedWithUndo(deletedStepMsg)
                                    },
                                    onLongClick = { onLongPress(LongPressItem.Routine(step)) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SwipeableRoutineRow(
    step: RoutineStep,
    isDone: Boolean,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = ZenTheme.colors
    ZenSwipeRow(
        itemKey = "routine_${step.id}",
        isCompleted = isDone,
        completeAccent = colors.accentSelfCare,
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
                checked = isDone,
                accentColor = colors.accentSelfCare,
                onClick = onToggle,
                circular = true
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = step.name,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (isDone) colors.inkMuted else colors.inkPrimary
                )
                step.productNote?.let { note ->
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted
                    )
                }
            }
            Surface(shape = CircleShape, color = colors.pastelLavender) {
                Text(
                    text = stringResource(step.tag.labelRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentSelfCare,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }
    }
}
