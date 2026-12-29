package com.example.data.repository

import com.example.data.local.DailySnapshotEntity
import com.example.data.local.HealthyAlternativeEntity
import com.example.data.local.InterruptionEventEntity
import com.example.data.local.InterventionScheduleEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.PersonalGoalEntity
import com.example.data.local.PurposefulSessionEntity
import com.example.data.local.ReturnCueEntity
import com.example.data.local.RoutineEntity
import com.example.data.local.RoutineItemEntity
import com.example.data.local.ToviDao
import com.example.data.local.ToviPreferences
import com.example.data.local.WalletAppEntity
import com.example.data.model.DayUsagePoint
import com.example.data.model.InstalledAppInfo
import com.example.data.model.InterruptionStyle
import com.example.data.model.ProtectionMode
import com.example.data.model.ThemeMode
import com.example.data.model.ToviPreferencesState
import com.example.platform.ScheduleEvaluator
import com.example.platform.TodayUsageSnapshot
import com.example.platform.UsageStatsMonitor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class ToviRepository(
    private val dao: ToviDao,
    private val preferences: ToviPreferences,
    private val usageMonitor: UsageStatsMonitor
) {
    val preferencesFlow: Flow<ToviPreferencesState> = preferences.preferencesFlow
    val walletAppsFlow: Flow<List<WalletAppEntity>> = dao.observeWalletApps()
    val sessionsFlow: Flow<List<PurposefulSessionEntity>> = dao.observeSessions()
    val interruptionsFlow: Flow<List<InterruptionEventEntity>> = dao.observeInterruptions()
    val returnCuesFlow: Flow<List<ReturnCueEntity>> = dao.observeReturnCues()
    val recentSnapshotsFlow: Flow<List<DailySnapshotEntity>> = dao.observeRecentSnapshots()
    val schedulesFlow: Flow<List<InterventionScheduleEntity>> = dao.observeSchedules()
    val routinesFlow: Flow<List<RoutineEntity>> = dao.observeRoutines()
    val routineItemsFlow: Flow<List<RoutineItemEntity>> = dao.observeRoutineItems()
    val goalsFlow: Flow<List<PersonalGoalEntity>> = dao.observeGoals()
    val journalFlow: Flow<List<JournalEntryEntity>> = dao.observeJournalEntries()
    val alternativesFlow: Flow<List<HealthyAlternativeEntity>> = dao.observeAlternatives()

    /**
     * Seeds calm starter Return Cues, Healthy Alternatives, and a default all-day schedule
     * on first launch only. No fake usage history or fake journal entries are ever seeded.
     */
    suspend fun ensureStarterContent() {
        if (dao.countReturnCues() == 0) {
            dao.insertReturnCue(
                ReturnCueEntity(
                    title = "Still looking for something?",
                    prompt = "Name the one thing you came to check, then decide if you want to stay.",
                    triggerLabel = "When pausing an app"
                )
            )
            dao.insertReturnCue(
                ReturnCueEntity(
                    title = "Rest your eyes",
                    prompt = "Look across the room for a slow breath before your next tap.",
                    triggerLabel = "After scrolling a while"
                )
            )
            dao.insertReturnCue(
                ReturnCueEntity(
                    title = "Step away gently",
                    prompt = "Put the phone face down for two minutes and stretch your shoulders.",
                    triggerLabel = "When wallet runs low"
                )
            )
        }

        if (dao.countAlternatives() == 0) {
            listOf(
                "Take a short walk" to "Even three minutes helps reset your mind.",
                "Drink some water" to "A quiet pause for your body.",
                "Read a few pages" to "Pick up something calm nearby.",
                "Stretch for a minute" to "Relax your neck and shoulders.",
                "Spend time with someone" to "Send a kind message or say hello in person.",
                "Start a purposeful session" to "Choose one thing you want to focus on."
            ).forEach { (title, hint) ->
                dao.insertAlternative(HealthyAlternativeEntity(title = title, hint = hint))
            }
        }
    }

    // Wallet Apps
    suspend fun getWalletAppsNow(): List<WalletAppEntity> = dao.getWalletAppsNow()

    suspend fun addWalletApp(app: InstalledAppInfo) {
        dao.upsertWalletApp(
            WalletAppEntity(
                packageName = app.packageName,
                appLabel = app.label,
                category = "Shared Wallet",
                softCapMinutes = app.softCapMinutes
            )
        )
    }

    suspend fun updateWalletAppSoftCap(packageName: String, softCapMinutes: Int) {
        dao.updateWalletAppSoftCap(packageName, softCapMinutes.coerceIn(0, 240))
    }

    suspend fun removeWalletApp(packageName: String) {
        dao.removeWalletApp(packageName)
    }

    // Schedules (Day-of-Week + Time-of-Day)
    suspend fun getEnabledSchedulesNow(): List<InterventionScheduleEntity> =
        dao.getEnabledSchedulesNow()

    suspend fun saveSchedule(
        id: Long = 0,
        name: String,
        daysCsv: String,
        startMinuteOfDay: Int,
        endMinuteOfDay: Int,
        preferredStyle: InterruptionStyle,
        isEnabled: Boolean = true
    ): Long {
        return dao.upsertSchedule(
            InterventionScheduleEntity(
                id = id,
                name = name.trim().ifBlank { "Daily pause window" },
                daysCsv = daysCsv.ifBlank { "1,2,3,4,5,6,7" },
                startMinuteOfDay = startMinuteOfDay.coerceIn(0, 1439),
                endMinuteOfDay = endMinuteOfDay.coerceIn(0, 1439),
                preferredStyle = preferredStyle.name,
                isEnabled = isEnabled
            )
        )
    }

    suspend fun toggleSchedule(schedule: InterventionScheduleEntity) {
        dao.upsertSchedule(schedule.copy(isEnabled = !schedule.isEnabled))
    }

    suspend fun deleteSchedule(id: Long) = dao.deleteSchedule(id)

    // Purposeful Sessions
    suspend fun getActiveSession(): PurposefulSessionEntity? = dao.getActiveSession()

    suspend fun startSession(
        intention: String,
        description: String = "",
        category: String,
        targetMinutes: Int
    ): Long {
        return dao.insertSession(
            PurposefulSessionEntity(
                intention = intention.trim().ifBlank { "Quiet focus" },
                description = description.trim(),
                category = category.trim().ifBlank { "Focus" },
                targetMinutes = targetMinutes.coerceIn(5, 180),
                actualSeconds = 0,
                status = "ACTIVE",
                startedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun finishSession(
        id: Long,
        intention: String,
        description: String,
        category: String,
        targetMinutes: Int,
        actualSeconds: Int,
        completed: Boolean,
        reflection: String,
        startedAtMillis: Long
    ) {
        dao.updateSession(
            PurposefulSessionEntity(
                id = id,
                intention = intention,
                description = description,
                category = category,
                targetMinutes = targetMinutes,
                actualSeconds = actualSeconds,
                status = if (completed) "COMPLETED" else "ENDED_EARLY",
                reflection = reflection.trim(),
                startedAtMillis = startedAtMillis,
                endedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteSession(id: Long) = dao.deleteSession(id)

    // Interruptions & Bypass Log
    suspend fun logInterruptionOutcome(
        sourcePackage: String,
        appLabel: String,
        reason: String,
        outcome: String,
        styleUsed: String = "BREATHE",
        note: String,
        coolingSecondsTaken: Int
    ) {
        dao.insertInterruption(
            InterruptionEventEntity(
                sourcePackage = sourcePackage,
                appLabel = appLabel,
                reason = reason,
                outcome = outcome,
                styleUsed = styleUsed,
                note = note.trim(),
                coolingSecondsTaken = coolingSecondsTaken
            )
        )
    }

    // Return Cues
    suspend fun addReturnCue(title: String, prompt: String, triggerLabel: String) {
        dao.insertReturnCue(
            ReturnCueEntity(
                title = title.trim(),
                prompt = prompt.trim(),
                triggerLabel = triggerLabel.trim().ifBlank { "Anytime pause" },
                isEnabled = true
            )
        )
    }

    suspend fun toggleReturnCue(cue: ReturnCueEntity) {
        dao.updateReturnCue(cue.copy(isEnabled = !cue.isEnabled))
    }

    suspend fun deleteReturnCue(id: Long) = dao.deleteReturnCue(id)

    // Routines
    suspend fun addRoutine(name: String, period: String, timeLabel: String, firstStep: String): Long {
        val routineId = dao.insertRoutine(
            RoutineEntity(
                name = name.trim().ifBlank { "Daily routine" },
                period = period,
                scheduledTimeLabel = timeLabel.trim()
            )
        )
        if (firstStep.isNotBlank()) {
            dao.insertRoutineItem(
                RoutineItemEntity(
                    routineId = routineId,
                    title = firstStep.trim(),
                    durationMinutes = 10,
                    sortOrder = 0
                )
            )
        }
        return routineId
    }

    suspend fun toggleRoutine(routine: RoutineEntity) {
        dao.updateRoutine(routine.copy(isEnabled = !routine.isEnabled))
    }

    suspend fun deleteRoutine(id: Long) {
        dao.deleteItemsForRoutine(id)
        dao.deleteRoutine(id)
    }

    suspend fun addRoutineItem(routineId: Long, title: String, durationMinutes: Int, sortOrder: Int) {
        if (title.isBlank()) return
        dao.insertRoutineItem(
            RoutineItemEntity(
                routineId = routineId,
                title = title.trim(),
                durationMinutes = durationMinutes.coerceIn(1, 120),
                sortOrder = sortOrder
            )
        )
    }

    suspend fun toggleRoutineItemDoneToday(item: RoutineItemEntity) {
        val today = usageMonitor.todayDateKey()
        val done = item.lastCompletedDateKey == today
        dao.updateRoutineItem(
            item.copy(
                lastCompletedDateKey = if (done) "" else today,
                isSkippedToday = false
            )
        )
    }

    suspend fun skipRoutineItemToday(item: RoutineItemEntity) {
        dao.updateRoutineItem(item.copy(isSkippedToday = !item.isSkippedToday))
    }

    suspend fun toggleRoutineItemEnabled(item: RoutineItemEntity) {
        dao.updateRoutineItem(item.copy(isEnabled = !item.isEnabled))
    }

    suspend fun moveRoutineItem(item: RoutineItemEntity, swapWith: RoutineItemEntity) {
        dao.updateRoutineItem(item.copy(sortOrder = swapWith.sortOrder))
        dao.updateRoutineItem(swapWith.copy(sortOrder = item.sortOrder))
    }

    suspend fun deleteRoutineItem(id: Long) = dao.deleteRoutineItem(id)

    // Personal Goals
    suspend fun addGoal(title: String, note: String, targetDaysPerWeek: Int) {
        if (title.isBlank()) return
        dao.insertGoal(
            PersonalGoalEntity(
                title = title.trim(),
                note = note.trim(),
                targetDaysPerWeek = targetDaysPerWeek.coerceIn(1, 7)
            )
        )
    }

    suspend fun recordGoalCheckIn(goal: PersonalGoalEntity) {
        dao.updateGoal(
            goal.copy(checkInsThisWeek = (goal.checkInsThisWeek + 1).coerceAtMost(goal.targetDaysPerWeek))
        )
    }

    suspend fun toggleGoalActive(goal: PersonalGoalEntity) {
        dao.updateGoal(goal.copy(isActive = !goal.isActive))
    }

    suspend fun deleteGoal(id: Long) = dao.deleteGoal(id)

    // Private Journal
    suspend fun addJournalEntry(
        mood: String,
        intention: String,
        distraction: String,
        nextTime: String,
        linkedContext: String = "Check-in"
    ) {
        dao.insertJournalEntry(
            JournalEntryEntity(
                mood = mood.trim().ifBlank { "Calm" },
                intention = intention.trim(),
                distraction = distraction.trim(),
                nextTime = nextTime.trim(),
                linkedContext = linkedContext
            )
        )
    }

    suspend fun deleteJournalEntry(id: Long) = dao.deleteJournalEntry(id)

    // Healthy Alternatives
    suspend fun addAlternative(title: String, hint: String) {
        if (title.isBlank()) return
        dao.insertAlternative(HealthyAlternativeEntity(title = title.trim(), hint = hint.trim()))
    }

    suspend fun toggleAlternative(alt: HealthyAlternativeEntity) {
        dao.updateAlternative(alt.copy(isEnabled = !alt.isEnabled))
    }

    suspend fun deleteAlternative(id: Long) = dao.deleteAlternative(id)

    // Usage reads
    suspend fun readTodayUsage(walletPackages: Set<String>): TodayUsageSnapshot {
        val prefs = preferences.preferencesFlow.first()
        val snapshot = usageMonitor.queryTodayUsage(walletPackages, prefs.dailyResetHour)
        if (snapshot.hasAccess) {
            val startOfDay = ScheduleEvaluator.startOfCurrentWalletDayMillis(prefs.dailyResetHour)
            val walletUsed = snapshot.perAppMinutes
                .filterKeys { it in walletPackages }
                .values.sum()
            val completedSessions = dao.observeSessions().first().count {
                it.status == "COMPLETED" && (it.endedAtMillis ?: it.startedAtMillis) >= startOfDay
            }
            val pauses = dao.observeInterruptions().first().count {
                it.outcome == "STEPPED_AWAY" && it.timestampMillis >= startOfDay
            }
            dao.upsertSnapshot(
                DailySnapshotEntity(
                    dateKey = usageMonitor.todayDateKey(),
                    totalForegroundMinutes = snapshot.totalMinutes,
                    walletMinutesUsed = walletUsed,
                    walletBudgetMinutes = prefs.dailyWalletMinutes,
                    purposefulSessionsCount = completedSessions,
                    pausesTakenCount = pauses
                )
            )
        }
        return snapshot
    }

    suspend fun readLast7Days(walletPackages: Set<String>): List<DayUsagePoint> =
        usageMonitor.queryLast7Days(walletPackages)

    suspend fun queryLaunchableApps(
        selectedPackages: Set<String>,
        todayMinutesMap: Map<String, Int>,
        softCapsMap: Map<String, Int>
    ): List<InstalledAppInfo> = usageMonitor.queryLaunchableApps(selectedPackages, todayMinutesMap, softCapsMap)

    fun todayDateKey(): String = usageMonitor.todayDateKey()

    // Preferences
    suspend fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)
    suspend fun setProtectionMode(mode: ProtectionMode) = preferences.setProtectionMode(mode)
    suspend fun setInterruptionStyle(style: InterruptionStyle) = preferences.setInterruptionStyle(style)
    suspend fun setDailyWalletMinutes(minutes: Int) = preferences.setDailyWalletMinutes(minutes)
    suspend fun setDailyResetHour(hour: Int) = preferences.setDailyResetHour(hour)
    suspend fun setScrollThresholdMinutes(minutes: Int) = preferences.setScrollThresholdMinutes(minutes)
    suspend fun setCoolingOffSeconds(seconds: Int) = preferences.setCoolingOffSeconds(seconds)
    suspend fun setScrollInterruptionEnabled(enabled: Boolean) = preferences.setScrollInterruptionEnabled(enabled)
    suspend fun setInstantAppInterventionEnabled(enabled: Boolean) = preferences.setInstantAppInterventionEnabled(enabled)
    suspend fun setReInterventionEnabled(enabled: Boolean) = preferences.setReInterventionEnabled(enabled)
    suspend fun setShowHealthyAlternatives(enabled: Boolean) = preferences.setShowHealthyAlternatives(enabled)
    suspend fun setReturnCuesEnabled(enabled: Boolean) = preferences.setReturnCuesEnabled(enabled)
    suspend fun setQuietHours(enabled: Boolean, startMinute: Int, endMinute: Int) =
        preferences.setQuietHours(enabled, startMinute, endMinute)
    suspend fun setQuietPingsDuringSession(enabled: Boolean) = preferences.setQuietPingsDuringSession(enabled)
    suspend fun setReminderTime(hour: Int, minute: Int) = preferences.setReminderTime(hour, minute)
    suspend fun saveOnboardingChoices(goalsCsv: String, schedulePreset: String) =
        preferences.saveOnboardingChoices(goalsCsv, schedulePreset)
    suspend fun setOnboardingCompleted(completed: Boolean) = preferences.setOnboardingCompleted(completed)

    suspend fun buildLocalExportJson(): String {
        val prefs = preferences.preferencesFlow.first()
        val apps = dao.getWalletAppsNow()
        val sessions = dao.observeSessions().first()
        val events = dao.observeInterruptions().first()
        val cues = dao.observeReturnCues().first()
        val schedules = dao.observeSchedules().first()
        val routines = dao.observeRoutines().first()
        val routineItems = dao.observeRoutineItems().first()
        val goals = dao.observeGoals().first()
        val alternatives = dao.observeAlternatives().first()
        val journals = dao.getAllJournalEntriesNow()

        fun q(value: String): String = "\"${escapeJsonString(value)}\""
        fun StringBuilder.appendArray(name: String, items: List<String>, trailingComma: Boolean = true) {
            append("  \"$name\": [\n")
            items.forEachIndexed { idx, row ->
                append("    ").append(row)
                if (idx < items.lastIndex) append(",")
                append("\n")
            }
            append(if (trailingComma) "  ],\n" else "  ]\n")
        }

        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"app\": \"TOVI\",\n")
        sb.append("  \"storage\": \"local-only\",\n")
        sb.append("  \"exportedAtMillis\": ${System.currentTimeMillis()},\n")
        sb.append("  \"themeMode\": ${q(prefs.themeMode.name)},\n")
        sb.append("  \"protectionMode\": ${q(prefs.protectionMode.name)},\n")
        sb.append("  \"interruptionStyle\": ${q(prefs.interruptionStyle.name)},\n")
        sb.append("  \"dailyWalletMinutes\": ${prefs.dailyWalletMinutes},\n")
        sb.append("  \"dailyResetHour\": ${prefs.dailyResetHour},\n")
        sb.append("  \"scrollThresholdMinutes\": ${prefs.scrollThresholdMinutes},\n")
        sb.append("  \"coolingOffSeconds\": ${prefs.coolingOffSeconds},\n")
        sb.append("  \"quietHoursEnabled\": ${prefs.quietHoursEnabled},\n")
        sb.append("  \"quietHoursStartMinute\": ${prefs.quietHoursStartMinute},\n")
        sb.append("  \"quietHoursEndMinute\": ${prefs.quietHoursEndMinute},\n")
        sb.append("  \"quietPingsDuringSession\": ${prefs.quietPingsDuringSession},\n")
        sb.append("  \"walletAppsCount\": ${apps.size},\n")
        sb.append("  \"schedulesCount\": ${schedules.size},\n")
        sb.append("  \"routinesCount\": ${routines.size},\n")
        sb.append("  \"goalsCount\": ${goals.size},\n")
        sb.append("  \"purposefulSessionsCount\": ${sessions.size},\n")
        sb.append("  \"interruptionEventsCount\": ${events.size},\n")
        sb.append("  \"returnCuesCount\": ${cues.size},\n")
        sb.appendArray(
            "walletApps",
            apps.map {
                "{\"packageName\":${q(it.packageName)},\"appLabel\":${q(it.appLabel)},\"category\":${q(it.category)},\"softCapMinutes\":${it.softCapMinutes}}"
            }
        )
        sb.appendArray(
            "schedules",
            schedules.map {
                "{\"id\":${it.id},\"name\":${q(it.name)},\"daysCsv\":${q(it.daysCsv)},\"startMinuteOfDay\":${it.startMinuteOfDay},\"endMinuteOfDay\":${it.endMinuteOfDay},\"preferredStyle\":${q(it.preferredStyle)},\"isEnabled\":${it.isEnabled}}"
            }
        )
        sb.appendArray(
            "routines",
            routines.map {
                "{\"id\":${it.id},\"name\":${q(it.name)},\"period\":${q(it.period)},\"scheduledTimeLabel\":${q(it.scheduledTimeLabel)},\"isEnabled\":${it.isEnabled}}"
            }
        )
        sb.appendArray(
            "routineItems",
            routineItems.map {
                "{\"id\":${it.id},\"routineId\":${it.routineId},\"title\":${q(it.title)},\"durationMinutes\":${it.durationMinutes},\"sortOrder\":${it.sortOrder},\"isEnabled\":${it.isEnabled},\"lastCompletedDateKey\":${q(it.lastCompletedDateKey)},\"isSkippedToday\":${it.isSkippedToday}}"
            }
        )
        sb.appendArray(
            "goals",
            goals.map {
                "{\"id\":${it.id},\"title\":${q(it.title)},\"note\":${q(it.note)},\"targetDaysPerWeek\":${it.targetDaysPerWeek},\"checkInsThisWeek\":${it.checkInsThisWeek},\"isActive\":${it.isActive},\"createdAtMillis\":${it.createdAtMillis}}"
            }
        )
        sb.appendArray(
            "purposefulSessions",
            sessions.map {
                "{\"id\":${it.id},\"intention\":${q(it.intention)},\"description\":${q(it.description)},\"category\":${q(it.category)},\"targetMinutes\":${it.targetMinutes},\"actualSeconds\":${it.actualSeconds},\"status\":${q(it.status)},\"reflection\":${q(it.reflection)},\"startedAtMillis\":${it.startedAtMillis},\"endedAtMillis\":${it.endedAtMillis ?: "null"}}"
            }
        )
        sb.appendArray(
            "interruptionEvents",
            events.map {
                "{\"id\":${it.id},\"sourcePackage\":${q(it.sourcePackage)},\"appLabel\":${q(it.appLabel)},\"reason\":${q(it.reason)},\"outcome\":${q(it.outcome)},\"styleUsed\":${q(it.styleUsed)},\"note\":${q(it.note)},\"coolingSecondsTaken\":${it.coolingSecondsTaken},\"timestampMillis\":${it.timestampMillis}}"
            }
        )
        sb.appendArray(
            "returnCues",
            cues.map {
                "{\"id\":${it.id},\"title\":${q(it.title)},\"prompt\":${q(it.prompt)},\"triggerLabel\":${q(it.triggerLabel)},\"isEnabled\":${it.isEnabled},\"createdAtMillis\":${it.createdAtMillis}}"
            }
        )
        sb.appendArray(
            "healthyAlternatives",
            alternatives.map {
                "{\"id\":${it.id},\"title\":${q(it.title)},\"hint\":${q(it.hint)},\"isEnabled\":${it.isEnabled}}"
            }
        )
        sb.appendArray(
            "journalEntries",
            journals.map {
                "{\"id\":${it.id},\"mood\":${q(it.mood)},\"intention\":${q(it.intention)},\"distraction\":${q(it.distraction)},\"nextTime\":${q(it.nextTime)},\"linkedContext\":${q(it.linkedContext)},\"timestampMillis\":${it.timestampMillis}}"
            },
            trailingComma = false
        )
        sb.append("}")
        return sb.toString()
    }

    suspend fun clearAllLocalData() {
        dao.clearWalletApps()
        dao.clearSessions()
        dao.clearInterruptions()
        dao.clearSnapshots()
        dao.clearReturnCues()
        dao.clearSchedules()
        dao.clearRoutineItems()
        dao.clearRoutines()
        dao.clearGoals()
        dao.clearJournal()
        dao.clearAlternatives()
        preferences.resetDefaults()
        ensureStarterContent()
    }
}

fun escapeJsonString(value: String): String = buildString(value.length + 8) {
    for (ch in value) {
        when (ch) {
            '\\' -> append("\\\\")
            '"' -> append("\\\"")
            '\b' -> append("\\b")
            '\u000C' -> append("\\f")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else -> if (ch.code < 0x20) {
                append("\\u")
                append(ch.code.toString(16).padStart(4, '0'))
            } else {
                append(ch)
            }
        }
    }
}
