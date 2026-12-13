package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ModuleConfig
import com.example.model.TabId
import com.example.ui.theme.ZenTheme
import com.example.viewmodel.PlannerUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModulesHubSheet(
    uiState: PlannerUiState,
    secondaryModules: List<ModuleConfig>,
    activeTab: TabId,
    onSelectModule: (TabId) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ZenTheme.colors
    val haptic = LocalHapticFeedback.current
    val planner = uiState.planner

    fun liveSummaryFor(tab: TabId): String = when (tab) {
        TabId.TODAY -> "%${uiState.metrics.dailyPct} denge"
        TabId.WORK -> "%${uiState.metrics.workPct} tamamlandı"
        TabId.CALENDAR -> "${planner.events.size} etkinlik"
        TabId.FINANCE -> "${planner.bills.count { !it.paid }} bekleyen fatura"
        TabId.GROCERIES -> {
            val left = planner.groceries.count { !it.done }
            if (left == 0) "Liste tamam" else "$left eksik ürün"
        }
        TabId.SELFCARE -> "%${uiState.metrics.selfCarePct} bugün"
        TabId.FITNESS -> "${planner.workouts.count { it.done }}/${planner.weeklyWorkoutGoal} bu hafta"
        TabId.HABITS -> "${planner.habits.size} alışkanlık"
        TabId.NOTES -> "${planner.notes.size} sayfa not"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.sheetSurface,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = colors.inkMuted.copy(alpha = 0.35f))
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    text = "Diğer Modüller",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.inkPrimary
                )
                Text(
                    text = "Yaşam alanlarına tek dokunuşla geç",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkMuted
                )
            }

            // 2-column grid of frosted pastel module tiles
            secondaryModules.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { mod ->
                        val isCurrent = activeTab == mod.id
                        val accent = tabAccent(mod.id, colors)
                        val pastelBg = tabPastelTint(mod.id, colors)
                        val tileShape = RoundedCornerShape(22.dp)

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .shadow(
                                    elevation = if (colors.isDark) 6.dp else 10.dp,
                                    shape = tileShape,
                                    ambientColor = accent.copy(alpha = 0.22f),
                                    spotColor = accent.copy(alpha = 0.22f)
                                )
                                .clip(tileShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectModule(mod.id)
                                    onDismiss()
                                }
                                .testTag("hub_module_${mod.id.name.lowercase()}"),
                            shape = tileShape,
                            color = if (isCurrent) pastelBg else colors.card,
                            border = BorderStroke(
                                width = if (isCurrent) 1.5.dp else 1.dp,
                                brush = if (isCurrent) {
                                    Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.5f)))
                                } else {
                                    Brush.linearGradient(listOf(colors.cardRimLight, colors.cardRimDark))
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = tabIcon(mod.id),
                                        contentDescription = mod.label,
                                        tint = accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = mod.label,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = liveSummaryFor(mod.id),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    if (rowItems.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            // Settings shortcut
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDismiss()
                        onOpenSettings()
                    }
                    .testTag("hub_settings_shortcut"),
                shape = RoundedCornerShape(20.dp),
                color = colors.surfaceSoft,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(colors.cardSolid),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Settings, null, tint = colors.inkPrimary, modifier = Modifier.size(18.dp))
                        }
                        Column {
                            Text(
                                text = "Ayarlar & Modül Sırası",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.inkPrimary
                            )
                            Text(
                                text = "Alt çubuk sırasını, temayı ve hedefleri düzenle",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkMuted
                            )
                        }
                    }
                    Icon(Icons.Filled.ChevronRight, null, tint = colors.inkMuted)
                }
            }
        }
    }
}
