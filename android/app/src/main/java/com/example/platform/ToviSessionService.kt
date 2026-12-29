package com.example.platform

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import com.example.ToviApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class ToviSessionService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickJob: Job? = null
    private var lastScrollAlertAtMillis: Long = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                _isRunning.value = false
                tickJob?.cancel()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START_OR_UPDATE -> {
                val intention = intent.getStringExtra(EXTRA_INTENTION) ?: "Purposeful Session"
                val remainingSeconds = intent.getIntExtra(EXTRA_REMAINING_SECONDS, 25 * 60)
                val isPaused = intent.getBooleanExtra(EXTRA_IS_PAUSED, false)

                val notification = ToviNotificationHelper.buildSessionOngoingNotification(
                    this,
                    intention,
                    formatDuration(remainingSeconds),
                    isPaused
                )

                try {
                    val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                    } else {
                        0
                    }
                    ServiceCompat.startForeground(
                        this,
                        ToviNotificationHelper.NOTIFICATION_ID_SESSION,
                        notification,
                        fgsType
                    )
                    _isRunning.value = true
                } catch (_: Exception) {
                    _isRunning.value = false
                    stopSelf()
                    return START_NOT_STICKY
                }

                startGentleUsageCheck()
            }
        }
        return START_NOT_STICKY
    }

    private fun startGentleUsageCheck() {
        tickJob?.cancel()
        tickJob = serviceScope.launch {
            val container = (applicationContext as? ToviApplication)?.container ?: return@launch
            while (isActive) {
                delay(60_000L)
                val prefs = container.preferences.preferencesFlow.first()
                if (!prefs.scrollInterruptionEnabled) continue
                if (!SystemPermissionHelper.hasUsageAccess(this@ToviSessionService)) continue
                if (ScheduleEvaluator.isWithinQuietHours(
                        prefs.quietHoursEnabled,
                        prefs.quietHoursStartMinute,
                        prefs.quietHoursEndMinute
                    )
                ) continue

                val walletApps = container.repository.getWalletAppsNow()
                val usage = container.usageMonitor.queryTodayUsage(
                    walletApps.map { it.packageName }.toSet(),
                    prefs.dailyResetHour
                )
                val now = System.currentTimeMillis()
                val cooldownElapsed = (now - lastScrollAlertAtMillis) > 15 * 60_000L
                if (cooldownElapsed && usage.continuousMinutes >= prefs.scrollThresholdMinutes) {
                    lastScrollAlertAtMillis = now
                    val appLabel = usage.lastActiveLabel ?: "your current app"
                    ToviNotificationHelper.postCalmCueNotification(
                        context = this@ToviSessionService,
                        title = "You've been here a little while",
                        message = "You've spent ${usage.continuousMinutes} min in $appLabel. Tap to pause or return to your session.",
                        reason = "RE_INTERVENTION",
                        appLabel = appLabel
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        _isRunning.value = false
        tickJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START_OR_UPDATE = "com.example.tovi.ACTION_START_OR_UPDATE"
        const val ACTION_STOP = "com.example.tovi.ACTION_STOP"
        const val EXTRA_INTENTION = "extra_intention"
        const val EXTRA_REMAINING_SECONDS = "extra_remaining_seconds"
        const val EXTRA_IS_PAUSED = "extra_is_paused"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun startOrUpdate(
            context: Context,
            intention: String,
            remainingSeconds: Int,
            isPaused: Boolean
        ) {
            val intent = Intent(context, ToviSessionService::class.java).apply {
                action = ACTION_START_OR_UPDATE
                putExtra(EXTRA_INTENTION, intention)
                putExtra(EXTRA_REMAINING_SECONDS, remainingSeconds)
                putExtra(EXTRA_IS_PAUSED, isPaused)
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (_: Exception) {
                // Gracefully avoid crashing if background start is restricted by OEM.
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, ToviSessionService::class.java).apply {
                action = ACTION_STOP
            }
            try {
                context.startService(intent)
            } catch (_: Exception) {
                // Safe no-op if service is already stopped.
            }
        }

        private fun formatDuration(totalSeconds: Int): String {
            val mins = (totalSeconds / 60).coerceAtLeast(0)
            val secs = (totalSeconds % 60).coerceAtLeast(0)
            return if (mins > 0) "${mins}m ${secs.toString().padStart(2, '0')}s" else "${secs}s"
        }
    }
}
