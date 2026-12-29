package com.example.widgets

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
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
import com.example.data.model.OverlayScreen
import com.example.data.model.SettingsSection
import com.example.data.model.ToviTab

class QuickActionWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = ToviWidgetDataLoader.loadSnapshot(context)
        val appWidgetId = runCatching { GlanceAppWidgetManager(context).getAppWidgetId(id) }.getOrDefault(-1)
        val config = ToviWidgetPreferences.getConfig(context, appWidgetId)
        val palette = resolveWidgetPalette(context, config.themeChoice, snapshot.appThemeMode)

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(24.dp)
                    .background(palette.surface)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WidgetBrandHeader(
                    title = "TOVI Quick Actions",
                    palette = palette
                )
                Spacer(modifier = GlanceModifier.height(10.dp))
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WidgetPillButton(
                        label = "Session",
                        backgroundColor = palette.accent,
                        contentColor = palette.buttonTextOnAccent,
                        onClick = ToviWidgetDeepLinks.openAppAction(
                            context,
                            tab = ToviTab.SESSIONS,
                            overlay = OverlayScreen.CREATE_SESSION
                        ),
                        modifier = GlanceModifier.defaultWeight(),
                        height = 40.dp
                    )
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    WidgetPillButton(
                        label = "Insights",
                        backgroundColor = palette.surfaceElevated,
                        contentColor = palette.primaryText,
                        onClick = ToviWidgetDeepLinks.openAppAction(
                            context,
                            tab = ToviTab.INSIGHTS
                        ),
                        modifier = GlanceModifier.defaultWeight(),
                        height = 40.dp
                    )
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    WidgetPillButton(
                        label = "Protect",
                        backgroundColor = palette.accentContainer,
                        contentColor = palette.accent,
                        onClick = ToviWidgetDeepLinks.openAppAction(
                            context,
                            tab = ToviTab.SETTINGS,
                            settingsSection = SettingsSection.PROTECTION
                        ),
                        modifier = GlanceModifier.defaultWeight(),
                        height = 40.dp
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

class QuickActionReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickActionWidget()
}
