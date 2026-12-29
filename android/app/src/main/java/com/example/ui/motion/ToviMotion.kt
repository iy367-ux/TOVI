package com.example.ui.motion

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign

val LocalReducedMotion = staticCompositionLocalOf { false }

/**
 * Reads Android's system animator duration scale so users who prefer reduced motion
 * get instant calm transitions and static breathing indicators.
 */
@Composable
fun rememberReducedMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f
        } catch (_: Exception) {
            false
        }
    }
}

@Composable
fun ProvideToviMotion(content: @Composable () -> Unit) {
    val reduced = rememberReducedMotionEnabled()
    CompositionLocalProvider(LocalReducedMotion provides reduced, content = content)
}

object ToviMotion {
    fun <T> gentleSpring() = spring<T>(
        dampingRatio = 0.84f,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> snappySpring() = spring<T>(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessMedium
    )

    fun <T> progressSpec(reducedMotion: Boolean) =
        if (reducedMotion) snap<T>() else tween<T>(durationMillis = 520)
}

/**
 * Subtle tactile spring press scale for custom cards and controls.
 * Automatically disables scaling when reduced motion is enabled.
 */
fun Modifier.toviPressScale(pressedScale: Float = 0.975f): Modifier = composed {
    val reduced = LocalReducedMotion.current
    if (reduced) return@composed this

    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = ToviMotion.snappySpring(),
        label = "press_scale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(Unit) {
            while (true) {
                awaitPointerEventScope {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    waitForUpOrCancellation()
                    isPressed = false
                }
            }
        }
}

/**
 * Animated Fraunces numeral/text swap that smoothly glides when metrics update,
 * or swaps instantly when reduced motion is enabled.
 */
@Composable
fun AnimatedEditorialValue(
    text: String,
    style: TextStyle,
    color: Color,
    textAlign: TextAlign = TextAlign.Start,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    if (reduced) {
        Text(
            text = text,
            style = style,
            color = color,
            textAlign = textAlign,
            modifier = modifier
        )
        return
    }

    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (fadeIn(tween(220)) + slideInVertically(tween(240)) { it / 4 }) togetherWith
                (fadeOut(tween(160)) + slideOutVertically(tween(180)) { -it / 4 }) using
                SizeTransform(clip = false)
        },
        label = "editorial_value",
        modifier = modifier
    ) { value ->
        Text(
            text = value,
            style = style,
            color = color,
            textAlign = textAlign
        )
    }
}
