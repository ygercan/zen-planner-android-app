package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.example.ui.theme.ZenTheme
import com.example.util.DateUtils
import com.example.viewmodel.PlannerViewModel

enum class QuickAddKind(val label: String) {
    TASK("Görev"),
    SCHEDULE("Program"),
    TRACKER("Takipçi"),
    EVENT("Etkinlik"),
    GROCERY("Alışveriş"),
    SELFCARE("Bakım"),
    WORKOUT("Spor"),
    HABIT("Alışkanlık"),
    FINANCE("Finans"),
    NOTE("Not")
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
    initialKindOverride: QuickAddKind? = null
) {
    val colors = ZenTheme.colors
    val haptic = LocalHapticFeedback.current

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
        mutableStateOf(if (activeTab == TabId.WORK) TaskCategory.WORK else TaskCategory.WORK)
    }
    var taskPriority by remember { mutableStateOf(TaskPriority.MEDIUM) }
    var reminderTime by remember { mutableStateOf<String?>(null) }

    // Schedule state
    var scheduleTime by remember { mutableStateOf("14:00") }
    var scheduleDuration by remember { mutableStateOf("45 dk") }

    // Event state
    var eventCategory by remember { mutableStateOf(EventCategory.WORK) }

    // Grocery state
    var groceryList by remember(activeGroceryList) { mutableStateOf(activeGroceryList) }
    var groceryCategory by remember { mutableStateOf(GroceryCategory.MARKET) }

    // Self-care state
    var routinePeriod by remember { mutableStateOf(RoutinePeriod.MORNING) }
    var routineTag by remember { mutableStateOf(RoutineTag.SERUM) }

    // Workout state
    var workoutType by remember { mutableStateOf(WorkoutType.KUVVET) }
    var workoutDuration by remember { mutableStateOf("40") }

    // Finance state
    var financeMode by remember { mutableIntStateOf(0) } // 0 = Gider, 1 = Gelir, 2 = Fatura
    var expenseCategory by remember { mutableStateOf(ExpenseCategory.MARKET) }
    var incomeCategory by remember { mutableStateOf(IncomeCategory.MAAS) }
    var billDueDay by remember { mutableStateOf("15") }

    val todayChoices = listOf(
        QuickAddKind.TASK,
        QuickAddKind.SCHEDULE,
        QuickAddKind.TRACKER,
        QuickAddKind.EVENT,
        QuickAddKind.HABIT,
        QuickAddKind.FINANCE,
        QuickAddKind.NOTE
    )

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
                viewModel.addSchedule(scheduleTime.ifBlank { "14:00" }, title, scheduleDuration.ifBlank { "45 dk" })
            }
            QuickAddKind.TRACKER -> {
                if (title.isBlank()) return
                viewModel.addTrackerCheck(title)
            }
            QuickAddKind.EVENT -> {
                if (title.isBlank()) return
                val targetIso = if (activeTab == TabId.CALENDAR) calendarDateIso else selectedDateIso
                viewModel.addEvent(targetIso, title, eventCategory)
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
                val amt = amountText.replace(",", ".").toDoubleOrNull() ?: return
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
                    viewModel.updateNote(id, title = title.ifBlank { "Başlıksız Not" }, content = secondaryText)
                }
                onNoteCreated(id)
            }
        }
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onDismiss()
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = when {
                            initialKindOverride != null -> "Hızlı ${selectedKind.label} Ekle"
                            activeTab == TabId.TODAY -> "Hızlı Ekle"
                            else -> "Yeni ${selectedKind.label}"
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.inkPrimary
                    )
                    Text(
                        text = when (selectedKind) {
                            QuickAddKind.EVENT -> DateUtils.formatTurkishLongDate(if (activeTab == TabId.CALENDAR) calendarDateIso else selectedDateIso)
                            QuickAddKind.TASK -> DateUtils.formatTurkishLongDate(selectedDateIso)
                            else -> "Bilgileri doldurup hemen ekle"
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
                            label = kind.label,
                            selected = selectedKind == kind,
                            onClick = {
                                selectedKind = kind
                                title = ""
                                secondaryText = ""
                                amountText = ""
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
                    ZenTextInput(
                        value = title,
                        onValueChange = { title = it },
                        placeholder = "Görev başlığı...",
                        onDone = ::submit,
                        modifier = Modifier.fillMaxWidth().testTag("quick_add_title_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ZenPillButton(
                            label = "İş",
                            selected = taskCategory == TaskCategory.WORK,
                            onClick = { taskCategory = TaskCategory.WORK },
                            activeColor = colors.accentWork,
                            activeTextColor = Color.White
                        )
                        ZenPillButton(
                            label = "Özel",
                            selected = taskCategory == TaskCategory.PRIVATE,
                            onClick = { taskCategory = TaskCategory.PRIVATE },
                            activeColor = colors.accentPrivate,
                            activeTextColor = Color.White
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TaskPriority.entries.forEach { prio ->
                            ZenPillButton(
                                label = prio.label,
                                selected = taskPriority == prio,
                                onClick = { taskPriority = prio }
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
                    ZenTextInput(
                        value = title,
                        onValueChange = { title = it },
                        placeholder = "Program bloğu (örn. Derin Çalışma)...",
                        onDone = ::submit,
                        modifier = Modifier.fillMaxWidth().testTag("quick_add_title_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ZenTextInput(
                            value = scheduleTime,
                            onValueChange = { scheduleTime = it },
                            placeholder = "Saat (14:00)",
                            modifier = Modifier.weight(1f)
                        )
                        ZenTextInput(
                            value = scheduleDuration,
                            onValueChange = { scheduleDuration = it },
                            placeholder = "Süre (45 dk)",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                QuickAddKind.TRACKER -> {
                    ZenTextInput(
                        value = title,
                        onValueChange = { title = it },
                        placeholder = "Günlük takipçi (örn. Vitamin al)...",
                        onDone = ::submit,
                        modifier = Modifier.fillMaxWidth().testTag("quick_add_title_input")
                    )
                }

                QuickAddKind.EVENT -> {
                    ZenTextInput(
                        value = title,
                        onValueChange = { title = it },
                        placeholder = "Etkinlik başlığı...",
                        onDone = ::submit,
                        modifier = Modifier.fillMaxWidth().testTag("quick_add_title_input")
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EventCategory.entries.forEach { cat ->
                            ZenPillButton(
                                label = cat.label,
                                selected = eventCategory == cat,
                                onClick = { eventCategory = cat },
                                activeColor = accent,
                                activeTextColor = Color.White
                            )
                        }
                    }
                }

                QuickAddKind.GROCERY -> {
                    ZenTextInput(
                        value = title,
                        onValueChange = { title = it },
                        placeholder = "Ürün adı (örn. Avokado, Yulaf sütü)...",
                        onDone = ::submit,
                        modifier = Modifier.fillMaxWidth().testTag("quick_add_title_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GroceryListId.entries.forEach { list ->
                            ZenPillButton(
                                label = list.label,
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
                                label = cat.label,
                                selected = groceryCategory == cat,
                                onClick = { groceryCategory = cat }
                            )
                        }
                    }
                }

                QuickAddKind.SELFCARE -> {
                    ZenTextInput(
                        value = title,
                        onValueChange = { title = it },
                        placeholder = "Bakım adımı (örn. Hyaluronik Serum)...",
                        modifier = Modifier.fillMaxWidth().testTag("quick_add_title_input")
                    )
                    ZenTextInput(
                        value = secondaryText,
                        onValueChange = { secondaryText = it },
                        placeholder = "Ürün veya uygulama notu (opsiyonel)",
                        onDone = ::submit,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RoutinePeriod.entries.forEach { p ->
                            ZenPillButton(
                                label = p.label,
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
                                label = tag.label,
                                selected = routineTag == tag,
                                onClick = { routineTag = tag }
                            )
                        }
                    }
                }

                QuickAddKind.WORKOUT -> {
                    ZenTextInput(
                        value = title,
                        onValueChange = { title = it },
                        placeholder = "Antrenman (örn. Pilates, Koşu)...",
                        modifier = Modifier.fillMaxWidth().testTag("quick_add_title_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        ZenTextInput(
                            value = workoutDuration,
                            onValueChange = { workoutDuration = it.filter { c -> c.isDigit() } },
                            placeholder = "Süre (dk)",
                            keyboardType = KeyboardType.Number,
                            onDone = ::submit,
                            modifier = Modifier.width(120.dp)
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WorkoutType.entries.forEach { wt ->
                                ZenPillButton(
                                    label = wt.label,
                                    selected = workoutType == wt,
                                    onClick = { workoutType = wt },
                                    activeColor = colors.accentFitness,
                                    activeTextColor = Color.White
                                )
                            }
                        }
                    }
                }

                QuickAddKind.HABIT -> {
                    ZenTextInput(
                        value = title,
                        onValueChange = { title = it },
                        placeholder = "Alışkanlık adı (örn. 15 dk kitap oku)...",
                        onDone = ::submit,
                        modifier = Modifier.fillMaxWidth().testTag("quick_add_title_input")
                    )
                    ReminderTimePickerRow(
                        selectedTime = reminderTime,
                        accentColor = colors.accentFitness,
                        onSelectTime = { reminderTime = it }
                    )
                }

                QuickAddKind.FINANCE -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Gider", "Gelir", "Fatura").forEachIndexed { idx, lbl ->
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
                        placeholder = when (financeMode) {
                            0 -> "Harcama açıklaması..."
                            1 -> "Gelir kaynağı..."
                            else -> "Fatura adı (örn. Elektrik)..."
                        },
                        modifier = Modifier.fillMaxWidth().testTag("quick_add_title_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ZenTextInput(
                            value = amountText,
                            onValueChange = { amountText = it },
                            placeholder = "Tutar (₺)",
                            keyboardType = KeyboardType.Decimal,
                            onDone = ::submit,
                            modifier = Modifier.weight(1f)
                        )
                        if (financeMode == 2) {
                            ZenTextInput(
                                value = billDueDay,
                                onValueChange = { billDueDay = it.filter { c -> c.isDigit() } },
                                placeholder = "Ayın günü",
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.width(110.dp)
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
                                    label = cat.label,
                                    selected = expenseCategory == cat,
                                    onClick = { expenseCategory = cat }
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
                                    label = cat.label,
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
                        placeholder = "Not başlığı...",
                        modifier = Modifier.fillMaxWidth().testTag("quick_add_title_input")
                    )
                    ZenTextInput(
                        value = secondaryText,
                        onValueChange = { secondaryText = it },
                        placeholder = "Hızlı bir fikir yaz...",
                        singleLine = false,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 84.dp)
                    )
                }
            }

            Button(
                onClick = ::submit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("quick_add_save_button"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White)
            ) {
                Text(
                    text = "Ekle",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}
