package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.model.ThemeMode
import com.example.ui.theme.ZenTheme
import com.example.viewmodel.PlannerUiState
import com.example.viewmodel.PlannerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    uiState: PlannerUiState,
    viewModel: PlannerViewModel,
    initialImportExpanded: Boolean = false,
    onDismiss: () -> Unit,
    onExportJson: () -> Unit
) {
    val colors = ZenTheme.colors
    val state = uiState.planner
    val modules = state.modules
    val enabledCount = modules.count { it.enabled }

    var confirmClear by remember { mutableStateOf(false) }
    var importExpanded by remember(initialImportExpanded) { mutableStateOf(initialImportExpanded) }
    var importText by remember { mutableStateOf("") }
    var importMessage by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.sheetSurface,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Ayarlar", style = MaterialTheme.typography.headlineMedium, color = colors.inkPrimary)
                    Text("Modülleri, hedefleri ve görünümü özelleştir", style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, "Kapat", tint = colors.inkMuted)
                }
            }

            // 1. Modules & Order
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Modüller & Alt Çubuk Sırası", style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
                    Text("$enabledCount/${modules.size} aktif", style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                }
                Text(
                    text = "İlk 4 aktif modül alt çubukta, diğerleri 'Diğer' menüsünde görünür.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkMuted
                )

                modules.forEachIndexed { idx, mod ->
                    val isLastEnabled = mod.enabled && enabledCount <= 1
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surfaceSoft)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = { viewModel.moveModule(mod.id, up = true) },
                                enabled = idx > 0,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Filled.KeyboardArrowUp, "Yukarı taşı", tint = colors.inkMuted, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { viewModel.moveModule(mod.id, up = false) },
                                enabled = idx < modules.lastIndex,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Filled.KeyboardArrowDown, "Aşağı taşı", tint = colors.inkMuted, modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = mod.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (mod.enabled) colors.inkPrimary else colors.inkMuted,
                                textDecoration = if (mod.enabled) TextDecoration.None else TextDecoration.LineThrough
                            )
                        }
                        Switch(
                            checked = mod.enabled,
                            onCheckedChange = { if (!isLastEnabled) viewModel.toggleModuleEnabled(mod.id) },
                            enabled = !isLastEnabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.card,
                                checkedTrackColor = colors.accentWork
                            )
                        )
                    }
                }
            }

            // 2. Theme
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tema", style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.canvas)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        ZenPillButton(
                            label = mode.label,
                            selected = state.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 3. Goals
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Hedefler", style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GoalStepperCard(
                        label = "Günlük Su",
                        valueText = "${state.waterGoal} bardak",
                        onMinus = { viewModel.setGoals(state.waterGoal - 1, state.weeklyWorkoutGoal) },
                        onPlus = { viewModel.setGoals(state.waterGoal + 1, state.weeklyWorkoutGoal) },
                        modifier = Modifier.weight(1f)
                    )
                    GoalStepperCard(
                        label = "Haftalık Spor",
                        valueText = "${state.weeklyWorkoutGoal} gün",
                        onMinus = { viewModel.setGoals(state.waterGoal, state.weeklyWorkoutGoal - 1) },
                        onPlus = { viewModel.setGoals(state.waterGoal, state.weeklyWorkoutGoal + 1) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceSoft)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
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

            // 4. Data & Backup
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Veri & Yedekleme", style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onExportJson,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Download, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Yedek Paylaş", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { importExpanded = !importExpanded },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Upload, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Geri Yükle", style = MaterialTheme.typography.labelMedium)
                    }
                }

                if (importExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ZenTextInput(
                            value = importText,
                            onValueChange = { importText = it },
                            placeholder = "JSON yedeğini buraya yapıştır...",
                            singleLine = false
                        )
                        Button(
                            onClick = {
                                val ok = viewModel.importJsonString(importText)
                                importMessage = if (ok) "Yedek başarıyla geri yüklendi." else "Geçersiz JSON verisi."
                                if (ok) {
                                    importText = ""
                                    importExpanded = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accentWork),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Yedeği Uygula")
                        }
                    }
                }

                if (importMessage != null) {
                    Text(importMessage!!, style = MaterialTheme.typography.bodySmall, color = colors.accentWork)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            viewModel.resetDemo()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.RestartAlt, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Demo Yükle", style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = { confirmClear = !confirmClear },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.dangerSoft,
                            contentColor = colors.accentPrivate
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tümünü Sil", style = MaterialTheme.typography.labelMedium)
                    }
                }

                if (confirmClear) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.dangerSoft,
                        border = BorderStroke(1.dp, colors.accentPrivate.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Tüm görev, not, takvim ve finans kayıtları silinsin mi?",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkPrimary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ZenPillButton("Vazgeç", false, { confirmClear = false })
                                ZenPillButton(
                                    label = "Evet, Hepsini Sil",
                                    selected = true,
                                    onClick = {
                                        viewModel.clearAllData()
                                        confirmClear = false
                                        onDismiss()
                                    },
                                    activeColor = colors.accentPrivate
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
private fun GoalStepperCard(
    label: String,
    valueText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZenTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceSoft)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
        Text(valueText, style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                onClick = onMinus,
                shape = CircleShape,
                color = colors.card,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Remove, "Azalt", tint = colors.inkPrimary, modifier = Modifier.size(16.dp))
                }
            }
            Surface(
                onClick = onPlus,
                shape = CircleShape,
                color = colors.pillActiveBg,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Add, "Artır", tint = colors.pillActiveText, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
