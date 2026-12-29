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
import com.example.data.model.ToviTab
import com.example.ui.components.formatMinutesCompact

class MediumTimeWalletWidget : GlanceAppWidget() {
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
                    .cornerRadius(24.dp)
                    .background(palette.surface)
                    .clickable(
                        ToviWidgetDeepLinks.openAppAction(
                            context,
                            tab = ToviTab.HOME,
                            overlay = OverlayScreen.WALLET_DETAIL
                        )
                    )
                    .padding(16.dp)
            ) {
                WidgetBrandHeader(
                    title = "Time Wallet",
                    palette = palette,
                    showRefresh = true,
                    trailingText = if (snapshot.isStale) "Tap ↻" else "Resets ${snapshot.resetLabel}"
                )

                Spacer(modifier = GlanceModifier.height(10.dp))

                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        WidgetEditorialText(
                            context = context,
                            text = if (snapshot.hasUsageAccess) formatMinutesCompact(snapshot.walletRemainingMinutes)
                            else "Set up",
                            textSizeSp = 28f,
                            color = if (snapshot.isWalletDepleted) palette.ember else palette.primaryText,
                            useSerif = true,
                            contentDescription = snapshot.walletSummaryText
                        )
                        Text(
                            text = snapshot.walletSummaryText,
                            style = TextStyle(
                                color = ColorProvider(palette.secondaryText),
                                fontSize = 11.sp
                            ),
                            maxLines = 1
                        )
                    }

                    Spacer(modifier = GlanceModifier.width(12.dp))

                    // Top selected wallet apps usage summary
                    Column(
                        modifier = GlanceModifier
                            .width(136.dp)
                            .cornerRadius(16.dp)
                            .background(palette.surfaceElevated)
                            .padding(10.dp)
                    ) {
                        val shownApps = snapshot.topApps.take(2)
                        if (shownApps.isEmpty()) {
                            Text(
                                text = "No apps yet",
                                style = TextStyle(
                                    color = ColorProvider(palette.mutedText),
                                    fontSize = 11.sp
                                ),
                                maxLines = 1
                            )
                            Text(
                                text = "Tap to choose",
                                style = TextStyle(
                                    color = ColorProvider(palette.accent),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                maxLines = 1
                            )
                        } else {
                            shownApps.forEachIndexed { idx, app ->
                                if (idx > 0) Spacer(modifier = GlanceModifier.height(4.dp))
                                Row(
                                    modifier = GlanceModifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = app.label,
                                        style = TextStyle(
                                            color = ColorProvider(palette.primaryText),
                                            fontSize = 11.sp
                                        ),
                                        maxLines = 1,
                                        modifier = GlanceModifier.defaultWeight()
                                    )
                                    Spacer(modifier = GlanceModifier.width(4.dp))
                                    Text(
                                        text = formatMinutesCompact(app.minutesToday),
                                        style = TextStyle(
                                            color = ColorProvider(
                                                if (app.softCapMinutes > 0 && app.minutesToday >= app.softCapMinutes) palette.ember
                                                else palette.accent
                                            ),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = GlanceModifier.defaultWeight())

                WidgetProgressTrack(
                    context = context,
                    progress = if (snapshot.hasUsageAccess) snapshot.walletUsageFraction else 0f,
                    fillColor = progressColor,
                    trackColor = palette.track,
                    heightDp = 8f,
                    widthDp = 280f
                )
            }
        }
    }

    override suspend fun onDelete(context: Context, glanceId: GlanceId) {
        val appWidgetId = runCatching { GlanceAppWidgetManager(context).getAppWidgetId(glanceId) }.getOrDefault(-1)
        ToviWidgetPreferences.removeConfig(context, appWidgetId)
        super.onDelete(context, glanceId)
    }
}

class MediumTimeWalletReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MediumTimeWalletWidget()
}
