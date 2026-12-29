package com.example.platform

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.view.accessibility.AccessibilityEvent
import com.example.InterruptionActivity
import com.example.ToviApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Real Android AccessibilityService that listens ONLY to window-state changes
 * (never reading screen text, passwords, or private content) so TOVI can
 * intervene immediately when a protected app opens and re-check after the
 * user's chosen time window.
 */
class ToviAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var lastForegroundPackage: String? = null
    private var foregroundStartedAtMillis: Long = 0L
    private var reInterventionJob: Job? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        startReInterventionMonitor()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return

        // Ignore TOVI itself, system UI, launchers, and keyboards
        if (pkg == packageName || pkg.startsWith("com.android.systemui") || pkg == "android") return

        if (pkg == lastForegroundPackage) return
        lastForegroundPackage = pkg
        foregroundStartedAtMillis = System.currentTimeMillis()

        serviceScope.launch {
            evaluateAppLaunch(pkg)
        }
    }

    private suspend fun evaluateAppLaunch(pkg: String) {
        val container = (applicationContext as? ToviApplication)?.container ?: return
        val prefs = container.preferences.preferencesFlow.first()
        if (!prefs.instantAppInterventionEnabled) return

        val walletApps = container.repository.getWalletAppsNow()
        val matchedApp = walletApps.firstOrNull { it.packageName == pkg } ?: return

        // Respect day-of-week & time-of-day schedules if any enabled schedule exists
        val enabledSchedules = container.repository.getEnabledSchedulesNow()
        val activeSchedule = if (enabledSchedules.isNotEmpty()) {
            ScheduleEvaluator.findActiveSchedule(enabledSchedules)
                ?: return // Outside user's chosen active days/hours
        } else {
            null
        }

        // Respect active grace window after Continue / Emergency Bypass
        if (InterventionGraceRegistry.isInGraceWindow(pkg)) return
        if (!InterventionGraceRegistry.canPromptNow(pkg, minCooldownMs = 8_000L)) return

        // Determine reason: wallet depleted, app soft cap reached, or normal app-open pause
        val walletPkgs = walletApps.map { it.packageName }.toSet()
        val usage = container.usageMonitor.queryTodayUsage(walletPkgs, prefs.dailyResetHour)
        val walletUsed = usage.perAppMinutes.filterKeys { it in walletPkgs }.values.sum()
        val appUsed = usage.perAppMinutes[pkg] ?: 0

        val reason = when {
            usage.hasAccess && walletUsed >= prefs.dailyWalletMinutes -> "WALLET_LOW"
            usage.hasAccess && matchedApp.softCapMinutes > 0 && appUsed >= matchedApp.softCapMinutes ->
                "APP_CAP_REACHED"
            else -> "APP_OPEN"
        }

        val chosenStyle = activeSchedule?.style ?: prefs.interruptionStyle
        InterventionGraceRegistry.markPrompted(pkg)

        launchInterruptionActivity(
            sourcePackage = pkg,
            appLabel = matchedApp.appLabel,
            reason = reason,
            styleName = chosenStyle.name,
            coolingSeconds = prefs.coolingOffSeconds
        )
    }

    private fun startReInterventionMonitor() {
        reInterventionJob?.cancel()
        reInterventionJob = serviceScope.launch {
            while (isActive) {
                delay(45_000L)
                val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
                if (powerManager != null && !powerManager.isInteractive) {
                    foregroundStartedAtMillis = System.currentTimeMillis()
                    continue
                }
                val pkg = lastForegroundPackage ?: continue
                if (pkg == packageName) continue

                val container = (applicationContext as? ToviApplication)?.container ?: continue
                val prefs = container.preferences.preferencesFlow.first()
                if (!prefs.reInterventionEnabled) continue

                val walletApps = container.repository.getWalletAppsNow()
                val matchedApp = walletApps.firstOrNull { it.packageName == pkg } ?: continue

                // Skip during Quiet Hours unless it's a Strict mode check
                val quietNow = ScheduleEvaluator.isWithinQuietHours(
                    prefs.quietHoursEnabled,
                    prefs.quietHoursStartMinute,
                    prefs.quietHoursEndMinute
                )
                if (quietNow && prefs.protectionMode.name != "STRICT") continue

                val enabledSchedules = container.repository.getEnabledSchedulesNow()
                if (enabledSchedules.isNotEmpty() && ScheduleEvaluator.findActiveSchedule(enabledSchedules) == null) {
                    continue
                }

                if (InterventionGraceRegistry.isInGraceWindow(pkg)) continue

                val elapsedMinutes = ((System.currentTimeMillis() - foregroundStartedAtMillis) / 60_000L).toInt()
                if (elapsedMinutes >= prefs.scrollThresholdMinutes &&
                    InterventionGraceRegistry.canPromptNow(pkg, minCooldownMs = 120_000L)
                ) {
                    InterventionGraceRegistry.markPrompted(pkg)
                    foregroundStartedAtMillis = System.currentTimeMillis()
                    val style = enabledSchedules.let { ScheduleEvaluator.findActiveSchedule(it)?.style }
                        ?: prefs.interruptionStyle
                    launchInterruptionActivity(
                        sourcePackage = pkg,
                        appLabel = matchedApp.appLabel,
                        reason = "RE_INTERVENTION",
                        styleName = style.name,
                        coolingSeconds = prefs.coolingOffSeconds
                    )
                }
            }
        }
    }

    private fun launchInterruptionActivity(
        sourcePackage: String,
        appLabel: String,
        reason: String,
        styleName: String,
        coolingSeconds: Int
    ) {
        val intent = Intent(this, InterruptionActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(InterruptionActivity.EXTRA_PACKAGE, sourcePackage)
            putExtra(InterruptionActivity.EXTRA_APP_LABEL, appLabel)
            putExtra(InterruptionActivity.EXTRA_REASON, reason)
            putExtra(InterruptionActivity.EXTRA_STYLE, styleName)
            putExtra(InterruptionActivity.EXTRA_COOLING_SECONDS, coolingSeconds)
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            // Fallback to a gentle notification if system blocks launch
            ToviNotificationHelper.postCalmCueNotification(
                context = this,
                title = "Pause before $appLabel?",
                message = "Take a moment to check if this is how you want to spend your time.",
                reason = reason,
                appLabel = appLabel
            )
        }
    }

    override fun onInterrupt() {
        // No continuous audio or gestures held.
    }

    override fun onDestroy() {
        reInterventionJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }
}
