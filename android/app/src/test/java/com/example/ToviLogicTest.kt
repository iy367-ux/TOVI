package com.example

import com.example.data.local.InterventionScheduleEntity
import com.example.data.model.ActiveSessionState
import com.example.data.model.ProtectionHealthState
import com.example.data.model.ProtectionMode
import com.example.platform.InterventionGraceRegistry
import com.example.platform.ScheduleEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ToviLogicTest {

    @Test
    fun protectionMode_escalatesCalmnessAndCooling() {
        assertTrue(ProtectionMode.GENTLE.defaultCoolingOffSeconds < ProtectionMode.BALANCED.defaultCoolingOffSeconds)
        assertTrue(ProtectionMode.BALANCED.defaultCoolingOffSeconds < ProtectionMode.STRICT.defaultCoolingOffSeconds)
        assertTrue(ProtectionMode.GENTLE.graceMinutesAfterContinue > ProtectionMode.STRICT.graceMinutesAfterContinue)
    }

    @Test
    fun scheduleEvaluator_weekdayWindowMatchesCorrectly() {
        val weekdayWork = InterventionScheduleEntity(
            name = "Work",
            daysCsv = "1,2,3,4,5",
            startMinuteOfDay = 9 * 60,
            endMinuteOfDay = 17 * 60,
            preferredStyle = "INTENTION",
            isEnabled = true
        )
        // Wednesday 10:30 AM
        assertTrue(ScheduleEvaluator.isScheduleActiveAt(weekdayWork, isoDay = 3, minuteOfDay = 10 * 60 + 30))
        // Wednesday 6:00 PM
        assertFalse(ScheduleEvaluator.isScheduleActiveAt(weekdayWork, isoDay = 3, minuteOfDay = 18 * 60))
        // Saturday 10:30 AM
        assertFalse(ScheduleEvaluator.isScheduleActiveAt(weekdayWork, isoDay = 6, minuteOfDay = 10 * 60 + 30))
    }

    @Test
    fun scheduleEvaluator_overnightWindowWrapsPreviousDay() {
        val fridayNight = InterventionScheduleEntity(
            name = "Sleep",
            daysCsv = "5", // Friday only
            startMinuteOfDay = 22 * 60,
            endMinuteOfDay = 7 * 60,
            preferredStyle = "BREATHE",
            isEnabled = true
        )
        // Friday 11:00 PM
        assertTrue(ScheduleEvaluator.isScheduleActiveAt(fridayNight, isoDay = 5, minuteOfDay = 23 * 60))
        // Saturday 2:00 AM (belongs to Friday overnight window)
        assertTrue(ScheduleEvaluator.isScheduleActiveAt(fridayNight, isoDay = 6, minuteOfDay = 2 * 60))
        // Saturday 8:00 AM (ended)
        assertFalse(ScheduleEvaluator.isScheduleActiveAt(fridayNight, isoDay = 6, minuteOfDay = 8 * 60))
        // Friday 8:00 PM (not started)
        assertFalse(ScheduleEvaluator.isScheduleActiveAt(fridayNight, isoDay = 5, minuteOfDay = 20 * 60))
    }

    @Test
    fun scheduleEvaluator_customResetHourMovesStartBackBeforeReset() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 10, 2, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = ScheduleEvaluator.startOfCurrentWalletDayMillis(resetHour = 4, nowMillis = cal.timeInMillis)
        val startCal = Calendar.getInstance().apply { timeInMillis = start }
        assertEquals(9, startCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(4, startCal.get(Calendar.HOUR_OF_DAY))
    }

    @Test
    fun graceRegistry_grantsAndClearsGraceWindow() {
        InterventionGraceRegistry.clearAll()
        assertFalse(InterventionGraceRegistry.isInGraceWindow("com.example.social"))
        InterventionGraceRegistry.grantGrace("com.example.social", durationMinutes = 5)
        assertTrue(InterventionGraceRegistry.isInGraceWindow("com.example.social"))
        InterventionGraceRegistry.clearAll()
        assertFalse(InterventionGraceRegistry.isInGraceWindow("com.example.social"))
    }

    @Test
    fun protectionHealth_readinessAndSummaryUpdateCorrectly() {
        val empty = ProtectionHealthState()
        assertEquals(0f, empty.readinessFraction, 0.001f)
        val partial = ProtectionHealthState(
            hasUsageAccess = true,
            hasAccessibilityEnabled = true,
            hasNotificationPermission = true,
            trackedWalletAppCount = 2
        )
        assertTrue(partial.readinessFraction > 0.6f)
        assertEquals(3, partial.activeCount)
    }

    @Test
    fun activeSession_progressMatchesElapsedTime() {
        val session = ActiveSessionState(
            id = 1L,
            intention = "Read",
            category = "Reading",
            targetDurationMinutes = 20,
            remainingSeconds = 600,
            isPaused = false,
            startedAtMillis = 0L
        )
        assertEquals(0.5f, session.progress, 0.001f)
    }

    @Test
    fun protectionHealth_summaryDistinguishesAppPauseAndUsageAccess() {
        val none = ProtectionHealthState()
        assertTrue(none.summaryLabel.contains("Two separate optional switches"))

        val onlyPause = ProtectionHealthState(hasAccessibilityEnabled = true)
        assertTrue(onlyPause.summaryLabel.contains("App Pause is on"))
        assertTrue(onlyPause.summaryLabel.contains("Usage Access"))

        val onlyUsage = ProtectionHealthState(hasUsageAccess = true)
        assertTrue(onlyUsage.summaryLabel.contains("Usage Access is on"))
        assertTrue(onlyUsage.summaryLabel.contains("App Pause"))

        val all = ProtectionHealthState(
            hasAccessibilityEnabled = true,
            hasUsageAccess = true,
            hasNotificationPermission = true
        )
        assertTrue(all.summaryLabel.contains("ready"))
    }

    @Test
    fun widgetRemainingSeconds_subtractsElapsedWhenRunningAndHoldsWhenPaused() {
        val running = com.example.widgets.computeRemainingSessionSeconds(
            targetMinutes = 25,
            startedAtMillis = 1_000L,
            runtimeSessionId = 7L,
            activeSessionId = 7L,
            runtimeIsPaused = false,
            runtimeRemainingSeconds = 1_000,
            runtimeLastSyncedAtMillis = 10_000L,
            nowMillis = 70_000L // 60 seconds elapsed since sync
        )
        assertEquals(940, running)

        val paused = com.example.widgets.computeRemainingSessionSeconds(
            targetMinutes = 25,
            startedAtMillis = 1_000L,
            runtimeSessionId = 7L,
            activeSessionId = 7L,
            runtimeIsPaused = true,
            runtimeRemainingSeconds = 1_000,
            runtimeLastSyncedAtMillis = 10_000L,
            nowMillis = 310_000L // 5 minutes later while paused
        )
        assertEquals(1_000, paused)

        val fallback = com.example.widgets.computeRemainingSessionSeconds(
            targetMinutes = 10,
            startedAtMillis = 0L,
            runtimeSessionId = 99L,
            activeSessionId = 7L,
            runtimeIsPaused = false,
            runtimeRemainingSeconds = 500,
            runtimeLastSyncedAtMillis = 5_000L,
            nowMillis = 120_000L
        )
        assertEquals(480, fallback)
    }

    @Test
    fun anchoredCountdown_computesWallClockRemainingWithoutDrift() {
        assertEquals(
            1_440,
            com.example.ui.computeAnchoredRemainingSeconds(
                remainingAtAnchorSeconds = 1_500,
                anchorMillis = 10_000L,
                nowMillis = 70_000L
            )
        )
        assertEquals(
            0,
            com.example.ui.computeAnchoredRemainingSeconds(
                remainingAtAnchorSeconds = 15,
                anchorMillis = 10_000L,
                nowMillis = 90_000L
            )
        )
    }

    @Test
    fun escapeJsonString_escapesQuotesBackslashesAndControlChars() {
        val raw = "hi \"there\" \\ line1\nline2\r\t\b\u000C\u0007"
        val escaped = com.example.data.repository.escapeJsonString(raw)
        assertEquals("hi \\\"there\\\" \\\\ line1\\nline2\\r\\t\\b\\f\\u0007", escaped)
    }

    @Test
    fun continuousUsageTracker_resetsOnPauseStopScreenOffAndHomeSwitch() {
        val base = 1_700_000_000_000L
        val tracker = com.example.platform.ContinuousUsageTracker(
            selfPackage = "com.aistudio.tovi.fkrmwz",
            walletPackages = setOf("com.social.app")
        )
        // Open wallet app at t=0
        tracker.onEvent(com.example.platform.UsageEventKind.RESUMED, "com.social.app", base)
        assertEquals(5, tracker.continuousMinutesAt(base + 5 * 60_000L))

        // Lock screen at t=5m -> streak resets immediately
        tracker.onEvent(com.example.platform.UsageEventKind.SCREEN_OFF, null, base + 5 * 60_000L)
        assertEquals(0, tracker.continuousMinutesAt(base + 25 * 60_000L))

        // Reopen wallet app at t=30m, then switch to home launcher at t=32m
        tracker.onEvent(com.example.platform.UsageEventKind.RESUMED, "com.social.app", base + 30 * 60_000L)
        assertEquals(2, tracker.continuousMinutesAt(base + 32 * 60_000L))
        tracker.onEvent(com.example.platform.UsageEventKind.RESUMED, "com.android.launcher", base + 32 * 60_000L)
        assertEquals(0, tracker.continuousMinutesAt(base + 45 * 60_000L))

        // Reopen wallet app at t=50m, pause it at t=54m
        tracker.onEvent(com.example.platform.UsageEventKind.RESUMED, "com.social.app", base + 50 * 60_000L)
        tracker.onEvent(com.example.platform.UsageEventKind.PAUSED, "com.social.app", base + 54 * 60_000L)
        assertEquals(0, tracker.continuousMinutesAt(base + 70 * 60_000L))
    }
}
