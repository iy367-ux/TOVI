package com.example.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.HealthyAlternativeEntity
import com.example.data.model.InterruptionStyle
import com.example.data.model.ProtectionMode
import com.example.ui.components.BreathingRing
import com.example.ui.components.StatusPill
import com.example.ui.components.ToviCard
import com.example.ui.components.ToviGlassPanel
import com.example.ui.components.ToviLogoMark
import com.example.ui.theme.ToviTheme
import kotlinx.coroutines.delay
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MindfulInterruptionScreen(
    appLabel: String,
    reason: String,
    initialStyle: InterruptionStyle,
    coolingSeconds: Int,
    protectionMode: ProtectionMode,
    showHealthyAlternatives: Boolean,
    alternatives: List<HealthyAlternativeEntity>,
    onOutcome: (outcome: String, note: String, mood: String, secondsTaken: Int) -> Unit,
    onClose: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val totalSeconds = coolingSeconds.coerceIn(5, 90)
    var remainingSeconds by remember(totalSeconds) { mutableIntStateOf(totalSeconds) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var currentStyle by remember(initialStyle) { mutableStateOf(initialStyle) }
    var selectedIntention by remember { mutableStateOf("") }
    var selectedMood by remember { mutableStateOf("") }
    var reflectionNote by remember { mutableStateOf("") }
    var showBypassForm by remember { mutableStateOf(false) }
    var showCheckIn by remember { mutableStateOf(false) }
    var rotationComplete by remember { mutableStateOf(false) }
    var rotationProgress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(totalSeconds) {
        while (remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds = (remainingSeconds - 1).coerceAtLeast(0)
            elapsedSeconds += 1
        }
    }

    val isReIntervention = reason == "RE_INTERVENTION"
    val canContinue = remainingSeconds == 0 || (currentStyle == InterruptionStyle.ROTATE_RESET && rotationComplete)
    val headline = when (reason) {
        "APP_OPEN" -> "Before opening $appLabel"
        "RE_INTERVENTION" -> "Still in $appLabel?"
        "WALLET_LOW" -> "Your time wallet is done"
        "APP_CAP_REACHED", "SOFT_CAP" -> "$appLabel reached your soft limit"
        "SCROLL_THRESHOLD" -> "A pause from scrolling"
        "RETURN_CUE" -> "A gentle nudge back"
        else -> "Take a quiet pause"
    }
    val subline = when (reason) {
        "APP_OPEN" -> "A moment here keeps your phone working for you, not the other way around."
        "RE_INTERVENTION" -> "Just checking in. Is this still how you want to spend the next few minutes?"
        "WALLET_LOW" -> "You used today's shared time. Stepping away is easy, or you can pause and decide."
        "APP_CAP_REACHED", "SOFT_CAP" -> "You set a softer cap for $appLabel today. Ready to head back or take a breath?"
        "SCROLL_THRESHOLD" -> "Scrolling speeds up time. Take one slow moment before continuing."
        else -> "Notice how you feel right now. You are always in charge of what comes next."
    }

    val intentOptions = remember {
        listOf("Quick reply", "Check one thing", "Take a short break", "Just bored")
    }
    val moodOptions = remember {
        listOf("Calm", "Tired", "Bored", "Restless", "Curious", "Stressed")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        androidx.compose.foundation.Image(
            painter = painterResource(R.drawable.img_botanical_pause),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (ToviTheme.colors.isDark) 0.16f else 0.11f)
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .align(Alignment.TopCenter)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ToviLogoMark(size = 28.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        StatusPill(
                            label = if (isReIntervention) "Re-check · ${protectionMode.title}" else "${protectionMode.title} pause",
                            accentColor = ToviTheme.colors.softBotanical,
                            containerColor = ToviTheme.colors.softBotanicalContainer
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("interruption_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close pause screen",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = headline,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = subline,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Quick style switcher pills so users can pick what helps right now
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    InterruptionStyle.entries.forEach { style ->
                        val active = currentStyle == style
                        val bg by animateColorAsState(
                            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                            animationSpec = tween(180),
                            label = "style_chip_bg"
                        )
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    currentStyle = style
                                }
                                .testTag("style_chip_${style.name.lowercase()}"),
                            shape = CircleShape,
                            color = bg
                        ) {
                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = style.shortLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                AnimatedContent(
                    targetState = currentStyle,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                    label = "interruption_style_body"
                ) { style ->
                    when (style) {
                        InterruptionStyle.BREATHE -> {
                            val progress = 1f - (remainingSeconds.toFloat() / totalSeconds.toFloat())
                            val phase = when ((elapsedSeconds % 8)) {
                                in 0..3 -> "Breathe in slowly"
                                else -> "Breathe out gently"
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                BreathingRing(
                                    progress = progress,
                                    isPaused = remainingSeconds == 0,
                                    centerLabel = if (remainingSeconds > 0) "${remainingSeconds}s" else "Ready",
                                    centerCaption = if (remainingSeconds > 0) phase else "Choose what fits",
                                    accentColor = ToviTheme.colors.softBotanical
                                )
                            }
                        }

                        InterruptionStyle.GUIDED_478 -> {
                            val cycleSec = elapsedSeconds % 19
                            val phaseLabel = when {
                                remainingSeconds == 0 -> "Cycle complete"
                                cycleSec < 4 -> "Inhale · ${4 - cycleSec}s"
                                cycleSec < 11 -> "Hold gently · ${11 - cycleSec}s"
                                else -> "Exhale slowly · ${19 - cycleSec}s"
                            }
                            val progress = when {
                                remainingSeconds == 0 -> 1f
                                cycleSec < 4 -> (cycleSec + 1) / 4f
                                cycleSec < 11 -> 1f
                                else -> (19 - cycleSec) / 8f
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                BreathingRing(
                                    progress = progress,
                                    isPaused = remainingSeconds == 0,
                                    centerLabel = if (remainingSeconds > 0) "${remainingSeconds}s" else "Calm",
                                    centerCaption = phaseLabel,
                                    accentColor = ToviTheme.colors.softBotanical
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "4 seconds in · 7 seconds hold · 8 seconds out",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ToviTheme.colors.quietText
                                )
                            }
                        }

                        InterruptionStyle.ROTATE_RESET -> {
                            RotateResetPanel(
                                isComplete = rotationComplete,
                                progress = rotationProgress,
                                remainingSeconds = remainingSeconds,
                                onProgressChanged = { p ->
                                    rotationProgress = p
                                    if (p >= 1f && !rotationComplete) {
                                        rotationComplete = true
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                },
                                onManualComplete = {
                                    rotationProgress = 1f
                                    rotationComplete = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            )
                        }

                        InterruptionStyle.INTENTION -> {
                            ToviGlassPanel(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.SelfImprovement,
                                        contentDescription = null,
                                        tint = ToviTheme.colors.softBotanical
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "What are you opening $appLabel for?",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    intentOptions.forEach { option ->
                                        val selected = selectedIntention == option
                                        Surface(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable { selectedIntention = option },
                                            shape = CircleShape,
                                            color = if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceContainerHigh
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .padding(horizontal = 16.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = option,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                                    else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                                if (remainingSeconds > 0) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "Pause timer: ${remainingSeconds}s left",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ToviTheme.colors.quietText
                                    )
                                }
                            }
                        }

                        InterruptionStyle.QUICK_REFLECTION -> {
                            ToviGlassPanel(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "“Is opening $appLabel what I actually wanted right now?”",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontStyle = FontStyle.Italic),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "No wrong answer. Just noticing once breaks the automatic loop.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (remainingSeconds > 0) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "Quiet moment: ${remainingSeconds}s",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ToviTheme.colors.softBotanical
                                    )
                                }
                            }
                        }

                        InterruptionStyle.PERSONAL_REFLECTION -> {
                            ToviGlassPanel(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "How are you feeling?",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    moodOptions.forEach { mood ->
                                        val selected = selectedMood == mood
                                        Surface(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable { selectedMood = mood },
                                            shape = CircleShape,
                                            color = if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceContainerHigh
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .padding(horizontal = 14.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = mood,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                                    else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = reflectionNote,
                                    onValueChange = { reflectionNote = it },
                                    placeholder = { Text("Optional private note (saved on this phone)") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("interruption_reflection_input"),
                                    shape = RoundedCornerShape(16.dp),
                                    singleLine = false,
                                    maxLines = 3,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = ToviTheme.colors.softBotanical,
                                        unfocusedBorderColor = ToviTheme.colors.subtleBorder
                                    )
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Primary action: Step away / Return home
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val note = listOf(selectedIntention, reflectionNote)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                        onOutcome("STEPPED_AWAY", note, selectedMood, elapsedSeconds)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("interruption_step_away_button"),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Step away & return home", style = MaterialTheme.typography.titleMedium)
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val note = listOf(selectedIntention, reflectionNote)
                                .filter { it.isNotBlank() }
                                .joinToString(" · ")
                            onOutcome("STARTED_SESSION", note, selectedMood, elapsedSeconds)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("interruption_start_session_button"),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, ToviTheme.colors.subtleBorder)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Start session", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = {
                            val note = listOf(selectedIntention, reflectionNote)
                                .filter { it.isNotBlank() }
                                .joinToString(" · ")
                            onOutcome("CONTINUED_AFTER_PAUSE", note, selectedMood, elapsedSeconds)
                        },
                        enabled = canContinue,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("interruption_continue_button"),
                        shape = CircleShape,
                        border = BorderStroke(
                            1.dp,
                            if (canContinue) ToviTheme.colors.softBotanical else ToviTheme.colors.subtleBorder
                        )
                    ) {
                        Text(
                            text = if (canContinue) "Continue (${protectionMode.graceMinutesAfterContinue}m)"
                            else "Wait ${remainingSeconds}s",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { showCheckIn = !showCheckIn },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("interruption_toggle_checkin_button")
                    ) {
                        Text(
                            text = if (showCheckIn) "Hide check-in" else "Add a quick note",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = { showBypassForm = !showBypassForm },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("interruption_bypass_toggle_button")
                    ) {
                        Text(
                            text = "Emergency bypass",
                            style = MaterialTheme.typography.labelMedium,
                            color = ToviTheme.colors.emberAccent
                        )
                    }
                }

                if (showCheckIn && currentStyle != InterruptionStyle.PERSONAL_REFLECTION) {
                    Spacer(modifier = Modifier.height(8.dp))
                    ToviCard {
                        Text("Optional mood", style = MaterialTheme.typography.labelLarge)
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            moodOptions.forEach { mood ->
                                val selected = selectedMood == mood
                                Surface(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { selectedMood = if (selected) "" else mood },
                                    shape = CircleShape,
                                    color = if (selected) ToviTheme.colors.softBotanicalContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .height(48.dp)
                                            .padding(horizontal = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = mood,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) ToviTheme.colors.softBotanical
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = reflectionNote,
                            onValueChange = { reflectionNote = it },
                            placeholder = { Text("What brought you here?") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            singleLine = true
                        )
                    }
                }

                if (showBypassForm) {
                    Spacer(modifier = Modifier.height(10.dp))
                    ToviCard(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                        borderColor = ToviTheme.colors.emberAccent.copy(alpha = 0.4f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = ToviTheme.colors.emberAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Emergency bypass — no guilt, ever",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            protectionMode.bypassCooldownNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = reflectionNote,
                            onValueChange = { reflectionNote = it },
                            placeholder = { Text("Optional reason (e.g. family message)") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                onOutcome("EMERGENCY_BYPASS", reflectionNote, selectedMood, elapsedSeconds)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("interruption_confirm_bypass_button"),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ToviTheme.colors.emberAccent,
                                contentColor = MaterialTheme.colorScheme.onTertiary
                            )
                        ) {
                            Text("Allow access now")
                        }
                    }
                }

                val enabledAlts = remember(alternatives) { alternatives.filter { it.isEnabled }.take(3) }
                if (showHealthyAlternatives && enabledAlts.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(18.dp))
                    ToviCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.Spa,
                                contentDescription = null,
                                tint = ToviTheme.colors.softBotanical,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Or try something calmer instead",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        enabledAlts.forEach { alt ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        onOutcome(
                                            "STEPPED_AWAY",
                                            "Chose alternative: ${alt.title}",
                                            selectedMood,
                                            elapsedSeconds
                                        )
                                    }
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(ToviTheme.colors.softBotanical)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        alt.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    if (alt.hint.isNotBlank()) {
                                        Text(
                                            alt.hint,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun RotateResetPanel(
    isComplete: Boolean,
    progress: Float,
    remainingSeconds: Int,
    onProgressChanged: (Float) -> Unit,
    onManualComplete: () -> Unit
) {
    val context = LocalContext.current
    var hasAccelerometer by remember { mutableStateOf(true) }

    DisposableEffect(context, isComplete) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val displayManager = context.getSystemService(DisplayManager::class.java)
        val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensorManager == null || accel == null || isComplete) {
            hasAccelerometer = accel != null
            onDispose { }
        } else {
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent?) {
                    val values = event?.values ?: return
                    val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation
                        ?: Surface.ROTATION_0
                    val x = values[0]
                    val y = values[1]
                    val lateral = when (rotation) {
                        Surface.ROTATION_90, Surface.ROTATION_270 -> abs(y)
                        else -> abs(x)
                    }
                    // Gentle tilt (~5.5 m/s^2 lateral gravity) completes the physical reset
                    val p = (lateral / 5.5f).coerceIn(0f, 1f)
                    onProgressChanged(p)
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
            onDispose { sensorManager.unregisterListener(listener) }
        }
    }

    ToviGlassPanel(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(
                        if (isComplete) ToviTheme.colors.softBotanicalContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isComplete) Icons.Rounded.Check else Icons.Outlined.ScreenRotation,
                    contentDescription = null,
                    tint = if (isComplete) ToviTheme.colors.softBotanical else MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = if (isComplete) "Nice reset." else "Gently tilt your phone sideways",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isComplete) "That physical movement helped interrupt autopilot."
                else if (hasAccelerometer) "Tilt ${(progress * 100).toInt()}% · or tap below if on a desk or Chromebook."
                else "No motion sensor here. Tap below to complete your reset.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (!isComplete) {
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedButton(
                    onClick = onManualComplete,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("rotate_manual_complete_button"),
                    shape = CircleShape
                ) {
                    Text("Complete reset (${remainingSeconds}s)")
                }
            }
        }
    }
}
