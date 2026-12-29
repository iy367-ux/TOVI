package com.example.widgets

import android.content.Context
import android.content.Intent
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionStartActivity
import com.example.MainActivity
import com.example.ToviApplication
import com.example.data.model.OverlayScreen
import com.example.data.model.SettingsSection
import com.example.data.model.ToviTab
import com.example.platform.ToviSessionService

object ToviWidgetDeepLinks {
    const val EXTRA_TARGET_TAB = "widget_target_tab"
    const val EXTRA_TARGET_OVERLAY = "widget_target_overlay"
    const val EXTRA_TARGET_SETTINGS_SECTION = "widget_target_settings_section"

    fun openAppAction(
        context: Context,
        tab: ToviTab = ToviTab.HOME,
        overlay: OverlayScreen? = null,
        settingsSection: SettingsSection? = null
    ) = actionStartActivity(
        Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_TARGET_TAB, tab.name)
            if (overlay != null) putExtra(EXTRA_TARGET_OVERLAY, overlay.name)
            if (settingsSection != null) putExtra(EXTRA_TARGET_SETTINGS_SECTION, settingsSection.name)
        }
    )
}

object WidgetActionKeys {
    val SessionMinutes = ActionParameters.Key<Int>("session_minutes")
}

class RefreshWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        ToviWidgetUpdater.refreshAllWidgets(context)
    }
}

class StartQuickSessionAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val minutes = (parameters[WidgetActionKeys.SessionMinutes] ?: 25).coerceIn(5, 120)
        val app = context.applicationContext as ToviApplication
        val existing = app.container.repository.getActiveSession()
        if (existing == null) {
            val id = app.container.repository.startSession(
                intention = "Quiet focus",
                description = "Started from home-screen widget",
                category = "Personal",
                targetMinutes = minutes
            )
            val remainingSec = minutes * 60
            ToviWidgetPreferences.saveSessionRuntime(context, id, isPaused = false, remainingSeconds = remainingSec)
            ToviSessionService.startOrUpdate(context, "Quiet focus", remainingSec, isPaused = false)
        }
        ToviWidgetUpdater.refreshAllWidgets(context)
    }
}

fun computeRemainingSessionSeconds(
    targetMinutes: Int,
    startedAtMillis: Long,
    runtimeSessionId: Long,
    activeSessionId: Long,
    runtimeIsPaused: Boolean,
    runtimeRemainingSeconds: Int,
    runtimeLastSyncedAtMillis: Long,
    nowMillis: Long
): Int {
    val targetSec = (targetMinutes * 60).coerceAtLeast(0)
    return if (runtimeSessionId == activeSessionId && runtimeLastSyncedAtMillis > 0L) {
        if (runtimeIsPaused) {
            runtimeRemainingSeconds.coerceIn(0, targetSec)
        } else {
            val deltaSec = ((nowMillis - runtimeLastSyncedAtMillis) / 1000L).toInt().coerceAtLeast(0)
            (runtimeRemainingSeconds - deltaSec).coerceIn(0, targetSec)
        }
    } else {
        val elapsedSec = ((nowMillis - startedAtMillis) / 1000L).toInt().coerceAtLeast(0)
        (targetSec - elapsedSec).coerceIn(0, targetSec)
    }
}

class TogglePauseSessionAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val app = context.applicationContext as ToviApplication
        val active = app.container.repository.getActiveSession() ?: run {
            ToviWidgetPreferences.clearSessionRuntime(context)
            ToviWidgetUpdater.refreshAllWidgets(context)
            return
        }
        val now = System.currentTimeMillis()
        val runtime = ToviWidgetPreferences.getSessionRuntime(context)
        val currentRemaining = computeRemainingSessionSeconds(
            targetMinutes = active.targetMinutes,
            startedAtMillis = active.startedAtMillis,
            runtimeSessionId = runtime.sessionId,
            activeSessionId = active.id,
            runtimeIsPaused = runtime.isPaused,
            runtimeRemainingSeconds = runtime.remainingSeconds,
            runtimeLastSyncedAtMillis = runtime.lastSyncedAtMillis,
            nowMillis = now
        )

        val nextPaused = if (runtime.sessionId == active.id) !runtime.isPaused else true
        ToviWidgetPreferences.saveSessionRuntime(
            context = context,
            sessionId = active.id,
            isPaused = nextPaused,
            remainingSeconds = currentRemaining,
            nowMillis = now
        )
        ToviSessionService.startOrUpdate(context, active.intention, currentRemaining, isPaused = nextPaused)
        ToviWidgetUpdater.refreshAllWidgets(context)
    }
}

class FinishSessionAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val app = context.applicationContext as ToviApplication
        val active = app.container.repository.getActiveSession()
        if (active != null) {
            val now = System.currentTimeMillis()
            val targetSec = active.targetMinutes * 60
            val runtime = ToviWidgetPreferences.getSessionRuntime(context)
            val remainingSec = computeRemainingSessionSeconds(
                targetMinutes = active.targetMinutes,
                startedAtMillis = active.startedAtMillis,
                runtimeSessionId = runtime.sessionId,
                activeSessionId = active.id,
                runtimeIsPaused = runtime.isPaused,
                runtimeRemainingSeconds = runtime.remainingSeconds,
                runtimeLastSyncedAtMillis = runtime.lastSyncedAtMillis,
                nowMillis = now
            )
            val elapsedSec = (targetSec - remainingSec).coerceAtLeast(0)
            app.container.repository.finishSession(
                id = active.id,
                intention = active.intention,
                description = active.description,
                category = active.category,
                targetMinutes = active.targetMinutes,
                actualSeconds = elapsedSec,
                completed = elapsedSec >= targetSec - 15,
                reflection = "",
                startedAtMillis = active.startedAtMillis
            )
        }
        ToviWidgetPreferences.clearSessionRuntime(context)
        ToviSessionService.stop(context)
        ToviWidgetUpdater.refreshAllWidgets(context)
    }
}

fun sessionDurationParams(minutes: Int): ActionParameters =
    actionParametersOf(WidgetActionKeys.SessionMinutes to minutes)
