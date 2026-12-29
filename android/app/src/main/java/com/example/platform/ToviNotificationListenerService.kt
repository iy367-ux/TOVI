package com.example.platform

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.ToviApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Privacy-respecting local NotificationListenerService.
 * Strictly counts notification pings from user-selected Wallet apps —
 * it NEVER reads, stores, or transmits notification titles or message text.
 */
class ToviNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val pkg = sbn?.packageName ?: return
        if (pkg == packageName) return

        serviceScope.launch {
            val container = (applicationContext as? ToviApplication)?.container ?: return@launch
            val walletApps = container.repository.getWalletAppsNow()
            if (walletApps.none { it.packageName == pkg }) return@launch

            val todayKey = container.repository.todayDateKey()
            val updatedCount = container.preferences.incrementQuietPingCount(todayKey)
            _quietPingCountToday.value = updatedCount

            val prefs = container.preferences.preferencesFlow.first()
            val activeSession = container.repository.getActiveSession()
            val runtime = if (activeSession != null) {
                com.example.widgets.ToviWidgetPreferences.getSessionRuntime(applicationContext)
            } else {
                null
            }
            val isSessionActivelyRunning = activeSession != null &&
                !(runtime != null && runtime.sessionId == activeSession.id && runtime.isPaused)
            val quietNow = ScheduleEvaluator.isWithinQuietHours(
                prefs.quietHoursEnabled,
                prefs.quietHoursStartMinute,
                prefs.quietHoursEndMinute
            )
            // Optional gentle snooze only when explicitly turned on by the user
            if (prefs.quietPingsDuringSession && (isSessionActivelyRunning || quietNow)) {
                try {
                    snoozeNotification(sbn.key, 30 * 60_000L)
                } catch (_: Exception) {
                    // Safe fallback on OEMs that disallow snooze
                }
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private val _quietPingCountToday = MutableStateFlow(0)
        val quietPingCountToday: StateFlow<Int> = _quietPingCountToday.asStateFlow()

        fun seedCount(count: Int) {
            _quietPingCountToday.value = count
        }

        fun resetCount() {
            _quietPingCountToday.value = 0
        }
    }
}
