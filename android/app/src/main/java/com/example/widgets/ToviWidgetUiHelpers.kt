package com.example.widgets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.R

@Composable
internal fun WidgetEditorialText(
    context: Context,
    text: String,
    textSizeSp: Float,
    color: Color,
    useSerif: Boolean = true,
    bold: Boolean = false,
    contentDescription: String = text,
    modifier: GlanceModifier = GlanceModifier
) {
    val bitmap = ToviWidgetBitmapRenderer.renderEditorialText(
        context = context,
        text = text,
        textSizeSp = textSizeSp,
        color = color,
        useSerif = useSerif,
        bold = bold
    )
    Image(
        provider = ImageProvider(bitmap),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier
    )
}

@Composable
internal fun WidgetProgressTrack(
    context: Context,
    progress: Float,
    fillColor: Color,
    trackColor: Color,
    heightDp: Float = 8f,
    widthDp: Float = 240f
) {
    val bitmap = ToviWidgetBitmapRenderer.renderProgressBar(
        context = context,
        progress = progress,
        fillColor = fillColor,
        trackColor = trackColor,
        widthDp = widthDp,
        heightDp = heightDp
    )
    Image(
        provider = ImageProvider(bitmap),
        contentDescription = "${(progress.coerceIn(0f, 1f) * 100).toInt()} percent used",
        contentScale = ContentScale.FillBounds,
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(heightDp.dp)
    )
}

@Composable
internal fun WidgetBrandHeader(
    title: String,
    palette: ToviWidgetPalette,
    showRefresh: Boolean = false,
    trailingText: String? = null
) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            provider = ImageProvider(R.drawable.tovi_logo_mark),
            contentDescription = "TOVI",
            modifier = GlanceModifier
                .size(20.dp)
                .cornerRadius(6.dp)
        )
        Spacer(modifier = GlanceModifier.width(7.dp))
        Text(
            text = title,
            style = TextStyle(
                color = ColorProvider(palette.secondaryText),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            ),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight()
        )
        if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                style = TextStyle(
                    color = ColorProvider(palette.mutedText),
                    fontSize = 11.sp
                ),
                maxLines = 1
            )
            if (showRefresh) {
                Spacer(modifier = GlanceModifier.width(6.dp))
            }
        }
        if (showRefresh) {
            Box(
                modifier = GlanceModifier
                    .size(28.dp)
                    .cornerRadius(14.dp)
                    .background(palette.surfaceElevated)
                    .clickable(actionRunCallback<RefreshWidgetAction>()),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "↻",
                    style = TextStyle(
                        color = ColorProvider(palette.accent),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

@Composable
internal fun WidgetPillButton(
    label: String,
    backgroundColor: Color,
    contentColor: Color,
    onClick: Action,
    height: Dp = 36.dp,
    modifier: GlanceModifier = GlanceModifier
) {
    Box(
        modifier = modifier
            .height(height)
            .cornerRadius(18.dp)
            .background(backgroundColor)
            .clickable(onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = TextStyle(
                color = ColorProvider(contentColor),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            ),
            maxLines = 1
        )
    }
}
