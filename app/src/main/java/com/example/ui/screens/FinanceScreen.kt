package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ExpenseCategory
import com.example.ui.components.*
import com.example.ui.theme.ZenTheme
import com.example.util.CurrencyUtils
import com.example.util.DateUtils
import com.example.util.LocalAppCurrency
import com.example.util.LocalAppLocale
import com.example.viewmodel.PlannerUiState
import com.example.viewmodel.PlannerViewModel
import java.util.Calendar
import java.util.Locale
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
    val appLocale = LocalAppLocale.current
    val appCurrency = LocalAppCurrency.current
    val haptic = LocalHapticFeedback.current
    val planner = uiState.planner

    var showTargetsEditor by remember { mutableStateOf(false) }

    val deletedBillMsg = stringResource(R.string.fin_undo_bill)
    val deletedExpenseMsg = stringResource(R.string.fin_undo_expense)
    val deletedIncomeMsg = stringResource(R.string.fin_undo_income)

    fun shiftMonth(delta: Int) {
        val parts = selectedMonthKey.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
        val m = (parts.getOrNull(1)?.toIntOrNull() ?: (Calendar.getInstance().get(Calendar.MONTH) + 1)) - 1
        val cal = Calendar.getInstance().apply {
            set(y, m, 1)
            add(Calendar.MONTH, delta)
        }
        onChangeMonthKey(String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1))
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
        // Swipeable Monthly Finance Hero with Inline Goals Editor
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FinanceMetricTile(
                            label = stringResource(R.string.today_income_label),
                            value = CurrencyUtils.format(effectiveIncome, appCurrency, appLocale),
                            accent = colors.accentWork,
                            pastelBg = colors.pastelSage,
                            modifier = Modifier.weight(1f)
                        )
                        FinanceMetricTile(
                            label = stringResource(R.string.today_expense_label),
                            value = CurrencyUtils.format(totalExp, appCurrency, appLocale),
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
                            Text(
                                text = stringResource(R.string.fin_net_balance),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkMuted
                            )
                            Text(
                                text = CurrencyUtils.format(netBalance, appCurrency, appLocale),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (netBalance >= 0) colors.accentWork else colors.accentPrivate
                            )
                        }
                        ZenPillButton(
                            label = stringResource(R.string.fin_budget_target_btn),
                            selected = showTargetsEditor,
                            onClick = { showTargetsEditor = !showTargetsEditor },
                            activeColor = colors.accentFinance,
                            activeTextColor = Color.White
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(
                                R.string.fin_monthly_budget,
                                CurrencyUtils.format(planner.monthlyBudget, appCurrency, appLocale)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkMuted
                        )
                        Text(
                            text = stringResource(R.string.today_pct_badge, budgetPct),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (budgetPct > 85) colors.accentPrivate else colors.accentFinance
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    ZenProgressBar(
                        percentage = budgetPct,
                        accentColor = if (budgetPct > 85) colors.accentPrivate else colors.accentFinance
                    )

                    // Inline Expandable Budget & Income Goals Editor (zero modal dialog)
                    AnimatedVisibility(visible = showTargetsEditor) {
                        var budgetText by remember(planner.monthlyBudget, appLocale) {
                            mutableStateOf(CurrencyUtils.formatInput(planner.monthlyBudget, appLocale))
                        }
                        var incomeText by remember(planner.monthlyIncome, appLocale) {
                            mutableStateOf(CurrencyUtils.formatInput(planner.monthlyIncome, appLocale))
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HorizontalDivider(color = colors.border.copy(alpha = 0.65f))
                            Text(
                                text = stringResource(R.string.fin_targets_title),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.inkPrimary
                            )
                            ZenTextInput(
                                value = incomeText,
                                onValueChange = { incomeText = it },
                                placeholder = stringResource(R.string.fin_targets_income_hint, appCurrency.symbol),
                                keyboardType = KeyboardType.Decimal,
                                modifier = Modifier.fillMaxWidth()
                            )
                            ZenTextInput(
                                value = budgetText,
                                onValueChange = { budgetText = it },
                                placeholder = stringResource(R.string.fin_targets_budget_hint, appCurrency.symbol),
                                keyboardType = KeyboardType.Decimal,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showTargetsEditor = false },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, colors.border)
                                ) {
                                    Text(stringResource(R.string.action_cancel), color = colors.inkMuted)
                                }
                                Button(
                                    onClick = {
                                        viewModel.setFinanceTargets(
                                            monthlyBudget = CurrencyUtils.parseInput(budgetText, appLocale) ?: planner.monthlyBudget,
                                            monthlyIncome = CurrencyUtils.parseInput(incomeText, appLocale) ?: planner.monthlyIncome
                                        )
                                        showTargetsEditor = false
                                    },
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .height(46.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accentFinance,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text(stringResource(R.string.action_save), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Category Breakdown Card (if expenses exist)
        if (monthExpenses.isNotEmpty()) {
            item(key = "finance_categories") {
                ZenCard(accentGlow = colors.accentFinance) {
                    SectionHeaderRow(
                        title = stringResource(R.string.fin_categories_title),
                        badgeText = CurrencyUtils.format(totalExp, appCurrency, appLocale),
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
                                        Text(
                                            text = stringResource(cat.labelRes),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.inkPrimary
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.fin_category_share,
                                                CurrencyUtils.format(sum, appCurrency, appLocale),
                                                share
                                            ),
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
                    title = stringResource(R.string.fin_bills_title),
                    badgeText = "${planner.bills.count { it.paid }}/${planner.bills.size}",
                    accent = colors.accentFitness,
                    softAccent = colors.pastelAmber
                )
                Spacer(Modifier.height(10.dp))
                if (planner.bills.isEmpty()) {
                    ZenEmptyState(
                        icon = Icons.Outlined.ReceiptLong,
                        title = stringResource(R.string.fin_bills_empty_title),
                        subtitle = stringResource(R.string.fin_bills_empty_sub),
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
                                    onDeletedWithUndo(deletedBillMsg)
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
                                            text = stringResource(R.string.fin_bill_due_day, bill.dueDay),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.inkMuted
                                        )
                                    }
                                    Text(
                                        text = CurrencyUtils.format(bill.amount, appCurrency, appLocale),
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
                    title = stringResource(R.string.fin_expenses_title),
                    badgeText = "${monthExpenses.size}",
                    accent = colors.accentPrivate,
                    softAccent = colors.pastelPeach
                )
                Spacer(Modifier.height(10.dp))
                if (monthExpenses.isEmpty()) {
                    ZenEmptyState(
                        icon = Icons.Outlined.AccountBalanceWallet,
                        title = stringResource(R.string.fin_expenses_empty_title),
                        subtitle = stringResource(R.string.fin_expenses_empty_sub),
                        accentColor = colors.accentPrivate,
                        actionLabel = stringResource(R.string.fin_add_entry_cta),
                        onAction = onQuickAdd
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        monthExpenses.forEach { ex ->
                            ZenSwipeRow(
                                itemKey = "exp_${ex.id}",
                                onSwipeDelete = {
                                    viewModel.deleteExpense(ex.id)
                                    onDeletedWithUndo(deletedExpenseMsg)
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
                                            text = "${stringResource(ex.category.labelRes)} • ${ex.date}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.inkMuted
                                        )
                                    }
                                    Text(
                                        text = "-${CurrencyUtils.format(ex.amount, appCurrency, appLocale)}",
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
                        title = stringResource(R.string.fin_incomes_title),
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
                                    onDeletedWithUndo(deletedIncomeMsg)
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
                                            text = "${stringResource(inc.category.labelRes)} • ${inc.date}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.inkMuted
                                        )
                                    }
                                    Text(
                                        text = "+${CurrencyUtils.format(inc.amount, appCurrency, appLocale)}",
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
