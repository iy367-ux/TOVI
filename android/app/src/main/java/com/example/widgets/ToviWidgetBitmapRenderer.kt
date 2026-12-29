package com.example.widgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.TypedValue
import androidx.annotation.FontRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import com.example.R
import kotlin.math.ceil

/**
 * Renders crisp local Fraunces/DM Sans editorial text and smooth rounded progress tracks
 * into small, memory-conscious bitmaps for RemoteViews/Glance widgets (well below binder limits).
 */
object ToviWidgetBitmapRenderer {

    private val typefaceCache = mutableMapOf<Int, Typeface?>()

    private fun getFont(context: Context, @FontRes resId: Int): Typeface? {
        return typefaceCache.getOrPut(resId) {
            runCatching { ResourcesCompat.getFont(context, resId) }.getOrNull()
        }
    }

    fun renderEditorialText(
        context: Context,
        text: String,
        textSizeSp: Float,
        color: Color,
        useSerif: Boolean = true,
        bold: Boolean = false
    ): Bitmap {
        val dm = context.resources.displayMetrics
        val pxSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, textSizeSp, dm)
        val fontRes = if (useSerif) R.font.fraunces else R.font.dm_sans
        val base = getFont(context, fontRes)
            ?: if (useSerif) Typeface.SERIF else Typeface.SANS_SERIF
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color.toArgb()
            textSize = pxSize
            typeface = if (bold) Typeface.create(base, Typeface.BOLD) else base
        }
        val metrics = paint.fontMetrics
        val width = ceil(paint.measureText(text).toDouble()).toInt().coerceIn(8, 720)
        val height = ceil((metrics.descent - metrics.ascent).toDouble()).toInt().coerceIn(8, 180)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawText(text, 0f, -metrics.ascent, paint)
        return bitmap
    }

    fun renderProgressBar(
        context: Context,
        progress: Float,
        fillColor: Color,
        trackColor: Color,
        widthDp: Float = 220f,
        heightDp: Float = 8f
    ): Bitmap {
        val dm = context.resources.displayMetrics
        val widthPx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, widthDp, dm).toInt().coerceIn(48, 840)
        val heightPx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, heightDp, dm).toInt().coerceIn(6, 32)
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val radius = heightPx / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        paint.color = trackColor.toArgb()
        canvas.drawRoundRect(RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat()), radius, radius, paint)

        val clamped = progress.coerceIn(0f, 1f)
        val fillWidth = widthPx * clamped
        if (fillWidth > 1f) {
            paint.color = fillColor.toArgb()
            canvas.drawRoundRect(
                RectF(0f, 0f, fillWidth.coerceAtLeast(heightPx.toFloat()), heightPx.toFloat()),
                radius,
                radius,
                paint
            )
        }
        return bitmap
    }
}
