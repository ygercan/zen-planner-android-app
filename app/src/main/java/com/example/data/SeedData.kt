package com.example.data

import com.example.model.*
import com.example.util.DateUtils

object SeedData {
    val CORE_TABS: Set<TabId> = setOf(
        TabId.TODAY,
        TabId.WORK,
        TabId.CALENDAR,
        TabId.HABITS
    )

    val DEFAULT_MODULES: List<ModuleConfig> = listOf(
        TabId.TODAY,
        TabId.WORK,
        TabId.CALENDAR,
        TabId.HABITS,
        TabId.FITNESS,
        TabId.SELFCARE,
        TabId.GROCERIES,
        TabId.NOTES,
        TabId.FINANCE
    ).map { tabId ->
        ModuleConfig(
            id = tabId,
            label = tabId.defaultLabel,
            enabled = tabId in CORE_TABS,
            showInBottomBar = tabId in CORE_TABS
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
            weeklyWorkoutGoal = 4,
            coreModulesMigrated = true
        )
    }
}
