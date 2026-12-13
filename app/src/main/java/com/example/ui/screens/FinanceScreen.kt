package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ReceiptLong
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.model.ExpenseCategory
import com.example.ui.components.*
import com.example.ui.theme.ZenTheme
import com.example.util.CurrencyUtils
import com.example.util.DateUtils
import com.example.viewmodel.PlannerUiState
import com.example.viewmodel.PlannerViewModel
import java.util.Calendar
import kotlin.math.roundToInt

@Composable
fun FinanceScreen(
    uiState: PlannerUiState,
    viewModel: PlannerViewModel,
    selectedMonthKey: String,
    onChangeMonthKey: (String) -> Unit,
    onLongPress: (LongPressItem) -> Unit,
    onDeletedWithUndo: (String) -> Unit,
    onQuickAdd: () -> Unit
) {
    val colors = ZenTheme.colors
    val haptic = LocalHapticFeedback.current
    val planner = uiState.planner

    var showTargetsDialog by remember { mutableStateOf(false) }

    fun shiftMonth(delta: Int) {
        val parts = selectedMonthKey.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
        val m = (parts.getOrNull(1)?.toIntOrNull() ?: (Calendar.getInstance().get(Calendar.MONTH) + 1)) - 1
        val cal = Calendar.getInstance().apply {
            set(y, m, 1)
            add(Calendar.MONTH, delta)
        }
        onChangeMonthKey(String.format("%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1))
    }

    val monthExpenses = planner.expenses.filter { it.date.startsWith(selectedMonthKey) }
    val monthIncomes = planner.incomes.filter { it.date.startsWith(selectedMonthKey) }
    val totalExp = monthExpenses.sumOf { it.amount }
    val totalInc = monthIncomes.sumOf { it.amount }
    val effectiveIncome = if (totalInc > 0.0) totalInc else planner.monthlyIncome
    val netBalance = effectiveIncome - totalExp
    val budgetPct = if (planner.monthlyBudget > 0.0) {
        ((totalExp / planner.monthlyBudget) * 100.0).roundToInt().coerceIn(0, 100)
    } else 0

    val monthParts = selectedMonthKey.split("-")
    val yearVal = monthParts.getOrNull(0)?.toIntOrNull() ?: 2026
    val monthVal = (monthParts.getOrNull(1)?.toIntOrNull() ?: 1) - 1

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("finance_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Swipeable Monthly Finance Hero
        item(key = "finance_hero") {
            SwipeDateContainer(
                targetState = selectedMonthKey,
                onSwipePrevious = { shiftMonth(-1) },
                onSwipeNext = { shiftMonth(1) }
            ) { activeKey ->
                val p = activeKey.split("-")
                val y = p.getOrNull(0)?.toIntOrNull() ?: yearVal
                val m = (p.getOrNull(1)?.toIntOrNull() ?: (monthVal + 1)) - 1

                ZenCard(accentGlow = colors.accentFinance, showDotGrid = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            shiftMonth(-1)
                        }) {
                            Icon(Icons.Filled.ChevronLeft, "Önceki ay", tint = colors.inkPrimary)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = DateUtils.formatMonthYearTitle(y, m),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.inkPrimary
                            )
                            Text(
                                text = "← Ay değiştirmek için kaydır →",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkMuted
                            )
                        }
                        IconButton(onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            shiftMonth(1)
                        }) {
                            Icon(Icons.Filled.ChevronRight, "Sonraki ay", tint = colors.inkPrimary)
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FinanceMetricTile(
                            label = "Gelir",
                            value = CurrencyUtils.formatTRY(effectiveIncome),
                            accent = colors.accentWork,
                            pastelBg = colors.pastelSage,
                            modifier = Modifier.weight(1f)
                        )
                        FinanceMetricTile(
                            label = "Gider",
                            value = CurrencyUtils.formatTRY(totalExp),
                            accent = colors.accentPrivate,
                            pastelBg = colors.pastelPeach,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Net Kalan", style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                            Text(
                                text = CurrencyUtils.formatTRY(netBalance),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (netBalance >= 0) colors.accentWork else colors.accentPrivate
                            )
                        }
                        ZenPillButton(
                            label = "Bütçe Hedefi",
                            selected = false,
                            onClick = { showTargetsDialog = true }
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Aylık Bütçe (${CurrencyUtils.formatTRY(planner.monthlyBudget)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkMuted
                        )
                        Text(
                            text = "%$budgetPct",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (budgetPct > 85) colors.accentPrivate else colors.accentFinance
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    ZenProgressBar(
                        percentage = budgetPct,
                        accentColor = if (budgetPct > 85) colors.accentPrivate else colors.accentFinance
                    )
                }
            }
        }

        // Category Breakdown Card (if expenses exist)
        if (monthExpenses.isNotEmpty()) {
            item(key = "finance_categories") {
                ZenCard(accentGlow = colors.accentFinance) {
                    SectionHeaderRow(
                        title = "Kategori Dağılımı",
                        badgeText = CurrencyUtils.formatTRY(totalExp),
                        accent = colors.accentFinance,
                        softAccent = colors.pastelSage
                    )
                    Spacer(Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ExpenseCategory.entries.forEach { cat ->
                            val sum = monthExpenses.filter { it.category == cat }.sumOf { it.amount }
                            if (sum > 0.0) {
                                val share = ((sum / totalExp) * 100.0).roundToInt()
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(cat.label, style = MaterialTheme.typography.bodySmall, color = colors.inkPrimary)
                                        Text(
                                            "${CurrencyUtils.formatTRY(sum)} (%$share)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.inkMuted
                                        )
                                    }
                                    ZenProgressBar(percentage = share, accentColor = colors.accentFinance, height = 6.dp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bills Card
        item(key = "finance_bills") {
            ZenCard(accentGlow = colors.accentFitness) {
                SectionHeaderRow(
                    title = "Sabit Faturalar",
                    badgeText = "${planner.bills.count { it.paid }}/${planner.bills.size}",
                    accent = colors.accentFitness,
                    softAccent = colors.pastelAmber
                )
                Spacer(Modifier.height(10.dp))
                if (planner.bills.isEmpty()) {
                    ZenEmptyState(
                        icon = Icons.Outlined.ReceiptLong,
                        title = "Kayıtlı fatura yok",
                        subtitle = "+ butonundan aylık sabit faturalarını ekle",
                        accentColor = colors.accentFitness
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        planner.bills.forEach { bill ->
                            ZenSwipeRow(
                                itemKey = "bill_${bill.id}",
                                isCompleted = bill.paid,
                                completeAccent = colors.accentWork,
                                onSwipeComplete = { viewModel.toggleBill(bill.id) },
                                onSwipeDelete = {
                                    viewModel.deleteBill(bill.id)
                                    onDeletedWithUndo("Fatura silindi")
                                },
                                onClick = { viewModel.toggleBill(bill.id) },
                                onLongClick = { onLongPress(LongPressItem.Bill(bill)) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(colors.surfaceSoft.copy(alpha = 0.85f))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ZenCheckbox(
                                        checked = bill.paid,
                                        accentColor = colors.accentWork,
                                        onClick = { viewModel.toggleBill(bill.id) },
                                        circular = true
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = bill.name,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                textDecoration = if (bill.paid) TextDecoration.LineThrough else TextDecoration.None
                                            ),
                                            color = if (bill.paid) colors.inkMuted else colors.inkPrimary
                                        )
                                        Text(
                                            text = "Her ayın ${bill.dueDay}. günü",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.inkMuted
                                        )
                                    }
                                    Text(
                                        text = CurrencyUtils.formatTRY(bill.amount),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (bill.paid) colors.inkMuted else colors.inkPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Expenses Card
        item(key = "finance_expenses") {
            ZenCard(accentGlow = colors.accentPrivate) {
                SectionHeaderRow(
                    title = "Harcamalar",
                    badgeText = "${monthExpenses.size}",
                    accent = colors.accentPrivate,
                    softAccent = colors.pastelPeach
                )
                Spacer(Modifier.height(10.dp))
                if (monthExpenses.isEmpty()) {
                    ZenEmptyState(
                        icon = Icons.Outlined.AccountBalanceWallet,
                        title = "Bu ay harcama kaydı yok",
                        subtitle = "+ butonundan gelir, gider veya fatura ekle",
                        accentColor = colors.accentPrivate,
                        actionLabel = "Kayıt Ekle",
                        onAction = onQuickAdd
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        monthExpenses.forEach { ex ->
                            ZenSwipeRow(
                                itemKey = "exp_${ex.id}",
                                onSwipeDelete = {
                                    viewModel.deleteExpense(ex.id)
                                    onDeletedWithUndo("Harcama silindi")
                                },
                                onLongClick = { onLongPress(LongPressItem.Expense(ex)) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(colors.surfaceSoft.copy(alpha = 0.85f))
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ex.title, style = MaterialTheme.typography.bodyMedium, color = colors.inkPrimary)
                                        Text(
                                            "${ex.category.label} • ${ex.date}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.inkMuted
                                        )
                                    }
                                    Text(
                                        text = "-${CurrencyUtils.formatTRY(ex.amount)}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = colors.accentPrivate
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Incomes Card
        if (monthIncomes.isNotEmpty()) {
            item(key = "finance_incomes") {
                ZenCard(accentGlow = colors.accentWork) {
                    SectionHeaderRow(
                        title = "Gelirler",
                        badgeText = "${monthIncomes.size}",
                        accent = colors.accentWork,
                        softAccent = colors.pastelSage
                    )
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        monthIncomes.forEach { inc ->
                            ZenSwipeRow(
                                itemKey = "inc_${inc.id}",
                                onSwipeDelete = {
                                    viewModel.deleteIncome(inc.id)
                                    onDeletedWithUndo("Gelir silindi")
                                },
                                onLongClick = { onLongPress(LongPressItem.Income(inc)) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(colors.surfaceSoft.copy(alpha = 0.85f))
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(inc.title, style = MaterialTheme.typography.bodyMedium, color = colors.inkPrimary)
                                        Text(
                                            "${inc.category.label} • ${inc.date}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.inkMuted
                                        )
                                    }
                                    Text(
                                        text = "+${CurrencyUtils.formatTRY(inc.amount)}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = colors.accentWork
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTargetsDialog) {
        var budgetText by remember(planner.monthlyBudget) { mutableStateOf(planner.monthlyBudget.toInt().toString()) }
        var incomeText by remember(planner.monthlyIncome) { mutableStateOf(planner.monthlyIncome.toInt().toString()) }
        AlertDialog(
            onDismissRequest = { showTargetsDialog = false },
            containerColor = colors.sheetSurface,
            shape = RoundedCornerShape(26.dp),
            title = { Text("Aylık Finans Hedefleri", color = colors.inkPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ZenTextInput(
                        value = incomeText,
                        onValueChange = { incomeText = it.filter { c -> c.isDigit() } },
                        placeholder = "Tahmini Aylık Gelir (₺)",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ZenTextInput(
                        value = budgetText,
                        onValueChange = { budgetText = it.filter { c -> c.isDigit() } },
                        placeholder = "Aylık Harcama Bütçesi (₺)",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.setFinanceTargets(
                            monthlyBudget = budgetText.toDoubleOrNull() ?: planner.monthlyBudget,
                            monthlyIncome = incomeText.toDoubleOrNull() ?: planner.monthlyIncome
                        )
                        showTargetsDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentFinance, contentColor = Color.White)
                ) {
                    Text("Kaydet")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTargetsDialog = false }) {
                    Text("Vazgeç", color = colors.inkMuted)
                }
            }
        )
    }
}

@Composable
private fun FinanceMetricTile(
    label: String,
    value: String,
    accent: Color,
    pastelBg: Color,
    modifier: Modifier = Modifier
) {
    val colors = ZenTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = pastelBg.copy(alpha = if (colors.isDark) 0.9f else 0.85f)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1
            )
        }
    }
}
