package com.example.widgets

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.graphics.Color
import com.example.ToviApplication
import com.example.data.model.ThemeMode
import com.example.platform.ScheduleEvaluator
import com.example.ui.components.formatMinutesCompact
import com.example.ui.theme.BotanicalExtendedColors
import com.example.ui.theme.BotanicalLightColorScheme
import com.example.ui.theme.ForestCalmColorScheme
import com.example.ui.theme.ForestExtendedColors
import kotlinx.coroutines.flow.first

data class ToviWidgetAppUsage(
    val packageName: String,
    val label: String,
    val minutesToday: Int,
    val softCapMinutes: Int
)

data class ToviWidgetSessionInfo(
    val id: Long,
    val intention: String,
    val category: String,
    val targetMinutes: Int,
    val remainingSeconds: Int,
    val isPaused: Boolean
) {
    val progress: Float
        get() {
            val total = (targetMinutes * 60).coerceAtLeast(1)
            return (1f - remainingSeconds.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        }
}

data class ToviWidgetPalette(
    val isDark: Boolean,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val mutedText: Color,
    val accent: Color,
    val accentContainer: Color,
    val ember: Color,
    val onEmber: Color,
    val track: Color,
    val buttonTextOnAccent: Color
) {
    companion object {
        val ForestCalm = ToviWidgetPalette(
            isDark = true,
            surface = ForestCalmColorScheme.background,
            surfaceElevated = ForestCalmColorScheme.surfaceContainer,
            border = ForestExtendedColors.subtleBorder,
            primaryText = ForestCalmColorScheme.onBackground,
            secondaryText = ForestCalmColorScheme.onSurfaceVariant,
            mutedText = ForestExtendedColors.quietText,
            accent = ForestExtendedColors.softBotanical,
            accentContainer = ForestExtendedColors.softBotanicalContainer,
            ember = ForestExtendedColors.emberAccent,
            onEmber = ForestExtendedColors.onEmberAccent,
            track = ForestExtendedColors.chartTrack,
            buttonTextOnAccent = ForestExtendedColors.onSoftBotanical
        )

        val BotanicalLight = ToviWidgetPalette(
            isDark = false,
            surface = BotanicalLightColorScheme.background,
            surfaceElevated = BotanicalLightColorScheme.surfaceContainer,
            border = BotanicalExtendedColors.subtleBorder,
            primaryText = BotanicalLightColorScheme.onBackground,
            secondaryText = BotanicalLightColorScheme.onSurfaceVariant,
            mutedText = BotanicalExtendedColors.quietText,
            accent = BotanicalExtendedColors.softBotanical,
            accentContainer = BotanicalExtendedColors.softBotanicalContainer,
            ember = BotanicalExtendedColors.emberAccent,
            onEmber = BotanicalExtendedColors.onEmberAccent,
            track = BotanicalExtendedColors.chartTrack,
            buttonTextOnAccent = BotanicalExtendedColors.onSoftBotanical
        )
    }
}

data class ToviWidgetSnapshot(
    val hasUsageAccess: Boolean,
    val walletUsedMinutes: Int,
    val walletBudgetMinutes: Int,
    val walletResetHour: Int,
    val totalScreenMinutes: Int,
    val walletAppCount: Int,
    val topApps: List<ToviWidgetAppUsage>,
    val activeSession: ToviWidgetSessionInfo?,
    val completedSessionsToday: Int,
    val pausesToday: Int,
    val appThemeMode: ThemeMode,
    val lastUpdatedMillis: Long,
    val nowMillis: Long = System.currentTimeMillis()
) {
    val walletRemainingMinutes: Int
        get() = (walletBudgetMinutes - walletUsedMinutes).coerceAtLeast(0)

    val walletUsageFraction: Float
        get() = if (walletBudgetMinutes <= 0) 0f
        else (walletUsedMinutes.toFloat() / walletBudgetMinutes.toFloat()).coerceIn(0f, 1f)

    val isWalletDepleted: Boolean
        get() = hasUsageAccess && walletUsedMinutes >= walletBudgetMinutes

    val isStale: Boolean
        get() = lastUpdatedMillis > 0L && (nowMillis - lastUpdatedMillis) > 45 * 60_000L

    val resetLabel: String
        get() = ScheduleEvaluator.formatResetHour(walletResetHour)

    val walletSummaryText: String
        get() = if (!hasUsageAccess) "Allow Usage Access"
        else "${formatMinutesCompact(walletUsedMinutes)} used · ${formatMinutesCompact(walletRemainingMinutes)} left"
}

fun resolveWidgetPalette(
    context: Context,
    configChoice: WidgetThemeChoice,
    appThemeMode: ThemeMode
): ToviWidgetPalette {
    val isSystemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES

    val useDark = when (configChoice) {
        WidgetThemeChoice.FOREST_CALM -> true
        WidgetThemeChoice.BOTANICAL_LIGHT -> false
        WidgetThemeChoice.SYSTEM -> isSystemDark
        WidgetThemeChoice.MATCH_APP -> when (appThemeMode) {
            ThemeMode.FOREST_CALM -> true
            ThemeMode.BOTANICAL_LIGHT -> false
            ThemeMode.SYSTEM -> isSystemDark
        }
    }
    return if (useDark) ToviWidgetPalette.ForestCalm else ToviWidgetPalette.BotanicalLight
}

object ToviWidgetDataLoader {

    suspend fun loadSnapshot(context: Context): ToviWidgetSnapshot {
        val app = context.applicationContext as ToviApplication
        val container = app.container
        val prefs = container.preferences.preferencesFlow.first()
        val walletApps = container.repository.getWalletAppsNow()
        val walletPkgs = walletApps.map { it.packageName }.toSet()

        val usage = container.usageMonitor.queryTodayUsage(walletPkgs, prefs.dailyResetHour)
        val walletUsed = walletApps.sumOf { usage.perAppMinutes[it.packageName] ?: 0 }

        val topApps = walletApps
            .map {
                ToviWidgetAppUsage(
                    packageName = it.packageName,
                    label = it.appLabel,
                    minutesToday = usage.perAppMinutes[it.packageName] ?: 0,
                    softCapMinutes = it.softCapMinutes
                )
            }
            .sortedByDescending { it.minutesToday }
            .take(4)

        val now = System.currentTimeMillis()
        val startOfDay = ScheduleEvaluator.startOfCurrentWalletDayMillis(prefs.dailyResetHour, now)

        val sessions = container.repository.sessionsFlow.first()
        val completedToday = sessions.count { it.status == "COMPLETED" && (it.endedAtMillis ?: it.startedAtMillis) >= startOfDay }

        val interruptions = container.repository.interruptionsFlow.first()
        val pausesToday = interruptions.count { it.timestampMillis >= startOfDay }

        val activeEntity = container.repository.getActiveSession()
        val runtime = ToviWidgetPreferences.getSessionRuntime(context)
        val activeSession = activeEntity?.let { entity ->
            val targetSec = entity.targetMinutes * 60
            val (remainingSec, isPaused) = if (runtime.sessionId == entity.id && runtime.lastSyncedAtMillis > 0L) {
                if (runtime.isPaused) {
                    runtime.remainingSeconds.coerceIn(0, targetSec) to true
                } else {
                    val deltaSec = ((now - runtime.lastSyncedAtMillis) / 1000L).toInt().coerceAtLeast(0)
                    (runtime.remainingSeconds - deltaSec).coerceIn(0, targetSec) to false
                }
            } else {
                val elapsedSec = ((now - entity.startedAtMillis) / 1000L).toInt().coerceAtLeast(0)
                (targetSec - elapsedSec).coerceIn(0, targetSec) to false
            }
            ToviWidgetSessionInfo(
                id = entity.id,
                intention = entity.intention,
                category = entity.category,
                targetMinutes = entity.targetMinutes,
                remainingSeconds = remainingSec,
                isPaused = isPaused
            )
        }

        val lastUpdated = now
        ToviWidgetPreferences.markUpdatedNow(context, lastUpdated)

        return ToviWidgetSnapshot(
            hasUsageAccess = usage.hasAccess,
            walletUsedMinutes = walletUsed,
            walletBudgetMinutes = prefs.dailyWalletMinutes,
            walletResetHour = prefs.dailyResetHour,
            totalScreenMinutes = usage.totalMinutes,
            walletAppCount = walletApps.size,
            topApps = topApps,
            activeSession = activeSession,
            completedSessionsToday = completedToday,
            pausesToday = pausesToday,
            appThemeMode = prefs.themeMode,
            lastUpdatedMillis = lastUpdated,
            nowMillis = now
        )
    }
}
