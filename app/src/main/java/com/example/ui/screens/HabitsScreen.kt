package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.HabitBadgeId
import com.example.model.HabitItem
import com.example.model.HabitStreakEngine
import com.example.model.HabitStreakStats
import com.example.model.WeekDayInfo
import com.example.ui.components.*
import com.example.ui.theme.ZenTheme
import com.example.util.DateUtils
import com.example.util.LocalAppLocale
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
    val context = LocalContext.current
    val appLocale = LocalAppLocale.current
    val haptic = LocalHapticFeedback.current
    val habits = uiState.planner.habits
    val todayIso = uiState.todayIso
    val currentWeekDays = DateUtils.getWeekDays(todayIso, appLocale)
    val todayIdx = DateUtils.getDayOfWeekIndex(todayIso)

    val habitStatsMap = habits.associateWith { HabitStreakEngine.computeStats(it, todayIso, currentWeekDays) }
    val activeTopStreak = habitStatsMap.values.maxOfOrNull { it.currentStreak } ?: 0
    val allTimeBestStreak = habitStatsMap.values.maxOfOrNull { it.bestStreak } ?: 0
    val todayDoneCount = habitStatsMap.values.count { it.isTodayCompleted }

    val totalWeekChecks = habits.sumOf { h ->
        val dates = HabitStreakEngine.effectiveDateSet(h, currentWeekDays)
        currentWeekDays.count { dates.contains(it.iso) }
    }
    val maxWeekChecks = (habits.size * 7).coerceAtLeast(1)
    val pct = if (habits.isEmpty()) 0 else (totalWeekChecks * 100) / maxWeekChecks

    val earnedNow = HabitStreakEngine.evaluateEarnedBadges(habits, todayIso)
    val unlockedSet = (uiState.planner.unlockedHabitBadges.mapNotNull { HabitBadgeId.fromKey(it) } + earnedNow).toSet()
    val deletedHabitMsg = stringResource(R.string.habits_undo_habit)

    val flameTransition = rememberInfiniteTransition(label = "flame_pulse")
    val flameScale by flameTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flame_scale"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("habits_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Hero Streak & Rhythm Card
        item(key = "habits_hero") {
            ZenCard(accentGlow = colors.accentFitness, showDotGrid = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(colors.accentFitness, colors.accentPrivate)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = stringResource(R.string.habits_streak_icon_desc),
                                tint = Color.White,
                                modifier = Modifier
                                    .size(30.dp)
                                    .scale(if (activeTopStreak > 0) flameScale else 1f)
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.habits_eyebrow),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkMuted
                            )
                            Text(
                                text = stringResource(R.string.habits_streak_title, activeTopStreak),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.inkPrimary
                            )
                            Text(
                                text = stringResource(
                                    R.string.habits_streak_sub,
                                    allTimeBestStreak,
                                    todayDoneCount,
                                    habits.size
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkMuted
                            )
                        }
                    }

                    Surface(shape = CircleShape, color = colors.pastelSage) {
                        Text(
                            text = stringResource(R.string.today_pct_badge, pct),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.accentWork,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                ZenProgressBar(percentage = pct, accentColor = colors.accentWork)
            }
        }

        // 2. Trophy Shelf / Badge Shelf Card
        item(key = "habits_badges_shelf") {
            ZenCard(accentGlow = colors.accentSelfCare, padding = PaddingValues(vertical = 16.dp)) {
                Box(modifier = Modifier.padding(horizontal = 18.dp)) {
                    SectionHeaderRow(
                        title = stringResource(R.string.habits_badges_title),
                        badgeText = "${unlockedSet.size}/${HabitBadgeId.entries.size}",
                        accent = colors.accentSelfCare,
                        softAccent = colors.pastelLavender
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.habits_badges_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkMuted,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HabitBadgeId.entries.forEach { badge ->
                        val isUnlocked = unlockedSet.contains(badge)
                        val style = badgeVisualStyle(badge, colors)
                        val progressText = HabitStreakEngine.badgeProgressText(context, badge, habits, todayIso)
                        val badgeTitle = stringResource(badge.titleRes)

                        Surface(
                            modifier = Modifier
                                .width(116.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(enabled = isUnlocked) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.previewBadgeCelebration(badge)
                                }
                                .testTag("habit_badge_${badge.storageKey}"),
                            shape = RoundedCornerShape(20.dp),
                            color = if (isUnlocked) style.pastelTint.copy(alpha = if (colors.isDark) 0.9f else 0.78f) else colors.surfaceSoft,
                            border = BorderStroke(
                                width = if (isUnlocked) 1.2.dp else 1.dp,
                                color = if (isUnlocked) style.primaryColor.copy(alpha = 0.45f) else colors.border
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isUnlocked) {
                                                Brush.linearGradient(listOf(style.secondaryColor, style.primaryColor))
                                            } else {
                                                Brush.linearGradient(
                                                    listOf(colors.subtle, colors.subtle)
                                                )
                                            }
                                        )
                                        .border(
                                            width = if (isUnlocked) 2.dp else 1.dp,
                                            color = if (isUnlocked) Color.White.copy(alpha = 0.75f) else colors.border,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isUnlocked) style.icon else Icons.Filled.Lock,
                                        contentDescription = badgeTitle,
                                        tint = if (isUnlocked) Color.White else colors.inkMuted.copy(alpha = 0.65f),
                                        modifier = Modifier.size(if (isUnlocked) 22.dp else 18.dp)
                                    )
                                }

                                Text(
                                    text = badgeTitle,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isUnlocked) colors.inkPrimary else colors.inkMuted,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Text(
                                    text = if (isUnlocked) stringResource(R.string.habits_earned_pill) else progressText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (isUnlocked) style.primaryColor else colors.inkMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Habit Cards with Live Streak Counter & Bouncy Day Tiles
        if (habits.isEmpty()) {
            item(key = "habits_empty") {
                ZenCard(accentGlow = colors.accentWork) {
                    ZenEmptyState(
                        icon = Icons.Outlined.AutoAwesome,
                        title = stringResource(R.string.habits_empty_title),
                        subtitle = stringResource(R.string.habits_empty_sub),
                        accentColor = colors.accentWork,
                        actionLabel = stringResource(R.string.habits_add_cta),
                        onAction = onQuickAdd
                    )
                }
            }
        } else {
            habits.forEach { habit ->
                val stats = habitStatsMap[habit] ?: HabitStreakEngine.computeStats(habit, todayIso, currentWeekDays)
                item(key = "habit_${habit.id}") {
                    HabitStreakCard(
                        context = context,
                        habit = habit,
                        stats = stats,
                        weekDays = currentWeekDays,
                        todayIdx = todayIdx,
                        flameScale = flameScale,
                        onToggleDay = { idx -> viewModel.toggleHabitDay(habit.id, idx) },
                        onDelete = {
                            viewModel.deleteHabit(habit.id)
                            onDeletedWithUndo(deletedHabitMsg)
                        },
                        onLongClick = { onLongPress(LongPressItem.Habit(habit)) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HabitStreakCard(
    context: Context,
    habit: HabitItem,
    stats: HabitStreakStats,
    weekDays: List<WeekDayInfo>,
    todayIdx: Int,
    flameScale: Float,
    onToggleDay: (Int) -> Unit,
    onDelete: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = ZenTheme.colors
    val haptic = LocalHapticFeedback.current
    val effectiveDates = HabitStreakEngine.effectiveDateSet(habit, weekDays)

    val streakColor = when {
        stats.currentStreak >= 7 -> colors.accentSelfCare
        stats.currentStreak >= 3 -> colors.accentFitness
        stats.currentStreak >= 1 -> colors.accentWork
        else -> colors.inkMuted
    }
    val streakBg = when {
        stats.currentStreak >= 7 -> colors.pastelLavender
        stats.currentStreak >= 3 -> colors.pastelAmber
        stats.currentStreak >= 1 -> colors.pastelSage
        else -> colors.surfaceSoft
    }

    val milestonePct = ((stats.currentStreak.toFloat() / stats.nextMilestoneTarget.toFloat()) * 100f)
        .toInt().coerceIn(0, 100)
    val remainingDays = (stats.nextMilestoneTarget - stats.currentStreak).coerceAtLeast(1)
    val milestoneTitle = HabitStreakEngine.milestoneTitle(context, stats.currentStreak)

    ZenSwipeRow(
        itemKey = "habit_swipe_${habit.id}",
        isCompleted = stats.isTodayCompleted,
        completeAccent = colors.accentWork,
        onSwipeComplete = { onToggleDay(todayIdx) },
        onSwipeDelete = onDelete
    ) {
        ZenCard(
            accentGlow = if (stats.currentStreak >= 3) streakColor else colors.accentWork,
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleDay(todayIdx)
                    },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    }
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = habit.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.inkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            stats.isAtRiskToday -> stringResource(R.string.habits_risk_hint, stats.bestStreak)
                            stats.bestStreak > 0 -> stringResource(R.string.habits_best_hint, stats.bestStreak)
                            else -> stringResource(R.string.habits_start_hint)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (stats.isAtRiskToday) colors.accentFitness else colors.inkMuted
                    )
                    if (!habit.reminderTime.isNullOrBlank()) {
                        Spacer(Modifier.height(3.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Alarm,
                                contentDescription = stringResource(R.string.habits_reminder_icon_desc),
                                tint = colors.accentWork,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = stringResource(R.string.habits_reminder_prefix, habit.reminderTime),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.accentWork
                            )
                        }
                    }
                }

                // Animated Flame Streak Pill
                Surface(
                    shape = CircleShape,
                    color = streakBg,
                    border = BorderStroke(1.dp, streakColor.copy(alpha = 0.28f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = stringResource(R.string.habits_streak_icon_desc),
                            tint = streakColor,
                            modifier = Modifier
                                .size(15.dp)
                                .scale(if (stats.currentStreak >= 3) flameScale else 1f)
                        )
                        Text(
                            text = stringResource(R.string.habits_streak_short, stats.currentStreak),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = streakColor
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Bouncy 7-Day Check Tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                weekDays.forEachIndexed { idx, dayInfo ->
                    val checked = effectiveDates.contains(dayInfo.iso)
                    val isToday = idx == todayIdx

                    val tileScale by animateFloatAsState(
                        targetValue = if (checked) 1f else 0.95f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "habit_tile_scale_${habit.id}_$idx"
                    )
                    val tileBg by animateColorAsState(
                        targetValue = when {
                            checked -> colors.accentWork
                            isToday -> colors.pastelSage
                            else -> colors.surfaceSoft
                        },
                        label = "habit_tile_bg_${habit.id}_$idx"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .scale(tileScale)
                            .clip(RoundedCornerShape(14.dp))
                            .background(tileBg)
                            .border(
                                width = if (isToday && !checked) 1.2.dp else 0.dp,
                                color = if (isToday && !checked) colors.accentWork.copy(alpha = 0.55f) else Color.Transparent,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleDay(idx)
                            }
                            .padding(vertical = 8.dp)
                            .testTag("habit_day_${habit.id}_$idx"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = dayInfo.short,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (checked) Color.White.copy(alpha = 0.92f) else colors.inkMuted
                        )
                        Box(
                            modifier = Modifier.size(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (checked) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = stringResource(R.string.habits_checked_desc),
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isToday) colors.accentWork.copy(alpha = 0.6f)
                                            else colors.inkMuted.copy(alpha = 0.25f)
                                        )
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Next Badge Milestone Micro-Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.habits_next_milestone_in, milestoneTitle, remainingDays),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = colors.inkMuted
                )
                Text(
                    text = "${stats.currentStreak}/${stats.nextMilestoneTarget}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = streakColor
                )
            }
            Spacer(Modifier.height(4.dp))
            ZenProgressBar(percentage = milestonePct, accentColor = streakColor, height = 5.dp)
        }
    }
}
