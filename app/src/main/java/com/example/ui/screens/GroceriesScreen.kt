package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GroceryCategory
import com.example.model.GroceryItem
import com.example.model.GroceryListId
import com.example.ui.components.*
import com.example.ui.theme.ZenTheme
import com.example.viewmodel.PlannerUiState
import com.example.viewmodel.PlannerViewModel

@Composable
fun GroceriesScreen(
    uiState: PlannerUiState,
    viewModel: PlannerViewModel,
    activeList: GroceryListId,
    onSelectList: (GroceryListId) -> Unit,
    onLongPress: (LongPressItem) -> Unit,
    onDeletedWithUndo: (String) -> Unit,
    onQuickAdd: () -> Unit
) {
    val colors = ZenTheme.colors
    val items = uiState.planner.groceries.filter { it.listId == activeList }
    val pending = items.filter { !it.done }
    val completed = items.filter { it.done }
    val pct = if (items.isEmpty()) 0 else (completed.size * 100) / items.size
    val deletedItemMsg = stringResource(R.string.groc_undo_item)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("groceries_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "groceries_hero") {
            ZenCard(accentGlow = colors.accentWork, showDotGrid = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.groc_eyebrow),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkMuted
                        )
                        Text(
                            text = stringResource(R.string.groc_done_summary, completed.size, items.size),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.inkPrimary
                        )
                    }
                    Surface(shape = CircleShape, color = colors.pastelSage) {
                        Text(
                            text = stringResource(R.string.today_pct_badge, pct),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.accentWork,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                ZenProgressBar(percentage = pct, accentColor = colors.accentWork)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GroceryListId.entries.forEach { listId ->
                        ZenPillButton(
                            label = stringResource(listId.labelRes),
                            selected = activeList == listId,
                            onClick = { onSelectList(listId) },
                            activeColor = colors.accentWork,
                            activeTextColor = Color.White
                        )
                    }
                }
            }
        }

        item(key = "groceries_pending") {
            ZenCard(accentGlow = colors.accentWork) {
                SectionHeaderRow(
                    title = stringResource(R.string.groc_pending_title),
                    badgeText = "${pending.size}",
                    accent = colors.accentWork,
                    softAccent = colors.pastelSage
                )
                Spacer(Modifier.height(10.dp))
                if (pending.isEmpty()) {
                    ZenEmptyState(
                        icon = Icons.Outlined.ShoppingBag,
                        title = stringResource(R.string.groc_empty_title),
                        subtitle = stringResource(R.string.groc_empty_sub),
                        accentColor = colors.accentWork,
                        actionLabel = stringResource(R.string.groc_add_cta),
                        onAction = onQuickAdd
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        pending.forEach { item ->
                            SwipeableGroceryRow(
                                item = item,
                                onToggle = { viewModel.toggleGrocery(item.id) },
                                onDelete = {
                                    viewModel.deleteGrocery(item.id)
                                    onDeletedWithUndo(deletedItemMsg)
                                },
                                onLongClick = { onLongPress(LongPressItem.Grocery(item)) }
                            )
                        }
                    }
                }
            }
        }

        if (completed.isNotEmpty()) {
            item(key = "groceries_done") {
                ZenCard {
                    SectionHeaderRow(
                        title = stringResource(R.string.groc_done_title),
                        badgeText = "${completed.size}",
                        accent = colors.inkMuted,
                        softAccent = colors.subtle
                    )
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        completed.forEach { item ->
                            SwipeableGroceryRow(
                                item = item,
                                onToggle = { viewModel.toggleGrocery(item.id) },
                                onDelete = {
                                    viewModel.deleteGrocery(item.id)
                                    onDeletedWithUndo(deletedItemMsg)
                                },
                                onLongClick = { onLongPress(LongPressItem.Grocery(item)) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SwipeableGroceryRow(
    item: GroceryItem,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = ZenTheme.colors
    val badgeColor = if (item.category == GroceryCategory.MARKET) colors.accentWork else colors.accentFitness
    ZenSwipeRow(
        itemKey = "groc_${item.id}",
        isCompleted = item.done,
        completeAccent = colors.accentWork,
        onSwipeComplete = onToggle,
        onSwipeDelete = onDelete,
        onClick = onToggle,
        onLongClick = onLongClick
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
                checked = item.done,
                accentColor = colors.accentWork,
                onClick = onToggle,
                circular = true
            )
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyMedium.copy(
                    textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None
                ),
                color = if (item.done) colors.inkMuted else colors.inkPrimary,
                modifier = Modifier.weight(1f)
            )
            Surface(shape = CircleShape, color = badgeColor.copy(alpha = 0.14f)) {
                Text(
                    text = stringResource(item.category.labelRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }
    }
}
