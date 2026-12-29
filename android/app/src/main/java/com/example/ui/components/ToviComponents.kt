package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.DayUsagePoint
import com.example.ui.motion.AnimatedEditorialValue
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.ToviMotion
import com.example.ui.motion.toviPressScale
import com.example.ui.theme.ToviTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

@Composable
fun ToviLogoMark(
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val preview = if (LocalInspectionMode.current) painterResource(R.drawable.tovi_logo_mark) else null
    AsyncImage(
        model = R.drawable.tovi_logo_mark,
        contentDescription = "TOVI logo",
        placeholder = preview,
        error = preview,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.26f))
    )
}

@Composable
fun ToviCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    borderColor: Color? = ToviTheme.colors.subtleBorder,
    contentPadding: Dp = 22.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val shape = MaterialTheme.shapes.large
    val interactionSource = remember { MutableInteractionSource() }
    val colors = ToviTheme.colors

    val borderStroke = borderColor?.let { bottomColor ->
        val topRim = if (bottomColor == colors.subtleBorder) {
            colors.glassRimStart.copy(alpha = if (colors.isDark) 0.42f else 0.7f)
        } else {
            bottomColor
        }
        BorderStroke(
            width = 0.85.dp,
            brush = Brush.verticalGradient(
                0.0f to topRim,
                0.5f to bottomColor,
                1.0f to bottomColor
            )
        )
    }

    val cardModifier = if (onClick != null) {
        modifier
            .toviPressScale(0.982f)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
    } else {
        modifier
    }

    Surface(
        modifier = cardModifier.fillMaxWidth(),
        shape = shape,
        color = containerColor,
        border = borderStroke,
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier.background(
                Brush.verticalGradient(
                    0.0f to colors.specularHighlight.copy(alpha = if (colors.isDark) 0.24f else 0.18f),
                    0.35f to Color.Transparent
                )
            )
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
    }
}

@Composable
fun ToviHairline(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(0.75.dp)
            .background(ToviTheme.colors.hairline)
    )
}

@Composable
fun SectionHeading(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(12.dp))
            trailing()
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    accentColor: Color = ToviTheme.colors.softBotanical,
    containerColor: Color = ToviTheme.colors.softBotanicalContainer,
    contentColor: Color = MaterialTheme.colorScheme.onBackground,
    borderColor: Color? = null,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor,
        border = borderColor?.let { BorderStroke(0.75.dp, it) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(13.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Custom sliding capsule segmented selector with spring physics and subtle haptics.
 */
@Composable
fun <T> ToviSegmentedControl(
    options: List<T>,
    selectedOption: T,
    labelProvider: (T) -> String,
    testTagProvider: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val reduced = LocalReducedMotion.current
    val selectedIndex = options.indexOf(selectedOption).coerceAtLeast(0)
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val thumbColor = MaterialTheme.colorScheme.primary

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(CircleShape)
            .background(trackColor)
            .padding(4.dp)
    ) {
        val segmentWidth = maxWidth / options.size.coerceAtLeast(1)
        val thumbOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = if (reduced) snap() else ToviMotion.gentleSpring(),
            label = "segment_offset"
        )

        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(thumbColor)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEach { option ->
                val isSelected = option == selectedOption
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = if (reduced) snap() else tween(180),
                    label = "segment_text_color"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                if (!isSelected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(option)
                                }
                            }
                        )
                        .testTag(testTagProvider(option)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = labelProvider(option),
                        style = MaterialTheme.typography.labelLarge,
                        color = textColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun ToviProgressTrack(
    progress: Float,
    color: Color = ToviTheme.colors.softBotanical,
    trackColor: Color = ToviTheme.colors.chartTrack,
    height: Dp = 5.dp,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = ToviMotion.progressSpec(reduced),
        label = "track_progress"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(
            color = trackColor,
            size = size,
            cornerRadius = radius
        )
        val fillWidth = size.width * animatedProgress
        if (fillWidth > 1f) {
            drawRoundRect(
                color = color,
                size = Size(fillWidth, size.height),
                cornerRadius = radius
            )
        }
    }
}

@Composable
fun WalletArcGauge(
    fractionUsed: Float,
    remainingMinutes: Int,
    budgetMinutes: Int,
    isDepleted: Boolean,
    size: Dp = 176.dp,
    showInnerCaption: Boolean = true,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    var revealed by remember { mutableStateOf(reduced) }
    LaunchedEffect(Unit) { revealed = true }

    val targetRemaining = if (revealed) (1f - fractionUsed).coerceIn(0f, 1f) else 0f
    val animatedRemaining by animateFloatAsState(
        targetValue = targetRemaining,
        animationSpec = if (reduced) snap() else tween(durationMillis = 720, easing = FastOutSlowInEasing),
        label = "wallet_arc_remaining"
    )

    val trackColor = ToviTheme.colors.chartTrack
    val hairlineColor = ToviTheme.colors.hairline
    val targetColor = if (isDepleted || fractionUsed >= 0.85f) {
        ToviTheme.colors.emberAccent
    } else {
        ToviTheme.colors.softBotanical
    }
    val fillColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = if (reduced) snap() else tween(360),
        label = "wallet_arc_color"
    )
    val gaugeDesc = if (isDepleted) {
        "Daily time wallet spent. ${formatMinutesCompact(budgetMinutes)} daily allowance."
    } else {
        "${formatMinutesCompact(remainingMinutes)} remaining out of ${formatMinutesCompact(budgetMinutes)} daily time wallet."
    }

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = gaugeDesc },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            val strokeWidth = when {
                size < 126.dp -> 9.dp.toPx()
                size < 150.dp -> 10.5.dp.toPx()
                else -> 12.dp.toPx()
            }
            val arcSize = Size(this.size.width, this.size.height)
            val startAngle = 138f
            val totalSweep = 264f
            val radius = arcSize.minDimension / 2f
            val center = Offset(arcSize.width / 2f, arcSize.height / 2f)

            // Delicate inner hairline ring for quiet instrument-like finish
            drawCircle(
                color = hairlineColor,
                radius = (radius - strokeWidth * 1.15f).coerceAtLeast(8f),
                center = center,
                style = Stroke(width = 0.8.dp.toPx())
            )
            // Resting track arc
            drawArc(
                color = trackColor,
                startAngle = startAngle,
                sweepAngle = totalSweep,
                useCenter = false,
                topLeft = Offset.Zero,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            if (animatedRemaining > 0.004f) {
                val sweep = totalSweep * animatedRemaining
                // Soft ambient outer glow under the active arc
                drawArc(
                    color = fillColor.copy(alpha = 0.16f),
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset.Zero,
                    size = arcSize,
                    style = Stroke(width = strokeWidth + 5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = fillColor,
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset.Zero,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                // Crisp tip beacon dot marking remaining edge
                if (animatedRemaining > 0.03f) {
                    val tipRadians = (startAngle + sweep) * (PI / 180.0)
                    val tipX = center.x + radius * cos(tipRadians).toFloat()
                    val tipY = center.y + radius * sin(tipRadians).toFloat()
                    drawCircle(
                        color = fillColor.copy(alpha = 0.3f),
                        radius = strokeWidth * 0.56f,
                        center = Offset(tipX, tipY)
                    )
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedEditorialValue(
                text = formatMinutesCompact(remainingMinutes),
                style = (when {
                    size < 126.dp -> MaterialTheme.typography.headlineMedium
                    size < 150.dp -> MaterialTheme.typography.headlineLarge
                    else -> MaterialTheme.typography.displayMedium
                }).copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onBackground
            )
            if (showInnerCaption) {
                Text(
                    text = if (isDepleted) "spent today" else "left of ${formatMinutesCompact(budgetMinutes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Performance-aware breathing ring: only animates its subtle ambient aura while actively
 * running (and pauses completely when reduced motion is enabled).
 */
@Composable
fun BreathingRing(
    progress: Float,
    isPaused: Boolean,
    centerLabel: String,
    centerCaption: String,
    accentColor: Color = ToviTheme.colors.softBotanical,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (reduced) snap() else tween(450),
        label = "breath_progress"
    )

    val breathScale = if (!isPaused && !reduced) {
        val infiniteTransition = rememberInfiniteTransition(label = "breathing_aura")
        val value by infiniteTransition.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.03f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "aura_scale"
        )
        value
    } else {
        0.92f
    }

    val trackColor = ToviTheme.colors.chartTrack
    val ringColor by animateColorAsState(
        targetValue = if (isPaused) ToviTheme.colors.emberAccent else accentColor,
        animationSpec = if (reduced) snap() else tween(300),
        label = "ring_color"
    )

    Box(
        modifier = modifier.size(240.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            val baseRadius = this.size.minDimension / 2f
            val auraRadius = baseRadius * 0.82f * breathScale

            drawCircle(
                color = ringColor.copy(alpha = 0.11f),
                radius = auraRadius
            )
            drawCircle(
                color = trackColor,
                radius = baseRadius - 8.dp.toPx(),
                style = Stroke(width = 8.dp.toPx())
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = Offset(8.dp.toPx(), 8.dp.toPx()),
                size = Size(
                    this.size.width - 16.dp.toPx(),
                    this.size.height - 16.dp.toPx()
                ),
                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerLabel,
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = centerCaption,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun WeeklyRhythmChart(
    points: List<DayUsagePoint>,
    budgetMinutes: Int,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    var revealed by remember { mutableStateOf(reduced) }
    LaunchedEffect(points) { revealed = true }

    val revealFraction by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = if (reduced) snap() else tween(durationMillis = 620, easing = FastOutSlowInEasing),
        label = "chart_reveal"
    )

    val maxVal = max(
        points.maxOfOrNull { max(it.totalMinutes, it.walletMinutes) } ?: 60,
        budgetMinutes.coerceAtLeast(30)
    ).toFloat()
    val trackColor = ToviTheme.colors.chartTrack
    val totalColor = MaterialTheme.colorScheme.primary
    val walletColor = ToviTheme.colors.emberAccent
    val todayColor = ToviTheme.colors.softBotanical
    val dashedEffect = remember { PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f) }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
        ) {
            if (points.isEmpty()) return@Canvas
            val barCount = points.size
            val slotWidth = size.width / barCount
            val barWidth = (slotWidth * 0.42f).coerceAtMost(24.dp.toPx())
            val topPad = 10.dp.toPx()
            val maxBarHeight = size.height - topPad

            val budgetY = (size.height - (budgetMinutes / maxVal).coerceIn(0f, 1f) * maxBarHeight)
                .coerceIn(topPad, size.height - 2.dp.toPx())
            drawLine(
                color = walletColor.copy(alpha = 0.72f),
                start = Offset(0f, budgetY),
                end = Offset(size.width, budgetY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = dashedEffect
            )

            points.forEachIndexed { index, point ->
                val x = index * slotWidth + (slotWidth - barWidth) / 2f
                val corner = CornerRadius(barWidth / 2f, barWidth / 2f)
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, size.height - maxBarHeight),
                    size = Size(barWidth, maxBarHeight),
                    cornerRadius = corner
                )
                val totalHeight = (point.totalMinutes / maxVal).coerceIn(0f, 1f) * maxBarHeight * revealFraction
                if (totalHeight > 2f) {
                    drawRoundRect(
                        color = if (point.isToday) todayColor else totalColor,
                        topLeft = Offset(x, size.height - totalHeight),
                        size = Size(barWidth, totalHeight.coerceAtLeast(6.dp.toPx())),
                        cornerRadius = corner
                    )
                }
                val walletHeight = (point.walletMinutes / maxVal).coerceIn(0f, 1f) * maxBarHeight * revealFraction
                if (walletHeight > 2f) {
                    drawRoundRect(
                        color = walletColor,
                        topLeft = Offset(x, size.height - walletHeight),
                        size = Size(barWidth, walletHeight.coerceAtLeast(6.dp.toPx())),
                        cornerRadius = corner
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            points.forEach { point ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = point.dayLabel.take(3),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (point.isToday) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (point.isToday) MaterialTheme.colorScheme.onBackground
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = when {
                            point.totalMinutes > 0 -> formatMinutesCompact(point.totalMinutes)
                            point.isToday -> "0m"
                            else -> "—"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (point.isToday || point.totalMinutes > 0) MaterialTheme.colorScheme.onSurfaceVariant
                        else ToviTheme.colors.quietText
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChartLegendItem(label = "Total", color = totalColor)
            ChartLegendItem(label = "Today", color = todayColor)
            ChartLegendItem(label = "Wallet", color = walletColor)
        }
    }
}

@Composable
private fun ChartLegendItem(
    label: String,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun HealthRow(
    title: String,
    subtitle: String,
    isHealthy: Boolean,
    actionLabel: String,
    icon: ImageVector,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (isHealthy) ToviTheme.colors.softBotanicalContainer
                        else MaterialTheme.colorScheme.tertiaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isHealthy) ToviTheme.colors.softBotanical
                    else ToviTheme.colors.emberAccent,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                modifier = Modifier
                    .toviPressScale(0.95f)
                    .clip(CircleShape)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAction()
                    },
                shape = CircleShape,
                color = if (isHealthy) ToviTheme.colors.softBotanicalContainer
                else MaterialTheme.colorScheme.tertiary
            ) {
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isHealthy) "Active" else actionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isHealthy) ToviTheme.colors.softBotanical
                        else MaterialTheme.colorScheme.onTertiary
                    )
                }
            }
        }
    }
}

fun formatMinutesCompact(minutes: Int): String {
    if (minutes <= 0) return "0m"
    val hours = minutes / 60
    val mins = minutes % 60
    return when {
        hours > 0 && mins > 0 -> "${hours}h ${mins}m"
        hours > 0 -> "${hours}h"
        else -> "${mins}m"
    }
}

fun formatSecondsTimer(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
}
