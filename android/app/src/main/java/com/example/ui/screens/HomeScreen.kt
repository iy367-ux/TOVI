package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ProtectionMode
import com.example.platform.ScheduleEvaluator
import com.example.ui.ToviUiState
import com.example.ui.components.SectionHeading
import com.example.ui.components.StatusPill
import com.example.ui.components.ToviCard
import com.example.ui.components.ToviHairline
import com.example.ui.components.ToviLogoMark
import com.example.ui.components.ToviProgressTrack
import com.example.ui.components.ToviSegmentedControl
import com.example.ui.components.WalletArcGauge
import com.example.ui.components.formatMinutesCompact
import com.example.ui.components.formatSecondsTimer
import com.example.ui.theme.Ember
import com.example.ui.theme.HeroOutline
import com.example.ui.theme.HeroPillBackdrop
import com.example.ui.theme.HeroScrimBottom
import com.example.ui.theme.HeroScrimTop
import com.example.ui.theme.MutedMist
import com.example.ui.theme.OnSoftBotanical
import com.example.ui.theme.SoftBotanical
import com.example.ui.theme.ToviTheme

@Composable
fun HomeScreen(
    state: ToviUiState,
    bottomPadding: Dp,
    onStartSessionClick: () -> Unit,
    onPauseNowClick: () -> Unit,
    onOpenWalletDetail: () -> Unit,
    onOpenSessions: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAppPicker: () -> Unit,
    onSelectProtectionMode: (ProtectionMode) -> Unit,
    onTogglePauseActiveSession: () -> Unit,
    onEndActiveSessionEarly: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isExpanded = maxWidth >= 840.dp
        val isSmallPhone = maxWidth < 365.dp
        val horizontalPad = when {
            isExpanded -> 32.dp
            isSmallPhone -> 16.dp
            else -> 20.dp
        }
        val cardPad = if (isSmallPhone) 18.dp else 22.dp
        val sectionGap = if (isSmallPhone) 14.dp else 16.dp

        LazyColumn(
            modifier = Modifier
                .widthIn(max = if (isExpanded) 1160.dp else 640.dp)
                .align(Alignment.TopCenter)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = horizontalPad,
                end = horizontalPad,
                top = if (isSmallPhone) 14.dp else 18.dp,
                bottom = bottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(sectionGap)
        ) {
            item {
                HomeHeader(
                    state = state,
                    isSmallPhone = isSmallPhone,
                    onOpenSettings = onOpenSettings
                )
            }

            if (isExpanded) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1.08f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            HomeHeroBanner(
                                state = state,
                                isSmallPhone = false,
                                onPauseNow = onPauseNowClick,
                                onStartSession = onStartSessionClick
                            )
                            ActiveSessionCardOrPrompt(
                                state = state,
                                cardPadding = cardPad,
                                onStartSession = onStartSessionClick,
                                onTogglePause = onTogglePauseActiveSession,
                                onOpenSessions = onOpenSessions,
                                onEndEarly = onEndActiveSessionEarly
                            )
                            ProtectionQuickCard(
                                mode = state.preferences.protectionMode,
                                cardPadding = cardPad,
                                onSelectMode = onSelectProtectionMode
                            )
                        }
                        Column(
                            modifier = Modifier.weight(0.92f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            WalletSummaryCard(
                                state = state,
                                cardPadding = cardPad,
                                onOpenWalletDetail = onOpenWalletDetail,
                                onOpenAppPicker = onOpenAppPicker,
                                onOpenUsageAccess = onOpenUsageAccess
                            )
                            if (!state.health.hasAccessibilityEnabled || !state.health.hasUsageAccess) {
                                SetupAlertCard(
                                    state = state,
                                    cardPadding = cardPad,
                                    onOpenAccessibility = onOpenAccessibility,
                                    onOpenUsageAccess = onOpenUsageAccess
                                )
                            }
                            ActiveRoutineNudgeCard(
                                state = state,
                                cardPadding = cardPad,
                                onOpenSessions = onOpenSessions
                            )
                        }
                    }
                }
            } else {
                item {
                    HomeHeroBanner(
                        state = state,
                        isSmallPhone = isSmallPhone,
                        onPauseNow = onPauseNowClick,
                        onStartSession = onStartSessionClick
                    )
                }

                if (!state.health.hasAccessibilityEnabled || !state.health.hasUsageAccess) {
                    item {
                        SetupAlertCard(
                            state = state,
                            cardPadding = cardPad,
                            onOpenAccessibility = onOpenAccessibility,
                            onOpenUsageAccess = onOpenUsageAccess
                        )
                    }
                }

                item {
                    WalletSummaryCard(
                        state = state,
                        cardPadding = cardPad,
                        onOpenWalletDetail = onOpenWalletDetail,
                        onOpenAppPicker = onOpenAppPicker,
                        onOpenUsageAccess = onOpenUsageAccess
                    )
                }

                item {
                    ActiveSessionCardOrPrompt(
                        state = state,
                        cardPadding = cardPad,
                        onStartSession = onStartSessionClick,
                        onTogglePause = onTogglePauseActiveSession,
                        onOpenSessions = onOpenSessions,
                        onEndEarly = onEndActiveSessionEarly
                    )
                }

                item {
                    ProtectionQuickCard(
                        mode = state.preferences.protectionMode,
                        cardPadding = cardPad,
                        onSelectMode = onSelectProtectionMode
                    )
                }

                item {
                    ActiveRoutineNudgeCard(
                        state = state,
                        cardPadding = cardPad,
                        onOpenSessions = onOpenSessions
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(
    state: ToviUiState,
    isSmallPhone: Boolean,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            ToviLogoMark(size = if (isSmallPhone) 36.dp else 40.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "TOVI",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1
                )
                Text(
                    text = "Time, on your terms.",
                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val activeSchedule = state.activeScheduleNow
            if (!isSmallPhone && state.isQuietHoursNow) {
                StatusPill(
                    label = "Quiet hours",
                    icon = Icons.Outlined.Nightlight,
                    accentColor = ToviTheme.colors.softBotanical,
                    containerColor = ToviTheme.colors.softBotanicalContainer,
                    borderColor = ToviTheme.colors.softBotanical.copy(alpha = 0.22f),
                    modifier = Modifier.widthIn(max = 140.dp)
                )
            } else if (!isSmallPhone && activeSchedule != null) {
                StatusPill(
                    label = activeSchedule.name,
                    icon = Icons.Outlined.Schedule,
                    accentColor = ToviTheme.colors.softBotanical,
                    containerColor = ToviTheme.colors.softBotanicalContainer,
                    borderColor = ToviTheme.colors.softBotanical.copy(alpha = 0.22f),
                    modifier = Modifier.widthIn(max = 140.dp)
                )
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.75.dp, ToviTheme.colors.subtleBorder)
            ) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("home_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Open settings",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeHeroBanner(
    state: ToviUiState,
    isSmallPhone: Boolean,
    onPauseNow: () -> Unit,
    onStartSession: () -> Unit
) {
    val shape = RoundedCornerShape(28.dp)
    val contentPad = if (isSmallPhone) 18.dp else 22.dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (isSmallPhone) 196.dp else 214.dp)
            .clip(shape)
            .border(0.85.dp, HeroOutline.copy(alpha = 0.26f), shape)
    ) {
        Image(
            painter = painterResource(R.drawable.img_forest_canopy),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            HeroScrimTop,
                            HeroScrimBottom
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPad),
            verticalArrangement = Arrangement.spacedBy(if (isSmallPhone) 22.dp else 28.dp)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusPill(
                    label = if (state.health.hasAccessibilityEnabled) "App Pause is on" else "App Pause off",
                    accentColor = if (state.health.hasAccessibilityEnabled) SoftBotanical else Ember,
                    containerColor = HeroPillBackdrop,
                    contentColor = MutedMist,
                    borderColor = HeroOutline.copy(alpha = 0.32f),
                    modifier = Modifier.widthIn(max = 180.dp)
                )
                Text(
                    text = if (state.health.hasUsageAccess) {
                        "${formatMinutesCompact(state.totalTodayMinutes)} screen time"
                    } else {
                        "Stays on your phone"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedMist,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
            }

            Column {
                Text(
                    text = "A calmer place for your attention.",
                    style = if (isSmallPhone) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium,
                    color = MutedMist
                )
                Spacer(modifier = Modifier.height(14.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onPauseNow,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("home_pause_now_button"),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = if (isSmallPhone) 16.dp else 20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SoftBotanical,
                            contentColor = OnSoftBotanical
                        )
                    ) {
                        Icon(Icons.Outlined.SelfImprovement, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pause now", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onStartSession,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("home_start_session_button"),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = if (isSmallPhone) 16.dp else 20.dp),
                        border = BorderStroke(1.dp, HeroOutline.copy(alpha = 0.72f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = HeroPillBackdrop.copy(alpha = 0.45f),
                            contentColor = MutedMist
                        )
                    ) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Start session", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletSummaryCard(
    state: ToviUiState,
    cardPadding: Dp,
    onOpenWalletDetail: () -> Unit,
    onOpenAppPicker: () -> Unit,
    onOpenUsageAccess: () -> Unit
) {
    ToviCard(
        contentPadding = cardPadding,
        onClick = onOpenWalletDetail,
        modifier = Modifier.testTag("home_wallet_card")
    ) {
        SectionHeading(
            title = "Time Wallet",
            subtitle = "Resets daily at ${ScheduleEvaluator.formatResetHour(state.preferences.dailyResetHour)}",
            trailing = {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Open Time Wallet details",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        )
        Spacer(modifier = Modifier.height(16.dp))

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val stackVertically = maxWidth < 305.dp
            val gaugeSize = when {
                stackVertically -> 152.dp
                maxWidth < 340.dp -> 122.dp
                else -> 140.dp
            }

            if (stackVertically) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    WalletArcGauge(
                        fractionUsed = if (state.health.hasUsageAccess) state.walletUsageFraction else 0f,
                        remainingMinutes = if (state.health.hasUsageAccess) state.walletMinutesRemaining else state.preferences.dailyWalletMinutes,
                        budgetMinutes = state.preferences.dailyWalletMinutes,
                        isDepleted = state.isWalletDepleted,
                        size = gaugeSize
                    )
                    WalletSummaryDetails(
                        state = state,
                        onOpenAppPicker = onOpenAppPicker,
                        onOpenUsageAccess = onOpenUsageAccess,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    WalletArcGauge(
                        fractionUsed = if (state.health.hasUsageAccess) state.walletUsageFraction else 0f,
                        remainingMinutes = if (state.health.hasUsageAccess) state.walletMinutesRemaining else state.preferences.dailyWalletMinutes,
                        budgetMinutes = state.preferences.dailyWalletMinutes,
                        isDepleted = state.isWalletDepleted,
                        size = gaugeSize
                    )
                    WalletSummaryDetails(
                        state = state,
                        onOpenAppPicker = onOpenAppPicker,
                        onOpenUsageAccess = onOpenUsageAccess,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun WalletSummaryDetails(
    state: ToviUiState,
    onOpenAppPicker: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = if (state.health.hasUsageAccess) {
                "${formatMinutesCompact(state.walletMinutesUsed)} used today"
            } else {
                "Waiting for Usage Access"
            },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = when {
                !state.health.hasUsageAccess -> "Needed only to count daily app minutes."
                state.walletApps.isEmpty() -> "Pick the apps that share this daily pool."
                else -> "${state.walletApps.size} app${if (state.walletApps.size == 1) "" else "s"} share this daily pool."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        when {
            !state.health.hasUsageAccess -> {
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onOpenUsageAccess),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    border = BorderStroke(0.75.dp, ToviTheme.colors.emberAccent.copy(alpha = 0.28f))
                ) {
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Allow Usage Access",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            state.walletApps.isEmpty() -> {
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onOpenAppPicker),
                    shape = CircleShape,
                    color = ToviTheme.colors.softBotanicalContainer,
                    border = BorderStroke(0.75.dp, ToviTheme.colors.softBotanical.copy(alpha = 0.28f))
                ) {
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = ToviTheme.colors.softBotanical
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Choose apps",
                                style = MaterialTheme.typography.labelLarge,
                                color = ToviTheme.colors.softBotanical,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            else -> {
                ToviHairline()
                Spacer(modifier = Modifier.height(2.dp))
                val topApps = state.walletApps
                    .sortedByDescending { state.perAppMinutesToday[it.packageName] ?: 0 }
                    .take(2)
                topApps.forEach { app ->
                    val mins = state.perAppMinutesToday[app.packageName] ?: 0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = app.appLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = formatMinutesCompact(mins),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum",
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveSessionCardOrPrompt(
    state: ToviUiState,
    cardPadding: Dp,
    onStartSession: () -> Unit,
    onTogglePause: () -> Unit,
    onOpenSessions: () -> Unit,
    onEndEarly: () -> Unit
) {
    val active = state.activeSession
    if (active != null) {
        ToviCard(
            contentPadding = cardPadding,
            borderColor = ToviTheme.colors.softBotanical.copy(alpha = 0.42f),
            onClick = onOpenSessions,
            modifier = Modifier.testTag("home_active_session_card")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    label = if (active.isPaused) "Paused · ${active.category}" else active.category,
                    accentColor = if (active.isPaused) ToviTheme.colors.emberAccent else ToviTheme.colors.softBotanical,
                    containerColor = if (active.isPaused) MaterialTheme.colorScheme.tertiaryContainer
                    else ToviTheme.colors.softBotanicalContainer,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = formatSecondsTimer(active.remainingSeconds),
                    style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = active.intention,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (active.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = active.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            ToviProgressTrack(progress = active.progress)
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onTogglePause,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = CircleShape
                ) {
                    Icon(
                        if (active.isPaused) Icons.Outlined.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (active.isPaused) "Resume" else "Pause", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onEndEarly,
                    modifier = Modifier.height(48.dp),
                    shape = CircleShape
                ) {
                    Text("Finish", maxLines = 1)
                }
            }
        }
    } else {
        ToviCard(
            contentPadding = cardPadding,
            onClick = onStartSession,
            modifier = Modifier.testTag("home_no_session_card")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(ToviTheme.colors.softBotanicalContainer)
                        .border(0.75.dp, ToviTheme.colors.softBotanical.copy(alpha = 0.22f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.AccountBalanceWallet,
                        contentDescription = null,
                        tint = ToviTheme.colors.softBotanical,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Start a purposeful session",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        "Study, read, rest, or spend uninterrupted time offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Start a purposeful session",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ProtectionQuickCard(
    mode: ProtectionMode,
    cardPadding: Dp,
    onSelectMode: (ProtectionMode) -> Unit
) {
    ToviCard(contentPadding = cardPadding) {
        Text(
            text = "Adaptive Protection",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = mode.summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(14.dp))
        ToviSegmentedControl(
            options = ProtectionMode.entries,
            selectedOption = mode,
            labelProvider = { it.title },
            testTagProvider = { "home_mode_${it.name.lowercase()}" },
            onSelect = onSelectMode
        )
    }
}

@Composable
private fun SetupAlertCard(
    state: ToviUiState,
    cardPadding: Dp,
    onOpenAccessibility: () -> Unit,
    onOpenUsageAccess: () -> Unit
) {
    val missingCount = (if (!state.health.hasAccessibilityEnabled) 1 else 0) +
        (if (!state.health.hasUsageAccess) 1 else 0)
    ToviCard(
        contentPadding = cardPadding,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        borderColor = ToviTheme.colors.emberAccent.copy(alpha = 0.34f)
    ) {
        Text(
            text = if (missingCount == 2) "Two optional permissions" else "One optional permission left",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Each does one simple job, and everything stays private on your phone.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (!state.health.hasAccessibilityEnabled) {
            Spacer(modifier = Modifier.height(14.dp))
            PermissionExplainRow(
                icon = Icons.Outlined.AccessibilityNew,
                title = "App Pause",
                description = "Shows a calm breath screen when you open a chosen app. Never reads messages or screen text.",
                actionLabel = "Turn on App Pause",
                isPrimary = true,
                testTag = "home_enable_accessibility_button",
                onClick = onOpenAccessibility
            )
        }

        if (!state.health.hasUsageAccess) {
            Spacer(modifier = Modifier.height(12.dp))
            if (!state.health.hasAccessibilityEnabled) {
                ToviHairline()
                Spacer(modifier = Modifier.height(12.dp))
            }
            PermissionExplainRow(
                icon = Icons.Outlined.QueryStats,
                title = "Usage Access",
                description = "Counts daily minutes in each app to fill your Time Wallet. Never leaves this device.",
                actionLabel = "Allow Usage Access",
                isPrimary = state.health.hasAccessibilityEnabled,
                testTag = "home_enable_usage_button",
                onClick = onOpenUsageAccess
            )
        }
    }
}

@Composable
private fun PermissionExplainRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    actionLabel: String,
    isPrimary: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        if (isPrimary) MaterialTheme.colorScheme.tertiaryContainer
                        else ToviTheme.colors.softBotanicalContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isPrimary) ToviTheme.colors.emberAccent else ToviTheme.colors.softBotanical,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (isPrimary) {
            Button(
                onClick = onClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(testTag),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ToviTheme.colors.emberAccent,
                    contentColor = ToviTheme.colors.onEmberAccent
                )
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
        } else {
            OutlinedButton(
                onClick = onClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(testTag),
                shape = CircleShape,
                border = BorderStroke(0.85.dp, ToviTheme.colors.subtleBorder)
            ) {
                Text(
                    actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ActiveRoutineNudgeCard(
    state: ToviUiState,
    cardPadding: Dp,
    onOpenSessions: () -> Unit
) {
    val firstRoutine = state.routines.firstOrNull { it.isEnabled } ?: return
    val items = state.routineItems.filter { it.routineId == firstRoutine.id && it.isEnabled && !it.isSkippedToday }
    val doneCount = items.count { it.lastCompletedDateKey == state.todayDateKey }

    ToviCard(
        contentPadding = cardPadding,
        onClick = onOpenSessions
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    firstRoutine.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    if (items.isEmpty()) "Optional gentle routine"
                    else "$doneCount of ${items.size} steps today · skip anytime",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Icon(
                Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "Open routines",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
