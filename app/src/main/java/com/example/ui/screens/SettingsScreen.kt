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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PushPin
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.model.ThemeMode
import com.example.ui.components.*
import com.example.ui.theme.ZenTheme
import com.example.update.AppUpdateManager
import com.example.update.UpdateState
import com.example.util.DateUtils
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
    val haptic = LocalHapticFeedback.current
    val signingShort = remember { AppUpdateManager.getInstalledSigningShort(context) }
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val state = uiState.planner
    val modules = state.modules
    val enabledModules = modules.filter { it.enabled }
    val enabledCount = enabledModules.size
    val bottomBarIds = enabledModules.filter { it.showInBottomBar == true }.map { it.id }.toSet()
    val maxBottomBar = if (enabledCount > 4) 3 else 4
    val bottomBarFull = bottomBarIds.size >= maxBottomBar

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
                backupFeedback = "Yedek .json dosyası olarak kaydedildi." to true
            } catch (_: Exception) {
                backupFeedback = "Dosya kaydedilemedi." to false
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
                    backupFeedback = "Yedek dosyası başarıyla geri yüklendi." to true
                } else {
                    backupFeedback = "Seçilen dosya geçerli bir yedek değil." to false
                }
            } catch (_: Exception) {
                backupFeedback = "Dosya okunamadı." to false
            }
        }
    }

    val defaultRepo = state.githubRepo.ifBlank { BuildConfig.DEFAULT_GITHUB_REPO }
    var repoInput by remember(defaultRepo) { mutableStateOf(defaultRepo) }
    var repoFeedback by remember { mutableStateOf<String?>(null) }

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
                    contentDescription = "Ayarlardan çık",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBack()
                    },
                    modifier = Modifier.testTag("settings_back_button")
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ayarlar",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Modüller, yedekleme ve tercihler",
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
                                contentDescription = "Ayarlar",
                                tint = colors.accentWork,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "KONTROL MERKEZİ",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkMuted
                            )
                            Text(
                                text = "$enabledCount/${modules.size} Modül Aktif",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.inkPrimary
                            )
                            Text(
                                text = "$totalRecords kayıt cihazda güvenle saklanıyor",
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

        // 2. Modules On/Off & Reordering Card
        item(key = "settings_modules") {
            ZenCard(accentGlow = colors.accentSelfCare) {
                SectionHeaderRow(
                    title = "Modüller & Sıralama",
                    badgeText = "$enabledCount/${modules.size}",
                    accent = colors.accentSelfCare,
                    softAccent = colors.pastelLavender
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Alt çubukta ${bottomBarIds.size}/$maxBottomBar modül seçili. Hızlı ekle (+) alt çubuğun ortasındadır; diğer aktif modüller 'Diğer' menüsünde yer alır.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkMuted
                )
                Spacer(Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    modules.forEachIndexed { idx, mod ->
                        val isLastEnabled = mod.enabled && enabledCount <= 1
                        val accent = tabAccent(mod.id, colors)
                        val softTint = tabPastelTint(mod.id, colors)
                        val placementLabel = when {
                            !mod.enabled -> "Kapalı"
                            bottomBarIds.contains(mod.id) -> "Alt Çubuk"
                            else -> "Diğer Menüsü"
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(colors.surfaceSoft)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("module_setting_${mod.id.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(0.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.moveModule(mod.id, up = true)
                                    },
                                    enabled = idx > 0,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.KeyboardArrowUp,
                                        contentDescription = "Yukarı taşı",
                                        tint = if (idx > 0) colors.inkMuted else colors.inkMuted.copy(alpha = 0.25f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.moveModule(mod.id, up = false)
                                    },
                                    enabled = idx < modules.lastIndex,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.KeyboardArrowDown,
                                        contentDescription = "Aşağı taşı",
                                        tint = if (idx < modules.lastIndex) colors.inkMuted else colors.inkMuted.copy(alpha = 0.25f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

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
                                    text = mod.label,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (mod.enabled) colors.inkPrimary else colors.inkMuted,
                                    textDecoration = if (mod.enabled) TextDecoration.None else TextDecoration.LineThrough,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = placementLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                    color = if (bottomBarIds.contains(mod.id)) accent else colors.inkMuted
                                )
                            }

                            if (mod.enabled) {
                                val isPinned = bottomBarIds.contains(mod.id)
                                val canPinToggle = isPinned || !bottomBarFull
                                Surface(
                                    onClick = {
                                        if (canPinToggle) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.toggleModuleBottomBar(mod.id)
                                        }
                                    },
                                    enabled = canPinToggle,
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isPinned) softTint else colors.cardSolid.copy(
                                        alpha = if (canPinToggle) 1f else 0.45f
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isPinned) accent.copy(alpha = 0.5f) else colors.border.copy(
                                            alpha = if (canPinToggle) 1f else 0.45f
                                        )
                                    ),
                                    modifier = Modifier.testTag("module_bottom_bar_${mod.id.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                            contentDescription = if (isPinned) "Alt çubuktan çıkar" else "Alt çubuğa ekle",
                                            tint = if (isPinned) accent else colors.inkMuted.copy(
                                                alpha = if (canPinToggle) 1f else 0.45f
                                            ),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Alt Bar",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = if (isPinned) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isPinned) accent else colors.inkMuted.copy(
                                                alpha = if (canPinToggle) 1f else 0.45f
                                            )
                                        )
                                    }
                                }
                            }

                            Switch(
                                checked = mod.enabled,
                                onCheckedChange = {
                                    if (!isLastEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.toggleModuleEnabled(mod.id)
                                    }
                                },
                                enabled = !isLastEnabled,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colors.cardSolid,
                                    checkedTrackColor = accent
                                ),
                                modifier = Modifier.testTag("module_toggle_${mod.id.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // 3. Appearance & Goals Card
        item(key = "settings_appearance_goals") {
            ZenCard(accentGlow = colors.accentWater) {
                SectionHeaderRow(
                    title = "Görünüm & Hedefler",
                    badgeText = state.themeMode.label,
                    accent = colors.accentWater,
                    softAccent = colors.pastelSky
                )
                Spacer(Modifier.height(12.dp))

                Text("Tema", style = MaterialTheme.typography.labelLarge, color = colors.inkPrimary)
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
                            label = mode.label,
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SettingsGoalStepperCard(
                        label = "Günlük Su",
                        valueText = "${state.waterGoal} bardak",
                        onMinus = { viewModel.setGoals(state.waterGoal - 1, state.weeklyWorkoutGoal) },
                        onPlus = { viewModel.setGoals(state.waterGoal + 1, state.weeklyWorkoutGoal) },
                        modifier = Modifier.weight(1f)
                    )
                    SettingsGoalStepperCard(
                        label = "Haftalık Spor",
                        valueText = "${state.weeklyWorkoutGoal} gün",
                        onMinus = { viewModel.setGoals(state.waterGoal, state.weeklyWorkoutGoal - 1) },
                        onPlus = { viewModel.setGoals(state.waterGoal, state.weeklyWorkoutGoal + 1) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SettingsGoalStepperCard(
                        label = "Gün Doğumu",
                        valueText = formatMinutesAsClock(state.dayStartMinutes),
                        onMinus = { viewModel.setDaylightWindow(state.dayStartMinutes - 30, state.dayEndMinutes) },
                        onPlus = { viewModel.setDaylightWindow(state.dayStartMinutes + 30, state.dayEndMinutes) },
                        modifier = Modifier.weight(1f)
                    )
                    SettingsGoalStepperCard(
                        label = "Gün Batımı",
                        valueText = formatMinutesAsClock(state.dayEndMinutes),
                        onMinus = { viewModel.setDaylightWindow(state.dayStartMinutes, state.dayEndMinutes - 30) },
                        onPlus = { viewModel.setDaylightWindow(state.dayStartMinutes, state.dayEndMinutes + 30) },
                        modifier = Modifier.weight(1f)
                    )
                }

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
                        Text("Bugün'de Finans Özeti", style = MaterialTheme.typography.labelLarge, color = colors.inkPrimary)
                        Text("Aylık gelir/gider kartını ana ekranda göster", style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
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

        // 4. Reminders & Notifications Card
        item(key = "settings_reminders") {
            ZenCard(accentGlow = colors.accentFitness) {
                SectionHeaderRow(
                    title = "Hatırlatıcılar & Bildirimler",
                    badgeText = if (state.remindersEnabled) "Açık" else "Kapalı",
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
                        Text("Yerel Hatırlatıcılar", style = MaterialTheme.typography.labelLarge, color = colors.inkPrimary)
                        Text(
                            text = "Görev: ${state.dailyTaskReminderTime} • Alışkanlık: ${state.dailyHabitReminderTime}",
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
                    Text("Saatleri ve Alarm Takibini Yönet", color = colors.inkPrimary)
                }
            }
        }

        // 4.5 Home Screen Quick-Entry Widget Card
        item(key = "settings_home_widget") {
            val todayIso = DateUtils.getTodayIso()
            val todayLog = state.dayLogs[todayIso] ?: com.example.model.DayLog()
            val todayTasks = state.tasks.filter { !it.carryover && it.dueDate == todayIso }
            val doneTasksCount = todayTasks.count { it.done }

            ZenCard(accentGlow = colors.accentWater) {
                SectionHeaderRow(
                    title = "Ana Ekran Widget'ı",
                    badgeText = "4×2 Cam",
                    accent = colors.accentWater,
                    softAccent = colors.pastelSky
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Duvar kağıdınıza uyum sağlayan yarı şeffaf kart ile günlük özeti görün, tek dokunuşta Su +1 ekleyin veya hızlı kayıt açın.",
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
                                    text = DateUtils.formatTurkishLongDate(todayIso),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = colors.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (todayTasks.isNotEmpty()) {
                                        "$doneTasksCount/${todayTasks.size} görev • %${uiState.metrics.dailyPct} denge"
                                    } else {
                                        "Güne başlamak için hızlı ekle"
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
                                Triple("Görev", Icons.Outlined.CheckCircle, colors.accentWork to colors.pastelSage),
                                Triple("Harcama", Icons.Outlined.Payments, colors.accentPrivate to colors.pastelPeach),
                                Triple("Not", Icons.Outlined.EditNote, colors.accentSelfCare to colors.pastelLavender),
                                Triple("Alışkanlık", Icons.Outlined.LocalFireDepartment, colors.accentFitness to colors.pastelAmber)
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
                            "Ana ekrana ekleme penceresi açıldı." to true
                        } else {
                            "Başlatıcınız doğrudan eklemeyi desteklemiyor. Ana ekranda boş bir alana uzun basıp Widget'lar > ${context.getString(R.string.app_name)} yolunu izleyin." to false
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
                        text = "Ana Ekrana Widget Ekle",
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

        // 5. Backup & Data Control Card (NO demo reset/load!)
        item(key = "settings_backup") {
            ZenCard(accentGlow = colors.accentWork) {
                SectionHeaderRow(
                    title = "Yedekleme & Veri Kontrolü",
                    badgeText = "$totalRecords kayıt",
                    accent = colors.accentWork,
                    softAccent = colors.pastelSage
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${state.tasks.size} görev • ${state.habits.size} alışkanlık • ${state.notes.size} not • ${state.expenses.size + state.incomes.size} finans hareketi",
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
                            saveBackupLauncher.launch("zen-planner-yedek-${DateUtils.getTodayIso()}.json")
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
                        Text("Dosyaya Kaydet", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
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
                        Text("Paylaş", style = MaterialTheme.typography.labelMedium)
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
                        Text("Dosyadan Yükle", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            clipboard.setText(AnnotatedString(viewModel.exportJsonString()))
                            backupFeedback = "JSON yedeği panoya kopyalandı." to true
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
                        Text("Kopyala", style = MaterialTheme.typography.labelMedium)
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
                        if (importExpanded) "Metin Alanını Gizle" else "JSON Metni Yapıştırarak Yükle",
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
                            placeholder = "JSON yedeğini buraya yapıştırın...",
                            singleLine = false,
                            modifier = Modifier.testTag("backup_import_input")
                        )
                        Button(
                            onClick = {
                                val ok = viewModel.importJsonString(importText)
                                backupFeedback = if (ok) {
                                    importText = ""
                                    importExpanded = false
                                    "Yedek başarıyla geri yüklendi." to true
                                } else {
                                    "Geçersiz JSON verisi. Lütfen tam yedek metnini yapıştırın." to false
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
                            Text("Yedeği Geri Yükle", fontWeight = FontWeight.Bold)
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
                    Text("Tüm Verileri Temizle", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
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
                                "Tüm görev, alışkanlık, not, takvim ve finans kayıtları kalıcı olarak silinsin mi? Önce yedek almanız önerilir.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkPrimary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ZenPillButton("Vazgeç", false, { confirmClear = false })
                                ZenPillButton(
                                    label = "Evet, Temizle",
                                    selected = true,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        viewModel.clearAllData()
                                        confirmClear = false
                                        backupFeedback = "Tüm kayıtlar temizlendi." to true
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
                    title = "Otomatik Güncelleme (GitHub)",
                    badgeText = "v${BuildConfig.VERSION_NAME}",
                    accent = colors.accentWork,
                    softAccent = colors.pastelSage
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = buildString {
                        append("GitHub deponuzu (kullanici/repo) girin. Yeni Release yayınlandığında APK doğrudan uygulama içinden indirilebilir.")
                        if (signingShort != null) {
                            append(" (İmza: $signingShort)")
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
                        placeholder = "kullanici/repo veya GitHub URL",
                        modifier = Modifier.weight(1f).testTag("github_repo_input")
                    )
                    Button(
                        onClick = {
                            val ok = viewModel.setGithubRepo(repoInput)
                            repoFeedback = if (ok) {
                                if (repoInput.isBlank()) "Depo adresi temizlendi." else "Kaydedildi."
                            } else {
                                "Geçersiz format (kullanici/repo olmalı)."
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentWork,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.height(48.dp).testTag("save_github_repo_btn")
                    ) {
                        Text("Kaydet", style = MaterialTheme.typography.labelMedium)
                    }
                }

                if (repoFeedback != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = repoFeedback!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (repoFeedback!!.startsWith("Geçersiz")) colors.accentPrivate else colors.accentWork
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
                        Text("Açılışta otomatik kontrol et", style = MaterialTheme.typography.labelLarge, color = colors.inkPrimary)
                        Text("Yeni GitHub Release varsa üstte bildir", style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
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
                        Text("Kontrol ediliyor...", style = MaterialTheme.typography.labelMedium)
                    } else {
                        Icon(Icons.Outlined.SystemUpdateAlt, null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Güncellemeleri Kontrol Et", style = MaterialTheme.typography.labelMedium)
                    }
                }

                when (updateState) {
                    is UpdateState.NotConfigured -> {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Önce yukarıdan GitHub depo adresinizi (kullanici/repo) kaydedin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.accentFitness
                        )
                    }
                    is UpdateState.UpToDate -> {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Uygulama güncel (v${updateState.currentVersion}).",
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
                            Text("Yeni Sürüm Hazır ($tag) — İndir ve Kur", fontWeight = FontWeight.Bold)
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
                Text("Planlayıcıya Dön", color = colors.inkMuted)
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
                    Icon(Icons.Filled.Remove, "Azalt", tint = colors.inkPrimary, modifier = Modifier.size(17.dp))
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
                    Icon(Icons.Filled.Add, "Artır", tint = colors.pillActiveText, modifier = Modifier.size(17.dp))
                }
            }
        }
    }
}
