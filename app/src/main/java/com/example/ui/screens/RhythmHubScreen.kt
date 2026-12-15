package com.example.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.TabId
import com.example.ui.components.HubSegmentedTabBar
import com.example.ui.components.LongPressItem
import com.example.ui.components.NavHub
import com.example.viewmodel.PlannerUiState
import com.example.viewmodel.PlannerViewModel

@Composable
fun RhythmHubScreen(
    uiState: PlannerUiState,
    viewModel: PlannerViewModel,
    enabledTabs: Set<TabId>,
    activeTab: TabId,
    onSelectTab: (TabId) -> Unit,
    onLongPress: (LongPressItem) -> Unit,
    onDeletedWithUndo: (String) -> Unit,
    onQuickAdd: () -> Unit
) {
    val availableTabs = NavHub.RHYTHM.tabs.filter { it in enabledTabs }.ifEmpty { NavHub.RHYTHM.tabs }
    val resolvedTab = if (activeTab in availableTabs) activeTab else availableTabs.first()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("rhythm_hub_screen")
    ) {
        if (availableTabs.size > 1) {
            HubSegmentedTabBar(
                tabs = availableTabs,
                selectedTab = resolvedTab,
                onSelectTab = onSelectTab,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Crossfade(targetState = resolvedTab, label = "rhythm_hub_crossfade") { tab ->
                when (tab) {
                    TabId.FITNESS -> FitnessScreen(
                        uiState = uiState,
                        viewModel = viewModel,
                        onLongPress = onLongPress,
                        onDeletedWithUndo = onDeletedWithUndo,
                        onQuickAdd = onQuickAdd
                    )
                    TabId.SELFCARE -> SelfCareScreen(
                        uiState = uiState,
                        viewModel = viewModel,
                        onLongPress = onLongPress,
                        onDeletedWithUndo = onDeletedWithUndo,
                        onQuickAdd = onQuickAdd
                    )
                    else -> HabitsScreen(
                        uiState = uiState,
                        viewModel = viewModel,
                        onLongPress = onLongPress,
                        onDeletedWithUndo = onDeletedWithUndo,
                        onQuickAdd = onQuickAdd
                    )
                }
            }
        }
    }
}
