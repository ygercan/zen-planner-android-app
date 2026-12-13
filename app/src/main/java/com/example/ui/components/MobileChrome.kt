package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ModuleConfig
import com.example.model.TabId
import com.example.model.ThemeMode
import com.example.ui.theme.ZenColors
import com.example.ui.theme.ZenTheme
import com.example.ui.theme.moduleMoodPalette
import com.example.util.DateUtils

fun tabIcon(tab: TabId): ImageVector = when (tab) {
    TabId.TODAY -> Icons.Filled.WbSunny
    TabId.WORK -> Icons.Filled.WorkOutline
    TabId.CALENDAR -> Icons.Filled.CalendarMonth
    TabId.FINANCE -> Icons.Filled.AccountBalanceWallet
    TabId.GROCERIES -> Icons.Filled.ShoppingBag
    TabId.SELFCARE -> Icons.Filled.Spa
    TabId.FITNESS -> Icons.Filled.FitnessCenter
    TabId.HABITS -> Icons.Filled.AutoAwesome
    TabId.NOTES -> Icons.Filled.Description
}

fun tabAccent(tab: TabId, colors: ZenColors): Color = moduleMoodPalette(tab, colors).accent

fun tabPastelTint(tab: TabId, colors: ZenColors): Color = moduleMoodPalette(tab, colors).softAccent

fun tabSubtitle(tab: TabId, selectedDateIso: String): String = when (tab) {
    TabId.TODAY -> DateUtils.formatTurkishLongDate(selectedDateIso)
    TabId.WORK -> "Görevler ve odak akışı"
    TabId.CALENDAR -> "Aylık takvim ve etkinlikler"
    TabId.FINANCE -> "Bütçe, faturalar ve akış"
    TabId.GROCERIES -> "Market ve ev ihtiyaçları"
    TabId.SELFCARE -> "Sabah ve akşam ritüelleri"
    TabId.FITNESS -> "Haftalık antrenman ve tempo"
    TabId.HABITS -> "7 günlük ritim takibi"
    TabId.NOTES -> "Serbest sayfalar ve fikirler"
}

@Composable
fun MobileTopBar(
    activeTab: TabId,
    activeLabel: String,
    isSecondaryModule: Boolean,
    selectedDateIso: String,
    themeMode: ThemeMode,
    remindersEnabled: Boolean,
    onBackToToday: () -> Unit,
    onOpenReminders: () -> Unit,
    onCycleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onResetDemo: () -> Unit,
    onClearAll: () -> Unit
) {
    val colors = ZenTheme.colors
    val haptic = LocalHapticFeedback.current
    val accent = tabAccent(activeTab, colors)
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (isSecondaryModule) {
                FrostedIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Bugün ekranına dön",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBackToToday()
                    },
                    modifier = Modifier.testTag("secondary_back_button")
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .shadow(8.dp, RoundedCornerShape(14.dp), ambientColor = accent.copy(alpha = 0.25f), spotColor = accent.copy(alpha = 0.25f))
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(accent.copy(alpha = 0.9f), accent.copy(alpha = 0.72f))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = tabIcon(activeTab),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (activeTab == TabId.TODAY) "Zen Planner" else activeLabel,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tabSubtitle(activeTab, selectedDateIso),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                FrostedIconButton(
                    icon = if (remindersEnabled) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsOff,
                    contentDescription = "Hatırlatıcılar ve bildirimler",
                    tint = if (remindersEnabled) accent else colors.inkMuted,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenReminders()
                    },
                    modifier = Modifier.testTag("reminders_button")
                )
                if (remindersEnabled) {
                    Box(
                        modifier = Modifier
                            .offset(x = (-10).dp, y = 10.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(colors.accentPrivate)
                    )
                }
            }

            val themeIcon = when (themeMode) {
                ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
                ThemeMode.LIGHT -> Icons.Outlined.LightMode
                ThemeMode.DARK -> Icons.Outlined.DarkMode
            }
            FrostedIconButton(
                icon = themeIcon,
                contentDescription = "Temayı değiştir (${themeMode.label})",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCycleTheme()
                },
                modifier = Modifier.testTag("theme_cycle_button")
            )

            Box {
                FrostedIconButton(
                    icon = Icons.Outlined.Tune,
                    contentDescription = "Ayarlar ve profil menüsü",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        menuExpanded = true
                    },
                    modifier = Modifier.testTag("profile_menu_button")
                )

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = colors.sheetSurface,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    DropdownMenuItem(
                        text = { Text("Ayarlar & Modüller", color = colors.inkPrimary) },
                        leadingIcon = { Icon(Icons.Outlined.Settings, null, tint = colors.inkPrimary) },
                        onClick = {
                            menuExpanded = false
                            onOpenSettings()
                        },
                        modifier = Modifier.testTag("settings_button")
                    )
                    DropdownMenuItem(
                        text = { Text("Yedeği Paylaş (JSON)", color = colors.inkPrimary) },
                        leadingIcon = { Icon(Icons.Outlined.FileUpload, null, tint = colors.inkPrimary) },
                        onClick = {
                            menuExpanded = false
                            onExportBackup()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Yedekten Yükle", color = colors.inkPrimary) },
                        leadingIcon = { Icon(Icons.Outlined.FileDownload, null, tint = colors.inkPrimary) },
                        onClick = {
                            menuExpanded = false
                            onImportBackup()
                        }
                    )
                    HorizontalDivider(color = colors.border)
                    DropdownMenuItem(
                        text = { Text("Demo Verisini Sıfırla", color = colors.inkMuted) },
                        leadingIcon = { Icon(Icons.Outlined.Refresh, null, tint = colors.inkMuted) },
                        onClick = {
                            menuExpanded = false
                            onResetDemo()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Tüm Verileri Temizle", color = colors.accentPrivate) },
                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = colors.accentPrivate) },
                        onClick = {
                            menuExpanded = false
                            onClearAll()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun FrostedIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = ZenTheme.colors.inkPrimary
) {
    val colors = ZenTheme.colors
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .size(40.dp)
                .shadow(6.dp, CircleShape, ambientColor = colors.cardShadow, spotColor = colors.cardShadow),
            shape = CircleShape,
            color = colors.dockGlass,
            border = BorderStroke(1.dp, Brush.linearGradient(listOf(colors.cardRimLight, colors.cardRimDark)))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
fun FloatingFrostedBottomBar(
    primaryModules: List<ModuleConfig>,
    activeTab: TabId,
    hasSecondaryModules: Boolean,
    isSecondaryActive: Boolean,
    onSelectTab: (TabId) -> Unit,
    onOpenMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZenTheme.colors
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(30.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .shadow(
                    elevation = if (colors.isDark) 14.dp else 18.dp,
                    shape = shape,
                    ambientColor = colors.cardShadow,
                    spotColor = colors.cardShadow
                ),
            shape = shape,
            color = colors.dockGlass,
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.linearGradient(listOf(colors.cardRimLight, colors.cardRimDark))
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                primaryModules.forEach { mod ->
                    val selected = activeTab == mod.id
                    val accent = tabAccent(mod.id, colors)
                    val pastelBg = tabPastelTint(mod.id, colors)
                    DockNavItem(
                        label = mod.label,
                        icon = tabIcon(mod.id),
                        selected = selected,
                        accentColor = accent,
                        pastelBg = pastelBg,
                        showDot = false,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTab(mod.id)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nav_tab_${mod.id.name.lowercase()}")
                    )
                }

                if (hasSecondaryModules) {
                    val moreAccent = if (isSecondaryActive) tabAccent(activeTab, colors) else colors.accentSelfCare
                    val moreBg = if (isSecondaryActive) tabPastelTint(activeTab, colors) else colors.pastelLavender
                    DockNavItem(
                        label = "Diğer",
                        icon = Icons.Filled.GridView,
                        selected = isSecondaryActive,
                        accentColor = moreAccent,
                        pastelBg = moreBg,
                        showDot = isSecondaryActive,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenMore()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nav_tab_more")
                    )
                }
            }
        }
    }
}

@Composable
private fun DockNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accentColor: Color,
    pastelBg: Color,
    showDot: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZenTheme.colors
    val pillColor by animateColorAsState(
        targetValue = if (selected) pastelBg else Color.Transparent,
        label = "dock_pill_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) accentColor else colors.inkMuted,
        label = "dock_pill_fg"
    )

    Column(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(pillColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(21.dp)
            )
            if (showDot) {
                Box(
                    modifier = Modifier
                        .offset(x = 4.dp, y = (-2).dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ZenContextFab(
    activeTab: TabId,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZenTheme.colors
    val haptic = LocalHapticFeedback.current
    val accent by animateColorAsState(tabAccent(activeTab, colors), label = "fab_accent")
    val shape = RoundedCornerShape(22.dp)

    Box(
        modifier = modifier
            .size(58.dp)
            .shadow(
                elevation = 14.dp,
                shape = shape,
                ambientColor = accent.copy(alpha = 0.45f),
                spotColor = accent.copy(alpha = 0.45f)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(accent, accent.copy(alpha = 0.84f))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.4f), shape)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag("main_fab"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (activeTab == TabId.NOTES) Icons.Filled.EditNote else Icons.Filled.Add,
            contentDescription = "Hızlı ekle",
            tint = Color.White,
            modifier = Modifier.size(28.dp)
        )
    }
}
