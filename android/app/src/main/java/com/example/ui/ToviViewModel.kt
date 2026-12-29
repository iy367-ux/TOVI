package com.example.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ToviApplication
import com.example.data.local.HealthyAlternativeEntity
import com.example.data.local.InterruptionEventEntity
import com.example.data.local.InterventionScheduleEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.PersonalGoalEntity
import com.example.data.local.PurposefulSessionEntity
import com.example.data.local.ReturnCueEntity
import com.example.data.local.RoutineEntity
import com.example.data.local.RoutineItemEntity
import com.example.data.local.WalletAppEntity
import com.example.data.model.ActiveSessionState
import com.example.data.model.DayUsagePoint
import com.example.data.model.InstalledAppInfo
import com.example.data.model.InterruptionStyle
import com.example.data.model.OverlayScreen
import com.example.data.model.ProtectionHealthState
import com.example.data.model.ProtectionMode
import com.example.data.model.SettingsSection
import com.example.data.model.ThemeMode
import com.example.data.model.ToviPreferencesState
import com.example.data.model.ToviTab
import com.example.platform.InterventionGraceRegistry
import com.example.platform.ScheduleEvaluator
import com.example.platform.SystemPermissionHelper
import com.example.platform.ToviNotificationHelper
import com.example.platform.ToviNotificationListenerService
import com.example.platform.ToviSessionService
import com.example.widgets.ToviWidgetPreferences
import com.example.widgets.ToviWidgetUpdater
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class InterruptionContext(
    val sourcePackage: String = "",
    val appLabel: String = "this app",
    val reason: String = "APP_OPEN",
    val style: InterruptionStyle = InterruptionStyle.BREATHE,
    val coolingTotalSeconds: Int = 20
)

data class ToviUiState(
    val currentTab: ToviTab = ToviTab.HOME,
    val selectedSettingsSection: SettingsSection = SettingsSection.PROTECTION,
    val activeOverlay: OverlayScreen? = null,
    val preferences: ToviPreferencesState = ToviPreferencesState(),
    val health: ProtectionHealthState = ProtectionHealthState(),
    val walletApps: List<WalletAppEntity> = emptyList(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val isLoadingApps: Boolean = false,
    val sessions: List<PurposefulSessionEntity> = emptyList(),
    val activeSession: ActiveSessionState? = null,
    val interruptions: List<InterruptionEventEntity> = emptyList(),
    val returnCues: List<ReturnCueEntity> = emptyList(),
    val schedules: List<InterventionScheduleEntity> = emptyList(),
    val routines: List<RoutineEntity> = emptyList(),
    val routineItems: List<RoutineItemEntity> = emptyList(),
    val goals: List<PersonalGoalEntity> = emptyList(),
    val journalEntries: List<JournalEntryEntity> = emptyList(),
    val alternatives: List<HealthyAlternativeEntity> = emptyList(),
    val perAppMinutesToday: Map<String, Int> = emptyMap(),
    val totalTodayMinutes: Int = 0,
    val continuousMinutes: Int = 0,
    val lastActiveAppLabel: String? = null,
    val weeklyTrend: List<DayUsagePoint> = emptyList(),
    val interruptionContext: InterruptionContext? = null,
    val statusMessage: String? = null,
    val todayDateKey: String = ""
) {
    val walletMinutesUsed: Int
        get() = walletApps.sumOf { perAppMinutesToday[it.packageName] ?: 0 }

    val walletMinutesRemaining: Int
        get() = (preferences.dailyWalletMinutes - walletMinutesUsed).coerceAtLeast(0)

    val walletUsageFraction: Float
        get() = if (preferences.dailyWalletMinutes <= 0) 0f
        else (walletMinutesUsed.toFloat() / preferences.dailyWalletMinutes.toFloat()).coerceIn(0f, 1f)

    val isWalletDepleted: Boolean
        get() = health.hasUsageAccess && walletMinutesUsed >= preferences.dailyWalletMinutes

    val activeScheduleNow: InterventionScheduleEntity?
        get() = ScheduleEvaluator.findActiveSchedule(schedules)?.schedule

    val isQuietHoursNow: Boolean
        get() = ScheduleEvaluator.isWithinQuietHours(
            preferences.quietHoursEnabled,
            preferences.quietHoursStartMinute,
            preferences.quietHoursEndMinute
        )
}

class ToviViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as ToviApplication
    private val repository = app.container.repository

    private val _uiState = MutableStateFlow(
        ToviUiState(todayDateKey = repository.todayDateKey())
    )
    val uiState: StateFlow<ToviUiState> = _uiState.asStateFlow()

    private var sessionTimerJob: Job? = null
    private var lastWidgetUsageRefreshMillis: Long = 0L
    private var countdownAnchorMillis: Long = 0L
    private var countdownAnchorRemainingSeconds: Int = 0
    private var lastSessionWidgetSyncMillis: Long = 0L

    private fun refreshWidgets() {
        lastWidgetUsageRefreshMillis = System.currentTimeMillis()
        ToviWidgetUpdater.refreshAllWidgetsAsync(app)
    }

    init {
        viewModelScope.launch {
            repository.ensureStarterContent()
            restoreActiveSessionIfAny()
            refreshSystemState()
        }

        // Observe core flows
        viewModelScope.launch {
            combine(
                repository.preferencesFlow,
                repository.walletAppsFlow,
                repository.sessionsFlow,
                repository.interruptionsFlow,
                repository.returnCuesFlow
            ) { prefs, walletApps, sessions, interruptions, cues ->
                CoreBundle(prefs, walletApps, sessions, interruptions, cues)
            }.collect { bundle ->
                _uiState.update { state ->
                    state.copy(
                        preferences = bundle.prefs,
                        walletApps = bundle.walletApps,
                        sessions = bundle.sessions,
                        interruptions = bundle.interruptions,
                        returnCues = bundle.cues,
                        health = state.health.copy(trackedWalletAppCount = bundle.walletApps.size)
                    )
                }
            }
        }

        // Observe evolution flows (schedules, routines, goals, journal, alternatives)
        viewModelScope.launch {
            combine(
                repository.schedulesFlow,
                repository.routinesFlow,
                repository.routineItemsFlow,
                repository.goalsFlow,
                repository.journalFlow
            ) { schedules, routines, items, goals, journal ->
                EvolutionBundle(schedules, routines, items, goals, journal)
            }.collect { bundle ->
                _uiState.update { state ->
                    state.copy(
                        schedules = bundle.schedules,
                        routines = bundle.routines,
                        routineItems = bundle.items,
                        goals = bundle.goals,
                        journalEntries = bundle.journal
                    )
                }
            }
        }

        viewModelScope.launch {
            repository.alternativesFlow.collect { alts ->
                _uiState.update { it.copy(alternatives = alts) }
            }
        }

        viewModelScope.launch {
            ToviSessionService.isRunning.collect { running ->
                _uiState.update { state ->
                    state.copy(health = state.health.copy(isSessionServiceActive = running))
                }
            }
        }

        viewModelScope.launch {
            app.container.preferences.quietPingCountFlow { repository.todayDateKey() }
                .collect { persistedCount ->
                    ToviNotificationListenerService.seedCount(persistedCount)
                    _uiState.update { state ->
                        state.copy(health = state.health.copy(quietPingCountToday = persistedCount))
                    }
                }
        }
    }

    /** Syncs active session with Room + widget DataStore so cross-process start/pause/resume/finish stay consistent. */
    private suspend fun restoreActiveSessionIfAny() {
        val active = repository.getActiveSession()
        if (active == null) {
            if (_uiState.value.activeSession != null) {
                sessionTimerJob?.cancel()
                _uiState.update { it.copy(activeSession = null) }
            }
            ToviWidgetPreferences.clearSessionRuntime(app)
            return
        }

        val now = System.currentTimeMillis()
        val targetSeconds = active.targetMinutes * 60
        val runtime = ToviWidgetPreferences.getSessionRuntime(app)
        val (remaining, isPaused) = if (runtime.sessionId == active.id && runtime.lastSyncedAtMillis > 0L) {
            if (runtime.isPaused) {
                runtime.remainingSeconds.coerceIn(0, targetSeconds) to true
            } else {
                val deltaSec = ((now - runtime.lastSyncedAtMillis) / 1000L).toInt().coerceAtLeast(0)
                (runtime.remainingSeconds - deltaSec).coerceIn(0, targetSeconds) to false
            }
        } else {
            val elapsedSinceStart = ((now - active.startedAtMillis) / 1000L).toInt().coerceAtLeast(0)
            val effectiveElapsed = maxOf(active.actualSeconds, elapsedSinceStart)
            (targetSeconds - effectiveElapsed).coerceIn(0, targetSeconds) to false
        }

        if (remaining == 0) {
            sessionTimerJob?.cancel()
            repository.finishSession(
                id = active.id,
                intention = active.intention,
                description = active.description,
                category = active.category,
                targetMinutes = active.targetMinutes,
                actualSeconds = targetSeconds,
                completed = true,
                reflection = "",
                startedAtMillis = active.startedAtMillis
            )
            ToviWidgetPreferences.clearSessionRuntime(app)
            ToviSessionService.stop(app)
            _uiState.update { it.copy(activeSession = null) }
            refreshWidgets()
        } else {
            ToviWidgetPreferences.saveSessionRuntime(app, active.id, isPaused, remaining, now)
            _uiState.update {
                it.copy(
                    activeSession = ActiveSessionState(
                        id = active.id,
                        intention = active.intention,
                        description = active.description,
                        category = active.category,
                        targetDurationMinutes = active.targetMinutes,
                        remainingSeconds = remaining,
                        isPaused = isPaused,
                        startedAtMillis = active.startedAtMillis
                    )
                )
            }
            if (!isPaused) {
                countdownAnchorMillis = now
                countdownAnchorRemainingSeconds = remaining
                lastSessionWidgetSyncMillis = now
            }
            if (sessionTimerJob?.isActive != true) {
                startSessionCountdownLoop()
            }
        }
    }

    fun selectTab(tab: ToviTab) {
        _uiState.update { it.copy(currentTab = tab, activeOverlay = null) }
        refreshSystemState()
    }

    fun selectSettingsSection(section: SettingsSection) {
        _uiState.update { it.copy(selectedSettingsSection = section) }
    }

    fun openOverlay(overlay: OverlayScreen) {
        _uiState.update { it.copy(activeOverlay = overlay) }
        if (overlay == OverlayScreen.APP_PICKER) loadLaunchableApps()
    }

    fun closeOverlay() {
        _uiState.update { it.copy(activeOverlay = null, interruptionContext = null) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun refreshSystemState() {
        viewModelScope.launch {
            val hasUsage = SystemPermissionHelper.hasUsageAccess(app)
            val hasAccessibility = SystemPermissionHelper.hasAccessibilityEnabled(app)
            val hasListener = SystemPermissionHelper.hasNotificationListenerEnabled(app)
            val hasNotif = SystemPermissionHelper.hasNotificationPermission(app)
            val batteryIgnored = SystemPermissionHelper.isBatteryOptimizationIgnored(app)
            val walletPkgs = repository.getWalletAppsNow().map { it.packageName }.toSet()

            val usageSnapshot = repository.readTodayUsage(walletPkgs)
            val weekly = repository.readLast7Days(walletPkgs)
            restoreActiveSessionIfAny()
            val now = System.currentTimeMillis()

            _uiState.update { state ->
                state.copy(
                    todayDateKey = repository.todayDateKey(),
                    health = state.health.copy(
                        hasUsageAccess = hasUsage,
                        hasAccessibilityEnabled = hasAccessibility,
                        hasNotificationListener = hasListener,
                        hasNotificationPermission = hasNotif,
                        isBatteryUnrestricted = batteryIgnored,
                        trackedWalletAppCount = walletPkgs.size,
                        localStorageReady = true,
                        lastRefreshedMillis = now
                    ),
                    perAppMinutesToday = usageSnapshot.perAppMinutes,
                    totalTodayMinutes = usageSnapshot.totalMinutes,
                    continuousMinutes = usageSnapshot.continuousMinutes,
                    lastActiveAppLabel = usageSnapshot.lastActiveLabel,
                    weeklyTrend = weekly
                )
            }
            if (now - lastWidgetUsageRefreshMillis > 30_000L) {
                refreshWidgets()
            }
        }
    }

    fun loadLaunchableApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingApps = true) }
            val currentWallet = _uiState.value.walletApps
            val selected = currentWallet.map { it.packageName }.toSet()
            val caps = currentWallet.associate { it.packageName to it.softCapMinutes }
            val apps = repository.queryLaunchableApps(selected, _uiState.value.perAppMinutesToday, caps)
            _uiState.update { it.copy(installedApps = apps, isLoadingApps = false) }
        }
    }

    fun toggleWalletApp(appInfo: InstalledAppInfo) {
        viewModelScope.launch {
            val exists = _uiState.value.walletApps.any { it.packageName == appInfo.packageName }
            if (exists) repository.removeWalletApp(appInfo.packageName)
            else repository.addWalletApp(appInfo)
            _uiState.update { state ->
                state.copy(
                    installedApps = state.installedApps.map {
                        if (it.packageName == appInfo.packageName) it.copy(isSelectedInWallet = !exists) else it
                    }
                )
            }
            refreshSystemState()
            refreshWidgets()
        }
    }

    fun updateWalletAppSoftCap(packageName: String, softCapMinutes: Int) {
        viewModelScope.launch {
            repository.updateWalletAppSoftCap(packageName, softCapMinutes)
            refreshWidgets()
        }
    }

    fun removeWalletApp(packageName: String) {
        viewModelScope.launch {
            repository.removeWalletApp(packageName)
            refreshSystemState()
            refreshWidgets()
        }
    }

    // Schedules
    fun saveSchedule(
        name: String,
        daysCsv: String,
        startMinuteOfDay: Int,
        endMinuteOfDay: Int,
        style: InterruptionStyle
    ) {
        viewModelScope.launch {
            repository.saveSchedule(
                name = name,
                daysCsv = daysCsv,
                startMinuteOfDay = startMinuteOfDay,
                endMinuteOfDay = endMinuteOfDay,
                preferredStyle = style
            )
            _uiState.update { it.copy(activeOverlay = null, statusMessage = "Schedule saved.") }
        }
    }

    fun toggleSchedule(schedule: InterventionScheduleEntity) {
        viewModelScope.launch { repository.toggleSchedule(schedule) }
    }

    fun deleteSchedule(id: Long) {
        viewModelScope.launch { repository.deleteSchedule(id) }
    }

    // Purposeful Sessions
    fun startPurposefulSession(
        intention: String,
        category: String,
        targetMinutes: Int,
        description: String = ""
    ) {
        viewModelScope.launch {
            sessionTimerJob?.cancel()
            val previous = _uiState.value.activeSession
            if (previous != null) {
                finishActiveSessionInternal(previous, completed = false, reflection = "", mood = "")
            }
            val cleanIntention = intention.trim().ifBlank { category.ifBlank { "Quiet focus" } }
            val clampedMinutes = targetMinutes.coerceIn(5, 180)
            val id = repository.startSession(cleanIntention, description, category, clampedMinutes)
            val remaining = clampedMinutes * 60
            val now = System.currentTimeMillis()
            countdownAnchorMillis = now
            countdownAnchorRemainingSeconds = remaining
            lastSessionWidgetSyncMillis = now
            ToviWidgetPreferences.saveSessionRuntime(app, id, isPaused = false, remainingSeconds = remaining, nowMillis = now)
            _uiState.update {
                it.copy(
                    currentTab = ToviTab.SESSIONS,
                    activeOverlay = null,
                    activeSession = ActiveSessionState(
                        id = id,
                        intention = cleanIntention,
                        description = description.trim(),
                        category = category,
                        targetDurationMinutes = clampedMinutes,
                        remainingSeconds = remaining,
                        isPaused = false,
                        startedAtMillis = now
                    ),
                    statusMessage = "Session started."
                )
            }
            ToviSessionService.startOrUpdate(app, cleanIntention, remaining, isPaused = false)
            refreshWidgets()
            startSessionCountdownLoop()
        }
    }

    fun togglePauseActiveSession() {
        val current = _uiState.value.activeSession ?: return
        val now = System.currentTimeMillis()
        val nextPaused = !current.isPaused
        val accurateRemaining = if (!current.isPaused && countdownAnchorMillis > 0L) {
            computeAnchoredRemainingSeconds(countdownAnchorRemainingSeconds, countdownAnchorMillis, now)
        } else {
            current.remainingSeconds
        }
        val updated = if (nextPaused) {
            countdownAnchorMillis = 0L
            countdownAnchorRemainingSeconds = accurateRemaining
            current.copy(isPaused = true, remainingSeconds = accurateRemaining, pausedAtMillis = now)
        } else {
            val extraPaused = current.pausedAtMillis?.let { (now - it).coerceAtLeast(0L) } ?: 0L
            countdownAnchorMillis = now
            countdownAnchorRemainingSeconds = accurateRemaining
            lastSessionWidgetSyncMillis = now
            current.copy(
                isPaused = false,
                remainingSeconds = accurateRemaining,
                accumulatedPausedMillis = current.accumulatedPausedMillis + extraPaused,
                pausedAtMillis = null
            )
        }
        _uiState.update { it.copy(activeSession = updated) }
        ToviSessionService.startOrUpdate(app, updated.intention, updated.remainingSeconds, nextPaused)
        viewModelScope.launch {
            ToviWidgetPreferences.saveSessionRuntime(app, updated.id, nextPaused, updated.remainingSeconds, now)
            refreshWidgets()
        }
    }

    fun endActiveSession(completed: Boolean, reflection: String = "", mood: String = "") {
        val current = _uiState.value.activeSession ?: return
        sessionTimerJob?.cancel()
        viewModelScope.launch {
            finishActiveSessionInternal(current, completed, reflection, mood)
        }
    }

    private suspend fun finishActiveSessionInternal(
        current: ActiveSessionState,
        completed: Boolean,
        reflection: String,
        mood: String
    ) {
        val now = System.currentTimeMillis()
        val accurateRemaining = if (!current.isPaused && countdownAnchorMillis > 0L) {
            computeAnchoredRemainingSeconds(countdownAnchorRemainingSeconds, countdownAnchorMillis, now)
        } else {
            current.remainingSeconds
        }
        val elapsed = (current.targetDurationMinutes * 60 - accurateRemaining).coerceAtLeast(0)
        countdownAnchorMillis = 0L
        countdownAnchorRemainingSeconds = 0
        repository.finishSession(
            id = current.id,
            intention = current.intention,
            description = current.description,
            category = current.category,
            targetMinutes = current.targetDurationMinutes,
            actualSeconds = elapsed,
            completed = completed,
            reflection = reflection,
            startedAtMillis = current.startedAtMillis
        )
        if (reflection.isNotBlank() || mood.isNotBlank()) {
            repository.addJournalEntry(
                mood = mood.ifBlank { "Calm" },
                intention = current.intention,
                distraction = "",
                nextTime = reflection,
                linkedContext = "Session"
            )
        }
        ToviWidgetPreferences.clearSessionRuntime(app)
        ToviSessionService.stop(app)
        if (completed) {
            ToviNotificationHelper.postCalmCueNotification(
                context = app,
                title = "Session complete",
                message = "You finished \"${current.intention}\".",
                reason = "RETURN_CUE",
                appLabel = "TOVI",
                notificationId = ToviNotificationHelper.NOTIFICATION_ID_SESSION,
                channelId = ToviNotificationHelper.CHANNEL_SESSIONS
            )
        }
        _uiState.update {
            it.copy(
                activeSession = null,
                statusMessage = if (completed) "Session complete." else "Session saved."
            )
        }
        refreshWidgets()
    }

    fun deleteSession(id: Long) {
        viewModelScope.launch {
            repository.deleteSession(id)
            refreshWidgets()
        }
    }

    private fun startSessionCountdownLoop() {
        sessionTimerJob?.cancel()
        val activeNow = _uiState.value.activeSession
        if (activeNow != null && !activeNow.isPaused && countdownAnchorMillis == 0L) {
            countdownAnchorMillis = System.currentTimeMillis()
            countdownAnchorRemainingSeconds = activeNow.remainingSeconds
        }
        sessionTimerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val current = _uiState.value.activeSession ?: break
                if (current.isPaused) continue
                val now = System.currentTimeMillis()
                if (countdownAnchorMillis == 0L) {
                    countdownAnchorMillis = now
                    countdownAnchorRemainingSeconds = current.remainingSeconds
                }
                val nextRemaining = computeAnchoredRemainingSeconds(
                    remainingAtAnchorSeconds = countdownAnchorRemainingSeconds,
                    anchorMillis = countdownAnchorMillis,
                    nowMillis = now
                )
                if (nextRemaining == 0) {
                    finishActiveSessionInternal(current.copy(remainingSeconds = 0), completed = true, reflection = "", mood = "")
                    break
                } else {
                    if (nextRemaining != current.remainingSeconds) {
                        _uiState.update { it.copy(activeSession = current.copy(remainingSeconds = nextRemaining)) }
                    }
                    if (now - lastSessionWidgetSyncMillis >= 30_000L) {
                        lastSessionWidgetSyncMillis = now
                        ToviWidgetPreferences.saveSessionRuntime(app, current.id, false, nextRemaining, now)
                        ToviSessionService.startOrUpdate(app, current.intention, nextRemaining, isPaused = false)
                        refreshWidgets()
                    }
                }
            }
        }
    }

    // In-app Mindful Interruption preview/trigger
    fun triggerInterruption(
        reason: String = "MANUAL_PAUSE",
        appLabel: String? = null,
        sourcePackage: String = "",
        styleOverride: InterruptionStyle? = null
    ) {
        val state = _uiState.value
        val activeStyle = styleOverride
            ?: ScheduleEvaluator.findActiveSchedule(state.schedules)?.style
            ?: state.preferences.interruptionStyle
        val resolvedApp = appLabel?.takeIf { it.isNotBlank() }
            ?: state.lastActiveAppLabel
            ?: state.walletApps.firstOrNull()?.appLabel
            ?: "this app"

        _uiState.update {
            it.copy(
                activeOverlay = OverlayScreen.INTERRUPTION,
                interruptionContext = InterruptionContext(
                    sourcePackage = sourcePackage,
                    appLabel = resolvedApp,
                    reason = reason,
                    style = activeStyle,
                    coolingTotalSeconds = state.preferences.coolingOffSeconds
                )
            )
        }
    }

    fun resolveInterruption(
        outcome: String,
        note: String,
        mood: String,
        secondsTaken: Int
    ) {
        val ctx = _uiState.value.interruptionContext
        viewModelScope.launch {
            if (ctx != null) {
                repository.logInterruptionOutcome(
                    sourcePackage = ctx.sourcePackage,
                    appLabel = ctx.appLabel,
                    reason = ctx.reason,
                    outcome = outcome,
                    styleUsed = ctx.style.name,
                    note = note,
                    coolingSecondsTaken = secondsTaken
                )
                if (ctx.sourcePackage.isNotBlank() &&
                    (outcome == "CONTINUED_AFTER_PAUSE" || outcome == "EMERGENCY_BYPASS")
                ) {
                    InterventionGraceRegistry.grantGrace(
                        ctx.sourcePackage,
                        _uiState.value.preferences.protectionMode.graceMinutesAfterContinue
                    )
                }
            }
            if (mood.isNotBlank() || note.isNotBlank()) {
                repository.addJournalEntry(
                    mood = mood.ifBlank { "Noticed" },
                    intention = note,
                    distraction = ctx?.appLabel.orEmpty(),
                    nextTime = if (outcome == "STEPPED_AWAY") "Chose a pause" else "Continued with intention",
                    linkedContext = "Pause"
                )
            }
            val msg = when (outcome) {
                "STEPPED_AWAY" -> "Nice pause. Your time is yours."
                "EMERGENCY_BYPASS" -> "Bypass saved without judgement."
                "STARTED_SESSION" -> "Starting a focused session."
                else -> "Continuing mindfully."
            }
            _uiState.update {
                it.copy(
                    activeOverlay = null,
                    interruptionContext = null,
                    statusMessage = msg
                )
            }
            refreshWidgets()
            if (outcome == "STARTED_SESSION") {
                startPurposefulSession("Quiet break", "Reading", 20, "Started after a mindful pause")
            }
        }
    }

    // Return Cues
    fun addReturnCue(title: String, prompt: String, triggerLabel: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addReturnCue(title, prompt, triggerLabel)
            _uiState.update { it.copy(activeOverlay = null, statusMessage = "Return cue saved.") }
        }
    }

    fun toggleReturnCue(cue: ReturnCueEntity) {
        viewModelScope.launch { repository.toggleReturnCue(cue) }
    }

    fun deleteReturnCue(id: Long) {
        viewModelScope.launch { repository.deleteReturnCue(id) }
    }

    // Routines
    fun addRoutine(name: String, period: String, timeLabel: String, firstStep: String) {
        viewModelScope.launch {
            repository.addRoutine(name, period, timeLabel, firstStep)
            _uiState.update { it.copy(activeOverlay = null, statusMessage = "Routine saved.") }
        }
    }

    fun toggleRoutine(routine: RoutineEntity) {
        viewModelScope.launch { repository.toggleRoutine(routine) }
    }

    fun deleteRoutine(id: Long) {
        viewModelScope.launch { repository.deleteRoutine(id) }
    }

    fun addRoutineItem(routineId: Long, title: String, durationMinutes: Int) {
        val count = _uiState.value.routineItems.count { it.routineId == routineId }
        viewModelScope.launch { repository.addRoutineItem(routineId, title, durationMinutes, count) }
    }

    fun toggleRoutineItemDone(item: RoutineItemEntity) {
        viewModelScope.launch { repository.toggleRoutineItemDoneToday(item) }
    }

    fun skipRoutineItem(item: RoutineItemEntity) {
        viewModelScope.launch { repository.skipRoutineItemToday(item) }
    }

    fun toggleRoutineItemEnabled(item: RoutineItemEntity) {
        viewModelScope.launch { repository.toggleRoutineItemEnabled(item) }
    }

    fun moveRoutineItemUp(item: RoutineItemEntity) {
        val siblings = _uiState.value.routineItems.filter { it.routineId == item.routineId }
            .sortedWith(compareBy({ it.sortOrder }, { it.id }))
        val idx = siblings.indexOfFirst { it.id == item.id }
        if (idx > 0) viewModelScope.launch { repository.moveRoutineItem(item, siblings[idx - 1]) }
    }

    fun moveRoutineItemDown(item: RoutineItemEntity) {
        val siblings = _uiState.value.routineItems.filter { it.routineId == item.routineId }
            .sortedWith(compareBy({ it.sortOrder }, { it.id }))
        val idx = siblings.indexOfFirst { it.id == item.id }
        if (idx in 0 until siblings.lastIndex) {
            viewModelScope.launch { repository.moveRoutineItem(item, siblings[idx + 1]) }
        }
    }

    fun deleteRoutineItem(id: Long) {
        viewModelScope.launch { repository.deleteRoutineItem(id) }
    }

    // Personal Goals
    fun addGoal(title: String, note: String, targetDaysPerWeek: Int) {
        viewModelScope.launch {
            repository.addGoal(title, note, targetDaysPerWeek)
            _uiState.update { it.copy(activeOverlay = null, statusMessage = "Goal saved.") }
        }
    }

    fun recordGoalCheckIn(goal: PersonalGoalEntity) {
        viewModelScope.launch { repository.recordGoalCheckIn(goal) }
    }

    fun toggleGoalActive(goal: PersonalGoalEntity) {
        viewModelScope.launch { repository.toggleGoalActive(goal) }
    }

    fun deleteGoal(id: Long) {
        viewModelScope.launch { repository.deleteGoal(id) }
    }

    // Journal
    fun addJournalEntry(mood: String, intention: String, distraction: String, nextTime: String) {
        viewModelScope.launch {
            repository.addJournalEntry(mood, intention, distraction, nextTime, "Journal")
            _uiState.update { it.copy(activeOverlay = null, statusMessage = "Saved privately on this phone.") }
        }
    }

    fun deleteJournalEntry(id: Long) {
        viewModelScope.launch { repository.deleteJournalEntry(id) }
    }

    // Healthy Alternatives
    fun addAlternative(title: String, hint: String) {
        viewModelScope.launch { repository.addAlternative(title, hint) }
    }

    fun toggleAlternative(alt: HealthyAlternativeEntity) {
        viewModelScope.launch { repository.toggleAlternative(alt) }
    }

    fun deleteAlternative(id: Long) {
        viewModelScope.launch { repository.deleteAlternative(id) }
    }

    // Preferences & Onboarding
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
            refreshWidgets()
        }
    }
    fun setProtectionMode(mode: ProtectionMode) {
        viewModelScope.launch {
            repository.setProtectionMode(mode)
            _uiState.update { it.copy(statusMessage = "${mode.title} mode active.") }
        }
    }
    fun setInterruptionStyle(style: InterruptionStyle) { viewModelScope.launch { repository.setInterruptionStyle(style) } }
    fun setDailyWalletMinutes(minutes: Int) {
        viewModelScope.launch {
            repository.setDailyWalletMinutes(minutes)
            refreshWidgets()
        }
    }
    fun setDailyResetHour(hour: Int) {
        viewModelScope.launch {
            repository.setDailyResetHour(hour)
            refreshSystemState()
            refreshWidgets()
        }
    }
    fun setScrollThresholdMinutes(minutes: Int) { viewModelScope.launch { repository.setScrollThresholdMinutes(minutes) } }
    fun setCoolingOffSeconds(seconds: Int) { viewModelScope.launch { repository.setCoolingOffSeconds(seconds) } }
    fun setScrollInterruptionEnabled(enabled: Boolean) { viewModelScope.launch { repository.setScrollInterruptionEnabled(enabled) } }
    fun setInstantAppInterventionEnabled(enabled: Boolean) { viewModelScope.launch { repository.setInstantAppInterventionEnabled(enabled) } }
    fun setReInterventionEnabled(enabled: Boolean) { viewModelScope.launch { repository.setReInterventionEnabled(enabled) } }
    fun setShowHealthyAlternatives(enabled: Boolean) { viewModelScope.launch { repository.setShowHealthyAlternatives(enabled) } }
    fun setReturnCuesEnabled(enabled: Boolean) { viewModelScope.launch { repository.setReturnCuesEnabled(enabled) } }
    fun setQuietHours(enabled: Boolean, startMinute: Int, endMinute: Int) {
        viewModelScope.launch { repository.setQuietHours(enabled, startMinute, endMinute) }
    }
    fun setQuietPingsDuringSession(enabled: Boolean) { viewModelScope.launch { repository.setQuietPingsDuringSession(enabled) } }
    fun setReminderTime(hour: Int, minute: Int) { viewModelScope.launch { repository.setReminderTime(hour, minute) } }

    fun finishOnboardingWithChoices(goals: Set<String>, schedulePreset: String) {
        viewModelScope.launch {
            repository.saveOnboardingChoices(goals.joinToString(","), schedulePreset)
            // Suggest sensible non-restrictive starter schedule based on user's choice
            if (schedulePreset == "WEEKDAYS") {
                repository.saveSchedule(
                    name = "Weekday focus",
                    daysCsv = "1,2,3,4,5",
                    startMinuteOfDay = 9 * 60,
                    endMinuteOfDay = 17 * 60,
                    preferredStyle = InterruptionStyle.INTENTION
                )
            } else if (schedulePreset == "EVENINGS") {
                repository.saveSchedule(
                    name = "Evening wind-down",
                    daysCsv = "1,2,3,4,5,6,7",
                    startMinuteOfDay = 20 * 60,
                    endMinuteOfDay = 7 * 60,
                    preferredStyle = InterruptionStyle.BREATHE
                )
            }
            if ("Sleep better" in goals) {
                repository.setQuietHours(true, 22 * 60, 7 * 60)
            }
            if ("Spend less time scrolling" in goals) {
                repository.setProtectionMode(ProtectionMode.BALANCED)
            }
            repository.setOnboardingCompleted(true)
            refreshSystemState()
        }
    }

    fun sendTestReturnCueNotification() {
        val cue = _uiState.value.returnCues.firstOrNull { it.isEnabled }
        ToviNotificationHelper.postCalmCueNotification(
            context = app,
            title = cue?.title ?: "Time for a gentle pause?",
            message = cue?.prompt ?: "Take a slow breath and decide what you want to do next.",
            reason = "RETURN_CUE",
            appLabel = "Return Cue"
        )
        _uiState.update {
            it.copy(
                statusMessage = if (SystemPermissionHelper.hasNotificationPermission(app)) {
                    "Sent a calm reminder."
                } else {
                    "Allow notifications in Settings first."
                }
            )
        }
    }

    fun buildExportIntent(onReady: (Intent) -> Unit) {
        viewModelScope.launch {
            val json = repository.buildLocalExportJson()
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_SUBJECT, "TOVI Local Data Export")
                putExtra(Intent.EXTRA_TEXT, json)
            }
            onReady(Intent.createChooser(sendIntent, "Export TOVI data"))
        }
    }

    fun clearAllLocalData() {
        viewModelScope.launch {
            sessionTimerJob?.cancel()
            ToviSessionService.stop(app)
            ToviWidgetPreferences.clearSessionRuntime(app)
            InterventionGraceRegistry.clearAll()
            repository.clearAllLocalData()
            _uiState.update {
                it.copy(
                    activeSession = null,
                    activeOverlay = null,
                    interruptionContext = null,
                    perAppMinutesToday = emptyMap(),
                    totalTodayMinutes = 0,
                    statusMessage = "All local data cleared."
                )
            }
            refreshSystemState()
            refreshWidgets()
        }
    }

    override fun onCleared() {
        sessionTimerJob?.cancel()
        super.onCleared()
    }

    private data class CoreBundle(
        val prefs: ToviPreferencesState,
        val walletApps: List<WalletAppEntity>,
        val sessions: List<PurposefulSessionEntity>,
        val interruptions: List<InterruptionEventEntity>,
        val cues: List<ReturnCueEntity>
    )

    private data class EvolutionBundle(
        val schedules: List<InterventionScheduleEntity>,
        val routines: List<RoutineEntity>,
        val items: List<RoutineItemEntity>,
        val goals: List<PersonalGoalEntity>,
        val journal: List<JournalEntryEntity>
    )

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application
                ToviViewModel(app)
            }
        }
    }
}

fun computeAnchoredRemainingSeconds(
    remainingAtAnchorSeconds: Int,
    anchorMillis: Long,
    nowMillis: Long
): Int {
    val elapsedSec = ((nowMillis - anchorMillis) / 1000L).toInt().coerceAtLeast(0)
    return (remainingAtAnchorSeconds - elapsedSec).coerceAtLeast(0)
}
