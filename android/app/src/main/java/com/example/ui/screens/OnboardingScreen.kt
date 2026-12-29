package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ProtectionHealthState
import com.example.data.model.ThemeMode
import com.example.ui.components.HealthRow
import com.example.ui.components.ToviCard
import com.example.ui.components.ToviLogoMark
import com.example.ui.components.ToviSegmentedControl
import com.example.ui.theme.MutedMist
import com.example.ui.theme.ToviTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    themeMode: ThemeMode,
    health: ProtectionHealthState,
    onSelectTheme: (ThemeMode) -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onRequestNotifications: () -> Unit,
    onOpenAppPicker: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onFinish: (selectedGoals: Set<String>, schedulePreset: String) -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    var selectedGoals by remember { mutableStateOf(setOf("Spend less time scrolling")) }
    var schedulePreset by remember { mutableStateOf("ALL_DAY") }

    val goals = remember {
        listOf(
            "Spend less time scrolling",
            "Focus better while studying",
            "Be more present with people",
            "Sleep better",
            "Cut down late-night checking",
            "Build calmer daily routines"
        )
    }

    val scheduleChoices = remember {
        listOf(
            Triple("ALL_DAY", "All day, gentle pauses", "Ask briefly whenever you open a chosen app."),
            Triple("WEEKDAYS", "Weekdays 9 AM – 5 PM", "Create a calm weekday work or study schedule."),
            Triple("EVENINGS", "Evenings 8 PM – 7 AM", "Help wind down and protect sleep overnight.")
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ToviLogoMark(size = 34.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "TOVI",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                TextButton(
                    onClick = { onFinish(selectedGoals, schedulePreset) },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("onboarding_skip_button")
                ) {
                    Text(
                        text = "Skip",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Subtle progress dots
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(4) { idx ->
                    Box(
                        modifier = Modifier
                            .height(4.dp)
                            .width(if (idx == step) 28.dp else 10.dp)
                            .clip(CircleShape)
                            .background(
                                if (idx <= step) ToviTheme.colors.softBotanical
                                else ToviTheme.colors.chartTrack
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val forward = targetState > initialState
                    (fadeIn(tween(240)) + slideInHorizontally { if (forward) it / 8 else -it / 8 }) togetherWith
                        (fadeOut(tween(180)) + slideOutHorizontally { if (forward) -it / 8 else it / 8 })
                },
                label = "onboarding_step"
            ) { currentStep ->
                when (currentStep) {
                    0 -> Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                                .clip(RoundedCornerShape(28.dp))
                        ) {
                            Image(
                                painter = painterResource(R.drawable.img_forest_canopy),
                                contentDescription = "Quiet forest canopy",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                ToviTheme.colors.heroScrimEnd,
                                                ToviTheme.colors.heroScrimStart
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(22.dp)
                            ) {
                                Text(
                                    text = "Time, on your terms.",
                                    style = MaterialTheme.typography.headlineLarge.copy(fontStyle = FontStyle.Italic),
                                    color = MutedMist
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        Text(
                            text = "Modern apps are remarkably good at keeping your attention. TOVI simply gives it back — quietly, honestly, and without guilt.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Everything stays on your phone. No accounts, no streaks, no rankings.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(22.dp))

                        Text(
                            text = "Choose your theme",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        ToviSegmentedControl(
                            options = listOf(ThemeMode.FOREST_CALM, ThemeMode.BOTANICAL_LIGHT),
                            selectedOption = if (themeMode == ThemeMode.BOTANICAL_LIGHT) ThemeMode.BOTANICAL_LIGHT else ThemeMode.FOREST_CALM,
                            labelProvider = { it.label },
                            testTagProvider = { "onboarding_theme_${it.name.lowercase()}" },
                            onSelect = onSelectTheme
                        )
                    }

                    1 -> Column {
                        Text(
                            text = "What would you like help with?",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Pick as many as fit. This only adjusts your gentle starter setup.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            goals.forEach { goal ->
                                val selected = goal in selectedGoals
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable {
                                            selectedGoals = if (selected) selectedGoals - goal else selectedGoals + goal
                                        }
                                        .testTag("onboarding_goal_${goal.lowercase().replace(" ", "_")}"),
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (selected) ToviTheme.colors.softBotanicalContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) ToviTheme.colors.softBotanical else ToviTheme.colors.subtleBorder
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .height(52.dp)
                                            .padding(horizontal = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (selected) {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = ToviTheme.colors.softBotanical,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                        }
                                        Text(
                                            text = goal,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                }
                            }
                        }
                    }

                    2 -> Column {
                        Text(
                            text = "When should TOVI step in?",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "You can customise exact days and hours anytime inside Settings.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        scheduleChoices.forEach { (id, title, desc) ->
                            val selected = schedulePreset == id
                            ToviCard(
                                containerColor = if (selected) ToviTheme.colors.softBotanicalContainer
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                borderColor = if (selected) ToviTheme.colors.softBotanical else ToviTheme.colors.subtleBorder,
                                onClick = { schedulePreset = id },
                                modifier = Modifier.testTag("onboarding_schedule_${id.lowercase()}")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Outlined.Schedule,
                                        contentDescription = null,
                                        tint = if (selected) ToviTheme.colors.softBotanical
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                        Text(
                                            text = desc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = ToviTheme.colors.softBotanical
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onOpenAppPicker,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("onboarding_pick_apps_button"),
                            shape = CircleShape
                        ) {
                            Icon(Icons.Outlined.Apps, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (health.trackedWalletAppCount > 0)
                                    "${health.trackedWalletAppCount} apps chosen · Edit apps"
                                else "Choose apps for your Time Wallet (optional)"
                            )
                        }
                    }

                    else -> Column {
                        Text(
                            text = "Just three essentials",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "TOVI never reads messages, passwords, or screen text. All data stays on your device, and every permission is optional.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(18.dp))

                        HealthRow(
                            title = "Instant app pause",
                            subtitle = "Detects when a chosen app opens so TOVI can ask right away. Never reads screen content.",
                            isHealthy = health.hasAccessibilityEnabled,
                            actionLabel = "Turn on",
                            icon = Icons.Outlined.AccessibilityNew,
                            onAction = onOpenAccessibility
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        HealthRow(
                            title = "Usage Access",
                            subtitle = "Reads real daily app time on this phone for your Time Wallet.",
                            isHealthy = health.hasUsageAccess,
                            actionLabel = "Allow",
                            icon = Icons.Outlined.QueryStats,
                            onAction = onOpenUsageAccess
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        HealthRow(
                            title = "Notifications",
                            subtitle = "Friendly return cues and active session timer.",
                            isHealthy = health.hasNotificationPermission,
                            actionLabel = "Allow",
                            icon = Icons.Outlined.NotificationsActive,
                            onAction = onRequestNotifications
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Optional extras like Quiet notifications and battery tuning are tucked inside Settings → Protection whenever you want them.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ToviTheme.colors.quietText
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(
                            onClick = onOpenPrivacyPolicy,
                            modifier = Modifier.height(48.dp).testTag("onboarding_privacy_policy_button")
                        ) {
                            Text(
                                "Read Privacy Policy",
                                style = MaterialTheme.typography.labelLarge,
                                color = ToviTheme.colors.softBotanical
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step -= 1 },
                        modifier = Modifier
                            .weight(0.4f)
                            .height(54.dp)
                            .testTag("onboarding_back_button"),
                        shape = CircleShape
                    ) {
                        Text("Back")
                    }
                }
                Button(
                    onClick = {
                        if (step < 3) step += 1
                        else onFinish(selectedGoals, schedulePreset)
                    },
                    modifier = Modifier
                        .weight(if (step > 0) 0.6f else 1f)
                        .height(54.dp)
                        .testTag("onboarding_next_button"),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = if (step < 3) "Continue" else "Start with TOVI",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Your time belongs to you.",
                style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                color = ToviTheme.colors.quietText,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
