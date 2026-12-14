package com.example.data

import com.example.model.*
import com.example.util.DateUtils

object SeedData {
    val DEFAULT_MODULES: List<ModuleConfig> = listOf(
        TabId.TODAY,
        TabId.WORK,
        TabId.CALENDAR,
        TabId.FINANCE,
        TabId.GROCERIES,
        TabId.SELFCARE,
        TabId.FITNESS,
        TabId.HABITS,
        TabId.NOTES
    ).mapIndexed { index, tabId ->
        ModuleConfig(
            id = tabId,
            label = tabId.defaultLabel,
            enabled = true,
            showInBottomBar = index < 3
        )
    }

    fun createEmptyState(): PlannerState {
        return PlannerState(
            selectedDayIndex = DateUtils.getDayOfWeekIndex(DateUtils.getTodayIso()),
            themeMode = ThemeMode.SYSTEM,
            modules = DEFAULT_MODULES,
            waterGlasses = 0,
            waterGoal = 8,
            mood = MoodLevel.MID,
            monthlyBudget = 0.0,
            monthlyIncome = 0.0,
            weeklyWorkoutGoal = 4
        )
    }
}
