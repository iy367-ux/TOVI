package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.data.local.HealthyAlternativeEntity
import com.example.data.model.InterruptionStyle
import com.example.platform.InterventionGraceRegistry
import com.example.platform.SystemPermissionHelper
import com.example.ui.screens.MindfulInterruptionScreen
import com.example.ui.theme.ToviTheme
import com.example.ui.motion.ProvideToviMotion
import com.example.widgets.ToviWidgetPreferences
import com.example.widgets.ToviWidgetUpdater
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Dedicated calm cross-app Activity launched immediately when a protected app opens
 * or when a re-intervention window is reached.
 */
class InterruptionActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val sourcePkg = intent.getStringExtra(EXTRA_PACKAGE).orEmpty()
        val appLabel = intent.getStringExtra(EXTRA_APP_LABEL).orEmpty().ifBlank { "this app" }
        val reason = intent.getStringExtra(EXTRA_REASON) ?: "APP_OPEN"
        val styleName = intent.getStringExtra(EXTRA_STYLE) ?: InterruptionStyle.BREATHE.name
        val coolingSeconds = intent.getIntExtra(EXTRA_COOLING_SECONDS, 15)

        val style = InterruptionStyle.entries.firstOrNull { it.name == styleName }
            ?: InterruptionStyle.BREATHE

        val container = (application as ToviApplication).container

        setContent {
            val prefs by container.preferences.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = com.example.data.model.ToviPreferencesState()
            )
            var alternatives by remember { mutableStateOf<List<HealthyAlternativeEntity>>(emptyList()) }

            LaunchedEffect(Unit) {
                container.repository.ensureStarterContent()
                alternatives = container.repository.alternativesFlow.first().filter { it.isEnabled }
            }

            ToviTheme(themeMode = prefs.themeMode) {
                ProvideToviMotion {
                    MindfulInterruptionScreen(
                        appLabel = appLabel,
                        reason = reason,
                        initialStyle = style,
                        coolingSeconds = coolingSeconds,
                        protectionMode = prefs.protectionMode,
                        showHealthyAlternatives = prefs.showHealthyAlternativesAfterPause,
                        alternatives = alternatives,
                        onOutcome = { outcome, note, mood, secondsTaken ->
                            lifecycleScope.launch {
                                container.repository.logInterruptionOutcome(
                                    sourcePackage = sourcePkg,
                                    appLabel = appLabel,
                                    reason = reason,
                                    outcome = outcome,
                                    styleUsed = style.name,
                                    note = note,
                                    coolingSecondsTaken = secondsTaken
                                )
                                if (mood.isNotBlank() || note.isNotBlank()) {
                                    container.repository.addJournalEntry(
                                        mood = mood.ifBlank { "Noticed" },
                                        intention = note,
                                        distraction = appLabel,
                                        nextTime = if (outcome == "STEPPED_AWAY") "Chose a pause" else "Used intentionally",
                                        linkedContext = "Interruption"
                                    )
                                }
                                when (outcome) {
                                    "CONTINUED_AFTER_PAUSE", "EMERGENCY_BYPASS" -> {
                                        InterventionGraceRegistry.grantGrace(
                                            sourcePkg,
                                            prefs.protectionMode.graceMinutesAfterContinue
                                        )
                                        ToviWidgetUpdater.refreshAllWidgetsAsync(applicationContext)
                                        finish()
                                    }
                                    "STARTED_SESSION" -> {
                                        val intention = "Focused break from $appLabel"
                                        val remainingSeconds = 20 * 60
                                        val sessionId = container.repository.startSession(
                                            intention = intention,
                                            description = "Started from a mindful pause",
                                            category = "Reading",
                                            targetMinutes = 20
                                        )
                                        ToviWidgetPreferences.saveSessionRuntime(
                                            context = applicationContext,
                                            sessionId = sessionId,
                                            isPaused = false,
                                            remainingSeconds = remainingSeconds
                                        )
                                        com.example.platform.ToviSessionService.startOrUpdate(
                                            context = applicationContext,
                                            intention = intention,
                                            remainingSeconds = remainingSeconds,
                                            isPaused = false
                                        )
                                        ToviWidgetUpdater.refreshAllWidgetsAsync(applicationContext)
                                        startActivity(
                                            android.content.Intent(this@InterruptionActivity, MainActivity::class.java)
                                                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP)
                                        )
                                        finish()
                                    }
                                    else -> {
                                        ToviWidgetUpdater.refreshAllWidgetsAsync(applicationContext)
                                        startActivity(SystemPermissionHelper.returnHomeIntent())
                                        finish()
                                    }
                                }
                            }
                        },
                        onClose = {
                            startActivity(SystemPermissionHelper.returnHomeIntent())
                            finish()
                        }
                    )
                }
            }
        }
    }

    companion object {
        const val EXTRA_PACKAGE = "extra_pkg"
        const val EXTRA_APP_LABEL = "extra_app_label"
        const val EXTRA_REASON = "extra_reason"
        const val EXTRA_STYLE = "extra_style"
        const val EXTRA_COOLING_SECONDS = "extra_cooling_seconds"
    }
}
