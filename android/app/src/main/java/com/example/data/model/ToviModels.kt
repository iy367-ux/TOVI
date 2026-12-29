package com.example.data.model

enum class ThemeMode(val label: String, val subtitle: String) {
    FOREST_CALM("Forest Calm", "Deep pine night theme"),
    BOTANICAL_LIGHT("Botanical Light", "Warm paper daylight theme"),
    SYSTEM("Match phone", "Follow your phone setting")
}

enum class ProtectionMode(
    val title: String,
    val summary: String,
    val defaultScrollMinutes: Int,
    val defaultCoolingOffSeconds: Int,
    val graceMinutesAfterContinue: Int,
    val bypassCooldownNote: String,
    val canDo: String,
    val cannotDo: String
) {
    GENTLE(
        title = "Gentle",
        summary = "Soft reminders and short pauses. Great while building calmer habits.",
        defaultScrollMinutes = 25,
        defaultCoolingOffSeconds = 10,
        graceMinutesAfterContinue = 15,
        bypassCooldownNote = "A short breath before you continue.",
        canDo = "Sends friendly pauses when you open chosen apps or scroll for a while.",
        cannotDo = "Does not lock your phone or block emergency calls."
    ),
    BALANCED(
        title = "Balanced",
        summary = "Clear pauses when opening apps and steady check-ins as time passes.",
        defaultScrollMinutes = 15,
        defaultCoolingOffSeconds = 20,
        graceMinutesAfterContinue = 10,
        bypassCooldownNote = "20-second pause and a quick reason check.",
        canDo = "Interrupts chosen apps right when they open and re-checks after your chosen limit.",
        cannotDo = "Does not prevent essential apps or turn off your phone."
    ),
    STRICT(
        title = "Strict",
        summary = "Longer pauses and firmer reminders during your chosen focus hours.",
        defaultScrollMinutes = 10,
        defaultCoolingOffSeconds = 40,
        graceMinutesAfterContinue = 5,
        bypassCooldownNote = "40-second calm pause before Emergency Bypass.",
        canDo = "Pauses chosen apps right away, respects daily limits, and asks again quickly.",
        cannotDo = "Emergency Bypass is always available because you stay in control."
    )
}

enum class InterruptionStyle(
    val title: String,
    val shortLabel: String,
    val description: String
) {
    BREATHE(
        title = "Breathe",
        shortLabel = "Breathe",
        description = "Take a slow breath before deciding to open the app."
    ),
    INTENTION(
        title = "Set an intention",
        shortLabel = "Intention",
        description = "Choose why you are opening the app right now."
    ),
    QUICK_REFLECTION(
        title = "Quick reflection",
        shortLabel = "Reflect",
        description = "A simple check: is this what you wanted to do?"
    ),
    ROTATE_RESET(
        title = "Rotate and reset",
        shortLabel = "Rotate",
        description = "Gently tilt or turn your phone to pause autopilot."
    ),
    GUIDED_478(
        title = "4-7-8 breathing",
        shortLabel = "4-7-8",
        description = "Guided calm rhythm: breathe in 4s, hold 7s, breathe out 8s."
    ),
    PERSONAL_REFLECTION(
        title = "Personal reflection",
        shortLabel = "Check-in",
        description = "Optional check-in about how you feel and what matters right now."
    )
}

enum class ToviTab(val label: String) {
    HOME("Home"),
    SESSIONS("Sessions"),
    INSIGHTS("Insights"),
    SETTINGS("Settings")
}

enum class SettingsSection(val title: String, val subtitle: String) {
    PROTECTION("Protection & Health", "Modes, permissions & live app pause"),
    APPS("Apps & Time Wallet", "Choose apps, daily limit & soft caps"),
    INTERRUPTIONS("Interruptions & Timing", "Pause style, days, hours & re-check"),
    CUES("Return Cues & Quiet Hours", "Friendly reminders & silent times"),
    ALTERNATIVES("Healthy Alternatives", "Ideas when you step away"),
    APPEARANCE("Themes & Display", "Forest Calm & Botanical Light"),
    PRIVACY("Privacy & Your Data", "Export journal, clear data & honesty")
}

enum class OverlayScreen {
    INTERRUPTION,
    APP_PICKER,
    CREATE_SESSION,
    CREATE_CUE,
    CREATE_ROUTINE,
    CREATE_GOAL,
    CREATE_JOURNAL,
    CREATE_SCHEDULE,
    WALLET_DETAIL
}

enum class RoutinePeriod(val label: String) {
    MORNING("Morning"),
    AFTERNOON("Afternoon"),
    EVENING("Evening"),
    CUSTOM("Custom")
}

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isSelectedInWallet: Boolean = false,
    val todayUsageMinutes: Int = 0,
    val softCapMinutes: Int = 0
)

data class DayUsagePoint(
    val dateKey: String,
    val dayLabel: String,
    val totalMinutes: Int,
    val walletMinutes: Int,
    val isToday: Boolean = false
)

data class ProtectionHealthState(
    val hasUsageAccess: Boolean = false,
    val hasAccessibilityEnabled: Boolean = false,
    val hasNotificationListener: Boolean = false,
    val hasNotificationPermission: Boolean = false,
    val isBatteryUnrestricted: Boolean = false,
    val isSessionServiceActive: Boolean = false,
    val trackedWalletAppCount: Int = 0,
    val quietPingCountToday: Int = 0,
    val localStorageReady: Boolean = true,
    val lastRefreshedMillis: Long = 0L
) {
    val readinessFraction: Float
        get() {
            val checks = listOf(
                hasUsageAccess,
                hasAccessibilityEnabled,
                hasNotificationPermission,
                isBatteryUnrestricted,
                trackedWalletAppCount > 0
            )
            return checks.count { it }.toFloat() / checks.size
        }

    val activeCount: Int
        get() = listOf(
            hasUsageAccess,
            hasAccessibilityEnabled,
            hasNotificationPermission,
            hasNotificationListener,
            isBatteryUnrestricted
        ).count { it }

    val summaryLabel: String
        get() = when {
            hasUsageAccess && hasAccessibilityEnabled && hasNotificationPermission ->
                "Both App Pause and Usage Access are ready on this phone."
            hasAccessibilityEnabled ->
                "App Pause is on. Add Usage Access to count daily app minutes."
            hasUsageAccess ->
                "Usage Access is on. Add App Pause to pause chosen apps when they open."
            else ->
                "Two separate optional switches help TOVI pause apps and count daily minutes."
        }
}

data class ActiveSessionState(
    val id: Long,
    val intention: String,
    val description: String = "",
    val category: String,
    val targetDurationMinutes: Int,
    val remainingSeconds: Int,
    val isPaused: Boolean,
    val startedAtMillis: Long,
    val accumulatedPausedMillis: Long = 0L,
    val pausedAtMillis: Long? = null
) {
    val progress: Float
        get() {
            val total = (targetDurationMinutes * 60).coerceAtLeast(1)
            return 1f - (remainingSeconds.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        }
}

data class ToviPreferencesState(
    val themeMode: ThemeMode = ThemeMode.FOREST_CALM,
    val protectionMode: ProtectionMode = ProtectionMode.BALANCED,
    val interruptionStyle: InterruptionStyle = InterruptionStyle.BREATHE,
    val dailyWalletMinutes: Int = 90,
    val dailyResetHour: Int = 0, // 0 = midnight
    val scrollThresholdMinutes: Int = 15,
    val coolingOffSeconds: Int = 20,
    val scrollInterruptionEnabled: Boolean = true,
    val instantAppInterventionEnabled: Boolean = true,
    val reInterventionEnabled: Boolean = true,
    val showHealthyAlternativesAfterPause: Boolean = true,
    val returnCuesEnabled: Boolean = true,
    val quietHoursEnabled: Boolean = false,
    val quietHoursStartMinute: Int = 22 * 60, // 22:00
    val quietHoursEndMinute: Int = 7 * 60,    // 07:00
    val quietPingsDuringSession: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val onboardingCompleted: Boolean = false,
    val onboardingGoalsCsv: String = "",
    val onboardingSchedulePreset: String = "ALL_DAY"
)
