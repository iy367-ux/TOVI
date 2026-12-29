package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.InterruptionStyle
import com.example.data.model.ProtectionMode
import com.example.data.model.ThemeMode
import com.example.data.model.ToviPreferencesState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.toviDataStore: DataStore<Preferences> by preferencesDataStore(name = "tovi_preferences")

class ToviPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PROTECTION_MODE = stringPreferencesKey("protection_mode")
        val INTERRUPTION_STYLE = stringPreferencesKey("interruption_style")
        val DAILY_WALLET_MINUTES = intPreferencesKey("daily_wallet_minutes")
        val DAILY_RESET_HOUR = intPreferencesKey("daily_reset_hour")
        val SCROLL_THRESHOLD_MINUTES = intPreferencesKey("scroll_threshold_minutes")
        val COOLING_OFF_SECONDS = intPreferencesKey("cooling_off_seconds")
        val SCROLL_ENABLED = booleanPreferencesKey("scroll_interruption_enabled")
        val INSTANT_INTERVENTION = booleanPreferencesKey("instant_app_intervention_enabled")
        val RE_INTERVENTION = booleanPreferencesKey("re_intervention_enabled")
        val SHOW_ALTERNATIVES = booleanPreferencesKey("show_healthy_alternatives")
        val RETURN_CUES_ENABLED = booleanPreferencesKey("return_cues_enabled")
        val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val QUIET_START_MINUTE = intPreferencesKey("quiet_hours_start_minute")
        val QUIET_END_MINUTE = intPreferencesKey("quiet_hours_end_minute")
        val QUIET_PINGS_SESSION = booleanPreferencesKey("quiet_pings_during_session")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val ONBOARDING_GOALS = stringPreferencesKey("onboarding_goals_csv")
        val ONBOARDING_SCHEDULE = stringPreferencesKey("onboarding_schedule_preset")
        val QUIET_PING_COUNT = intPreferencesKey("quiet_ping_count")
        val QUIET_PING_DATE_KEY = stringPreferencesKey("quiet_ping_date_key")
    }

    val preferencesFlow: Flow<ToviPreferencesState> = context.toviDataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let { name ->
            ThemeMode.entries.firstOrNull { it.name == name }
        } ?: ThemeMode.FOREST_CALM

        val mode = prefs[Keys.PROTECTION_MODE]?.let { name ->
            ProtectionMode.entries.firstOrNull { it.name == name }
        } ?: ProtectionMode.BALANCED

        val style = prefs[Keys.INTERRUPTION_STYLE]?.let { name ->
            InterruptionStyle.entries.firstOrNull { it.name == name }
        } ?: InterruptionStyle.BREATHE

        ToviPreferencesState(
            themeMode = theme,
            protectionMode = mode,
            interruptionStyle = style,
            dailyWalletMinutes = prefs[Keys.DAILY_WALLET_MINUTES] ?: 90,
            dailyResetHour = prefs[Keys.DAILY_RESET_HOUR] ?: 0,
            scrollThresholdMinutes = prefs[Keys.SCROLL_THRESHOLD_MINUTES] ?: mode.defaultScrollMinutes,
            coolingOffSeconds = prefs[Keys.COOLING_OFF_SECONDS] ?: mode.defaultCoolingOffSeconds,
            scrollInterruptionEnabled = prefs[Keys.SCROLL_ENABLED] ?: true,
            instantAppInterventionEnabled = prefs[Keys.INSTANT_INTERVENTION] ?: true,
            reInterventionEnabled = prefs[Keys.RE_INTERVENTION] ?: true,
            showHealthyAlternativesAfterPause = prefs[Keys.SHOW_ALTERNATIVES] ?: true,
            returnCuesEnabled = prefs[Keys.RETURN_CUES_ENABLED] ?: true,
            quietHoursEnabled = prefs[Keys.QUIET_HOURS_ENABLED] ?: false,
            quietHoursStartMinute = prefs[Keys.QUIET_START_MINUTE] ?: (22 * 60),
            quietHoursEndMinute = prefs[Keys.QUIET_END_MINUTE] ?: (7 * 60),
            quietPingsDuringSession = prefs[Keys.QUIET_PINGS_SESSION] ?: false,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 20,
            reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            onboardingGoalsCsv = prefs[Keys.ONBOARDING_GOALS] ?: "",
            onboardingSchedulePreset = prefs[Keys.ONBOARDING_SCHEDULE] ?: "ALL_DAY"
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.toviDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setProtectionMode(mode: ProtectionMode, syncDefaults: Boolean = true) {
        context.toviDataStore.edit { prefs ->
            prefs[Keys.PROTECTION_MODE] = mode.name
            if (syncDefaults) {
                prefs[Keys.SCROLL_THRESHOLD_MINUTES] = mode.defaultScrollMinutes
                prefs[Keys.COOLING_OFF_SECONDS] = mode.defaultCoolingOffSeconds
            }
        }
    }

    suspend fun setInterruptionStyle(style: InterruptionStyle) {
        context.toviDataStore.edit { it[Keys.INTERRUPTION_STYLE] = style.name }
    }

    suspend fun setDailyWalletMinutes(minutes: Int) {
        context.toviDataStore.edit { it[Keys.DAILY_WALLET_MINUTES] = minutes.coerceIn(15, 360) }
    }

    suspend fun setDailyResetHour(hour: Int) {
        context.toviDataStore.edit { it[Keys.DAILY_RESET_HOUR] = hour.coerceIn(0, 23) }
    }

    suspend fun setScrollThresholdMinutes(minutes: Int) {
        context.toviDataStore.edit { it[Keys.SCROLL_THRESHOLD_MINUTES] = minutes.coerceIn(5, 60) }
    }

    suspend fun setCoolingOffSeconds(seconds: Int) {
        context.toviDataStore.edit { it[Keys.COOLING_OFF_SECONDS] = seconds.coerceIn(5, 120) }
    }

    suspend fun setScrollInterruptionEnabled(enabled: Boolean) {
        context.toviDataStore.edit { it[Keys.SCROLL_ENABLED] = enabled }
    }

    suspend fun setInstantAppInterventionEnabled(enabled: Boolean) {
        context.toviDataStore.edit { it[Keys.INSTANT_INTERVENTION] = enabled }
    }

    suspend fun setReInterventionEnabled(enabled: Boolean) {
        context.toviDataStore.edit { it[Keys.RE_INTERVENTION] = enabled }
    }

    suspend fun setShowHealthyAlternatives(enabled: Boolean) {
        context.toviDataStore.edit { it[Keys.SHOW_ALTERNATIVES] = enabled }
    }

    suspend fun setReturnCuesEnabled(enabled: Boolean) {
        context.toviDataStore.edit { it[Keys.RETURN_CUES_ENABLED] = enabled }
    }

    suspend fun setQuietHours(enabled: Boolean, startMinute: Int, endMinute: Int) {
        context.toviDataStore.edit {
            it[Keys.QUIET_HOURS_ENABLED] = enabled
            it[Keys.QUIET_START_MINUTE] = startMinute.coerceIn(0, 1439)
            it[Keys.QUIET_END_MINUTE] = endMinute.coerceIn(0, 1439)
        }
    }

    suspend fun setQuietPingsDuringSession(enabled: Boolean) {
        context.toviDataStore.edit { it[Keys.QUIET_PINGS_SESSION] = enabled }
    }

    suspend fun setReminderTime(hour: Int, minute: Int) {
        context.toviDataStore.edit {
            it[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun saveOnboardingChoices(goalsCsv: String, schedulePreset: String) {
        context.toviDataStore.edit {
            it[Keys.ONBOARDING_GOALS] = goalsCsv
            it[Keys.ONBOARDING_SCHEDULE] = schedulePreset
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.toviDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    fun quietPingCountFlow(todayKeyProvider: () -> String): Flow<Int> {
        return context.toviDataStore.data.map { prefs ->
            val savedDate = prefs[Keys.QUIET_PING_DATE_KEY].orEmpty()
            if (savedDate == todayKeyProvider()) prefs[Keys.QUIET_PING_COUNT] ?: 0 else 0
        }
    }

    suspend fun incrementQuietPingCount(todayKey: String): Int {
        var updated = 1
        context.toviDataStore.edit { prefs ->
            val savedDate = prefs[Keys.QUIET_PING_DATE_KEY].orEmpty()
            val base = if (savedDate == todayKey) prefs[Keys.QUIET_PING_COUNT] ?: 0 else 0
            updated = base + 1
            prefs[Keys.QUIET_PING_DATE_KEY] = todayKey
            prefs[Keys.QUIET_PING_COUNT] = updated
        }
        return updated
    }

    suspend fun resetDefaults() {
        context.toviDataStore.edit { it.clear() }
    }
}
