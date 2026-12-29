package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.ToviMotion
import com.example.ui.motion.toviPressScale
import com.example.ui.theme.ToviTheme

/**
 * Custom TOVI Material 3 switch with 48.dp touch target, spring-sliding frosted thumb,
 * subtle specular rim highlight, and tactile haptic click.
 */
@Composable
fun ToviSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val reduced = LocalReducedMotion.current
    val colors = ToviTheme.colors

    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.45f)
            checked -> colors.sageAccent
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = if (reduced) snap() else tween(220),
        label = "tovi_switch_track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 4.dp,
        animationSpec = if (reduced) snap() else ToviMotion.snappySpring(),
        label = "tovi_switch_thumb"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) colors.softBotanical else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = if (reduced) snap() else tween(180),
        label = "tovi_switch_thumb_color"
    )

    val rimColor = if (checked) {
        colors.softBotanical.copy(alpha = 0.45f)
    } else {
        colors.hairline
    }

    Box(
        modifier = modifier
            .size(width = 56.dp, height = 48.dp)
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(!checked)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(30.dp)
                .clip(CircleShape)
                .background(trackColor)
                .border(0.8.dp, rimColor, CircleShape)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = thumbOffset)
                    .size(22.dp)
                    .shadow(3.dp, CircleShape)
                    .clip(CircleShape)
                    .background(thumbColor)
                    .border(
                        width = 0.75.dp,
                        brush = Brush.verticalGradient(
                            listOf(colors.specularHighlight, Color.Transparent)
                        ),
                        shape = CircleShape
                    )
            )
        }
    }
}

/**
 * Custom TOVI Material 3 slider featuring a slim calm track, frosted-ring thumb,
 * haptic step feedback, and theme-aware active color (Soft Botanical or rare Ember).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToviSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    accentColor: Color = ToviTheme.colors.softBotanical,
    enabled: Boolean = true,
    steps: Int = 0,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var lastHapticBucket by remember { mutableIntStateOf(value.toInt()) }
    val interactionSource = remember { MutableInteractionSource() }

    Slider(
        value = value,
        onValueChange = { next ->
            val bucket = next.toInt()
            if (bucket != lastHapticBucket && kotlin.math.abs(bucket - lastHapticBucket) >= 5) {
                lastHapticBucket = bucket
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onValueChange(next)
        },
        valueRange = valueRange,
        steps = steps,
        enabled = enabled,
        interactionSource = interactionSource,
        thumb = {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onPrimary)
                    .border(2.dp, if (enabled) accentColor else ToviTheme.colors.quietText, CircleShape)
            )
        },
        track = { sliderState ->
            SliderDefaults.Track(
                sliderState = sliderState,
                modifier = Modifier.height(6.dp),
                drawStopIndicator = null,
                thumbTrackGapSize = 4.dp,
                colors = SliderDefaults.colors(
                    activeTrackColor = accentColor,
                    inactiveTrackColor = ToviTheme.colors.chartTrack
                )
            )
        },
        colors = SliderDefaults.colors(
            activeTrackColor = accentColor,
            inactiveTrackColor = ToviTheme.colors.chartTrack,
            thumbColor = accentColor
        ),
        modifier = modifier.fillMaxWidth()
    )
}

/**
 * Tactile pill button with subtle top edge sheen and spring press feedback.
 */
@Composable
fun ToviGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    borderColor: Color = ToviTheme.colors.subtleBorder,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val highlight = ToviTheme.colors.specularHighlight
    val resolvedContainer = if (enabled) containerColor else containerColor.copy(alpha = 0.42f)

    Box(
        modifier = modifier
            .height(52.dp)
            .toviPressScale(0.975f)
            .clip(CircleShape)
            .background(resolvedContainer)
            .background(
                Brush.verticalGradient(
                    0.0f to if (enabled) highlight else highlight.copy(alpha = 0.04f),
                    0.45f to Color.Transparent
                )
            )
            .border(0.8.dp, borderColor, CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = highlight),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            content = content
        )
    }
}
