package com.example.ui.components

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ToviTheme

/**
 * Determines whether the device can run real API 31+ surface blur smoothly
 * without taxing low-RAM or older Android devices.
 */
@Composable
fun rememberSupportsLiquidBlur(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return@remember false
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        am?.isLowRamDevice != true
    }
}

/**
 * Selective Liquid Glass surface:
 * - Wallpaper-independent, strictly derived from Forest Calm / Botanical Light palette.
 * - Uses subtle top-lit edge highlight and translucent layered depth without washing out text.
 * - Blurs only its dedicated tint backing layer on API 31+ non-low-RAM devices;
 *   falls back cleanly to calibrated frosted opacity on weaker/older hardware.
 */
@Composable
fun ToviGlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    elevated: Boolean = true,
    blurRadius: Dp = 18.dp,
    tintOverride: Color? = null,
    contentPadding: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = ToviTheme.colors
    val supportsBlur = rememberSupportsLiquidBlur()

    val baseTint = tintOverride ?: colors.glassSurface

    val specularSheen = Brush.verticalGradient(
        0.0f to colors.specularHighlight,
        0.26f to colors.specularHighlight.copy(alpha = colors.specularHighlight.alpha * 0.35f),
        1.0f to Color.Transparent
    )

    val rimBrush = Brush.verticalGradient(
        0.0f to colors.glassRimStart,
        0.45f to colors.glassRimStart.copy(alpha = colors.glassRimStart.alpha * 0.38f),
        1.0f to colors.glassRimEnd
    )

    val shadowModifier = if (elevated) {
        Modifier.shadow(
            elevation = if (colors.isDark) 16.dp else 10.dp,
            shape = shape,
            ambientColor = colors.shadowTint,
            spotColor = colors.shadowTint
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(shadowModifier)
            .clip(shape)
    ) {
        // Dedicated translucent backdrop layer (blurred only when hardware supports it cleanly)
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (supportsBlur) Modifier.blur(blurRadius)
                    else Modifier
                )
                .background(baseTint)
        )
        // Subtle directional specular reflection (never overpowering)
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(specularSheen)
                .border(width = 0.85.dp, brush = rimBrush, shape = shape)
        )
        // Foreground text & controls stay razor-sharp above the frosted backing
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * Compact raw-box variant used by the floating frosted bottom navigation bar
 * and custom floating pill indicators.
 */
@Composable
fun ToviGlassCapsule(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(34.dp),
    blurRadius: Dp = 20.dp,
    tintOverride: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = ToviTheme.colors
    val supportsBlur = rememberSupportsLiquidBlur()

    val baseTint = tintOverride ?: colors.navTranslucent

    val rimBrush = Brush.verticalGradient(
        0.0f to colors.glassRimStart,
        0.42f to colors.glassRimStart.copy(alpha = colors.glassRimStart.alpha * 0.42f),
        1.0f to colors.glassRimEnd
    )

    val innerSheen = Brush.verticalGradient(
        0.0f to colors.specularHighlight,
        0.38f to Color.Transparent
    )

    Box(
        modifier = modifier
            .shadow(
                elevation = if (colors.isDark) 20.dp else 12.dp,
                shape = shape,
                ambientColor = colors.shadowTint,
                spotColor = colors.shadowTint
            )
            .clip(shape)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(if (supportsBlur) Modifier.blur(blurRadius) else Modifier)
                .background(baseTint)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(innerSheen)
                .border(width = 0.9.dp, brush = rimBrush, shape = shape)
        )
        content()
    }
}
