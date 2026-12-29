package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.PersonalGoalEntity
import com.example.ui.ToviUiState
import com.example.ui.components.SectionHeading
import com.example.ui.components.StatusPill
import com.example.ui.components.ToviCard
import com.example.ui.components.ToviHairline
import com.example.ui.components.ToviProgressTrack
import com.example.ui.components.ToviSegmentedControl
import com.example.ui.components.WeeklyRhythmChart
import com.example.ui.components.formatMinutesCompact
import com.example.ui.theme.ToviTheme

private enum class InsightsSubTab(val label: String) {
    USAGE("Usage"),
    GOALS_JOURNAL("Goals & Journal")
}

@Composable
fun InsightsScreen(
    state: ToviUiState,
    bottomPadding: Dp,
    onOpenUsageAccess: () -> Unit,
    onAddGoalClick: () -> Unit,
    onCheckInGoal: (PersonalGoalEntity) -> Unit,
    onToggleGoalActive: (PersonalGoalEntity) -> Unit,
    onDeleteGoal: (Long) -> Unit,
    onAddJournalClick: () -> Unit,
    onDeleteJournalEntry: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSubTab by remember { mutableStateOf(InsightsSubTab.USAGE) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isExpanded = maxWidth >= 840.dp

        LazyColumn(
            modifier = Modifier
                .widthIn(max = if (isExpanded) 1160.dp else 640.dp)
                .align(Alignment.TopCenter)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = if (isExpanded) 32.dp else 20.dp,
                end = if (isExpanded) 32.dp else 20.dp,
                top = 18.dp,
                bottom = bottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                SectionHeading(
                    title = "Insights",
                    subtitle = "Private patterns, goals & notes — never rankings or scores"
                )
            }

            if (!isExpanded) {
                item {
                    ToviSegmentedControl(
                        options = InsightsSubTab.entries,
                        selectedOption = selectedSubTab,
                        labelProvider = { it.label },
                        testTagProvider = { "insights_subtab_${it.name.lowercase()}" },
                        onSelect = { selectedSubTab = it }
                    )
                }
            }

            if (isExpanded) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(22.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1.05f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            UsageReportsColumn(state = state, onOpenUsageAccess = onOpenUsageAccess)
                        }
                        Column(
                            modifier = Modifier.weight(0.95f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            GoalsAndJournalColumn(
                                goals = state.goals,
                                journalEntries = state.journalEntries,
                                onAddGoalClick = onAddGoalClick,
                                onCheckInGoal = onCheckInGoal,
                                onToggleGoalActive = onToggleGoalActive,
                                onDeleteGoal = onDeleteGoal,
                                onAddJournalClick = onAddJournalClick,
                                onDeleteJournalEntry = onDeleteJournalEntry
                            )
                        }
                    }
                }
            } else if (selectedSubTab == InsightsSubTab.USAGE) {
                item {
                    UsageReportsColumn(state = state, onOpenUsageAccess = onOpenUsageAccess)
                }
            } else {
                item {
                    GoalsAndJournalColumn(
                        goals = state.goals,
                        journalEntries = state.journalEntries,
                        onAddGoalClick = onAddGoalClick,
                        onCheckInGoal = onCheckInGoal,
                        onToggleGoalActive = onToggleGoalActive,
                        onDeleteGoal = onDeleteGoal,
                        onAddJournalClick = onAddJournalClick,
                        onDeleteJournalEntry = onDeleteJournalEntry
                    )
                }
            }
        }
    }
}

@Composable
private fun UsageReportsColumn(
    state: ToviUiState,
    onOpenUsageAccess: () -> Unit
) {
    val pausesSteppedAway = state.interruptions.count { it.outcome == "STEPPED_AWAY" }
    val completedSessions = state.sessions.count { it.status == "COMPLETED" }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            InsightMetricCard(
                label = "Pauses taken",
                value = "${state.interruptions.size}",
                footnote = "$pausesSteppedAway stepped away",
                icon = Icons.Outlined.SelfImprovement,
                emphasizeFootnote = true,
                modifier = Modifier.weight(1f)
            )
            InsightMetricCard(
                label = "Sessions saved",
                value = "$completedSessions",
                footnote = "${state.health.quietPingCountToday} pings today",
                icon = Icons.Outlined.Timer,
                emphasizeFootnote = false,
                modifier = Modifier.weight(1f)
            )
        }

        ToviCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Last 7 days",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        "Dashed line marks your ${formatMinutesCompact(state.preferences.dailyWalletMinutes)} daily wallet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (state.health.hasUsageAccess) {
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPill(
                        label = formatMinutesCompact(state.totalTodayMinutes),
                        accentColor = ToviTheme.colors.softBotanical,
                        containerColor = ToviTheme.colors.softBotanicalContainer
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            if (!state.health.hasUsageAccess) {
                Text(
                    "Allow Usage Access to see real screen time on this phone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onOpenUsageAccess,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Allow Usage Access")
                }
            } else {
                WeeklyRhythmChart(
                    points = state.weeklyTrend,
                    budgetMinutes = state.preferences.dailyWalletMinutes
                )
            }
        }

        ToviCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Wallet apps today",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        if (state.walletApps.isEmpty()) "No apps selected yet"
                        else "${formatMinutesCompact(state.walletMinutesUsed)} of ${formatMinutesCompact(state.preferences.dailyWalletMinutes)} shared pool",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (state.walletApps.isNotEmpty()) {
                    StatusPill(
                        label = "${state.walletApps.size} app${if (state.walletApps.size == 1) "" else "s"}",
                        accentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            if (state.walletApps.isEmpty()) {
                Text(
                    "Add apps to your Time Wallet in Settings to see where shared time goes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val sortedApps = state.walletApps.sortedByDescending {
                    state.perAppMinutesToday[it.packageName] ?: 0
                }
                val walletBudget = state.preferences.dailyWalletMinutes.coerceAtLeast(1)
                sortedApps.forEachIndexed { index, app ->
                    val mins = state.perAppMinutesToday[app.packageName] ?: 0
                    val hasCap = app.softCapMinutes > 0
                    val overCap = hasCap && mins >= app.softCapMinutes
                    val denom = (if (hasCap) app.softCapMinutes else walletBudget).coerceAtLeast(1)
                    val initial = app.appLabel.firstOrNull()?.uppercase() ?: "A"

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (overCap) MaterialTheme.colorScheme.tertiaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerHigh
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = initial,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (overCap) ToviTheme.colors.emberAccent
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = app.appLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (hasCap) "${formatMinutesCompact(mins)} / ${formatMinutesCompact(app.softCapMinutes)}"
                                        else formatMinutesCompact(mins),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (overCap) ToviTheme.colors.emberAccent
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                ToviProgressTrack(
                                    progress = mins.toFloat() / denom.toFloat(),
                                    color = if (overCap) ToviTheme.colors.emberAccent
                                    else ToviTheme.colors.softBotanical,
                                    height = 6.dp
                                )
                            }
                        }
                        if (index < sortedApps.lastIndex) {
                            Spacer(modifier = Modifier.height(12.dp))
                            ToviHairline()
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightMetricCard(
    label: String,
    value: String,
    footnote: String,
    icon: ImageVector,
    emphasizeFootnote: Boolean,
    modifier: Modifier = Modifier
) {
    ToviCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(
                        if (emphasizeFootnote) ToviTheme.colors.softBotanicalContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (emphasizeFootnote) ToviTheme.colors.softBotanical
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = footnote,
            style = MaterialTheme.typography.labelSmall,
            color = if (emphasizeFootnote) ToviTheme.colors.softBotanical
            else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
