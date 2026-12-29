package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.OverlayScreen
import com.example.data.model.SettingsSection
import com.example.data.model.ThemeMode
import com.example.data.model.ToviTab
import com.example.widgets.ToviWidgetDeepLinks
import com.example.platform.SystemPermissionHelper
import com.example.platform.ToviNotificationHelper
import com.example.ui.ToviViewModel
import com.example.ui.components.ToviLiquidBottomBar
import com.example.ui.components.ToviNavigationRail
import com.example.ui.motion.ProvideToviMotion
import com.example.ui.screens.AppPickerOverlay
import com.example.ui.screens.CreateCueOverlay
import com.example.ui.screens.CreateGoalOverlay
import com.example.ui.screens.CreateJournalOverlay
import com.example.ui.screens.CreateRoutineOverlay
import com.example.ui.screens.CreateScheduleOverlay
import com.example.ui.screens.CreateSessionOverlay
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.MindfulInterruptionScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SessionsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WalletDetailOverlay
import com.example.ui.theme.ToviTheme

class MainActivity : ComponentActivity() {

    private val viewModel: ToviViewModel by viewModels { ToviViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val isSystemDark = isSystemInDarkTheme()
            val useDarkBars = when (state.preferences.themeMode) {
                ThemeMode.FOREST_CALM -> true
                ThemeMode.BOTANICAL_LIGHT -> false
                ThemeMode.SYSTEM -> isSystemDark
            }

            DisposableEffect(useDarkBars) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !useDarkBars
                controller.isAppearanceLightNavigationBars = !useDarkBars
                onDispose { }
            }

            ProvideToviMotion {
                ToviTheme(themeMode = state.preferences.themeMode) {
                    ToviAppRoot(
                        viewModel = viewModel,
                        onReturnHome = {
                            runCatching { startActivity(SystemPermissionHelper.returnHomeIntent()) }
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        intent ?: return
        if (intent.getBooleanExtra(ToviNotificationHelper.EXTRA_OPEN_INTERRUPTION, false)) {
            val reason = intent.getStringExtra(ToviNotificationHelper.EXTRA_INTERRUPTION_REASON)
                ?: "RETURN_CUE"
            val appLabel = intent.getStringExtra(ToviNotificationHelper.EXTRA_INTERRUPTION_APP)
            viewModel.triggerInterruption(reason = reason, appLabel = appLabel)
            intent.removeExtra(ToviNotificationHelper.EXTRA_OPEN_INTERRUPTION)
            return
        }

        val targetTabName = intent.getStringExtra(ToviWidgetDeepLinks.EXTRA_TARGET_TAB)
        if (!targetTabName.isNullOrBlank()) {
            ToviTab.entries.firstOrNull { it.name == targetTabName }?.let { tab ->
                viewModel.selectTab(tab)
            }
            intent.removeExtra(ToviWidgetDeepLinks.EXTRA_TARGET_TAB)
        }

        val targetSectionName = intent.getStringExtra(ToviWidgetDeepLinks.EXTRA_TARGET_SETTINGS_SECTION)
        if (!targetSectionName.isNullOrBlank()) {
            SettingsSection.entries.firstOrNull { it.name == targetSectionName }?.let { section ->
                viewModel.selectSettingsSection(section)
            }
            intent.removeExtra(ToviWidgetDeepLinks.EXTRA_TARGET_SETTINGS_SECTION)
        }

        val targetOverlayName = intent.getStringExtra(ToviWidgetDeepLinks.EXTRA_TARGET_OVERLAY)
        if (!targetOverlayName.isNullOrBlank()) {
            val overlay = OverlayScreen.entries.firstOrNull { it.name == targetOverlayName }
            if (overlay == OverlayScreen.INTERRUPTION) {
                viewModel.triggerInterruption(reason = "MANUAL_PAUSE")
            } else if (overlay != null) {
                viewModel.openOverlay(overlay)
            }
            intent.removeExtra(ToviWidgetDeepLinks.EXTRA_TARGET_OVERLAY)
        }
    }
}

@Composable
private fun ToviAppRoot(
    viewModel: ToviViewModel,
    onReturnHome: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshSystemState()
    }

    var showAccessibilityDisclosure by remember { mutableStateOf(false) }

    val openPrivacyPolicy = {
        val url = context.getString(R.string.privacy_policy_url)
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }
        Unit
    }
    val openUsageAccess = {
        runCatching { context.startActivity(SystemPermissionHelper.usageAccessSettingsIntent(context)) }
        Unit
    }
    val openAccessibility = {
        if (SystemPermissionHelper.hasAccessibilityEnabled(context)) {
            runCatching { context.startActivity(SystemPermissionHelper.accessibilitySettingsIntent()) }
        } else {
            showAccessibilityDisclosure = true
        }
        Unit
    }
    val openNotificationListener = {
        runCatching { context.startActivity(SystemPermissionHelper.notificationListenerSettingsIntent()) }
        Unit
    }
    val openBatterySettings = {
        runCatching { context.startActivity(SystemPermissionHelper.batteryOptimizationSettingsIntent()) }
        Unit
    }
    val requestNotifications = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !SystemPermissionHelper.hasNotificationPermission(context)
        ) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            runCatching { context.startActivity(SystemPermissionHelper.appNotificationSettingsIntent(context)) }
        }
        Unit
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    if (!state.preferences.onboardingCompleted) {
        Box(modifier = Modifier.fillMaxSize()) {
            OnboardingScreen(
                themeMode = state.preferences.themeMode,
                health = state.health,
                onSelectTheme = viewModel::setThemeMode,
                onOpenUsageAccess = openUsageAccess,
                onOpenAccessibility = openAccessibility,
                onRequestNotifications = requestNotifications,
                onOpenAppPicker = { viewModel.openOverlay(OverlayScreen.APP_PICKER) },
                onOpenPrivacyPolicy = openPrivacyPolicy,
                onFinish = viewModel::finishOnboardingWithChoices
            )
            AnimatedVisibility(
                visible = state.activeOverlay == OverlayScreen.APP_PICKER,
                enter = slideInVertically { it / 4 } + fadeIn(),
                exit = slideOutVertically { it / 4 } + fadeOut()
            ) {
                AppPickerOverlay(
                    installedApps = state.installedApps,
                    isLoading = state.isLoadingApps,
                    onToggleApp = viewModel::toggleWalletApp,
                    onDismiss = viewModel::closeOverlay
                )
            }
            if (showAccessibilityDisclosure) {
                AccessibilityDisclosureDialog(
                    onReadPolicy = openPrivacyPolicy,
                    onConfirm = {
                        showAccessibilityDisclosure = false
                        runCatching { context.startActivity(SystemPermissionHelper.accessibilitySettingsIntent()) }
                    },
                    onDismiss = { showAccessibilityDisclosure = false }
                )
            }
        }
        return
    }

    if (state.activeOverlay != null) {
        BackHandler { viewModel.closeOverlay() }
    } else if (state.currentTab != ToviTab.HOME) {
        BackHandler { viewModel.selectTab(ToviTab.HOME) }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useRail = maxWidth >= 600.dp

        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(if (useRail) WindowInsets.safeDrawing else WindowInsets(0, 0, 0, 0))
        ) {
            if (useRail) {
                ToviNavigationRail(
                    currentTab = state.currentTab,
                    onSelectTab = viewModel::selectTab
                )
            }

            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = if (useRail) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.padding(bottom = if (useRail) 16.dp else 104.dp)
                        )
                    }
                ) { innerPadding ->
                    val bottomPad = if (useRail) 28.dp else 124.dp
                    AnimatedContent(
                        targetState = state.currentTab,
                        transitionSpec = {
                            fadeIn(tween(190)) togetherWith fadeOut(tween(150))
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        label = "tovi_main_tab"
                    ) { tab ->
                        when (tab) {
                            ToviTab.HOME -> HomeScreen(
                                state = state,
                                bottomPadding = bottomPad,
                                onStartSessionClick = { viewModel.openOverlay(OverlayScreen.CREATE_SESSION) },
                                onPauseNowClick = { viewModel.triggerInterruption(reason = "MANUAL_PAUSE") },
                                onOpenWalletDetail = { viewModel.openOverlay(OverlayScreen.WALLET_DETAIL) },
                                onOpenSessions = { viewModel.selectTab(ToviTab.SESSIONS) },
                                onOpenSettings = { viewModel.selectTab(ToviTab.SETTINGS) },
                                onOpenAppPicker = { viewModel.openOverlay(OverlayScreen.APP_PICKER) },
                                onSelectProtectionMode = viewModel::setProtectionMode,
                                onTogglePauseActiveSession = viewModel::togglePauseActiveSession,
                                onEndActiveSessionEarly = { viewModel.endActiveSession(completed = false) },
                                onOpenAccessibility = openAccessibility,
                                onOpenUsageAccess = openUsageAccess
                            )

                            ToviTab.SESSIONS -> SessionsScreen(
                                state = state,
                                bottomPadding = bottomPad,
                                onOpenCreateSession = { viewModel.openOverlay(OverlayScreen.CREATE_SESSION) },
                                onQuickStartSession = viewModel::startPurposefulSession,
                                onTogglePause = viewModel::togglePauseActiveSession,
                                onEndSession = viewModel::endActiveSession,
                                onDeleteSession = viewModel::deleteSession,
                                onOpenCreateRoutine = { viewModel.openOverlay(OverlayScreen.CREATE_ROUTINE) },
                                onToggleRoutine = viewModel::toggleRoutine,
                                onDeleteRoutine = viewModel::deleteRoutine,
                                onAddRoutineItem = viewModel::addRoutineItem,
                                onToggleRoutineItemDone = viewModel::toggleRoutineItemDone,
                                onSkipRoutineItem = viewModel::skipRoutineItem,
                                onMoveRoutineItemUp = viewModel::moveRoutineItemUp,
                                onMoveRoutineItemDown = viewModel::moveRoutineItemDown,
                                onDeleteRoutineItem = viewModel::deleteRoutineItem
                            )

                            ToviTab.INSIGHTS -> InsightsScreen(
                                state = state,
                                bottomPadding = bottomPad,
                                onOpenUsageAccess = openUsageAccess,
                                onAddGoalClick = { viewModel.openOverlay(OverlayScreen.CREATE_GOAL) },
                                onCheckInGoal = viewModel::recordGoalCheckIn,
                                onToggleGoalActive = viewModel::toggleGoalActive,
                                onDeleteGoal = viewModel::deleteGoal,
                                onAddJournalClick = { viewModel.openOverlay(OverlayScreen.CREATE_JOURNAL) },
                                onDeleteJournalEntry = viewModel::deleteJournalEntry
                            )

                            ToviTab.SETTINGS -> SettingsScreen(
                                state = state,
                                bottomPadding = bottomPad,
                                onSelectSection = viewModel::selectSettingsSection,
                                onSelectProtectionMode = viewModel::setProtectionMode,
                                onSelectTheme = viewModel::setThemeMode,
                                onSelectStyle = viewModel::setInterruptionStyle,
                                onPreviewPause = { viewModel.triggerInterruption(reason = "MANUAL_PAUSE") },
                                onUpdateDailyWalletMinutes = viewModel::setDailyWalletMinutes,
                                onUpdateDailyResetHour = viewModel::setDailyResetHour,
                                onUpdateSoftCap = viewModel::updateWalletAppSoftCap,
                                onRemoveWalletApp = viewModel::removeWalletApp,
                                onOpenAppPicker = { viewModel.openOverlay(OverlayScreen.APP_PICKER) },
                                onScrollThresholdChange = viewModel::setScrollThresholdMinutes,
                                onCoolingOffChange = viewModel::setCoolingOffSeconds,
                                onToggleScrollInterruption = viewModel::setScrollInterruptionEnabled,
                                onToggleInstantIntervention = viewModel::setInstantAppInterventionEnabled,
                                onToggleReIntervention = viewModel::setReInterventionEnabled,
                                onToggleQuietPings = viewModel::setQuietPingsDuringSession,
                                onOpenCreateSchedule = { viewModel.openOverlay(OverlayScreen.CREATE_SCHEDULE) },
                                onToggleSchedule = viewModel::toggleSchedule,
                                onDeleteSchedule = viewModel::deleteSchedule,
                                onToggleCuesEnabled = viewModel::setReturnCuesEnabled,
                                onUpdateQuietHours = viewModel::setQuietHours,
                                onTestCue = viewModel::sendTestReturnCueNotification,
                                onOpenCreateCue = { viewModel.openOverlay(OverlayScreen.CREATE_CUE) },
                                onToggleCue = viewModel::toggleReturnCue,
                                onDeleteCue = viewModel::deleteReturnCue,
                                onToggleShowAlternatives = viewModel::setShowHealthyAlternatives,
                                onAddAlternative = viewModel::addAlternative,
                                onToggleAlternative = viewModel::toggleAlternative,
                                onDeleteAlternative = viewModel::deleteAlternative,
                                onOpenUsageAccess = openUsageAccess,
                                onOpenAccessibility = openAccessibility,
                                onOpenNotificationListener = openNotificationListener,
                                onRequestNotifications = requestNotifications,
                                onOpenBatterySettings = openBatterySettings,
                                onOpenPrivacyPolicy = openPrivacyPolicy,
                                onExportData = {
                                    viewModel.buildExportIntent { intent ->
                                        runCatching { context.startActivity(intent) }
                                    }
                                },
                                onClearAllData = viewModel::clearAllLocalData
                            )
                        }
                    }
                }

                if (!useRail) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(104.dp)
                            .background(
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    0.0f to Color.Transparent,
                                    0.55f to MaterialTheme.colorScheme.background.copy(alpha = 0.42f),
                                    1.0f to MaterialTheme.colorScheme.background.copy(alpha = 0.78f)
                                )
                            )
                    )
                    ToviLiquidBottomBar(
                        currentTab = state.currentTab,
                        onSelectTab = viewModel::selectTab,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = state.activeOverlay != null,
            enter = slideInVertically(tween(260)) { it / 6 } + fadeIn(tween(220)),
            exit = slideOutVertically(tween(220)) { it / 6 } + fadeOut(tween(180))
        ) {
            when (state.activeOverlay) {
                OverlayScreen.INTERRUPTION -> {
                    val ctx = state.interruptionContext
                    MindfulInterruptionScreen(
                        appLabel = ctx?.appLabel ?: "this app",
                        reason = ctx?.reason ?: "MANUAL_PAUSE",
                        initialStyle = ctx?.style ?: state.preferences.interruptionStyle,
                        coolingSeconds = ctx?.coolingTotalSeconds ?: state.preferences.coolingOffSeconds,
                        protectionMode = state.preferences.protectionMode,
                        showHealthyAlternatives = state.preferences.showHealthyAlternativesAfterPause,
                        alternatives = state.alternatives,
                        onOutcome = { outcome, note, mood, seconds ->
                            viewModel.resolveInterruption(outcome, note, mood, seconds)
                            if (outcome == "STEPPED_AWAY" && (ctx?.sourcePackage.orEmpty().isNotBlank())) {
                                onReturnHome()
                            }
                        },
                        onClose = viewModel::closeOverlay
                    )
                }
                OverlayScreen.APP_PICKER -> AppPickerOverlay(
                    installedApps = state.installedApps,
                    isLoading = state.isLoadingApps,
                    onToggleApp = viewModel::toggleWalletApp,
                    onDismiss = viewModel::closeOverlay
                )
                OverlayScreen.WALLET_DETAIL -> WalletDetailOverlay(
                    state = state,
                    onUpdateDailyWalletMinutes = viewModel::setDailyWalletMinutes,
                    onUpdateDailyResetHour = viewModel::setDailyResetHour,
                    onUpdateSoftCap = viewModel::updateWalletAppSoftCap,
                    onRemoveApp = viewModel::removeWalletApp,
                    onOpenAppPicker = { viewModel.openOverlay(OverlayScreen.APP_PICKER) },
                    onOpenUsageAccess = openUsageAccess,
                    onDismiss = viewModel::closeOverlay
                )
                OverlayScreen.CREATE_SESSION -> CreateSessionOverlay(
                    onStart = viewModel::startPurposefulSession,
                    onDismiss = viewModel::closeOverlay
                )
                OverlayScreen.CREATE_ROUTINE -> CreateRoutineOverlay(
                    onSave = viewModel::addRoutine,
                    onDismiss = viewModel::closeOverlay
                )
                OverlayScreen.CREATE_GOAL -> CreateGoalOverlay(
                    onSave = viewModel::addGoal,
                    onDismiss = viewModel::closeOverlay
                )
                OverlayScreen.CREATE_JOURNAL -> CreateJournalOverlay(
                    onSave = viewModel::addJournalEntry,
                    onDismiss = viewModel::closeOverlay
                )
                OverlayScreen.CREATE_SCHEDULE -> CreateScheduleOverlay(
                    onSave = viewModel::saveSchedule,
                    onDismiss = viewModel::closeOverlay
                )
                OverlayScreen.CREATE_CUE -> CreateCueOverlay(
                    onSave = viewModel::addReturnCue,
                    onDismiss = viewModel::closeOverlay
                )
                null -> Unit
            }
        }

        if (showAccessibilityDisclosure) {
            AccessibilityDisclosureDialog(
                onReadPolicy = openPrivacyPolicy,
                onConfirm = {
                    showAccessibilityDisclosure = false
                    runCatching { context.startActivity(SystemPermissionHelper.accessibilitySettingsIntent()) }
                },
                onDismiss = { showAccessibilityDisclosure = false }
            )
        }
    }
}

@Composable
private fun AccessibilityDisclosureDialog(
    onReadPolicy: () -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.accessibility_disclosure_title)) },
        text = {
            androidx.compose.foundation.layout.Column {
                Text(stringResource(R.string.accessibility_disclosure_body))
                TextButton(onClick = onReadPolicy) {
                    Text("Read Privacy Policy")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Continue to Settings")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Not now")
            }
        }
    )
}
