package com.example.ui.components

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.*
import com.example.ui.theme.ZenTheme
import com.example.util.CurrencyUtils
import com.example.util.DateUtils
import com.example.util.LocalAppCurrency
import com.example.util.LocalAppLocale
import com.example.viewmodel.PlannerViewModel
import kotlinx.coroutines.delay

enum class QuickAddKind(@StringRes val labelRes: Int) {
    TASK(R.string.qa_kind_task),
    SCHEDULE(R.string.qa_kind_schedule),
    TRACKER(R.string.qa_kind_tracker),
    EVENT(R.string.qa_kind_event),
    GROCERY(R.string.qa_kind_grocery),
    SELFCARE(R.string.qa_kind_selfcare),
    WORKOUT(R.string.qa_kind_workout),
    HABIT(R.string.qa_kind_habit),
    FINANCE(R.string.qa_kind_finance),
    NOTE(R.string.qa_kind_note)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddSheet(
    activeTab: TabId,
    selectedDateIso: String,
    calendarDateIso: String,
    activeGroceryList: GroceryListId,
    financeMonthKey: String,
    viewModel: PlannerViewModel,
    onNoteCreated: (String) -> Unit,
    onDismiss: () -> Unit,
    initialKindOverride: QuickAddKind? = null,
    enabledTabs: Set<TabId> = TabId.entries.toSet()
) {
    val colors = ZenTheme.colors
    val context = LocalContext.current
    val appLocale = LocalAppLocale.current
    val appCurrency = LocalAppCurrency.current
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val initialKind = initialKindOverride ?: when (activeTab) {
        TabId.TODAY -> QuickAddKind.TASK
        TabId.WORK -> QuickAddKind.TASK
        TabId.CALENDAR -> QuickAddKind.EVENT
        TabId.GROCERIES -> QuickAddKind.GROCERY
        TabId.SELFCARE -> QuickAddKind.SELFCARE
        TabId.FITNESS -> QuickAddKind.WORKOUT
        TabId.HABITS -> QuickAddKind.HABIT
        TabId.FINANCE -> QuickAddKind.FINANCE
        TabId.NOTES -> QuickAddKind.NOTE
    }
    var selectedKind by remember(activeTab, initialKindOverride) { mutableStateOf(initialKind) }

    // Shared form fields
    var title by remember { mutableStateOf("") }
    var secondaryText by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }

    // Task state
    var taskCategory by remember(activeTab) {
        mutableStateOf(TaskCategory.WORK)
    }
    var taskPriority by remember { mutableStateOf(TaskPriority.MEDIUM) }
    var reminderTime by remember { mutableStateOf<String?>(null) }

    // Schedule state
    val defaultScheduleDuration = stringResource(R.string.qa_schedule_duration_default)
    var scheduleTime by remember { mutableStateOf("14:00") }
    var scheduleDuration by remember(defaultScheduleDuration) { mutableStateOf(defaultScheduleDuration) }

    // Event state
    var eventCategory by remember { mutableStateOf(EventCategory.WORK) }

    // Grocery state & 1-tap instant staple feedback
    var groceryList by remember(activeGroceryList) { mutableStateOf(activeGroceryList) }
    var groceryCategory by remember { mutableStateOf(GroceryCategory.MARKET) }
    var instantAddedLabel by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(instantAddedLabel) {
        if (instantAddedLabel != null) {
            delay(1800L)
            instantAddedLabel = null
        }
    }

    // Self-care state
    var routinePeriod by remember { mutableStateOf(RoutinePeriod.MORNING) }
    var routineTag by remember { mutableStateOf(RoutineTag.SERUM) }

    // Workout state
    var workoutType by remember { mutableStateOf(WorkoutType.KUVVET) }
    var workoutDuration by remember { mutableStateOf("40") }

    // Finance state
    var financeMode by remember { mutableIntStateOf(0) } // 0 = Expense, 1 = Income, 2 = Bill
    var expenseCategory by remember { mutableStateOf(ExpenseCategory.MARKET) }
    var incomeCategory by remember { mutableStateOf(IncomeCategory.MAAS) }
    var billDueDay by remember { mutableStateOf("15") }

    val todayChoices = remember(enabledTabs) {
        buildList {
            add(QuickAddKind.TASK)
            if (TabId.CALENDAR in enabledTabs) add(QuickAddKind.EVENT)
            add(QuickAddKind.SCHEDULE)
            if (TabId.HABITS in enabledTabs) add(QuickAddKind.HABIT)
            add(QuickAddKind.TRACKER)
            if (TabId.GROCERIES in enabledTabs) add(QuickAddKind.GROCERY)
            if (TabId.FITNESS in enabledTabs) add(QuickAddKind.WORKOUT)
            if (TabId.SELFCARE in enabledTabs) add(QuickAddKind.SELFCARE)
            if (TabId.FINANCE in enabledTabs) add(QuickAddKind.FINANCE)
            if (TabId.NOTES in enabledTabs) add(QuickAddKind.NOTE)
        }
    }

    val accent = when (selectedKind) {
        QuickAddKind.TASK -> if (taskCategory == TaskCategory.WORK) colors.accentWork else colors.accentPrivate
        QuickAddKind.SCHEDULE -> colors.accentWater
        QuickAddKind.TRACKER -> colors.accentWork
        QuickAddKind.EVENT -> colors.accentWater
        QuickAddKind.GROCERY -> colors.accentWork
        QuickAddKind.SELFCARE -> colors.accentSelfCare
        QuickAddKind.WORKOUT -> colors.accentFitness
        QuickAddKind.HABIT -> colors.accentWork
        QuickAddKind.FINANCE -> if (financeMode == 1) colors.accentWork else colors.accentPrivate
        QuickAddKind.NOTE -> colors.accentSelfCare
    }

    fun submit() {
        when (selectedKind) {
            QuickAddKind.TASK -> {
                if (title.isBlank()) return
                viewModel.addTask(title, taskCategory, taskPriority, selectedDateIso, reminderTime)
            }
            QuickAddKind.SCHEDULE -> {
                if (title.isBlank()) return
                viewModel.addSchedule(
                    scheduleTime.ifBlank { "14:00" },
                    title,
                    scheduleDuration.ifBlank { defaultScheduleDuration }
                )
            }
            QuickAddKind.TRACKER -> {
                if (title.isBlank()) return
                viewModel.addTrackerCheck(title)
            }
            QuickAddKind.EVENT -> {
                if (title.isBlank()) return
                val targetIso = if (activeTab == TabId.CALENDAR) calendarDateIso else selectedDateIso
                viewModel.addEvent(targetIso, title, eventCategory, reminderTime)
            }
            QuickAddKind.GROCERY -> {
                if (title.isBlank()) return
                viewModel.addGrocery(groceryList, title, groceryCategory)
            }
            QuickAddKind.SELFCARE -> {
                if (title.isBlank()) return
                viewModel.addRoutineStep(routinePeriod, title, routineTag, secondaryText.ifBlank { null })
            }
            QuickAddKind.WORKOUT -> {
                if (title.isBlank()) return
                viewModel.addWorkout(title, workoutType, workoutDuration.toIntOrNull() ?: 40)
            }
            QuickAddKind.HABIT -> {
                if (title.isBlank()) return
                viewModel.addHabit(title, reminderTime)
            }
            QuickAddKind.FINANCE -> {
                val amt = CurrencyUtils.parseInput(amountText, appLocale) ?: return
                if (title.isBlank() || amt <= 0.0) return
                val todayIso = DateUtils.getTodayIso()
                val targetDate = if (todayIso.startsWith(financeMonthKey)) todayIso else "$financeMonthKey-01"
                when (financeMode) {
                    0 -> viewModel.addExpense(title, amt, expenseCategory, targetDate)
                    1 -> viewModel.addIncome(title, amt, incomeCategory, targetDate)
                    else -> viewModel.addBill(title, amt, billDueDay.toIntOrNull() ?: 15)
                }
            }
            QuickAddKind.NOTE -> {
                val id = viewModel.createNote()
                if (title.isNotBlank() || secondaryText.isNotBlank()) {
                    viewModel.updateNote(
                        id,
                        title = title.ifBlank { context.getString(R.string.notes_untitled) },
                        content = secondaryText
                    )
                }
                onNoteCreated(id)
            }
        }
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        scrimColor = Color.Black.copy(alpha = 0.44f),
        containerColor = colors.sheetSurface,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = colors.inkMuted.copy(alpha = 0.35f))
        }
    ) {
        val kindLabel = stringResource(selectedKind.labelRes)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = when {
                                initialKindOverride != null -> stringResource(R.string.qa_header_override, kindLabel)
                                activeTab == TabId.TODAY -> stringResource(R.string.qa_header_today)
                                else -> stringResource(R.string.qa_header_default, kindLabel)
                            },
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.inkPrimary
                        )
                        Text(
                            text = when (selectedKind) {
                                QuickAddKind.EVENT -> DateUtils.formatLongDate(
                                    if (activeTab == TabId.CALENDAR) calendarDateIso else selectedDateIso,
                                    appLocale
                                )
                                QuickAddKind.TASK -> DateUtils.formatLongDate(selectedDateIso, appLocale)
                                else -> stringResource(R.string.qa_sub_default)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkMuted
                        )
                    }
                }

                if (activeTab == TabId.TODAY) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        todayChoices.forEach { kind ->
                            ZenPillButton(
                                label = stringResource(kind.labelRes),
                                selected = selectedKind == kind,
                                onClick = {
                                    selectedKind = kind
                                    title = ""
                                    secondaryText = ""
                                    amountText = ""
                                    reminderTime = null
                                    instantAddedLabel = null
                                },
                                activeColor = accent,
                                activeTextColor = Color.White,
                                modifier = Modifier.testTag("quick_add_kind_${kind.name.lowercase()}")
                            )
                        }
                    }
                }

                when (selectedKind) {
                    QuickAddKind.TASK -> {
                        val taskPresets = listOf(
                            stringResource(R.string.preset_task_1),
                            stringResource(R.string.preset_task_2),
                            stringResource(R.string.preset_task_3)
                        )
                        ZenTextInput(
                            value = title,
                            onValueChange = { title = it },
                            placeholder = stringResource(R.string.qa_task_placeholder),
                            onDone = ::submit,
                            modifier = Modifier.fillMaxWidth().testTag("quick_add_title_input")
                        )
                        QuickPickChipsRow(
                            label = stringResource(R.string.qa_quick_picks_label),
                            options = taskPresets,
                            selectedValue = title,
                            accent = accent,
                            onSelect = { title = it }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ZenPillButton(
                                label = stringResource(R.string.task_cat_work),
                                selected = taskCategory == TaskCategory.WORK,
                                onClick = { taskCategory = TaskCategory.WORK },
                                activeColor = colors.accentWork,
                                activeTextColor = Color.White
                            )
                            ZenPillButton(
                                label = stringResource(R.string.task_cat_private),
                                selected = taskCategory == TaskCategory.PRIVATE,
                                onClick = { taskCategory = TaskCategory.PRIVATE },
                                activeColor = colors.accentPrivate,
                                activeTextColor = Color.White
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TaskPriority.entries.forEach { prio ->
                                ZenPillButton(
                                    label = stringResource(prio.labelRes),
                                    selected = taskPriority == prio,
                                    onClick = { taskPriority = prio },
                                    activeColor = accent,
                                    activeTextColor = Color.White
                                )
                            }
                        }
                        ReminderTimePickerRow(
                            selectedTime = reminderTime,
                            accentColor = accent,
                            onSelectTime = { reminderTime = it }
                        )
                    }

                    QuickAddKind.SCHEDULE -> {
                        val schedPresets = listOf(
                            stringResource(R.string.preset_sched_1),
                            stringResource(R.string.preset_sched_2),
                            stringResource(R.string.preset_sched_3),
                            stringResource(R.string.preset_sched_4)
                        )
                        ZenTextInput(
                            value = title,
                            onValueChange = { title = it },
                            placeholder = stringResource(R.string.qa_schedule_placeholder),
                            onDone = ::submit,
                            modifier = Modifier.fillMaxWidth().testTag("quick_add_title_input")
                        )
                        QuickPickChipsRow(
                            label = stringResource(R.string.qa_quick_picks_label),
                            options = schedPresets,
                            selectedValue = title,
                            accent = accent,
                            onSelect = { title = it }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ZenTextInput(
                                value = scheduleTime,
                                onValueChange = { scheduleTime = it },
                                placeholder = stringResource(R.string.qa_schedule_time_placeholder),
                                modifier = Modifier.weight(1f)
                            )
                            ZenTextInput(
                                value = scheduleDuration,
                                onValueChange = { scheduleDuration = it },
                                placeholder = stringResource(R.string.qa_schedule_duration_placeholder),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("09:00", "11:00", "14:00", "16:00", "20:00").forEach { t ->
                                ZenPillButton(
                                    label = t,
                                    selected = scheduleTime == t,
                                    onClick = { scheduleTime = t },
                                    activeColor = accent,
                                    activeTextColor = Color.White
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(25, 45, 60, 90).forEach { mins ->
                                val lbl = stringResource(R.string.qa_duration_unit_format, mins)
                                ZenPillButton(
                                    label = lbl,
                                    selected = scheduleDuration == lbl,
                                    onClick = { scheduleDuration = lbl },
                                    activeColor = accent,
                                    activeTextColor = Color.White
                                )
                            }
                        }
                    }

                    QuickAddKind.TRACKER -> {
                        val trackerPresets = listOf(
                            stringResource(R.string.preset_tracker_1),
                            stringResource(R.string.preset_tracker_2),
                            stringResource(R.string.preset_tracker_3),
                            stringResource(R.string.preset_tracker_4)
                        )
                        ZenTextInput(
                            value = title,
                            onValueChange = { title = it },
                            placeholder = stringResource(R.string.qa_tracker_placeholder),
                            onDone = ::submit,
                            modifier = Modifier.fillMaxWidth().testTag("quick_add_title_input")
                        )
                        QuickPickChipsRow(
                            label = stringResource(R.string.qa_quick_picks_label),
                            options = trackerPresets,
                            selectedValue = title,
                            accent = accent,
                            onSelect = { title = it }
                        )
                    }

                    QuickAddKind.EVENT -> {
                        val eventPresets = listOf(
                            stringResource(R.string.preset_event_1),
                            stringResource(R.string.preset_event_2),
                            stringResource(R.string.preset_event_3),
                            stringResource(R.string.preset_event_4)
                        )
                        ZenTextInput(
                            value = title,
                            onValueChange = { title = it },
                            placeholder = stringResource(R.string.qa_event_placeholder),
                            onDone = ::submit,
                            modifier = Modifier.fillMaxWidth().testTag("quick_add_title_input")
                        )
                        QuickPickChipsRow(
                            label = stringResource(R.string.qa_quick_picks_label),
                            options = eventPresets,
                            selectedValue = title,
                            accent = accent,
                            onSelect = { title = it }
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EventCategory.entries.forEach { cat ->
                                ZenPillButton(
                                    label = stringResource(cat.labelRes),
                                    selected = eventCategory == cat,
                                    onClick = { eventCategory = cat },
                                    activeColor = accent,
                                    activeTextColor = Color.White
                                )
                            }
                        }
                        ReminderTimePickerRow(
                            selectedTime = reminderTime,
                            accentColor = accent,
                            onSelectTime = { reminderTime = it }
                        )
                    }

                    QuickAddKind.GROCERY -> {
                        val staplePresets = listOf(
                            stringResource(R.string.preset_groc_1),
                            stringResource(R.string.preset_groc_2),
                            stringResource(R.string.preset_groc_3),
                            stringResource(R.string.preset_groc_4),
                            stringResource(R.string.preset_groc_5),
                            stringResource(R.string.preset_groc_6),
                            stringResource(R.string.preset_groc_7)
                        )
                        ZenTextInput(
                            value = title,
                            onValueChange = { title = it },
                            placeholder = stringResource(R.string.qa_grocery_placeholder),
                            onDone = ::submit,
                            modifier = Modifier.fillMaxWidth().testTag("quick_add_title_input")
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.qa_staples_instant_label),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.inkMuted
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                staplePresets.forEach { staple ->
                                    ZenPillButton(
                                        label = "+ $staple",
                                        selected = false,
                                        onClick = {
                                            viewModel.addGrocery(groceryList, staple, groceryCategory)
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            instantAddedLabel = staple
                                        },
                                        activeColor = accent,
                                        activeTextColor = Color.White
                                    )
                                }
                            }
                            AnimatedVisibility(visible = instantAddedLabel != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.pastelSage
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = colors.accentWork,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.qa_instant_added,
                                                instantAddedLabel.orEmpty()
                                            ),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = colors.accentWork
                                        )
                                    }
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GroceryListId.entries.forEach { list ->
                                ZenPillButton(
                                    label = stringResource(list.labelRes),
                                    selected = groceryList == list,
                                    onClick = { groceryList = list },
                                    activeColor = colors.accentWork,
                                    activeTextColor = Color.White
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GroceryCategory.entries.forEach { cat ->
                                ZenPillButton(
                                    label = stringResource(cat.labelRes),
                                    selected = groceryCategory == cat,
                                    onClick = { groceryCategory = cat },
                                    activeColor = accent,
                                    activeTextColor = Color.White
                                )
                            }
                        }
                    }

                    QuickAddKind.SELFCARE -> {
                        val carePresets = listOf(
                            stringResource(R.string.preset_care_1),
                            stringResource(R.string.preset_care_2),
                            stringResource(R.string.preset_care_3),
                            stringResource(R.string.preset_care_4)
                        )
                        ZenTextInput(
                            value = title,
                            onValueChange = { title = it },
                            placeholder = stringResource(R.string.qa_selfcare_placeholder),
                            modifier = Modifier.fillMaxWidth().testTag("quick_add_title_input")
                        )
                        QuickPickChipsRow(
                            label = stringResource(R.string.qa_quick_picks_label),
                            options = carePresets,
                            selectedValue = title,
                            accent = accent,
                            onSelect = { title = it }
                        )
                        ZenTextInput(
                            value = secondaryText,
                            onValueChange = { secondaryText = it },
                            placeholder = stringResource(R.string.qa_selfcare_note_placeholder),
                            onDone = ::submit,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RoutinePeriod.entries.forEach { p ->
                                ZenPillButton(
                                    label = stringResource(p.labelRes),
                                    selected = routinePeriod == p,
                                    onClick = { routinePeriod = p },
                                    activeColor = colors.accentSelfCare,
                                    activeTextColor = Color.White
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RoutineTag.entries.forEach { tag ->
                                ZenPillButton(
                                    label = stringResource(tag.labelRes),
                                    selected = routineTag == tag,
                                    onClick = { routineTag = tag },
                                    activeColor = accent,
                                    activeTextColor = Color.White
                                )
                            }
                        }
                    }

                    QuickAddKind.WORKOUT -> {
                        val workoutPresets = listOf(
                            stringResource(R.string.preset_workout_1),
                            stringResource(R.string.preset_workout_2),
                            stringResource(R.string.preset_workout_3),
                            stringResource(R.string.preset_workout_4),
                            stringResource(R.string.preset_workout_5)
                        )
                        ZenTextInput(
                            value = title,
                            onValueChange = { title = it },
                            placeholder = stringResource(R.string.qa_workout_placeholder),
                            modifier = Modifier.fillMaxWidth().testTag("quick_add_title_input")
                        )
                        QuickPickChipsRow(
                            label = stringResource(R.string.qa_quick_picks_label),
                            options = workoutPresets,
                            selectedValue = title,
                            accent = accent,
                            onSelect = { title = it }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            ZenTextInput(
                                value = workoutDuration,
                                onValueChange = { workoutDuration = it.filter { c -> c.isDigit() } },
                                placeholder = stringResource(R.string.qa_workout_duration_placeholder),
                                keyboardType = KeyboardType.Number,
                                onDone = ::submit,
                                modifier = Modifier.width(104.dp)
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                WorkoutType.entries.forEach { wt ->
                                    ZenPillButton(
                                        label = stringResource(wt.labelRes),
                                        selected = workoutType == wt,
                                        onClick = { workoutType = wt },
                                        activeColor = colors.accentFitness,
                                        activeTextColor = Color.White
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(20, 30, 45, 60, 75).forEach { mins ->
                                ZenPillButton(
                                    label = stringResource(R.string.qa_duration_unit_format, mins),
                                    selected = workoutDuration == mins.toString(),
                                    onClick = { workoutDuration = mins.toString() },
                                    activeColor = accent,
                                    activeTextColor = Color.White
                                )
                            }
                        }
                    }

                    QuickAddKind.HABIT -> {
                        val habitPresets = listOf(
                            stringResource(R.string.preset_habit_1),
                            stringResource(R.string.preset_habit_2),
                            stringResource(R.string.preset_habit_3),
                            stringResource(R.string.preset_habit_4)
                        )
                        ZenTextInput(
                            value = title,
                            onValueChange = { title = it },
                            placeholder = stringResource(R.string.qa_habit_placeholder),
                            onDone = ::submit,
                            modifier = Modifier.fillMaxWidth().testTag("quick_add_title_input")
                        )
                        QuickPickChipsRow(
                            label = stringResource(R.string.qa_quick_picks_label),
                            options = habitPresets,
                            selectedValue = title,
                            accent = accent,
                            onSelect = { title = it }
                        )
                        ReminderTimePickerRow(
                            selectedTime = reminderTime,
                            accentColor = colors.accentFitness,
                            onSelectTime = { reminderTime = it }
                        )
                    }

                    QuickAddKind.FINANCE -> {
                        val modeLabels = listOf(
                            stringResource(R.string.qa_fin_mode_expense),
                            stringResource(R.string.qa_fin_mode_income),
                            stringResource(R.string.qa_fin_mode_bill)
                        )
                        val billPresets = listOf(
                            stringResource(R.string.preset_bill_1),
                            stringResource(R.string.preset_bill_2),
                            stringResource(R.string.preset_bill_3),
                            stringResource(R.string.preset_bill_4)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            modeLabels.forEachIndexed { idx, lbl ->
                                ZenPillButton(
                                    label = lbl,
                                    selected = financeMode == idx,
                                    onClick = { financeMode = idx },
                                    activeColor = if (idx == 1) colors.accentWork else colors.accentPrivate,
                                    activeTextColor = Color.White
                                )
                            }
                        }
                        ZenTextInput(
                            value = title,
                            onValueChange = { title = it },
                            placeholder = stringResource(
                                when (financeMode) {
                                    0 -> R.string.qa_fin_exp_placeholder
                                    1 -> R.string.qa_fin_inc_placeholder
                                    else -> R.string.qa_fin_bill_placeholder
                                }
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("quick_add_title_input")
                        )
                        if (financeMode == 2) {
                            QuickPickChipsRow(
                                label = stringResource(R.string.qa_quick_picks_label),
                                options = billPresets,
                                selectedValue = title,
                                accent = accent,
                                onSelect = { title = it }
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ZenTextInput(
                                value = amountText,
                                onValueChange = { amountText = it },
                                placeholder = stringResource(R.string.qa_amount_placeholder, appCurrency.symbol),
                                keyboardType = KeyboardType.Decimal,
                                onDone = ::submit,
                                modifier = Modifier.weight(1f)
                            )
                            if (financeMode == 2) {
                                ZenTextInput(
                                    value = billDueDay,
                                    onValueChange = { billDueDay = it.filter { c -> c.isDigit() } },
                                    placeholder = stringResource(R.string.qa_bill_due_day_placeholder),
                                    keyboardType = KeyboardType.Number,
                                    modifier = Modifier.width(110.dp)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CurrencyUtils.quickAmountPresets(appCurrency).forEach { presetAmt ->
                                val inputStr = CurrencyUtils.formatInput(presetAmt.toDouble(), appLocale)
                                ZenPillButton(
                                    label = "${appCurrency.symbol}$presetAmt",
                                    selected = amountText == inputStr,
                                    onClick = { amountText = inputStr },
                                    activeColor = accent,
                                    activeTextColor = Color.White
                                )
                            }
                        }
                        if (financeMode == 0) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ExpenseCategory.entries.forEach { cat ->
                                    ZenPillButton(
                                        label = stringResource(cat.labelRes),
                                        selected = expenseCategory == cat,
                                        onClick = { expenseCategory = cat },
                                        activeColor = accent,
                                        activeTextColor = Color.White
                                    )
                                }
                            }
                        } else if (financeMode == 1) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IncomeCategory.entries.forEach { cat ->
                                    ZenPillButton(
                                        label = stringResource(cat.labelRes),
                                        selected = incomeCategory == cat,
                                        onClick = { incomeCategory = cat },
                                        activeColor = colors.accentWork,
                                        activeTextColor = Color.White
                                    )
                                }
                            }
                        }
                    }

                    QuickAddKind.NOTE -> {
                        ZenTextInput(
                            value = title,
                            onValueChange = { title = it },
                            placeholder = stringResource(R.string.qa_note_placeholder),
                            modifier = Modifier.fillMaxWidth().testTag("quick_add_title_input")
                        )
                        ZenTextInput(
                            value = secondaryText,
                            onValueChange = { secondaryText = it },
                            placeholder = stringResource(R.string.qa_note_body_placeholder),
                            singleLine = false,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = colors.border.copy(alpha = 0.65f))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Button(
                    onClick = ::submit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("quick_add_save_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White)
                ) {
                    Text(
                        text = stringResource(R.string.action_add),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickPickChipsRow(
    label: String,
    options: List<String>,
    selectedValue: String,
    accent: Color,
    onSelect: (String) -> Unit
) {
    val colors = ZenTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = colors.inkMuted
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                ZenPillButton(
                    label = option,
                    selected = selectedValue == option,
                    onClick = { onSelect(option) },
                    activeColor = accent,
                    activeTextColor = Color.White
                )
            }
        }
    }
}
