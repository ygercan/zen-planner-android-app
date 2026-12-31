package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.data.SeedData
import com.example.model.AppCurrency
import com.example.model.AppLanguage
import com.example.model.TabId
import com.example.model.ThemeMode
import com.example.ui.components.*
import com.example.ui.theme.ZenTheme
import com.example.update.AppUpdateManager
import com.example.update.UpdateState
import com.example.util.DateUtils
import com.example.util.LocalAppCurrency
import com.example.util.LocalAppLocale
import com.example.viewmodel.PlannerUiState
import com.example.viewmodel.PlannerViewModel
import com.example.widget.ZenQuickWidgetProvider

@Composable
fun SettingsScreen(
    uiState: PlannerUiState,
    updateState: UpdateState,
    viewModel: PlannerViewModel,
    onOpenReminders: () -> Unit,
    onOpenUpdateSheet: () -> Unit,
    onExportJson: () -> Unit,
    onBack: () -> Unit
) {
    val colors = ZenTheme.colors
    val context = LocalContext.current
    val appLocale = LocalAppLocale.current
    val effectiveCurrency = LocalAppCurrency.current
    val haptic = LocalHapticFeedback.current
    val signingShort = remember { AppUpdateManager.getInstalledSigningShort(context) }
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val state = uiState.planner
    val modules = state.modules
    val enabledModules = modules.filter { it.enabled }
    val enabledCount = enabledModules.size

    var confirmClear by remember { mutableStateOf(false) }
    var importExpanded by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var backupFeedback by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var widgetPinFeedback by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    val saveBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(viewModel.exportJsonString().toByteArray(Charsets.UTF_8))
                }
                backupFeedback = context.getString(R.string.settings_backup_save_ok) to true
            } catch (_: Exception) {
                backupFeedback = context.getString(R.string.settings_backup_save_err) to false
            }
        }
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!raw.isNullOrBlank() && viewModel.importJsonString(raw)) {
                    importText = ""
                    importExpanded = false
                    backupFeedback = context.getString(R.string.settings_backup_restore_ok) to true
                } else {
                    backupFeedback = context.getString(R.string.settings_backup_open_invalid) to false
                }
            } catch (_: Exception) {
                backupFeedback = context.getString(R.string.settings_backup_open_err) to false
            }
        }
    }

    val defaultRepo = state.githubRepo.ifBlank { BuildConfig.DEFAULT_GITHUB_REPO }
    var repoInput by remember(defaultRepo) { mutableStateOf(defaultRepo) }
    var repoFeedback by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    val totalRecords = state.tasks.size +
        state.habits.size +
        state.notes.size +
        state.events.size +
        state.groceries.size +
        state.expenses.size +
        state.incomes.size +
        state.bills.size +
        state.workouts.size +
        state.routineSteps.size

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        color = colors.canvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FrostedIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back_exit_settings),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBack()
                    },
                    modifier = Modifier.testTag("settings_back_button")
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.nav_settings),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.settings_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 48.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Hero Summary Card
                    item(key = "settings_hero") {
                        ZenCard(accentGlow = colors.accentWork, showDotGrid = true) {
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
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(colors.pastelSage),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Settings,
                                            contentDescription = stringResource(R.string.nav_settings),
                                            tint = colors.accentWork,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = stringResource(R.string.settings_hero_eyebrow),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.inkMuted
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.settings_hero_active_modules,
                                                enabledCount,
                                                modules.size
                                            ),
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = colors.inkPrimary
                                        )
                                        Text(
                                            text = stringResource(R.string.settings_hero_local_records, totalRecords),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.inkMuted
                                        )
                                    }
                                }

                                Surface(shape = CircleShape, color = colors.pastelSage) {
                                    Text(
                                        text = "v${BuildConfig.VERSION_NAME}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.accentWork,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 2. Modules On/Off Card
                    item(key = "settings_modules") {
                        val enabledTabIds = modules.filter { it.enabled }.map { it.id }.toSet()
                        val isCorePreset = enabledTabIds == SeedData.CORE_TABS
                        val isAllPreset = enabledCount == modules.size
                        val coreModules = modules.filter { it.id in SeedData.CORE_TABS }
                        val optionalModules = modules.filter { it.id !in SeedData.CORE_TABS }

                        @Composable
                        fun ModuleToggleRow(mod: com.example.model.ModuleConfig) {
                            val isAlwaysActive = mod.id == TabId.TODAY || (mod.enabled && enabledCount <= 1)
                            val hub = NavHub.forTab(mod.id)
                            val accent = tabAccent(mod.id, colors)
                            val softTint = tabPastelTint(mod.id, colors)
                            val placementLabel = if (!mod.enabled) {
                                stringResource(R.string.settings_module_off)
                            } else {
                                stringResource(
                                    R.string.settings_module_in_hub,
                                    stringResource(hub.labelRes)
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(colors.surfaceSoft)
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("module_setting_${mod.id.name.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (mod.enabled) softTint else colors.subtle),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = tabIcon(mod.id),
                                        contentDescription = null,
                                        tint = if (mod.enabled) accent else colors.inkMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(mod.id.labelRes),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (mod.enabled) colors.inkPrimary else colors.inkMuted,
                                        textDecoration = if (mod.enabled) TextDecoration.None else TextDecoration.LineThrough,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = placementLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                        color = if (mod.enabled) accent else colors.inkMuted
                                    )
                                }

                                Switch(
                                    checked = mod.enabled,
                                    onCheckedChange = {
                                        if (!isAlwaysActive) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.toggleModuleEnabled(mod.id)
                                        }
                                    },
                                    enabled = !isAlwaysActive,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = colors.cardSolid,
                                        checkedTrackColor = accent
                                    ),
                                    modifier = Modifier.testTag("module_toggle_${mod.id.name.lowercase()}")
                                )
                            }
                        }

                        ZenCard(accentGlow = colors.accentSelfCare) {
                            SectionHeaderRow(
                                title = stringResource(R.string.settings_modules_title),
                                badgeText = "$enabledCount/${modules.size}",
                                accent = colors.accentSelfCare,
                                softAccent = colors.pastelLavender
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.settings_modules_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkMuted
                            )
                            Spacer(Modifier.height(10.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.surfaceSoft)
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                ZenPillButton(
                                    label = stringResource(R.string.settings_modules_preset_core),
                                    selected = isCorePreset,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.applyCoreModulesPreset()
                                    },
                                    activeColor = colors.accentWork,
                                    activeTextColor = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                                ZenPillButton(
                                    label = stringResource(R.string.settings_modules_preset_all, modules.size),
                                    selected = isAllPreset,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.enableAllModules()
                                    },
                                    activeColor = colors.accentSelfCare,
                                    activeTextColor = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.settings_modules_core_group),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.accentWork
                            )
                            Spacer(Modifier.height(6.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                coreModules.forEach { mod -> ModuleToggleRow(mod) }
                            }

                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = stringResource(R.string.settings_modules_optional_group),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.inkMuted
                            )
                            Spacer(Modifier.height(6.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                optionalModules.forEach { mod -> ModuleToggleRow(mod) }
                            }

                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.settings_modules_data_safe_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkMuted
                            )
                        }
                    }

                    // 3. Appearance, Language, Currency & Goals Card
                    item(key = "settings_appearance_goals") {
                        ZenCard(accentGlow = colors.accentWater) {
                            SectionHeaderRow(
                                title = stringResource(R.string.settings_appearance_title),
                                badgeText = stringResource(state.themeMode.labelRes),
                                accent = colors.accentWater,
                                softAccent = colors.pastelSky
                            )
                            Spacer(Modifier.height(12.dp))

                            // Language Selector
                            Text(
                                text = stringResource(R.string.settings_language_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.inkPrimary
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.surfaceSoft)
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AppLanguage.entries.forEach { lang ->
                                    ZenPillButton(
                                        label = stringResource(lang.labelRes),
                                        selected = state.appLanguage == lang,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.setAppLanguage(lang)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("lang_option_${lang.name.lowercase()}")
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            // Currency Selector
                            Text(
                                text = stringResource(R.string.settings_currency_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.inkPrimary
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.surfaceSoft)
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AppCurrency.entries.forEach { curr ->
                                    ZenPillButton(
                                        label = stringResource(curr.labelRes),
                                        selected = effectiveCurrency == curr,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.setCurrencyCode(curr.code)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("currency_option_${curr.code.lowercase()}")
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            // Theme Selector
                            Text(
                                text = stringResource(R.string.settings_theme_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.inkPrimary
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.surfaceSoft)
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                ThemeMode.entries.forEach { mode ->
                                    ZenPillButton(
                                        label = stringResource(mode.labelRes),
                                        selected = state.themeMode == mode,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.setThemeMode(mode)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            val fitnessEnabled = modules.any { it.id == TabId.FITNESS && it.enabled }
                            val financeEnabled = modules.any { it.id == TabId.FINANCE && it.enabled }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SettingsGoalStepperCard(
                                    label = stringResource(R.string.settings_goal_water),
                                    valueText = stringResource(R.string.settings_goal_water_val, state.waterGoal),
                                    onMinus = { viewModel.setGoals(state.waterGoal - 1, state.weeklyWorkoutGoal) },
                                    onPlus = { viewModel.setGoals(state.waterGoal + 1, state.weeklyWorkoutGoal) },
                                    modifier = Modifier.weight(1f)
                                )
                                if (fitnessEnabled) {
                                    SettingsGoalStepperCard(
                                        label = stringResource(R.string.settings_goal_fitness),
                                        valueText = stringResource(R.string.settings_goal_fitness_val, state.weeklyWorkoutGoal),
                                        onMinus = { viewModel.setGoals(state.waterGoal, state.weeklyWorkoutGoal - 1) },
                                        onPlus = { viewModel.setGoals(state.waterGoal, state.weeklyWorkoutGoal + 1) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            if (financeEnabled) {
                                Spacer(Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(colors.surfaceSoft)
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = stringResource(R.string.settings_finance_today_title),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colors.inkPrimary
                                        )
                                        Text(
                                            text = stringResource(R.string.settings_finance_today_sub),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.inkMuted
                                        )
                                    }
                                    Switch(
                                        checked = state.showFinanceCardOnToday,
                                        onCheckedChange = { viewModel.toggleFinanceCardOnToday() },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = colors.cardSolid,
                                            checkedTrackColor = colors.accentFinance
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // 4. Reminders & Notifications Card
                    item(key = "settings_reminders") {
                        ZenCard(accentGlow = colors.accentFitness) {
                            SectionHeaderRow(
                                title = stringResource(R.string.settings_reminders_title),
                                badgeText = stringResource(
                                    if (state.remindersEnabled) R.string.settings_status_on else R.string.settings_status_off
                                ),
                                accent = colors.accentFitness,
                                softAccent = colors.pastelAmber
                            )
                            Spacer(Modifier.height(10.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.surfaceSoft)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = stringResource(R.string.settings_reminders_local_title),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.inkPrimary
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.settings_reminders_local_sub,
                                            state.dailyTaskReminderTime,
                                            state.dailyHabitReminderTime
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkMuted
                                    )
                                }
                                Switch(
                                    checked = state.remindersEnabled,
                                    onCheckedChange = { viewModel.toggleRemindersEnabled() },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = colors.cardSolid,
                                        checkedTrackColor = colors.accentFitness
                                    )
                                )
                            }

                            Spacer(Modifier.height(10.dp))

                            OutlinedButton(
                                onClick = onOpenReminders,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .testTag("settings_open_reminders_btn"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Icon(Icons.Outlined.NotificationsActive, null, tint = colors.accentFitness, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.settings_reminders_manage_btn),
                                    color = colors.inkPrimary
                                )
                            }
                        }
                    }

                    // 4.5 Home Screen Quick-Entry Widget Card
                    item(key = "settings_home_widget") {
                        val todayIso = uiState.todayIso
                        val todayLog = state.dayLogs[todayIso] ?: com.example.model.DayLog()
                        val todayTasks = state.tasks.filter { !it.carryover && it.dueDate == todayIso }
                        val doneTasksCount = todayTasks.count { it.done }

                        ZenCard(accentGlow = colors.accentWater) {
                            SectionHeaderRow(
                                title = stringResource(R.string.settings_widget_title),
                                badgeText = stringResource(R.string.settings_widget_badge),
                                accent = colors.accentWater,
                                softAccent = colors.pastelSky
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.settings_widget_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkMuted
                            )
                            Spacer(Modifier.height(12.dp))

                            // Mini semi-transparent glass widget live preview
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(22.dp),
                                color = colors.surfaceSoft.copy(alpha = 0.78f),
                                border = BorderStroke(1.dp, colors.border.copy(alpha = 0.85f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                            Text(
                                                text = DateUtils.formatLongDate(todayIso, appLocale),
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = colors.inkPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (todayTasks.isNotEmpty()) {
                                                    stringResource(
                                                        R.string.widget_summary_with_tasks,
                                                        doneTasksCount,
                                                        todayTasks.size,
                                                        uiState.metrics.dailyPct
                                                    )
                                                } else {
                                                    stringResource(R.string.widget_default_summary)
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.inkMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = colors.pastelSky.copy(alpha = 0.75f),
                                            border = BorderStroke(1.dp, colors.accentWater.copy(alpha = 0.25f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.WaterDrop,
                                                    contentDescription = null,
                                                    tint = colors.accentWater,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "${todayLog.waterGlasses}/${state.waterGoal}",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = colors.inkPrimary
                                                )
                                                Text(
                                                    text = "+1",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = colors.accentWater
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(
                                            Triple(
                                                stringResource(R.string.widget_tile_task),
                                                Icons.Outlined.CheckCircle,
                                                colors.accentWork to colors.pastelSage
                                            ),
                                            Triple(
                                                stringResource(R.string.widget_tile_expense),
                                                Icons.Outlined.Payments,
                                                colors.accentPrivate to colors.pastelPeach
                                            ),
                                            Triple(
                                                stringResource(R.string.widget_tile_note),
                                                Icons.Outlined.EditNote,
                                                colors.accentSelfCare to colors.pastelLavender
                                            ),
                                            Triple(
                                                stringResource(R.string.widget_tile_habit),
                                                Icons.Outlined.LocalFireDepartment,
                                                colors.accentFitness to colors.pastelAmber
                                            )
                                        ).forEach { (label, icon, palette) ->
                                            Surface(
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(14.dp),
                                                color = colors.cardSolid.copy(alpha = 0.7f),
                                                border = BorderStroke(1.dp, colors.border.copy(alpha = 0.65f))
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(28.dp)
                                                            .clip(CircleShape)
                                                            .background(palette.second),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = icon,
                                                            contentDescription = null,
                                                            tint = palette.first,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                                        color = colors.inkPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val pinned = ZenQuickWidgetProvider.requestPinWidget(context)
                                    widgetPinFeedback = if (pinned) {
                                        context.getString(R.string.settings_widget_pin_ok) to true
                                    } else {
                                        context.getString(
                                            R.string.settings_widget_pin_unsupported,
                                            context.getString(R.string.app_name)
                                        ) to false
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accentWater,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("pin_widget_button")
                            ) {
                                Icon(Icons.Outlined.Widgets, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.settings_widget_add_btn),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            widgetPinFeedback?.let { (msg, isOk) ->
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isOk) colors.accentWork else colors.inkMuted
                                )
                            }
                        }
                    }

                    // 5. Backup & Data Control Card
                    item(key = "settings_backup") {
                        ZenCard(accentGlow = colors.accentWork) {
                            SectionHeaderRow(
                                title = stringResource(R.string.settings_backup_title),
                                badgeText = stringResource(R.string.settings_backup_count_badge, totalRecords),
                                accent = colors.accentWork,
                                softAccent = colors.pastelSage
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(
                                    R.string.settings_backup_summary,
                                    state.tasks.size,
                                    state.habits.size,
                                    state.notes.size,
                                    state.expenses.size + state.incomes.size
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkMuted
                            )
                            Spacer(Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        saveBackupLauncher.launch("day-flow-backup-${DateUtils.getTodayIso()}.json")
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accentWork,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("backup_save_file_btn")
                                ) {
                                    Icon(Icons.Outlined.SaveAlt, null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.settings_backup_save_btn),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onExportJson()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, colors.border),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("backup_export_btn")
                                ) {
                                    Icon(Icons.Outlined.FileUpload, null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_share), style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            Spacer(Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        backupFeedback = null
                                        openBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, colors.border),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("backup_open_file_btn")
                                ) {
                                    Icon(Icons.Outlined.FileOpen, null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.settings_backup_load_btn),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        clipboard.setText(AnnotatedString(viewModel.exportJsonString()))
                                        backupFeedback = context.getString(R.string.settings_backup_copied) to true
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, colors.border),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("backup_copy_btn")
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_copy), style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            Spacer(Modifier.height(8.dp))

                            OutlinedButton(
                                onClick = {
                                    importExpanded = !importExpanded
                                    backupFeedback = null
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .testTag("backup_import_toggle_btn")
                            ) {
                                Icon(Icons.Outlined.FileDownload, null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(
                                        if (importExpanded) R.string.settings_backup_paste_hide else R.string.settings_backup_paste_show
                                    ),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }

                            AnimatedVisibility(visible = importExpanded) {
                                Column(
                                    modifier = Modifier.padding(top = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ZenTextInput(
                                        value = importText,
                                        onValueChange = { importText = it },
                                        placeholder = stringResource(R.string.settings_backup_paste_hint),
                                        singleLine = false,
                                        modifier = Modifier.testTag("backup_import_input")
                                    )
                                    Button(
                                        onClick = {
                                            val ok = viewModel.importJsonString(importText)
                                            backupFeedback = if (ok) {
                                                importText = ""
                                                importExpanded = false
                                                context.getString(R.string.settings_backup_restore_ok) to true
                                            } else {
                                                context.getString(R.string.settings_backup_restore_err) to false
                                            }
                                        },
                                        enabled = importText.isNotBlank(),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.accentWork,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(46.dp)
                                            .testTag("backup_apply_btn")
                                    ) {
                                        Text(stringResource(R.string.settings_backup_restore_btn), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            backupFeedback?.let { (msg, isOk) ->
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isOk) colors.accentWork else colors.accentPrivate
                                )
                            }

                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(color = colors.border)
                            Spacer(Modifier.height(12.dp))

                            Button(
                                onClick = { confirmClear = !confirmClear },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.dangerSoft,
                                    contentColor = colors.accentPrivate
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("clear_all_data_btn")
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.settings_backup_clear_btn),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            AnimatedVisibility(visible = confirmClear) {
                                Surface(
                                    modifier = Modifier.padding(top = 10.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.dangerSoft,
                                    border = BorderStroke(1.dp, colors.accentPrivate.copy(alpha = 0.35f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.settings_backup_clear_confirm),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.inkPrimary
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            ZenPillButton(
                                                label = stringResource(R.string.action_give_up),
                                                selected = false,
                                                onClick = { confirmClear = false }
                                            )
                                            ZenPillButton(
                                                label = stringResource(R.string.settings_backup_clear_yes),
                                                selected = true,
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    viewModel.clearAllData()
                                                    confirmClear = false
                                                    backupFeedback = context.getString(R.string.settings_backup_clear_done) to true
                                                },
                                                activeColor = colors.accentPrivate
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 6. GitHub Release Auto-Update Card
                    item(key = "settings_updates") {
                        ZenCard(accentGlow = colors.accentFinance) {
                            SectionHeaderRow(
                                title = stringResource(R.string.settings_updates_title),
                                badgeText = "v${BuildConfig.VERSION_NAME}",
                                accent = colors.accentWork,
                                softAccent = colors.pastelSage
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = buildString {
                                    append(stringResource(R.string.settings_updates_desc))
                                    if (signingShort != null) {
                                        append(stringResource(R.string.settings_updates_sign_suffix, signingShort))
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkMuted
                            )
                            Spacer(Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ZenTextInput(
                                    value = repoInput,
                                    onValueChange = {
                                        repoInput = it
                                        repoFeedback = null
                                    },
                                    placeholder = stringResource(R.string.settings_updates_repo_hint),
                                    modifier = Modifier.weight(1f).testTag("github_repo_input")
                                )
                                Button(
                                    onClick = {
                                        val ok = viewModel.setGithubRepo(repoInput)
                                        repoFeedback = if (ok) {
                                            if (repoInput.isBlank()) {
                                                context.getString(R.string.settings_updates_repo_cleared) to true
                                            } else {
                                                context.getString(R.string.settings_updates_repo_saved) to true
                                            }
                                        } else {
                                            context.getString(R.string.settings_updates_repo_invalid) to false
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accentWork,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.height(48.dp).testTag("save_github_repo_btn")
                                ) {
                                    Text(stringResource(R.string.action_save), style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            repoFeedback?.let { (msg, isOk) ->
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isOk) colors.accentWork else colors.accentPrivate
                                )
                            }

                            Spacer(Modifier.height(10.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.surfaceSoft)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = stringResource(R.string.settings_updates_auto_title),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.inkPrimary
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_updates_auto_sub),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkMuted
                                    )
                                }
                                Switch(
                                    checked = state.autoCheckUpdates,
                                    onCheckedChange = { viewModel.toggleAutoCheckUpdates() },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = colors.cardSolid,
                                        checkedTrackColor = colors.accentWork
                                    )
                                )
                            }

                            Spacer(Modifier.height(10.dp))

                            OutlinedButton(
                                onClick = { viewModel.checkForUpdates(silent = false) },
                                enabled = updateState !is UpdateState.Checking && updateState !is UpdateState.Downloading,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("check_updates_btn")
                            ) {
                                if (updateState is UpdateState.Checking) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = colors.accentWork
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.settings_updates_checking), style = MaterialTheme.typography.labelMedium)
                                } else {
                                    Icon(Icons.Outlined.SystemUpdateAlt, null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.settings_updates_check_btn), style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            when (updateState) {
                                is UpdateState.NotConfigured -> {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = stringResource(R.string.settings_updates_not_configured),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.accentFitness
                                    )
                                }
                                is UpdateState.UpToDate -> {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = stringResource(R.string.settings_updates_up_to_date, updateState.currentVersion),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.accentWork
                                    )
                                }
                                is UpdateState.Available,
                                is UpdateState.Downloading,
                                is UpdateState.ReadyToInstall,
                                is UpdateState.NeedsInstallPermission -> {
                                    val tag = when (updateState) {
                                        is UpdateState.Available -> updateState.release.tagName
                                        is UpdateState.Downloading -> updateState.release.tagName
                                        is UpdateState.ReadyToInstall -> updateState.release.tagName
                                        is UpdateState.NeedsInstallPermission -> updateState.release.tagName
                                        else -> ""
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Button(
                                        onClick = onOpenUpdateSheet,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("open_update_sheet_btn"),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.accentWork, contentColor = Color.White)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.settings_updates_ready_btn, tag),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                is UpdateState.Error -> {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = updateState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.accentPrivate
                                    )
                                }
                                else -> {}
                            }
                        }
                    }

                    // Bottom Back Convenience Button
                    item(key = "settings_back_footer") {
                        TextButton(
                            onClick = onBack,
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .height(48.dp)
                        ) {
                            Text(stringResource(R.string.settings_back_to_planner), color = colors.inkMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsGoalStepperCard(
    label: String,
    valueText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZenTheme.colors
    val haptic = LocalHapticFeedback.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surfaceSoft)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
        Text(valueText, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.inkPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onMinus()
                },
                shape = CircleShape,
                color = colors.cardSolid,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = stringResource(R.string.cd_decrease),
                        tint = colors.inkPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onPlus()
                },
                shape = CircleShape,
                color = colors.pillActiveBg,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.cd_increase),
                        tint = colors.pillActiveText,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}
