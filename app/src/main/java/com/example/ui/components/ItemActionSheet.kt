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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.notifications.ReminderTargetType
import com.example.ui.theme.ZenTheme
import com.example.util.DateUtils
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
    val haptic = LocalHapticFeedback.current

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

    var amountText by remember(item) {
        mutableStateOf(
            when (item) {
                is LongPressItem.Bill -> item.bill.amount.toString()
                is LongPressItem.Income -> item.income.amount.toString()
                is LongPressItem.Expense -> item.expense.amount.toString()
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

    val sheetTitle = when (item) {
        is LongPressItem.TaskItem -> "Görevi Düzenle"
        is LongPressItem.ScheduleItem -> "Program Bloğu"
        is LongPressItem.TrackerItem -> "Takipçiyi Düzenle"
        is LongPressItem.EventItem -> "Etkinliği Düzenle"
        is LongPressItem.Grocery -> "Ürünü Düzenle"
        is LongPressItem.Routine -> "Bakım Adımı"
        is LongPressItem.Workout -> "Antrenmanı Düzenle"
        is LongPressItem.Habit -> "Alışkanlığı Düzenle"
        is LongPressItem.Bill -> "Faturayı Düzenle"
        is LongPressItem.Income -> "Geliri Düzenle"
        is LongPressItem.Expense -> "Gideri Düzenle"
    }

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
            is LongPressItem.EventItem -> viewModel.updateEvent(item.event.id, primaryText, eventCategory, item.event.date)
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
                val amt = amountText.replace(",", ".").toDoubleOrNull() ?: item.bill.amount
                viewModel.updateBill(item.bill.id, primaryText, amt, extraText.toIntOrNull() ?: item.bill.dueDay)
            }
            is LongPressItem.Income -> {
                val amt = amountText.replace(",", ".").toDoubleOrNull() ?: item.income.amount
                viewModel.updateIncome(item.income.id, primaryText, amt, incomeCategory)
            }
            is LongPressItem.Expense -> {
                val amt = amountText.replace(",", ".").toDoubleOrNull() ?: item.expense.amount
                viewModel.updateExpense(item.expense.id, primaryText, amt, expenseCategory)
            }
        }
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onDismiss()
    }

    fun deleteItem() {
        val label = when (item) {
            is LongPressItem.TaskItem -> { viewModel.deleteTask(item.task.id); "Görev silindi" }
            is LongPressItem.ScheduleItem -> { viewModel.deleteSchedule(item.block.id); "Program bloğu silindi" }
            is LongPressItem.TrackerItem -> { viewModel.deleteTrackerCheck(item.tracker.id); "Takipçi silindi" }
            is LongPressItem.EventItem -> { viewModel.deleteEvent(item.event.id); "Etkinlik silindi" }
            is LongPressItem.Grocery -> { viewModel.deleteGrocery(item.item.id); "Ürün silindi" }
            is LongPressItem.Routine -> { viewModel.deleteRoutineStep(item.step.id); "Bakım adımı silindi" }
            is LongPressItem.Workout -> { viewModel.deleteWorkout(item.entry.id); "Antrenman silindi" }
            is LongPressItem.Habit -> { viewModel.deleteHabit(item.habit.id); "Alışkanlık silindi" }
            is LongPressItem.Bill -> { viewModel.deleteBill(item.bill.id); "Fatura silindi" }
            is LongPressItem.Income -> { viewModel.deleteIncome(item.income.id); "Gelir silindi" }
            is LongPressItem.Expense -> { viewModel.deleteExpense(item.expense.id); "Gider silindi" }
        }
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onDismiss()
        onDeletedWithUndo(label)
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
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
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
                        label = if (item.task.done) "Tamamlanmadı Yap" else "Tamamla",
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
                            label = "Bugüne Taşı",
                            selected = false,
                            onClick = {
                                viewModel.moveCarryoverToToday(item.task.id)
                                onDismiss()
                            }
                        )
                    }
                    ZenPillButton(
                        label = "Bildirim Testi",
                        selected = false,
                        onClick = {
                            onDismiss()
                            viewModel.triggerReminderSimulation(ReminderTargetType.TASK, item.task.id)
                        }
                    )
                }
            }
            if (item is LongPressItem.Habit) {
                ZenPillButton(
                    label = "Hatırlatıcı Test Et",
                    selected = false,
                    onClick = {
                        onDismiss()
                        viewModel.triggerReminderSimulation(ReminderTargetType.HABIT, item.habit.id)
                    }
                )
            }

            ZenTextInput(
                value = primaryText,
                onValueChange = { primaryText = it },
                placeholder = "Başlık...",
                onDone = ::saveChanges,
                modifier = Modifier.fillMaxWidth().testTag("action_sheet_title_input")
            )

            when (item) {
                is LongPressItem.TaskItem -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TaskPriority.entries.forEach { p ->
                            ZenPillButton(
                                label = p.label,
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
                        placeholder = "Saat (örn. 10:30)",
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
                                label = c.label,
                                selected = eventCategory == c,
                                onClick = { eventCategory = c }
                            )
                        }
                    }
                }
                is LongPressItem.Grocery -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GroceryCategory.entries.forEach { c ->
                            ZenPillButton(
                                label = c.label,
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
                        placeholder = "Ürün notu (opsiyonel)",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RoutineTag.entries.forEach { t ->
                            ZenPillButton(
                                label = t.label,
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
                            placeholder = "Süre (dk)",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.width(110.dp)
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WorkoutType.entries.forEach { wt ->
                                ZenPillButton(
                                    label = wt.label,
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
                            placeholder = "Tutar (₺)",
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f)
                        )
                        ZenTextInput(
                            value = extraText,
                            onValueChange = { extraText = it.filter { c -> c.isDigit() } },
                            placeholder = "Gün",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.width(96.dp)
                        )
                    }
                }
                is LongPressItem.Income -> {
                    ZenTextInput(
                        value = amountText,
                        onValueChange = { amountText = it },
                        placeholder = "Tutar (₺)",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IncomeCategory.entries.forEach { c ->
                            ZenPillButton(
                                label = c.label,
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
                        placeholder = "Tutar (₺)",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExpenseCategory.entries.forEach { c ->
                            ZenPillButton(
                                label = c.label,
                                selected = expenseCategory == c,
                                onClick = { expenseCategory = c }
                            )
                        }
                    }
                }
                else -> {}
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = ::deleteItem,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("action_sheet_delete_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.accentPrivate)
                ) {
                    Icon(Icons.Outlined.DeleteOutline, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sil")
                }

                Button(
                    onClick = ::saveChanges,
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("action_sheet_save_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.pillActiveBg,
                        contentColor = colors.pillActiveText
                    )
                ) {
                    Text("Kaydet", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
