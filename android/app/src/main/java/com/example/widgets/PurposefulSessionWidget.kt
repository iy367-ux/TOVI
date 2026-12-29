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
import com.example.data.model.ToviTab
import com.example.ui.components.formatSecondsTimer

class PurposefulSessionWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = ToviWidgetDataLoader.loadSnapshot(context)
        val appWidgetId = runCatching { GlanceAppWidgetManager(context).getAppWidgetId(id) }.getOrDefault(-1)
        val config = ToviWidgetPreferences.getConfig(context, appWidgetId)
        val palette = resolveWidgetPalette(context, config.themeChoice, snapshot.appThemeMode)
        val session = snapshot.activeSession

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(24.dp)
                    .background(palette.surface)
                    .clickable(ToviWidgetDeepLinks.openAppAction(context, tab = ToviTab.SESSIONS))
                    .padding(16.dp)
            ) {
                WidgetBrandHeader(
                    title = if (session != null) {
                        if (session.isPaused) "Paused · ${session.category}" else session.category
                    } else "Purposeful Session",
                    palette = palette,
                    showRefresh = true
                )

                Spacer(modifier = GlanceModifier.height(10.dp))

                if (session != null) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = GlanceModifier.defaultWeight()) {
                            Text(
                                text = session.intention,
                                style = TextStyle(
                                    color = ColorProvider(palette.primaryText),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                maxLines = 1
                            )
                            Spacer(modifier = GlanceModifier.height(2.dp))
                            WidgetEditorialText(
                                context = context,
                                text = formatSecondsTimer(session.remainingSeconds),
                                textSizeSp = 26f,
                                color = if (session.isPaused) palette.ember else palette.accent,
                                useSerif = true,
                                contentDescription = "${formatSecondsTimer(session.remainingSeconds)} remaining"
                            )
                        }
                        Spacer(modifier = GlanceModifier.width(10.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            WidgetPillButton(
                                label = if (session.isPaused) "Resume" else "Pause",
                                backgroundColor = palette.accent,
                                contentColor = palette.buttonTextOnAccent,
                                onClick = actionRunCallback<TogglePauseSessionAction>(),
                                height = 34.dp
                            )
                            Spacer(modifier = GlanceModifier.height(6.dp))
                            WidgetPillButton(
                                label = "Finish",
                                backgroundColor = palette.surfaceElevated,
                                contentColor = palette.secondaryText,
                                onClick = actionRunCallback<FinishSessionAction>(),
                                height = 30.dp
                            )
                        }
                    }

                    Spacer(modifier = GlanceModifier.defaultWeight())

                    WidgetProgressTrack(
                        context = context,
                        progress = session.progress,
                        fillColor = if (session.isPaused) palette.ember else palette.accent,
                        trackColor = palette.track,
                        heightDp = 7f,
                        widthDp = 280f
                    )
                } else {
                    Text(
                        text = "Ready for uninterrupted time?",
                        style = TextStyle(
                            color = ColorProvider(palette.primaryText),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = "${snapshot.completedSessionsToday} finished today · tap to begin",
                        style = TextStyle(
                            color = ColorProvider(palette.secondaryText),
                            fontSize = 11.sp
                        ),
                        maxLines = 1
                    )
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    Row(modifier = GlanceModifier.fillMaxWidth()) {
                        WidgetPillButton(
                            label = "Start ${config.quickSessionMinutes}m",
                            backgroundColor = palette.accent,
                            contentColor = palette.buttonTextOnAccent,
                            onClick = actionRunCallback<StartQuickSessionAction>(
                                sessionDurationParams(config.quickSessionMinutes)
                            ),
                            modifier = GlanceModifier.defaultWeight()
                        )
                        Spacer(modifier = GlanceModifier.width(8.dp))
                        val altMins = if (config.quickSessionMinutes == 40) 25 else 40
                        WidgetPillButton(
                            label = "Start ${altMins}m",
                            backgroundColor = palette.surfaceElevated,
                            contentColor = palette.primaryText,
                            onClick = actionRunCallback<StartQuickSessionAction>(
                                sessionDurationParams(altMins)
                            ),
                            modifier = GlanceModifier.defaultWeight()
                        )
                    }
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

class PurposefulSessionReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PurposefulSessionWidget()
}
