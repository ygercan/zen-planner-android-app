package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.model.AppCurrency
import com.example.model.GroceryListId
import com.example.model.TabId
import com.example.ui.components.*
import com.example.ui.screens.*
import com.example.ui.theme.ZenPlannerTheme
import com.example.ui.theme.ZenTheme
import com.example.update.AppUpdateManager
import com.example.update.InstallEvent
import com.example.update.UpdateInstallBus
import com.example.util.DateUtils
import com.example.util.LocalAppCurrency
import com.example.util.LocalAppLocale
import com.example.util.resolveLocale
import com.example.util.systemPreferredLocale
import com.example.util.withAppLocale
import com.example.viewmodel.PlannerViewModel
import com.example.widget.ZenQuickWidgetProvider
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val pendingWidgetQuickAdd = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        consumeWidgetIntent(intent)
        setContent {
            ZenPlannerApp(
                widgetQuickAddRequest = pendingWidgetQuickAdd.value,
                onConsumeWidgetQuickAdd = { pendingWidgetQuickAdd.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeWidgetIntent(intent)
    }

    private fun consumeWidgetIntent(intent: Intent?) {
        val kind = intent?.getStringExtra(ZenQuickWidgetProvider.EXTRA_WIDGET_QUICK_ADD)
        if (!kind.isNullOrBlank()) {
            pendingWidgetQuickAdd.value = kind
            intent.removeExtra(ZenQuickWidgetProvider.EXTRA_WIDGET_QUICK_ADD)
        }
    }
}

@Composable
fun ZenPlannerApp(
    viewModel: PlannerViewModel = viewModel(),
    widgetQuickAddRequest: String? = null,
    onConsumeWidgetQuickAdd: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val updateBannerDismissed by viewModel.updateBannerDismissed.collectAsStateWithLifecycle()
    val badgeQueue by viewModel.badgeCelebrationQueue.collectAsStateWithLifecycle()
    val activeCelebrationBadge = badgeQueue.firstOrNull()

    val baseContext = LocalContext.current
    val baseConfig = LocalConfiguration.current
    val systemLocale = remember(baseContext) { systemPreferredLocale(baseContext) }
    val effectiveLocale = uiState.planner.appLanguage.resolveLocale(systemLocale)
    val effectiveCurrency = AppCurrency.fromCodeOrDefault(uiState.planner.currencyCode, effectiveLocale)
    val (localizedContext, localizedConfig) = remember(
        baseContext,
        baseConfig,
        uiState.planner.appLanguage,
        systemLocale
    ) {
        baseContext.withAppLocale(uiState.planner.appLanguage, systemLocale)
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedConfig,
        LocalAppLocale provides effectiveLocale,
        LocalAppCurrency provides effectiveCurrency
    ) {
        val context = LocalContext.current
        val latestContext by rememberUpdatedState(context)
        val lifecycleOwner = LocalLifecycleOwner.current
        val scope = rememberCoroutineScope()
        val snackbarHostState = remember { SnackbarHostState() }

        var settingsOpen by remember { mutableStateOf(false) }
        var quickAddOpen by remember { mutableStateOf(false) }
        var quickAddOverrideKind by remember { mutableStateOf<QuickAddKind?>(null) }
        var updateSheetOpen by remember { mutableStateOf(false) }
        var remindersSheetOpen by remember { mutableStateOf(false) }
        var activeLongPressItem by remember { mutableStateOf<LongPressItem?>(null) }

        LaunchedEffect(widgetQuickAddRequest) {
            val request = widgetQuickAddRequest ?: return@LaunchedEffect
            val mappedKind = when (request) {
                ZenQuickWidgetProvider.QUICK_ADD_TASK -> QuickAddKind.TASK
                ZenQuickWidgetProvider.QUICK_ADD_FINANCE -> QuickAddKind.FINANCE
                ZenQuickWidgetProvider.QUICK_ADD_NOTE -> QuickAddKind.NOTE
                ZenQuickWidgetProvider.QUICK_ADD_HABIT -> QuickAddKind.HABIT
                else -> null
            }
            if (mappedKind != null) {
                settingsOpen = false
                remindersSheetOpen = false
                updateSheetOpen = false
                activeLongPressItem = null
                val preferredTab = when (mappedKind) {
                    QuickAddKind.TASK -> TabId.TODAY
                    QuickAddKind.FINANCE -> TabId.FINANCE
                    QuickAddKind.NOTE -> TabId.NOTES
                    QuickAddKind.HABIT -> TabId.HABITS
                    else -> null
                }
                if (preferredTab != null && uiState.planner.modules.any { it.id == preferredTab && it.enabled }) {
                    viewModel.setActiveTab(preferredTab)
                }
                quickAddOverrideKind = mappedKind
                quickAddOpen = true
            }
            onConsumeWidgetQuickAdd()
        }

        LaunchedEffect(Unit) {
            viewModel.reminderFeedback.collect { message ->
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    message = message,
                    duration = SnackbarDuration.Short
                )
            }
        }

        LaunchedEffect(Unit) {
            UpdateInstallBus.events.collect { event ->
                if (event is InstallEvent.NeedsConfirmation) {
                    val ctx = latestContext
                    try {
                        ctx.startActivity(event.confirmIntent)
                    } catch (_: Exception) {
                        try {
                            event.confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            ctx.startActivity(event.confirmIntent)
                        } catch (err: Exception) {
                            UpdateInstallBus.emit(
                                InstallEvent.Failed(
                                    -1,
                                    ctx.getString(
                                        R.string.upd_install_confirm_failed,
                                        err.localizedMessage ?: ctx.getString(R.string.upd_unknown_error)
                                    )
                                )
                            )
                        }
                    }
                }
            }
        }

        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    viewModel.reloadFromDisk()
                    viewModel.resyncAlarmsNow()
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        // Contextual screen state shared with QuickAddSheet
        var calendarSelectedIso by remember { mutableStateOf(uiState.todayIso) }
        var activeGroceryList by remember { mutableStateOf(GroceryListId.WEEKLY) }
        var financeMonthKey by remember { mutableStateOf(DateUtils.getMonthKey(uiState.todayIso)) }
        var selectedNoteId by remember { mutableStateOf<String?>(null) }

        var lastObservedToday by remember { mutableStateOf(uiState.todayIso) }
        LaunchedEffect(uiState.todayIso) {
            if (uiState.todayIso != lastObservedToday) {
                if (calendarSelectedIso == lastObservedToday) {
                    calendarSelectedIso = uiState.todayIso
                }
                if (financeMonthKey == DateUtils.getMonthKey(lastObservedToday)) {
                    financeMonthKey = DateUtils.getMonthKey(uiState.todayIso)
                }
                lastObservedToday = uiState.todayIso
            }
        }

        fun shareText(subject: String, text: String) {
            val ctx = latestContext
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, text)
            }
            ctx.startActivity(Intent.createChooser(intent, subject))
        }

        fun showUndoSnackbar(message: String) {
            val ctx = latestContext
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val result = snackbarHostState.showSnackbar(
                    message = message,
                    actionLabel = ctx.getString(R.string.action_undo),
                    duration = SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.undoLastDelete()
                }
            }
        }

        val enabledModules = uiState.planner.modules.filter { it.enabled }
        val enabledTabIds = enabledModules.map { it.id }.toSet().ifEmpty { setOf(TabId.TODAY) }
        val visibleHubs = NavHub.entries.filter { hub -> hub.tabs.any { it in enabledTabIds } }.ifEmpty { listOf(NavHub.TODAY) }
        val activeHub = NavHub.forTab(uiState.activeTab).let { if (it in visibleHubs) it else visibleHubs.first() }
        val homeTab = if (TabId.TODAY in enabledTabIds) TabId.TODAY else enabledModules.firstOrNull()?.id ?: TabId.TODAY

        var lastPlanTab by remember { mutableStateOf(TabId.WORK) }
        var lastRhythmTab by remember { mutableStateOf(TabId.HABITS) }
        var lastVaultTab by remember { mutableStateOf(TabId.GROCERIES) }

        LaunchedEffect(uiState.activeTab) {
            when (NavHub.forTab(uiState.activeTab)) {
                NavHub.PLAN -> lastPlanTab = uiState.activeTab
                NavHub.RHYTHM -> lastRhythmTab = uiState.activeTab
                NavHub.VAULT -> lastVaultTab = uiState.activeTab
                NavHub.TODAY -> Unit
            }
        }

        fun preferredTabForHub(hub: NavHub): TabId {
            val remembered = when (hub) {
                NavHub.TODAY -> TabId.TODAY
                NavHub.PLAN -> lastPlanTab
                NavHub.RHYTHM -> lastRhythmTab
                NavHub.VAULT -> lastVaultTab
            }
            return if (remembered in enabledTabIds) {
                remembered
            } else {
                hub.tabs.firstOrNull { it in enabledTabIds } ?: homeTab
            }
        }

        BackHandler(
            enabled = activeCelebrationBadge != null || remindersSheetOpen || updateSheetOpen || quickAddOpen || settingsOpen || activeLongPressItem != null || uiState.activeTab != homeTab
        ) {
            when {
                activeCelebrationBadge != null -> viewModel.dismissCurrentBadgeCelebration()
                remindersSheetOpen -> remindersSheetOpen = false
                updateSheetOpen -> updateSheetOpen = false
                quickAddOpen -> {
                    quickAddOpen = false
                    quickAddOverrideKind = null
                }
                settingsOpen -> settingsOpen = false
                activeLongPressItem != null -> activeLongPressItem = null
                uiState.activeTab != homeTab -> viewModel.setActiveTab(homeTab)
            }
        }

        val anyModalOpen = quickAddOpen ||
            remindersSheetOpen ||
            updateSheetOpen ||
            activeLongPressItem != null ||
            activeCelebrationBadge != null
        val backdropBlur by animateDpAsState(
            targetValue = if (anyModalOpen) 10.dp else 0.dp,
            label = "modal_backdrop_blur"
        )

        ZenPlannerTheme(themeMode = uiState.planner.themeMode) {
            val colors = ZenTheme.colors

            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (backdropBlur > 0.dp) Modifier.blur(backdropBlur) else Modifier)
                ) {
                    // 1. Blurred Pastel Aurora Ambient Backdrop
                    PastelAmbientBackdrop(activeTab = uiState.activeTab)

                    // 2. Main Transparent Scaffold with Mobile Top Bar & Module Content
                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        topBar = {
                            Column {
                                MobileTopBar(
                                    activeHub = activeHub,
                                    activeTab = uiState.activeTab,
                                    selectedDateIso = uiState.selectedDateIso,
                                    remindersEnabled = uiState.planner.remindersEnabled,
                                    onOpenReminders = { remindersSheetOpen = true },
                                    onOpenSettings = { settingsOpen = true }
                                )
                                if (!updateBannerDismissed) {
                                    UpdateAvailableBanner(
                                        updateState = updateState,
                                        onOpenSheet = { updateSheetOpen = true },
                                        onDismiss = { viewModel.dismissUpdateBanner() }
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 720.dp)
                            ) {
                                Crossfade(targetState = activeHub, label = "hub_crossfade") { hub ->
                                    when (hub) {
                                        NavHub.TODAY -> TodayScreen(
                                            uiState = uiState,
                                            viewModel = viewModel,
                                            onNavigate = { target ->
                                                if (target in enabledTabIds) {
                                                    viewModel.setActiveTab(target)
                                                }
                                            },
                                            onOpenReminders = { remindersSheetOpen = true },
                                            onLongPress = { activeLongPressItem = it },
                                            onDeletedWithUndo = ::showUndoSnackbar,
                                            onQuickAdd = { quickAddOpen = true }
                                        )
                                        NavHub.PLAN -> PlanHubScreen(
                                            uiState = uiState,
                                            viewModel = viewModel,
                                            enabledTabs = enabledTabIds,
                                            activeTab = if (uiState.activeTab in NavHub.PLAN.tabs) uiState.activeTab else preferredTabForHub(NavHub.PLAN),
                                            onSelectTab = { viewModel.setActiveTab(it) },
                                            calendarSelectedIso = calendarSelectedIso,
                                            onSelectCalendarDateIso = { calendarSelectedIso = it },
                                            onLongPress = { activeLongPressItem = it },
                                            onDeletedWithUndo = ::showUndoSnackbar,
                                            onQuickAdd = { quickAddOpen = true }
                                        )
                                        NavHub.RHYTHM -> RhythmHubScreen(
                                            uiState = uiState,
                                            viewModel = viewModel,
                                            enabledTabs = enabledTabIds,
                                            activeTab = if (uiState.activeTab in NavHub.RHYTHM.tabs) uiState.activeTab else preferredTabForHub(NavHub.RHYTHM),
                                            onSelectTab = { viewModel.setActiveTab(it) },
                                            onLongPress = { activeLongPressItem = it },
                                            onDeletedWithUndo = ::showUndoSnackbar,
                                            onQuickAdd = { quickAddOpen = true }
                                        )
                                        NavHub.VAULT -> VaultHubScreen(
                                            uiState = uiState,
                                            viewModel = viewModel,
                                            enabledTabs = enabledTabIds,
                                            activeTab = if (uiState.activeTab in NavHub.VAULT.tabs) uiState.activeTab else preferredTabForHub(NavHub.VAULT),
                                            onSelectTab = { viewModel.setActiveTab(it) },
                                            activeGroceryList = activeGroceryList,
                                            onSelectGroceryList = { activeGroceryList = it },
                                            selectedNoteId = selectedNoteId,
                                            onSelectNoteId = { selectedNoteId = it },
                                            onCreateNote = {
                                                val id = viewModel.createNote()
                                                selectedNoteId = id
                                            },
                                            selectedFinanceMonthKey = financeMonthKey,
                                            onChangeFinanceMonthKey = { financeMonthKey = it },
                                            onLongPress = { activeLongPressItem = it },
                                            onDeletedWithUndo = ::showUndoSnackbar,
                                            onQuickAdd = { quickAddOpen = true }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Bottom Bar with Centered Quick Add (hidden on full-screen Settings)
                    if (!settingsOpen) {
                        FloatingFrostedBottomBar(
                            visibleHubs = visibleHubs,
                            activeHub = activeHub,
                            activeTab = uiState.activeTab,
                            onSelectHub = { hub -> viewModel.setActiveTab(preferredTabForHub(hub)) },
                            onQuickAdd = {
                                if (uiState.activeTab == TabId.NOTES) {
                                    val id = viewModel.createNote()
                                    selectedNoteId = id
                                } else {
                                    quickAddOpen = true
                                }
                            },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }

                    // 4. Independent Full-Screen Settings Page (slides in horizontally)
                    AnimatedVisibility(
                        visible = settingsOpen,
                        enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
                        exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut()
                    ) {
                        SettingsScreen(
                            uiState = uiState,
                            updateState = updateState,
                            viewModel = viewModel,
                            onOpenReminders = { remindersSheetOpen = true },
                            onOpenUpdateSheet = { updateSheetOpen = true },
                            onExportJson = {
                                shareText(
                                    context.getString(
                                        R.string.backup_share_subject,
                                        context.getString(R.string.app_name)
                                    ),
                                    viewModel.exportJsonString()
                                )
                            },
                            onBack = { settingsOpen = false }
                        )
                    }
                }

                // 5. Undo Snackbar Floating Above Dock (or bottom on Settings)
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = if (settingsOpen) 24.dp else 96.dp, start = 16.dp, end = 16.dp)
                ) { data ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.pillActiveBg,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        shadowElevation = 10.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = data.visuals.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.pillActiveText
                            )
                            data.visuals.actionLabel?.let { label ->
                                TextButton(
                                    onClick = { data.performAction() },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = colors.pastelSage
                                    )
                                }
                            }
                        }
                    }
                }

                // 6. Modal Bottom Sheets
                if (quickAddOpen) {
                    QuickAddSheet(
                        activeTab = uiState.activeTab,
                        selectedDateIso = uiState.selectedDateIso,
                        calendarDateIso = calendarSelectedIso,
                        activeGroceryList = activeGroceryList,
                        financeMonthKey = financeMonthKey,
                        viewModel = viewModel,
                        onNoteCreated = { id ->
                            selectedNoteId = id
                            viewModel.setActiveTab(TabId.NOTES)
                        },
                        onDismiss = {
                            quickAddOpen = false
                            quickAddOverrideKind = null
                        },
                        initialKindOverride = quickAddOverrideKind,
                        enabledTabs = enabledTabIds
                    )
                }

                activeLongPressItem?.let { item ->
                    ItemActionSheet(
                        item = item,
                        viewModel = viewModel,
                        onDeletedWithUndo = ::showUndoSnackbar,
                        onDismiss = { activeLongPressItem = null }
                    )
                }

                if (updateSheetOpen) {
                    UpdateDetailSheet(
                        updateState = updateState,
                        onStartDownload = { viewModel.downloadAndInstallUpdate(context) },
                        onInstallDownloaded = { viewModel.installDownloadedUpdate(context) },
                        onOpenPermissionSettings = { AppUpdateManager.openUnknownSourcesSettings(context) },
                        onOpenInBrowser = { url -> AppUpdateManager.openReleaseInBrowser(context, url) },
                        onRetryCheck = { viewModel.checkForUpdates(silent = false) },
                        onDismiss = { updateSheetOpen = false }
                    )
                }

                if (remindersSheetOpen) {
                    RemindersSheet(
                        uiState = uiState,
                        viewModel = viewModel,
                        onDismiss = { remindersSheetOpen = false }
                    )
                }

                // 7. Full-Screen Habit Badge Unlock Celebration Overlay
                BadgeUnlockCelebrationOverlay(
                    badge = activeCelebrationBadge,
                    onDismiss = { viewModel.dismissCurrentBadgeCelebration() }
                )
            }
        }
    }
}
