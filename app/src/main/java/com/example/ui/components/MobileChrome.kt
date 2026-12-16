package com.example.ui.components

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.TabId
import com.example.ui.theme.ZenColors
import com.example.ui.theme.ZenTheme
import com.example.ui.theme.moduleMoodPalette
import com.example.util.DateUtils
import com.example.util.LocalAppLocale
import java.util.Locale

enum class NavHub(@StringRes val labelRes: Int, val tabs: List<TabId>) {
    TODAY(R.string.nav_hub_today, listOf(TabId.TODAY)),
    PLAN(R.string.nav_hub_plan, listOf(TabId.WORK, TabId.CALENDAR)),
    RHYTHM(R.string.nav_hub_rhythm, listOf(TabId.HABITS, TabId.FITNESS, TabId.SELFCARE)),
    VAULT(R.string.nav_hub_vault, listOf(TabId.GROCERIES, TabId.NOTES, TabId.FINANCE));

    companion object {
        fun forTab(tab: TabId): NavHub = entries.firstOrNull { tab in it.tabs } ?: TODAY
    }
}

fun tabIcon(tab: TabId): ImageVector = when (tab) {
    TabId.TODAY -> Icons.Filled.WbSunny
    TabId.WORK -> Icons.Filled.TaskAlt
    TabId.CALENDAR -> Icons.Filled.CalendarMonth
    TabId.FINANCE -> Icons.Filled.AccountBalanceWallet
    TabId.GROCERIES -> Icons.Filled.ShoppingBag
    TabId.SELFCARE -> Icons.Filled.Spa
    TabId.FITNESS -> Icons.Filled.FitnessCenter
    TabId.HABITS -> Icons.Filled.AutoAwesome
    TabId.NOTES -> Icons.Filled.Description
}

fun hubIcon(hub: NavHub): ImageVector = when (hub) {
    NavHub.TODAY -> Icons.Filled.WbSunny
    NavHub.PLAN -> Icons.Filled.EventNote
    NavHub.RHYTHM -> Icons.Filled.AutoAwesome
    NavHub.VAULT -> Icons.Filled.Inventory2
}

fun hubAccent(hub: NavHub, colors: ZenColors): Color = when (hub) {
    NavHub.TODAY -> colors.solarAmber
    NavHub.PLAN -> colors.accentWork
    NavHub.RHYTHM -> colors.accentSelfCare
    NavHub.VAULT -> colors.accentFinance
}

fun hubPastelTint(hub: NavHub, colors: ZenColors): Color = when (hub) {
    NavHub.TODAY -> colors.pastelAmber
    NavHub.PLAN -> colors.pastelSage
    NavHub.RHYTHM -> colors.pastelLavender
    NavHub.VAULT -> colors.pastelSky
}

@Composable
fun hubShortTabLabel(tab: TabId): String = stringResource(
    when (tab) {
        TabId.TODAY -> R.string.tab_short_today
        TabId.WORK -> R.string.tab_short_tasks
        TabId.CALENDAR -> R.string.tab_short_calendar
        TabId.HABITS -> R.string.tab_short_habits
        TabId.FITNESS -> R.string.tab_short_fitness
        TabId.SELFCARE -> R.string.tab_short_selfcare
        TabId.GROCERIES -> R.string.tab_short_groceries
        TabId.NOTES -> R.string.tab_short_notes
        TabId.FINANCE -> R.string.tab_short_finance
    }
)

fun tabAccent(tab: TabId, colors: ZenColors): Color = moduleMoodPalette(tab, colors).accent

fun tabPastelTint(tab: TabId, colors: ZenColors): Color = moduleMoodPalette(tab, colors).softAccent

fun tabSubtitle(
    context: Context,
    tab: TabId,
    selectedDateIso: String,
    locale: Locale
): String = when (tab) {
    TabId.TODAY -> DateUtils.formatLongDate(selectedDateIso, locale)
    TabId.WORK -> context.getString(R.string.subtitle_tasks)
    TabId.CALENDAR -> context.getString(R.string.subtitle_calendar)
    TabId.FINANCE -> context.getString(R.string.subtitle_finance)
    TabId.GROCERIES -> context.getString(R.string.subtitle_groceries)
    TabId.SELFCARE -> context.getString(R.string.subtitle_selfcare)
    TabId.FITNESS -> context.getString(R.string.subtitle_fitness)
    TabId.HABITS -> context.getString(R.string.subtitle_habits)
    TabId.NOTES -> context.getString(R.string.subtitle_notes)
}

@Composable
fun MobileTopBar(
    activeHub: NavHub,
    activeTab: TabId,
    selectedDateIso: String,
    remindersEnabled: Boolean,
    onOpenReminders: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = ZenTheme.colors
    val context = LocalContext.current
    val appLocale = LocalAppLocale.current
    val haptic = LocalHapticFeedback.current
    val accent = tabAccent(activeTab, colors)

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
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .shadow(
                        elevation = 8.dp,
                        shape = RoundedCornerShape(14.dp),
                        ambientColor = accent.copy(alpha = 0.25f),
                        spotColor = accent.copy(alpha = 0.25f)
                    )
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

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (activeHub == NavHub.TODAY) {
                        greetingForMinute(currentMinuteOfDay())
                    } else {
                        stringResource(activeHub.labelRes)
                    },
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tabSubtitle(context, activeTab, selectedDateIso, appLocale),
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
                    contentDescription = stringResource(R.string.cd_reminders),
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

            FrostedIconButton(
                icon = Icons.Outlined.Settings,
                contentDescription = stringResource(R.string.cd_settings),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenSettings()
                },
                modifier = Modifier.testTag("settings_button")
            )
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
fun HubSegmentedTabBar(
    tabs: List<TabId>,
    selectedTab: TabId,
    onSelectTab: (TabId) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZenTheme.colors
    val haptic = LocalHapticFeedback.current
    val outerShape = RoundedCornerShape(22.dp)
    val pillShape = RoundedCornerShape(18.dp)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = outerShape,
        color = colors.dockGlass,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(listOf(colors.cardRimLight, colors.cardRimDark))
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val selected = tab == selectedTab
                val accent = tabAccent(tab, colors)
                val pastelBg = tabPastelTint(tab, colors)
                val pillBg by animateColorAsState(
                    targetValue = if (selected) pastelBg else Color.Transparent,
                    label = "hub_subtab_bg_${tab.name}"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (selected) accent else colors.inkMuted,
                    label = "hub_subtab_fg_${tab.name}"
                )

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .clip(pillShape)
                        .background(pillBg)
                        .then(
                            if (selected) {
                                Modifier.border(1.dp, accent.copy(alpha = 0.28f), pillShape)
                            } else {
                                Modifier
                            }
                        )
                        .clickable {
                            if (!selected) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTab(tab)
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .testTag("hub_subtab_${tab.name.lowercase()}"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = tabIcon(tab),
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = hubShortTabLabel(tab),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun FloatingFrostedBottomBar(
    visibleHubs: List<NavHub>,
    activeHub: NavHub,
    activeTab: TabId,
    onSelectHub: (NavHub) -> Unit,
    onQuickAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZenTheme.colors
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(30.dp)

    val splitIndex = (visibleHubs.size + 1) / 2
    val leftHubs = visibleHubs.subList(0, splitIndex)
    val rightHubs = visibleHubs.subList(splitIndex, visibleHubs.size)

    @Composable
    fun RowScope.renderHubItem(hub: NavHub) {
        val selected = activeHub == hub
        DockNavItem(
            label = stringResource(hub.labelRes),
            icon = hubIcon(hub),
            selected = selected,
            accentColor = hubAccent(hub, colors),
            pastelBg = hubPastelTint(hub, colors),
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelectHub(hub)
            },
            modifier = Modifier
                .weight(1f)
                .testTag("nav_hub_${hub.name.lowercase()}")
        )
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
                leftHubs.forEach { renderHubItem(it) }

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

                rightHubs.forEach { renderHubItem(it) }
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
            contentDescription = stringResource(R.string.cd_quick_add),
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
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(21.dp)
        )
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
