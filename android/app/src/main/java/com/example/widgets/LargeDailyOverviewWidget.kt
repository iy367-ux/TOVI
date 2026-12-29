package com.example.widgets

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.data.model.OverlayScreen
import com.example.data.model.SettingsSection
import com.example.data.model.ToviTab
import com.example.ui.components.formatMinutesCompact
import com.example.ui.components.formatSecondsTimer

class LargeDailyOverviewWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = ToviWidgetDataLoader.loadSnapshot(context)
        val appWidgetId = runCatching { GlanceAppWidgetManager(context).getAppWidgetId(id) }.getOrDefault(-1)
        val config = ToviWidgetPreferences.getConfig(context, appWidgetId)
        val palette = resolveWidgetPalette(context, config.themeChoice, snapshot.appThemeMode)
        val progressColor = if (snapshot.isWalletDepleted || snapshot.walletUsageFraction >= 0.85f) {
            palette.ember
        } else {
            palette.accent
        }

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(26.dp)
                    .background(palette.surface)
                    .padding(16.dp)
            ) {
                WidgetBrandHeader(
                    title = "TOVI Daily Overview",
                    palette = palette,
                    showRefresh = true,
                    trailingText = if (snapshot.isStale) "Outdated" else "Resets ${snapshot.resetLabel}"
                )

                Spacer(modifier = GlanceModifier.height(12.dp))

                // Time Wallet card
                Column(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .cornerRadius(18.dp)
                        .background(palette.surfaceElevated)
                        .clickable(
                            ToviWidgetDeepLinks.openAppAction(
                                context,
                                tab = ToviTab.HOME,
                                overlay = OverlayScreen.WALLET_DETAIL
                            )
                        )
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = GlanceModifier.defaultWeight()) {
                            Text(
                                text = "TIME WALLET",
                                style = TextStyle(
                                    color = ColorProvider(palette.mutedText),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                            WidgetEditorialText(
                                context = context,
                                text = if (snapshot.hasUsageAccess) formatMinutesCompact(snapshot.walletRemainingMinutes)
                                else "Allow access",
                                textSizeSp = 26f,
                                color = if (snapshot.isWalletDepleted) palette.ember else palette.primaryText,
                                useSerif = true
                            )
                        }
                        Text(
                            text = if (snapshot.hasUsageAccess) "${formatMinutesCompact(snapshot.walletUsedMinutes)} / ${formatMinutesCompact(snapshot.walletBudgetMinutes)}"
                            else "${snapshot.walletAppCount} apps",
                            style = TextStyle(
                                color = ColorProvider(palette.secondaryText),
                                fontSize = 12.sp
                            )
                        )
                    }
                    Spacer(modifier = GlanceModifier.height(8.dp))
                    WidgetProgressTrack(
                        context = context,
                        progress = if (snapshot.hasUsageAccess) snapshot.walletUsageFraction else 0f,
                        fillColor = progressColor,
                        trackColor = palette.track,
                        heightDp = 7f,
                        widthDp = 280f
                    )
                }

                Spacer(modifier = GlanceModifier.height(10.dp))

                // Screen time + Pauses metrics
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    Column(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .cornerRadius(18.dp)
                            .background(palette.surfaceElevated)
                            .clickable(ToviWidgetDeepLinks.openAppAction(context, tab = ToviTab.INSIGHTS))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "SCREEN TIME",
                            style = TextStyle(color = ColorProvider(palette.mutedText), fontSize = 10.sp)
                        )
                        Spacer(modifier = GlanceModifier.height(2.dp))
                        WidgetEditorialText(
                            context = context,
                            text = if (snapshot.hasUsageAccess) formatMinutesCompact(snapshot.totalScreenMinutes) else "—",
                            textSizeSp = 20f,
                            color = palette.primaryText,
                            useSerif = true
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(10.dp))
                    Column(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .cornerRadius(18.dp)
                            .background(palette.surfaceElevated)
                            .clickable(ToviWidgetDeepLinks.openAppAction(context, tab = ToviTab.INSIGHTS))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "PAUSES TAKEN",
                            style = TextStyle(color = ColorProvider(palette.mutedText), fontSize = 10.sp)
                        )
                        Spacer(modifier = GlanceModifier.height(2.dp))
                        WidgetEditorialText(
                            context = context,
                            text = "${snapshot.pausesToday}",
                            textSizeSp = 20f,
                            color = palette.accent,
                            useSerif = true
                        )
                    }
                }

                Spacer(modifier = GlanceModifier.height(10.dp))

                // Purposeful Session row
                val session = snapshot.activeSession
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .cornerRadius(18.dp)
                        .background(palette.surfaceElevated)
                        .clickable(ToviWidgetDeepLinks.openAppAction(context, tab = ToviTab.SESSIONS))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = if (session != null) {
                                if (session.isPaused) "SESSION PAUSED" else "ACTIVE SESSION"
                            } else "PURPOSEFUL SESSIONS",
                            style = TextStyle(color = ColorProvider(palette.mutedText), fontSize = 10.sp)
                        )
                        Text(
                            text = session?.intention ?: "${snapshot.completedSessionsToday} finished today",
                            style = TextStyle(
                                color = ColorProvider(palette.primaryText),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    if (session != null) {
                        Text(
                            text = formatSecondsTimer(session.remainingSeconds),
                            style = TextStyle(
                                color = ColorProvider(if (session.isPaused) palette.ember else palette.accent),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = GlanceModifier.width(8.dp))
                        WidgetPillButton(
                            label = if (session.isPaused) "Resume" else "Pause",
                            backgroundColor = palette.accentContainer,
                            contentColor = palette.accent,
                            onClick = actionRunCallback<TogglePauseSessionAction>(),
                            height = 34.dp
                        )
                    } else {
                        WidgetPillButton(
                            label = "Start ${config.quickSessionMinutes}m",
                            backgroundColor = palette.accent,
                            contentColor = palette.buttonTextOnAccent,
                            onClick = actionRunCallback<StartQuickSessionAction>(
                                sessionDurationParams(config.quickSessionMinutes)
                            ),
                            height = 34.dp
                        )
                    }
                }

                Spacer(modifier = GlanceModifier.defaultWeight())

                // Quick actions bar
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WidgetPillButton(
                        label = "Pause now",
                        backgroundColor = palette.accentContainer,
                        contentColor = palette.accent,
                        onClick = ToviWidgetDeepLinks.openAppAction(
                            context,
                            tab = ToviTab.HOME,
                            overlay = OverlayScreen.INTERRUPTION
                        ),
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    WidgetPillButton(
                        label = "Insights",
                        backgroundColor = palette.surfaceElevated,
                        contentColor = palette.primaryText,
                        onClick = ToviWidgetDeepLinks.openAppAction(context, tab = ToviTab.INSIGHTS),
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    WidgetPillButton(
                        label = "Protect",
                        backgroundColor = palette.surfaceElevated,
                        contentColor = palette.primaryText,
                        onClick = ToviWidgetDeepLinks.openAppAction(
                            context,
                            tab = ToviTab.SETTINGS,
                            settingsSection = SettingsSection.PROTECTION
                        ),
                        modifier = GlanceModifier.defaultWeight()
                    )
                }
            }
        }
    }

    override suspend fun onDelete(context: Context, glanceId: GlanceId) {
        val appWidgetId = runCatching { GlanceAppWidgetManager(context).getAppWidgetId(glanceId) }.getOrDefault(-1)
        ToviWidgetPreferences.removeConfig(context, appWidgetId)
        super.onDelete(context, glanceId)
    }
}

class LargeDailyOverviewReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LargeDailyOverviewWidget()
}
