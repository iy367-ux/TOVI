package com.example

import com.example.data.local.WalletAppEntity
import com.example.data.model.ProtectionHealthState
import com.example.data.model.ThemeMode
import com.example.data.model.ToviPreferencesState
import com.example.ui.ToviUiState
import com.example.widgets.ToviWidgetSessionInfo
import com.example.widgets.ToviWidgetSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ToviWidgetLogicTest {

    @Test
    fun walletCalculationsMatchMainAppState() {
        val walletApps = listOf(
            WalletAppEntity(packageName = "app.a", appLabel = "App A", softCapMinutes = 20),
            WalletAppEntity(packageName = "app.b", appLabel = "App B", softCapMinutes = 30)
        )
        val usage = mapOf("app.a" to 18, "app.b" to 27, "app.other" to 40)
        val budget = 60

        val appState = ToviUiState(
            preferences = ToviPreferencesState(dailyWalletMinutes = budget, dailyResetHour = 4),
            health = ProtectionHealthState(hasUsageAccess = true),
            walletApps = walletApps,
            perAppMinutesToday = usage
        )
        val widgetSnapshot = ToviWidgetSnapshot(
            hasUsageAccess = true,
            walletUsedMinutes = walletApps.sumOf { usage[it.packageName] ?: 0 },
            walletBudgetMinutes = budget,
            walletResetHour = 4,
            totalScreenMinutes = usage.values.sum(),
            walletAppCount = walletApps.size,
            topApps = emptyList(),
            activeSession = null,
            completedSessionsToday = 2,
            pausesToday = 3,
            appThemeMode = ThemeMode.FOREST_CALM,
            lastUpdatedMillis = 1_000_000L,
            nowMillis = 1_060_000L
        )

        assertEquals(appState.walletMinutesUsed, widgetSnapshot.walletUsedMinutes)
        assertEquals(appState.walletMinutesRemaining, widgetSnapshot.walletRemainingMinutes)
        assertEquals(appState.walletUsageFraction, widgetSnapshot.walletUsageFraction, 0.0001f)
        assertEquals(appState.isWalletDepleted, widgetSnapshot.isWalletDepleted)
        assertEquals("45m used · 15m left", widgetSnapshot.walletSummaryText)
    }

    @Test
    fun depletedWalletClampsRemainingAndFraction() {
        val snapshot = ToviWidgetSnapshot(
            hasUsageAccess = true,
            walletUsedMinutes = 95,
            walletBudgetMinutes = 60,
            walletResetHour = 0,
            totalScreenMinutes = 120,
            walletAppCount = 3,
            topApps = emptyList(),
            activeSession = null,
            completedSessionsToday = 0,
            pausesToday = 1,
            appThemeMode = ThemeMode.BOTANICAL_LIGHT,
            lastUpdatedMillis = 10_000L,
            nowMillis = 20_000L
        )
        assertEquals(0, snapshot.walletRemainingMinutes)
        assertEquals(1f, snapshot.walletUsageFraction, 0.0001f)
        assertTrue(snapshot.isWalletDepleted)
    }

    @Test
    fun missingUsageAccessShowsGracefulFallbackCopy() {
        val snapshot = ToviWidgetSnapshot(
            hasUsageAccess = false,
            walletUsedMinutes = 0,
            walletBudgetMinutes = 60,
            walletResetHour = 0,
            totalScreenMinutes = 0,
            walletAppCount = 2,
            topApps = emptyList(),
            activeSession = null,
            completedSessionsToday = 0,
            pausesToday = 0,
            appThemeMode = ThemeMode.FOREST_CALM,
            lastUpdatedMillis = 10_000L,
            nowMillis = 20_000L
        )
        assertFalse(snapshot.isWalletDepleted)
        assertEquals("Allow Usage Access", snapshot.walletSummaryText)
    }

    @Test
    fun staleDetectionTriggersAfterFortyFiveMinutes() {
        val base = 10_000_000L
        val fresh = ToviWidgetSnapshot(
            hasUsageAccess = true,
            walletUsedMinutes = 10,
            walletBudgetMinutes = 60,
            walletResetHour = 0,
            totalScreenMinutes = 30,
            walletAppCount = 1,
            topApps = emptyList(),
            activeSession = null,
            completedSessionsToday = 0,
            pausesToday = 0,
            appThemeMode = ThemeMode.SYSTEM,
            lastUpdatedMillis = base,
            nowMillis = base + 44 * 60_000L
        )
        val stale = fresh.copy(nowMillis = base + 46 * 60_000L)
        assertFalse(fresh.isStale)
        assertTrue(stale.isStale)
    }

    @Test
    fun sessionProgressTracksElapsedFractionAndClamps() {
        val mid = ToviWidgetSessionInfo(
            id = 1L,
            intention = "Reading",
            category = "Personal",
            targetMinutes = 30,
            remainingSeconds = 900,
            isPaused = false
        )
        assertEquals(0.5f, mid.progress, 0.0001f)

        val over = mid.copy(remainingSeconds = -10)
        assertEquals(1f, over.progress, 0.0001f)

        val fresh = mid.copy(remainingSeconds = 2000)
        assertEquals(0f, fresh.progress, 0.0001f)
    }

    @Test
    fun widgetPalettesMatchCentralizedThemeTokensExactly() {
        val fc = com.example.widgets.ToviWidgetPalette.ForestCalm
        assertEquals(com.example.ui.theme.ForestCalmColorScheme.background, fc.surface)
        assertEquals(com.example.ui.theme.ForestCalmColorScheme.surfaceContainer, fc.surfaceElevated)
        assertEquals(com.example.ui.theme.ForestCalmColorScheme.onBackground, fc.primaryText)
        assertEquals(com.example.ui.theme.ForestCalmColorScheme.onSurfaceVariant, fc.secondaryText)
        assertEquals(com.example.ui.theme.ForestExtendedColors.softBotanical, fc.accent)
        assertEquals(com.example.ui.theme.ForestExtendedColors.emberAccent, fc.ember)
        assertEquals(com.example.ui.theme.ForestExtendedColors.onSoftBotanical, fc.buttonTextOnAccent)

        val bl = com.example.widgets.ToviWidgetPalette.BotanicalLight
        assertEquals(com.example.ui.theme.BotanicalLightColorScheme.background, bl.surface)
        assertEquals(com.example.ui.theme.BotanicalLightColorScheme.surfaceContainer, bl.surfaceElevated)
        assertEquals(com.example.ui.theme.BotanicalLightColorScheme.onBackground, bl.primaryText)
        assertEquals(com.example.ui.theme.BotanicalLightColorScheme.onSurfaceVariant, bl.secondaryText)
        assertEquals(com.example.ui.theme.BotanicalExtendedColors.softBotanical, bl.accent)
        assertEquals(com.example.ui.theme.BotanicalExtendedColors.emberAccent, bl.ember)
        assertEquals(com.example.ui.theme.BotanicalExtendedColors.onSoftBotanical, bl.buttonTextOnAccent)
    }

    @Test
    fun centralizedPalettesMeetWcagAaContrastOnDarkAndLightSurfaces() {
        fun linearize(c: Float): Double = if (c <= 0.04045f) c / 12.92 else Math.pow(((c + 0.055f) / 1.055f).toDouble(), 2.4)
        fun luminance(color: androidx.compose.ui.graphics.Color): Double =
            0.2126 * linearize(color.red) + 0.7152 * linearize(color.green) + 0.0722 * linearize(color.blue)
        fun contrast(fg: androidx.compose.ui.graphics.Color, bg: androidx.compose.ui.graphics.Color): Double {
            val l1 = luminance(fg)
            val l2 = luminance(bg)
            return (maxOf(l1, l2) + 0.05) / (minOf(l1, l2) + 0.05)
        }

        val dark = com.example.ui.theme.ForestCalmColorScheme
        val darkExt = com.example.ui.theme.ForestExtendedColors
        assertTrue("Dark onBackground vs background >= 4.5", contrast(dark.onBackground, dark.background) >= 4.5)
        assertTrue("Dark onSurface vs surfaceContainer >= 4.5", contrast(dark.onSurface, dark.surfaceContainer) >= 4.5)
        assertTrue("Dark onSurfaceVariant vs surfaceContainer >= 4.5", contrast(dark.onSurfaceVariant, dark.surfaceContainer) >= 4.5)
        assertTrue("Dark quietText vs surfaceContainer >= 4.5", contrast(darkExt.quietText, dark.surfaceContainer) >= 4.5)
        assertTrue("Dark onPrimary vs primary >= 4.5", contrast(dark.onPrimary, dark.primary) >= 4.5)
        assertTrue("Dark onSecondary vs secondary >= 4.5", contrast(dark.onSecondary, dark.secondary) >= 4.5)
        assertTrue("Dark onTertiary vs tertiary >= 4.5", contrast(dark.onTertiary, dark.tertiary) >= 4.5)
        assertTrue("Dark softBotanical vs container >= 4.5", contrast(darkExt.softBotanical, darkExt.softBotanicalContainer) >= 4.5)

        val light = com.example.ui.theme.BotanicalLightColorScheme
        val lightExt = com.example.ui.theme.BotanicalExtendedColors
        assertTrue("Light onBackground vs background >= 4.5", contrast(light.onBackground, light.background) >= 4.5)
        assertTrue("Light onSurface vs surfaceContainer >= 4.5", contrast(light.onSurface, light.surfaceContainer) >= 4.5)
        assertTrue("Light onSurfaceVariant vs surfaceContainer >= 4.5", contrast(light.onSurfaceVariant, light.surfaceContainer) >= 4.5)
        assertTrue("Light quietText vs surfaceContainer >= 4.5", contrast(lightExt.quietText, light.surfaceContainer) >= 4.5)
        assertTrue("Light onPrimary vs primary >= 4.5", contrast(light.onPrimary, light.primary) >= 4.5)
        assertTrue("Light onSecondary vs secondary >= 4.5", contrast(light.onSecondary, light.secondary) >= 4.5)
        assertTrue("Light onTertiary vs tertiary >= 4.5", contrast(light.onTertiary, light.tertiary) >= 4.5)
        assertTrue("Light softBotanical vs container >= 4.5", contrast(lightExt.softBotanical, lightExt.softBotanicalContainer) >= 4.5)
    }
}
