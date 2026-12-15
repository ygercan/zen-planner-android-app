package com.example.model

import android.content.Context
import androidx.annotation.StringRes
import com.example.R
import com.example.util.DateUtils

enum class HabitBadgeId(
    val storageKey: String,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val title: String,
    val subtitle: String,
    val requirementLabel: String,
    val targetDays: Int
) {
    FIRST_SPARK(
        storageKey = "first_spark",
        titleRes = R.string.badge_first_spark_title,
        subtitleRes = R.string.badge_first_spark_sub,
        title = "İlk Kıvılcım",
        subtitle = "İlk alışkanlık adımını tamamlayarak zinciri başlattın.",
        requirementLabel = "1 gün seri",
        targetDays = 1
    ),
    THREE_DAY_FLOW(
        storageKey = "three_day_flow",
        titleRes = R.string.badge_three_day_flow_title,
        subtitleRes = R.string.badge_three_day_flow_sub,
        title = "3 Gün Akışı",
        subtitle = "Üst üste 3 gün boyunca ritmini hiç bozmadın.",
        requirementLabel = "3 gün seri",
        targetDays = 3
    ),
    WEEK_MASTER(
        storageKey = "week_master",
        titleRes = R.string.badge_week_master_title,
        subtitleRes = R.string.badge_week_master_sub,
        title = "Hafta Ustası",
        subtitle = "Tam 7 gün kesintisiz seriyle güçlü bir rutin kurdun.",
        requirementLabel = "7 gün seri",
        targetDays = 7
    ),
    PERFECT_DAY(
        storageKey = "perfect_day",
        titleRes = R.string.badge_perfect_day_title,
        subtitleRes = R.string.badge_perfect_day_sub,
        title = "Tam Gün Dengesi",
        subtitle = "Bugün tüm alışkanlıklarını eksiksiz tamamladın.",
        requirementLabel = "Tüm alışkanlıklar",
        targetDays = 1
    ),
    FOURTEEN_RHYTHM(
        storageKey = "fourteen_rhythm",
        titleRes = R.string.badge_fourteen_rhythm_title,
        subtitleRes = R.string.badge_fourteen_rhythm_sub,
        title = "14 Gün Ritmi",
        subtitle = "İki haftalık istikrarla alışkanlığını kalıcı hale getirdin.",
        requirementLabel = "14 gün seri",
        targetDays = 14
    ),
    CONSISTENCY_25(
        storageKey = "consistency_25",
        titleRes = R.string.badge_consistency_25_title,
        subtitleRes = R.string.badge_consistency_25_sub,
        title = "25 Tik Disiplini",
        subtitle = "Toplam 25 alışkanlık tamamlamasıyla gerçek bir disiplin inşa ettin.",
        requirementLabel = "25 toplam tik",
        targetDays = 25
    );

    companion object {
        fun fromKey(key: String): HabitBadgeId? = entries.firstOrNull { it.storageKey == key }
    }
}

data class HabitStreakStats(
    val currentStreak: Int,
    val bestStreak: Int,
    val isTodayCompleted: Boolean,
    val isAtRiskToday: Boolean,
    val totalCompletions: Int,
    val nextMilestoneTarget: Int,
    val nextMilestoneTitle: String
)

object HabitStreakEngine {
    /**
     * Merges stored ISO completion dates with the current week's boolean flags
     * so legacy saved items seamlessly gain streak tracking.
     */
    fun effectiveDateSet(habit: HabitItem, currentWeekDays: List<WeekDayInfo>): Set<String> {
        val merged = habit.completedDates.toMutableSet()
        if (habit.completedDates.isEmpty() && currentWeekDays.size == 7) {
            habit.days.forEachIndexed { idx, done ->
                if (done) {
                    currentWeekDays.getOrNull(idx)?.iso?.let { merged.add(it) }
                }
            }
        }
        return merged
    }

    fun computeStats(
        habit: HabitItem,
        todayIso: String = DateUtils.getTodayIso(),
        currentWeekDays: List<WeekDayInfo> = DateUtils.getWeekDays(todayIso)
    ): HabitStreakStats {
        val dates = effectiveDateSet(habit, currentWeekDays)
        val todayDone = dates.contains(todayIso)
        val yesterdayIso = DateUtils.addDays(todayIso, -1)

        var currentStreak = 0
        var cursor = if (todayDone) todayIso else yesterdayIso
        while (dates.contains(cursor)) {
            currentStreak++
            cursor = DateUtils.addDays(cursor, -1)
        }

        val isAtRisk = !todayDone && currentStreak > 0
        val computedLongest = computeLongestRun(dates)
        val best = maxOf(habit.bestStreak, currentStreak, computedLongest)

        val (nextTarget, nextTitle) = when {
            currentStreak < 3 -> 3 to HabitBadgeId.THREE_DAY_FLOW.title
            currentStreak < 7 -> 7 to HabitBadgeId.WEEK_MASTER.title
            currentStreak < 14 -> 14 to HabitBadgeId.FOURTEEN_RHYTHM.title
            else -> ((currentStreak / 7) + 1) * 7 to "${((currentStreak / 7) + 1) * 7} Gün Efsanesi"
        }

        return HabitStreakStats(
            currentStreak = currentStreak,
            bestStreak = best,
            isTodayCompleted = todayDone,
            isAtRiskToday = isAtRisk,
            totalCompletions = maxOf(dates.size, habit.days.count { it }),
            nextMilestoneTarget = nextTarget,
            nextMilestoneTitle = nextTitle
        )
    }

    fun milestoneTitle(context: Context, streak: Int): String = when {
        streak < 3 -> context.getString(HabitBadgeId.THREE_DAY_FLOW.titleRes)
        streak < 7 -> context.getString(HabitBadgeId.WEEK_MASTER.titleRes)
        streak < 14 -> context.getString(HabitBadgeId.FOURTEEN_RHYTHM.titleRes)
        else -> {
            val target = ((streak / 7) + 1) * 7
            context.getString(R.string.milestone_legend, target)
        }
    }

    private fun computeLongestRun(dates: Set<String>): Int {
        if (dates.isEmpty()) return 0
        val sorted = dates.sorted()
        var best = 1
        var run = 1
        for (i in 1 until sorted.size) {
            val expectedNext = DateUtils.addDays(sorted[i - 1], 1)
            if (sorted[i] == expectedNext) {
                run++
                if (run > best) best = run
            } else if (sorted[i] != sorted[i - 1]) {
                run = 1
            }
        }
        return best
    }

    /**
     * Evaluates which badges are currently earned across all habits.
     */
    fun evaluateEarnedBadges(
        habits: List<HabitItem>,
        todayIso: String = DateUtils.getTodayIso()
    ): Set<HabitBadgeId> {
        if (habits.isEmpty()) return emptySet()
        val weekDays = DateUtils.getWeekDays(todayIso)
        val allStats = habits.map { computeStats(it, todayIso, weekDays) }
        val maxStreak = allStats.maxOfOrNull { maxOf(it.currentStreak, it.bestStreak) } ?: 0
        val totalTicks = allStats.sumOf { it.totalCompletions }
        val allDoneToday = allStats.all { it.isTodayCompleted }

        val earned = mutableSetOf<HabitBadgeId>()
        if (maxStreak >= 1 || totalTicks >= 1) earned.add(HabitBadgeId.FIRST_SPARK)
        if (maxStreak >= 3) earned.add(HabitBadgeId.THREE_DAY_FLOW)
        if (maxStreak >= 7) earned.add(HabitBadgeId.WEEK_MASTER)
        if (allDoneToday && habits.isNotEmpty()) earned.add(HabitBadgeId.PERFECT_DAY)
        if (maxStreak >= 14) earned.add(HabitBadgeId.FOURTEEN_RHYTHM)
        if (totalTicks >= 25) earned.add(HabitBadgeId.CONSISTENCY_25)
        return earned
    }

    fun badgeProgressText(
        context: Context,
        badge: HabitBadgeId,
        habits: List<HabitItem>,
        todayIso: String = DateUtils.getTodayIso()
    ): String {
        val weekDays = DateUtils.getWeekDays(todayIso)
        val allStats = habits.map { computeStats(it, todayIso, weekDays) }
        val maxStreak = allStats.maxOfOrNull { maxOf(it.currentStreak, it.bestStreak) } ?: 0
        val totalTicks = allStats.sumOf { it.totalCompletions }
        val todayDoneCount = allStats.count { it.isTodayCompleted }

        return when (badge) {
            HabitBadgeId.FIRST_SPARK -> context.getString(R.string.badge_progress_days, minOf(maxStreak, 1), 1)
            HabitBadgeId.THREE_DAY_FLOW -> context.getString(R.string.badge_progress_days, minOf(maxStreak, 3), 3)
            HabitBadgeId.WEEK_MASTER -> context.getString(R.string.badge_progress_days, minOf(maxStreak, 7), 7)
            HabitBadgeId.PERFECT_DAY -> context.getString(R.string.badge_progress_today, todayDoneCount, habits.size.coerceAtLeast(1))
            HabitBadgeId.FOURTEEN_RHYTHM -> context.getString(R.string.badge_progress_days, minOf(maxStreak, 14), 14)
            HabitBadgeId.CONSISTENCY_25 -> context.getString(R.string.badge_progress_ticks, minOf(totalTicks, 25), 25)
        }
    }

    fun badgeProgressText(
        badge: HabitBadgeId,
        habits: List<HabitItem>,
        todayIso: String = DateUtils.getTodayIso()
    ): String {
        val weekDays = DateUtils.getWeekDays(todayIso)
        val allStats = habits.map { computeStats(it, todayIso, weekDays) }
        val maxStreak = allStats.maxOfOrNull { maxOf(it.currentStreak, it.bestStreak) } ?: 0
        val totalTicks = allStats.sumOf { it.totalCompletions }
        val todayDoneCount = allStats.count { it.isTodayCompleted }

        return when (badge) {
            HabitBadgeId.FIRST_SPARK -> "${minOf(maxStreak, 1)}/1 gün"
            HabitBadgeId.THREE_DAY_FLOW -> "${minOf(maxStreak, 3)}/3 gün"
            HabitBadgeId.WEEK_MASTER -> "${minOf(maxStreak, 7)}/7 gün"
            HabitBadgeId.PERFECT_DAY -> "$todayDoneCount/${habits.size.coerceAtLeast(1)} bugün"
            HabitBadgeId.FOURTEEN_RHYTHM -> "${minOf(maxStreak, 14)}/14 gün"
            HabitBadgeId.CONSISTENCY_25 -> "${minOf(totalTicks, 25)}/25 tik"
        }
    }
}
