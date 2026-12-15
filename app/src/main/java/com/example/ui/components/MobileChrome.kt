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
    isSettingsOpen: Boolean,
    selectedDateIso: String,
    themeMode: ThemeMode,
    remindersEnabled: Boolean,
    onBack: () -> Unit,
    onOpenReminders: () -> Unit,
    onCycleTheme: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = ZenTheme.colors
    val haptic = LocalHapticFeedback.current
    val accent = if (isSettingsOpen) colors.accentWork else tabAccent(activeTab, colors)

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
            if (isSettingsOpen || isSecondaryModule) {
                FrostedIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = if (isSettingsOpen) "Ayarlardan çık" else "Bugün ekranına dön",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBack()
                    },
                    modifier = Modifier.testTag(if (isSettingsOpen) "settings_back_button" else "secondary_back_button")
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
                    text = when {
                        isSettingsOpen -> "Ayarlar"
                        activeTab == TabId.TODAY -> greetingForMinute(currentMinuteOfDay())
                        else -> activeLabel
                    },
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isSettingsOpen) {
                        "Modüller, yedekleme ve tercihler"
                    } else {
                        tabSubtitle(activeTab, selectedDateIso)
                    },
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
            if (!isSettingsOpen) {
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

            if (!isSettingsOpen) {
                FrostedIconButton(
                    icon = Icons.Outlined.Settings,
                    contentDescription = "Ayarlar sayfasını aç",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSettings()
                    },
                    modifier = Modifier.testTag("settings_button")
                )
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

private sealed interface DockDestination {
    data class Module(val config: ModuleConfig) : DockDestination
    data object More : DockDestination
}

@Composable
fun FloatingFrostedBottomBar(
    primaryModules: List<ModuleConfig>,
    activeTab: TabId,
    hasSecondaryModules: Boolean,
    isSecondaryActive: Boolean,
    onSelectTab: (TabId) -> Unit,
    onOpenMore: () -> Unit,
    onQuickAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZenTheme.colors
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(30.dp)

    val destinations = buildList {
        primaryModules.forEach { add(DockDestination.Module(it)) }
        if (hasSecondaryModules) add(DockDestination.More)
    }
    val splitIndex = destinations.size / 2
    val leftDestinations = destinations.subList(0, splitIndex)
    val rightDestinations = destinations.subList(splitIndex, destinations.size)

    @Composable
    fun RowScope.renderDestination(dest: DockDestination) {
        when (dest) {
            is DockDestination.Module -> {
                val mod = dest.config
                val selected = activeTab == mod.id
                DockNavItem(
                    label = mod.label,
                    icon = tabIcon(mod.id),
                    selected = selected,
                    accentColor = tabAccent(mod.id, colors),
                    pastelBg = tabPastelTint(mod.id, colors),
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
            DockDestination.More -> {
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
                leftDestinations.forEach { renderDestination(it) }

                DockQuickAddButton(
                    activeTab = activeTab,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onQuickAdd()
                    },
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .testTag("main_fab")
                )

                rightDestinations.forEach { renderDestination(it) }
            }
        }
    }
}

@Composable
private fun DockQuickAddButton(
    activeTab: TabId,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZenTheme.colors
    val accent by animateColorAsState(tabAccent(activeTab, colors), label = "dock_fab_accent")
    val shape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .size(48.dp)
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = accent.copy(alpha = 0.4f),
                spotColor = accent.copy(alpha = 0.4f)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(accent, accent.copy(alpha = 0.84f))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.45f), shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (activeTab == TabId.NOTES) Icons.Filled.EditNote else Icons.Filled.Add,
            contentDescription = "Hızlı ekle",
            tint = Color.White,
            modifier = Modifier.size(24.dp)
        )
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
