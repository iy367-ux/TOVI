package com.example.widgets

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.widgetDataStore: DataStore<Preferences> by preferencesDataStore(name = "tovi_widget_prefs")

enum class WidgetThemeChoice(val label: String, val subtitle: String) {
    MATCH_APP("Match TOVI", "Follow the theme inside TOVI"),
    FOREST_CALM("Forest Calm", "Deep pine dark appearance"),
    BOTANICAL_LIGHT("Botanical Light", "Warm paper light appearance"),
    SYSTEM("Match phone", "Follow Android dark/light setting")
}

data class WidgetInstanceConfig(
    val themeChoice: WidgetThemeChoice = WidgetThemeChoice.MATCH_APP,
    val quickSessionMinutes: Int = 25
)

data class PersistedSessionRuntime(
    val sessionId: Long = 0L,
    val isPaused: Boolean = false,
    val remainingSeconds: Int = 0,
    val lastSyncedAtMillis: Long = 0L
)

/**
 * Lightweight DataStore backing per-widget customization, cached refresh timestamps,
 * and cross-process active session pause/resume state (persists across restarts).
 */
object ToviWidgetPreferences {
    private val LAST_UPDATED_KEY = longPreferencesKey("widget_last_updated_millis")
    private val SESSION_ID_KEY = longPreferencesKey("active_session_id")
    private val SESSION_PAUSED_KEY = booleanPreferencesKey("active_session_paused")
    private val SESSION_REMAINING_KEY = intPreferencesKey("active_session_remaining_seconds")
    private val SESSION_SYNCED_AT_KEY = longPreferencesKey("active_session_synced_at_millis")

    private fun themeKey(appWidgetId: Int) = stringPreferencesKey("widget_theme_$appWidgetId")
    private fun durationKey(appWidgetId: Int) = intPreferencesKey("widget_session_mins_$appWidgetId")

    suspend fun getConfig(context: Context, appWidgetId: Int): WidgetInstanceConfig {
        val prefs = context.widgetDataStore.data.first()
        val themeName = prefs[themeKey(appWidgetId)]
        val choice = WidgetThemeChoice.entries.firstOrNull { it.name == themeName }
            ?: WidgetThemeChoice.MATCH_APP
        val mins = (prefs[durationKey(appWidgetId)] ?: 25).coerceIn(5, 120)
        return WidgetInstanceConfig(themeChoice = choice, quickSessionMinutes = mins)
    }

    suspend fun saveConfig(
        context: Context,
        appWidgetId: Int,
        config: WidgetInstanceConfig
    ) {
        context.widgetDataStore.edit { prefs ->
            prefs[themeKey(appWidgetId)] = config.themeChoice.name
            prefs[durationKey(appWidgetId)] = config.quickSessionMinutes.coerceIn(5, 120)
        }
    }

    suspend fun removeConfig(context: Context, appWidgetId: Int) {
        if (appWidgetId < 0) return
        context.widgetDataStore.edit { prefs ->
            prefs.remove(themeKey(appWidgetId))
            prefs.remove(durationKey(appWidgetId))
        }
    }

    suspend fun getLastUpdatedMillis(context: Context): Long {
        return context.widgetDataStore.data.first()[LAST_UPDATED_KEY] ?: 0L
    }

    suspend fun markUpdatedNow(context: Context, nowMillis: Long = System.currentTimeMillis()) {
        context.widgetDataStore.edit { prefs ->
            prefs[LAST_UPDATED_KEY] = nowMillis
        }
    }

    suspend fun saveSessionRuntime(
        context: Context,
        sessionId: Long,
        isPaused: Boolean,
        remainingSeconds: Int,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        context.widgetDataStore.edit { prefs ->
            prefs[SESSION_ID_KEY] = sessionId
            prefs[SESSION_PAUSED_KEY] = isPaused
            prefs[SESSION_REMAINING_KEY] = remainingSeconds.coerceAtLeast(0)
            prefs[SESSION_SYNCED_AT_KEY] = nowMillis
        }
    }

    suspend fun clearSessionRuntime(context: Context) {
        context.widgetDataStore.edit { prefs ->
            prefs.remove(SESSION_ID_KEY)
            prefs.remove(SESSION_PAUSED_KEY)
            prefs.remove(SESSION_REMAINING_KEY)
            prefs.remove(SESSION_SYNCED_AT_KEY)
        }
    }

    suspend fun getSessionRuntime(context: Context): PersistedSessionRuntime {
        val prefs = context.widgetDataStore.data.first()
        return PersistedSessionRuntime(
            sessionId = prefs[SESSION_ID_KEY] ?: 0L,
            isPaused = prefs[SESSION_PAUSED_KEY] ?: false,
            remainingSeconds = prefs[SESSION_REMAINING_KEY] ?: 0,
            lastSyncedAtMillis = prefs[SESSION_SYNCED_AT_KEY] ?: 0L
        )
    }
}
