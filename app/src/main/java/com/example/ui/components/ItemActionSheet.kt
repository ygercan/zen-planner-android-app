package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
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

sealed interface LongPressItem {
    data class TaskItem(val task: Task) : LongPressItem
    data class ScheduleItem(val block: ScheduleBlock) : LongPressItem
    data class TrackerItem(val tracker: TrackerCheck) : LongPressItem
    data class EventItem(val event: CalendarEvent) : LongPressItem
    data class Grocery(val item: GroceryItem) : LongPressItem
    data class Routine(val step: RoutineStep) : LongPressItem
    data class Workout(val entry: WorkoutEntry) : LongPressItem
    data class Habit(val habit: HabitItem) : LongPressItem
    data class Bill(val bill: BillItem) : LongPressItem
    data class Income(val income: IncomeItem) : LongPressItem
    data class Expense(val expense: ExpenseItem) : LongPressItem
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemActionSheet(
    item: LongPressItem,
    viewModel: PlannerViewModel,
    onDeletedWithUndo: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ZenTheme.colors
    val context = LocalContext.current
    val appLocale = LocalAppLocale.current
    val appCurrency = LocalAppCurrency.current
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var primaryText by remember(item) {
        mutableStateOf(
            when (item) {
                is LongPressItem.TaskItem -> item.task.title
                is LongPressItem.ScheduleItem -> item.block.title
                is LongPressItem.TrackerItem -> item.tracker.label
                is LongPressItem.EventItem -> item.event.title
                is LongPressItem.Grocery -> item.item.name
                is LongPressItem.Routine -> item.step.name
                is LongPressItem.Workout -> item.entry.activity
                is LongPressItem.Habit -> item.habit.name
                is LongPressItem.Bill -> item.bill.name
                is LongPressItem.Income -> item.income.title
                is LongPressItem.Expense -> item.expense.title
            }
        )
    }

    var extraText by remember(item) {
        mutableStateOf(
            when (item) {
                is LongPressItem.ScheduleItem -> item.block.time
                is LongPressItem.Routine -> item.step.productNote.orEmpty()
                is LongPressItem.Workout -> item.entry.durationMin.toString()
                is LongPressItem.Bill -> item.bill.dueDay.toString()
                else -> ""
            }
        )
    }

    var amountText by remember(item, appLocale) {
        mutableStateOf(
            when (item) {
                is LongPressItem.Bill -> CurrencyUtils.formatInput(item.bill.amount, appLocale)
                is LongPressItem.Income -> CurrencyUtils.formatInput(item.income.amount, appLocale)
                is LongPressItem.Expense -> CurrencyUtils.formatInput(item.expense.amount, appLocale)
                else -> ""
            }
        )
    }

    var taskPriority by remember(item) {
        mutableStateOf((item as? LongPressItem.TaskItem)?.task?.priority ?: TaskPriority.MEDIUM)
    }
    var reminderTime by remember(item) {
        mutableStateOf(
            when (item) {
                is LongPressItem.TaskItem -> item.task.reminderTime
                is LongPressItem.Habit -> item.habit.reminderTime
                is LongPressItem.EventItem -> item.event.reminderTime
                else -> null
            }
        )
    }
    var eventCategory by remember(item) {
        mutableStateOf((item as? LongPressItem.EventItem)?.event?.category ?: EventCategory.WORK)
    }
    var groceryCategory by remember(item) {
        mutableStateOf((item as? LongPressItem.Grocery)?.item?.category ?: GroceryCategory.MARKET)
    }
    var routineTag by remember(item) {
        mutableStateOf((item as? LongPressItem.Routine)?.step?.tag ?: RoutineTag.SERUM)
    }
    var workoutType by remember(item) {
        mutableStateOf((item as? LongPressItem.Workout)?.entry?.type ?: WorkoutType.KUVVET)
    }
    var expenseCategory by remember(item) {
        mutableStateOf((item as? LongPressItem.Expense)?.expense?.category ?: ExpenseCategory.MARKET)
    }
    var incomeCategory by remember(item) {
        mutableStateOf((item as? LongPressItem.Income)?.income?.category ?: IncomeCategory.MAAS)
    }

    val sheetTitle = stringResource(
        when (item) {
            is LongPressItem.TaskItem -> R.string.ias_title_task
            is LongPressItem.ScheduleItem -> R.string.ias_title_schedule
            is LongPressItem.TrackerItem -> R.string.ias_title_tracker
            is LongPressItem.EventItem -> R.string.ias_title_event
            is LongPressItem.Grocery -> R.string.ias_title_grocery
            is LongPressItem.Routine -> R.string.ias_title_routine
            is LongPressItem.Workout -> R.string.ias_title_workout
            is LongPressItem.Habit -> R.string.ias_title_habit
            is LongPressItem.Bill -> R.string.ias_title_bill
            is LongPressItem.Income -> R.string.ias_title_income
            is LongPressItem.Expense -> R.string.ias_title_expense
        }
    )

    fun saveChanges() {
        when (item) {
            is LongPressItem.TaskItem -> viewModel.updateTask(
                id = item.task.id,
                title = primaryText,
                priority = taskPriority,
                reminderTime = reminderTime,
                clearReminder = reminderTime == null
            )
            is LongPressItem.ScheduleItem -> viewModel.updateSchedule(item.block.id, extraText.ifBlank { item.block.time }, primaryText)
            is LongPressItem.TrackerItem -> viewModel.updateTrackerCheck(item.tracker.id, primaryText)
            is LongPressItem.EventItem -> viewModel.updateEvent(
                id = item.event.id,
                title = primaryText,
                category = eventCategory,
                date = item.event.date,
                reminderTime = reminderTime,
                clearReminder = reminderTime == null
            )
            is LongPressItem.Grocery -> viewModel.updateGrocery(item.item.id, primaryText, groceryCategory)
            is LongPressItem.Routine -> viewModel.updateRoutineStep(item.step.id, primaryText, routineTag, extraText.ifBlank { null })
            is LongPressItem.Workout -> viewModel.updateWorkout(item.entry.id, primaryText, workoutType, extraText.toIntOrNull() ?: item.entry.durationMin)
            is LongPressItem.Habit -> viewModel.updateHabit(
                id = item.habit.id,
                name = primaryText,
                reminderTime = reminderTime,
                clearReminder = reminderTime == null
            )
            is LongPressItem.Bill -> {
                val amt = CurrencyUtils.parseInput(amountText, appLocale) ?: item.bill.amount
                viewModel.updateBill(item.bill.id, primaryText, amt, extraText.toIntOrNull() ?: item.bill.dueDay)
            }
            is LongPressItem.Income -> {
                val amt = CurrencyUtils.parseInput(amountText, appLocale) ?: item.income.amount
                viewModel.updateIncome(item.income.id, primaryText, amt, incomeCategory)
            }
            is LongPressItem.Expense -> {
                val amt = CurrencyUtils.parseInput(amountText, appLocale) ?: item.expense.amount
                viewModel.updateExpense(item.expense.id, primaryText, amt, expenseCategory)
            }
        }
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onDismiss()
    }

    fun deleteItem() {
        val label = when (item) {
            is LongPressItem.TaskItem -> { viewModel.deleteTask(item.task.id); context.getString(R.string.today_undo_task) }
            is LongPressItem.ScheduleItem -> { viewModel.deleteSchedule(item.block.id); context.getString(R.string.today_undo_schedule) }
            is LongPressItem.TrackerItem -> { viewModel.deleteTrackerCheck(item.tracker.id); context.getString(R.string.today_undo_tracker) }
            is LongPressItem.EventItem -> { viewModel.deleteEvent(item.event.id); context.getString(R.string.cal_undo_event) }
            is LongPressItem.Grocery -> { viewModel.deleteGrocery(item.item.id); context.getString(R.string.groc_undo_item) }
            is LongPressItem.Routine -> { viewModel.deleteRoutineStep(item.step.id); context.getString(R.string.selfcare_undo_step) }
            is LongPressItem.Workout -> { viewModel.deleteWorkout(item.entry.id); context.getString(R.string.fitness_undo_workout) }
            is LongPressItem.Habit -> { viewModel.deleteHabit(item.habit.id); context.getString(R.string.habits_undo_habit) }
            is LongPressItem.Bill -> { viewModel.deleteBill(item.bill.id); context.getString(R.string.fin_undo_bill) }
            is LongPressItem.Income -> { viewModel.deleteIncome(item.income.id); context.getString(R.string.fin_undo_income) }
            is LongPressItem.Expense -> { viewModel.deleteExpense(item.expense.id); context.getString(R.string.fin_undo_expense) }
        }
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onDismiss()
        onDeletedWithUndo(label)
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
                Text(
                    text = sheetTitle,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.inkPrimary
                )

                // Quick contextual actions for tasks
                if (item is LongPressItem.TaskItem) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ZenPillButton(
                            label = stringResource(
                                if (item.task.done) R.string.ias_mark_undone else R.string.ias_mark_done
                            ),
                            selected = true,
                            onClick = {
                                viewModel.toggleTask(item.task.id)
                                onDismiss()
                            },
                            activeColor = colors.accentWork,
                            activeTextColor = Color.White
                        )
                        if (item.task.carryover || item.task.dueDate != DateUtils.getTodayIso()) {
                            ZenPillButton(
                                label = stringResource(R.string.ias_move_today),
                                selected = false,
                                onClick = {
                                    viewModel.moveCarryoverToToday(item.task.id)
                                    onDismiss()
                                }
                            )
                        }
                    }
                }

                ZenTextInput(
                    value = primaryText,
                    onValueChange = { primaryText = it },
                    placeholder = stringResource(R.string.ias_title_placeholder),
                    onDone = ::saveChanges,
                    modifier = Modifier.fillMaxWidth().testTag("action_sheet_title_input")
                )

                when (item) {
                    is LongPressItem.TaskItem -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TaskPriority.entries.forEach { p ->
                                ZenPillButton(
                                    label = stringResource(p.labelRes),
                                    selected = taskPriority == p,
                                    onClick = { taskPriority = p }
                                )
                            }
                        }
                        ReminderTimePickerRow(
                            selectedTime = reminderTime,
                            accentColor = colors.accentWork,
                            onSelectTime = { reminderTime = it }
                        )
                    }
                    is LongPressItem.Habit -> {
                        ReminderTimePickerRow(
                            selectedTime = reminderTime,
                            accentColor = colors.accentFitness,
                            onSelectTime = { reminderTime = it }
                        )
                    }
                    is LongPressItem.ScheduleItem -> {
                        ZenTextInput(
                            value = extraText,
                            onValueChange = { extraText = it },
                            placeholder = stringResource(R.string.ias_time_placeholder),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    is LongPressItem.EventItem -> {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EventCategory.entries.forEach { c ->
                                ZenPillButton(
                                    label = stringResource(c.labelRes),
                                    selected = eventCategory == c,
                                    onClick = { eventCategory = c }
                                )
                            }
                        }
                        ReminderTimePickerRow(
                            selectedTime = reminderTime,
                            accentColor = colors.accentWater,
                            onSelectTime = { reminderTime = it }
                        )
                    }
                    is LongPressItem.Grocery -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GroceryCategory.entries.forEach { c ->
                                ZenPillButton(
                                    label = stringResource(c.labelRes),
                                    selected = groceryCategory == c,
                                    onClick = { groceryCategory = c }
                                )
                            }
                        }
                    }
                    is LongPressItem.Routine -> {
                        ZenTextInput(
                            value = extraText,
                            onValueChange = { extraText = it },
                            placeholder = stringResource(R.string.ias_note_placeholder),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RoutineTag.entries.forEach { t ->
                                ZenPillButton(
                                    label = stringResource(t.labelRes),
                                    selected = routineTag == t,
                                    onClick = { routineTag = t }
                                )
                            }
                        }
                    }
                    is LongPressItem.Workout -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            ZenTextInput(
                                value = extraText,
                                onValueChange = { extraText = it.filter { c -> c.isDigit() } },
                                placeholder = stringResource(R.string.ias_duration_placeholder),
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.width(120.dp)
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                WorkoutType.entries.forEach { wt ->
                                    ZenPillButton(
                                        label = stringResource(wt.labelRes),
                                        selected = workoutType == wt,
                                        onClick = { workoutType = wt }
                                    )
                                }
                            }
                        }
                    }
                    is LongPressItem.Bill -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ZenTextInput(
                                value = amountText,
                                onValueChange = { amountText = it },
                                placeholder = stringResource(R.string.qa_amount_placeholder, appCurrency.symbol),
                                keyboardType = KeyboardType.Decimal,
                                modifier = Modifier.weight(1f)
                            )
                            ZenTextInput(
                                value = extraText,
                                onValueChange = { extraText = it.filter { c -> c.isDigit() } },
                                placeholder = stringResource(R.string.ias_day_placeholder),
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.width(96.dp)
                            )
                        }
                    }
                    is LongPressItem.Income -> {
                        ZenTextInput(
                            value = amountText,
                            onValueChange = { amountText = it },
                            placeholder = stringResource(R.string.qa_amount_placeholder, appCurrency.symbol),
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IncomeCategory.entries.forEach { c ->
                                ZenPillButton(
                                    label = stringResource(c.labelRes),
                                    selected = incomeCategory == c,
                                    onClick = { incomeCategory = c }
                                )
                            }
                        }
                    }
                    is LongPressItem.Expense -> {
                        ZenTextInput(
                            value = amountText,
                            onValueChange = { amountText = it },
                            placeholder = stringResource(R.string.qa_amount_placeholder, appCurrency.symbol),
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ExpenseCategory.entries.forEach { c ->
                                ZenPillButton(
                                    label = stringResource(c.labelRes),
                                    selected = expenseCategory == c,
                                    onClick = { expenseCategory = c }
                                )
                            }
                        }
                    }
                    else -> {}
                }
            }

            HorizontalDivider(color = colors.border.copy(alpha = 0.65f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = ::deleteItem,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("action_sheet_delete_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.accentPrivate)
                ) {
                    Icon(Icons.Outlined.DeleteOutline, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_delete))
                }

                Button(
                    onClick = ::saveChanges,
                    modifier = Modifier
                        .weight(1.4f)
                        .height(52.dp)
                        .testTag("action_sheet_save_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.pillActiveBg,
                        contentColor = colors.pillActiveText
                    )
                ) {
                    Text(stringResource(R.string.action_save), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
