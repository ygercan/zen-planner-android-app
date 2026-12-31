package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CalendarEvent
import com.example.model.EventCategory
import com.example.ui.components.*
import com.example.ui.theme.ZenTheme
import com.example.util.DateUtils
import com.example.util.LocalAppLocale
import com.example.viewmodel.PlannerUiState
import com.example.viewmodel.PlannerViewModel
import java.util.Calendar
import java.util.Locale

@Composable
fun CalendarScreen(
    uiState: PlannerUiState,
    viewModel: PlannerViewModel,
    selectedIso: String,
    onSelectDateIso: (String) -> Unit,
    onLongPress: (LongPressItem) -> Unit,
    onDeletedWithUndo: (String) -> Unit,
    onQuickAdd: () -> Unit
) {
    val colors = ZenTheme.colors
    val appLocale = LocalAppLocale.current
    val haptic = LocalHapticFeedback.current
    val todayIso = uiState.todayIso
    val deletedEventMsg = stringResource(R.string.cal_undo_event)

    val initCal = DateUtils.parseIsoCalendar(selectedIso)
    var viewYear by remember { mutableIntStateOf(initCal.get(Calendar.YEAR)) }
    var viewMonth by remember { mutableIntStateOf(initCal.get(Calendar.MONTH)) }

    fun shiftMonth(delta: Int) {
        val c = Calendar.getInstance().apply {
            set(viewYear, viewMonth, 1)
            add(Calendar.MONTH, delta)
        }
        viewYear = c.get(Calendar.YEAR)
        viewMonth = c.get(Calendar.MONTH)
    }

    val monthKey = String.format(Locale.US, "%04d-%02d", viewYear, viewMonth + 1)
    val selectedDayEvents = uiState.planner.events
        .filter { it.date == selectedIso }
        .sortedWith(compareBy<CalendarEvent>({ it.reminderTime ?: "99:99" }, { it.title }))
    val monthEvents = uiState.planner.events
        .filter { it.date.startsWith(monthKey) }
        .sortedWith(compareBy<CalendarEvent>({ it.date }, { it.reminderTime ?: "99:99" }))

    fun categoryColor(cat: EventCategory): Color = when (cat) {
        EventCategory.WORK -> colors.accentWork
        EventCategory.PRIVATE -> colors.accentPrivate
        EventCategory.FITNESS -> colors.accentFitness
        EventCategory.SELFCARE -> colors.accentSelfCare
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("calendar_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Swipeable Monthly Calendar Grid Card
        item(key = "calendar_grid_card") {
            SwipeDateContainer(
                targetState = monthKey,
                onSwipePrevious = { shiftMonth(-1) },
                onSwipeNext = { shiftMonth(1) }
            ) { activeKey ->
                val parts = activeKey.split("-")
                val y = parts.getOrNull(0)?.toIntOrNull() ?: viewYear
                val m = (parts.getOrNull(1)?.toIntOrNull() ?: (viewMonth + 1)) - 1
                val gridCells = DateUtils.getMonthGrid(y, m)
                val gridEvents = uiState.planner.events.filter { it.date.startsWith(activeKey) }
                val eventsByDate = gridEvents.groupBy { it.date }

                ZenCard(accentGlow = colors.accentWater, showDotGrid = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            shiftMonth(-1)
                        }) {
                            Icon(
                                imageVector = Icons.Filled.ChevronLeft,
                                contentDescription = stringResource(R.string.cal_prev_month),
                                tint = colors.inkPrimary
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = DateUtils.formatMonthYearTitle(y, m, appLocale),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.inkPrimary
                            )
                            Text(
                                text = stringResource(R.string.cal_swipe_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkMuted
                            )
                        }
                        IconButton(onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            shiftMonth(1)
                        }) {
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = stringResource(R.string.cal_next_month),
                                tint = colors.inkPrimary
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        DateUtils.shortDayNames(appLocale).forEach { d ->
                            Text(
                                text = d,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    gridCells.chunked(7).forEach { weekRow ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            weekRow.forEach { cellIso ->
                                if (cellIso == null) {
                                    Spacer(Modifier.weight(1f).height(44.dp))
                                } else {
                                    val dayNum = cellIso.takeLast(2).toIntOrNull()?.toString() ?: ""
                                    val isSelected = cellIso == selectedIso
                                    val isToday = cellIso == todayIso
                                    val dayEvs = eventsByDate[cellIso].orEmpty()
                                    val cellBg = when {
                                        isSelected -> colors.pillActiveBg
                                        isToday -> colors.pastelSky
                                        else -> Color.Transparent
                                    }
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(cellBg)
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSelectDateIso(cellIso)
                                            },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = dayNum,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isSelected) colors.pillActiveText else colors.inkPrimary
                                        )
                                        if (dayEvs.isNotEmpty()) {
                                            Spacer(Modifier.height(3.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                dayEvs.take(3).forEach { ev ->
                                                    Box(
                                                        modifier = Modifier
                                                            .size(5.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (isSelected) colors.pillActiveText else categoryColor(ev.category)
                                                            )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                    }
                }
            }
        }

        // Selected Day Events
        item(key = "selected_day_events") {
            ZenCard(accentGlow = colors.accentSelfCare) {
                SectionHeaderRow(
                    title = DateUtils.formatLongDate(selectedIso, appLocale),
                    badgeText = stringResource(R.string.cal_events_count_badge, selectedDayEvents.size),
                    accent = colors.accentWater,
                    softAccent = colors.pastelSky
                )
                Spacer(Modifier.height(10.dp))
                if (selectedDayEvents.isEmpty()) {
                    ZenEmptyState(
                        icon = Icons.Outlined.Event,
                        title = stringResource(R.string.cal_empty_title),
                        subtitle = stringResource(R.string.cal_empty_sub),
                        accentColor = colors.accentWater,
                        actionLabel = stringResource(R.string.cal_add_event),
                        onAction = onQuickAdd
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        selectedDayEvents.forEach { ev ->
                            SwipeableEventRow(
                                event = ev,
                                accent = categoryColor(ev.category),
                                locale = appLocale,
                                onDelete = {
                                    viewModel.deleteEvent(ev.id)
                                    onDeletedWithUndo(deletedEventMsg)
                                },
                                onLongClick = { onLongPress(LongPressItem.EventItem(ev)) }
                            )
                        }
                    }
                }
            }
        }

        // Month Highlights
        if (monthEvents.isNotEmpty()) {
            item(key = "month_events_list") {
                ZenCard(accentGlow = colors.accentWork) {
                    SectionHeaderRow(
                        title = stringResource(R.string.cal_month_events_title),
                        badgeText = "${monthEvents.size}",
                        accent = colors.accentWork,
                        softAccent = colors.pastelSage
                    )
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        monthEvents.forEach { ev ->
                            SwipeableEventRow(
                                event = ev,
                                accent = categoryColor(ev.category),
                                locale = appLocale,
                                showDate = true,
                                onDelete = {
                                    viewModel.deleteEvent(ev.id)
                                    onDeletedWithUndo(deletedEventMsg)
                                },
                                onLongClick = { onLongPress(LongPressItem.EventItem(ev)) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SwipeableEventRow(
    event: CalendarEvent,
    accent: Color,
    locale: Locale,
    showDate: Boolean = false,
    onDelete: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = ZenTheme.colors
    val categoryLabel = stringResource(event.category.labelRes)
    ZenSwipeRow(
        itemKey = "ev_${event.id}_$showDate",
        onSwipeDelete = onDelete,
        onClick = onLongClick,
        onLongClick = onLongClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surfaceSoft.copy(alpha = 0.85f))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(28.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = colors.inkPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (showDate) {
                            "${DateUtils.formatLongDate(event.date, locale)} • $categoryLabel"
                        } else {
                            categoryLabel
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted
                    )
                    if (!event.reminderTime.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Alarm,
                                contentDescription = stringResource(R.string.cd_reminder_time),
                                tint = accent,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = event.reminderTime,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = accent
                            )
                        }
                    }
                }
            }
            Surface(shape = CircleShape, color = accent.copy(alpha = 0.14f)) {
                Text(
                    text = categoryLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }
    }
}
