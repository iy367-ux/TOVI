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
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.data.model.ToviTab
import com.example.ui.components.formatMinutesCompact

class SmallTimeWalletWidget : GlanceAppWidget() {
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
                    .clickable(ToviWidgetDeepLinks.openAppAction(context, tab = ToviTab.HOME))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WidgetBrandHeader(
                    title = "Wallet",
                    palette = palette
                )

                Spacer(modifier = GlanceModifier.defaultWeight())

                val mainValue = if (!snapshot.hasUsageAccess) {
                    "Set up"
                } else {
                    formatMinutesCompact(snapshot.walletRemainingMinutes)
                }
                WidgetEditorialText(
                    context = context,
                    text = mainValue,
                    textSizeSp = if (snapshot.hasUsageAccess) 28f else 22f,
                    color = if (snapshot.isWalletDepleted) palette.ember else palette.primaryText,
                    useSerif = true,
                    contentDescription = if (snapshot.hasUsageAccess) "$mainValue remaining in Time Wallet" else "Open TOVI to allow Usage Access"
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = when {
                        !snapshot.hasUsageAccess -> "Allow Usage Access"
                        snapshot.isWalletDepleted -> "Daily limit reached"
                        else -> "left of ${formatMinutesCompact(snapshot.walletBudgetMinutes)}"
                    },
                    style = TextStyle(
                        color = ColorProvider(palette.secondaryText),
                        fontSize = 11.sp
                    ),
                    maxLines = 1
                )

                Spacer(modifier = GlanceModifier.height(10.dp))

                WidgetProgressTrack(
                    context = context,
                    progress = if (snapshot.hasUsageAccess) snapshot.walletUsageFraction else 0f,
                    fillColor = progressColor,
                    trackColor = palette.track,
                    heightDp = 7f,
                    widthDp = 160f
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

class SmallTimeWalletReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SmallTimeWalletWidget()
}
