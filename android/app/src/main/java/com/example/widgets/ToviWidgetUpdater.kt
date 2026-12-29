package com.example.widgets

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Coordinates battery-conscious, event-driven updates across all 5 TOVI home-screen widgets
 * whenever persisted app data changes, the day rolls over, or the device restarts.
 */
object ToviWidgetUpdater {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun refreshAllWidgetsAsync(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            refreshAllWidgets(appContext)
        }
    }

    suspend fun refreshAllWidgets(context: Context) {
        runCatching { SmallTimeWalletWidget().updateAll(context) }
        runCatching { MediumTimeWalletWidget().updateAll(context) }
        runCatching { LargeDailyOverviewWidget().updateAll(context) }
        runCatching { PurposefulSessionWidget().updateAll(context) }
        runCatching { QuickActionWidget().updateAll(context) }
    }
}

/**
 * Refreshes widgets cleanly after device reboot, date rollover, or clock/timezone changes
 * without running any continuous background polling loop.
 */
class ToviWidgetUpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_DATE_CHANGED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val pending = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    ToviWidgetUpdater.refreshAllWidgets(context.applicationContext)
                } finally {
                    pending.finish()
                }
            }
        }
    }
}
