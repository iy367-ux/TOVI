package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsPaused
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.example.data.local.HealthyAlternativeEntity
import com.example.data.local.InterventionScheduleEntity
import com.example.data.local.ReturnCueEntity
import com.example.data.model.InterruptionStyle
import com.example.data.model.ProtectionMode
import com.example.data.model.ThemeMode
import com.example.platform.ScheduleEvaluator
import com.example.ui.ToviUiState
import com.example.ui.components.HealthRow
import com.example.ui.components.SectionHeading
import com.example.ui.components.StatusPill
import com.example.ui.components.ToviCard
import com.example.ui.components.ToviLogoMark
import com.example.ui.components.ToviSegmentedControl
import com.example.ui.components.ToviSlider
import com.example.ui.components.ToviSwitch
import com.example.ui.theme.ToviTheme

@Composable
fun ProtectionSettingsPane(
    state: ToviUiState,
    onSelectProtectionMode: (ProtectionMode) -> Unit,
    onToggleInstantIntervention: (Boolean) -> Unit,
    onToggleReIntervention: (Boolean) -> Unit,
    onToggleQuietPings: (Boolean) -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenNotificationListener: () -> Unit,
    onRequestNotifications: () -> Unit,
    onOpenBatterySettings: () -> Unit
) {
    val mode = state.preferences.protectionMode
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ToviCard {
            Text("Adaptive Protection", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Text(mode.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(14.dp))
            ToviSegmentedControl(
                options = ProtectionMode.entries,
                selectedOption = mode,
                labelProvider = { it.title },
                testTagProvider = { "settings_mode_${it.name.lowercase()}" },
                onSelect = onSelectProtectionMode
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text("What ${mode.title} mode does", style = MaterialTheme.typography.labelLarge, color = ToviTheme.colors.softBotanical)
            Text(mode.canDo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onBackground)
            Spacer(modifier = Modifier.height(8.dp))
            Text("What it never does", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(mode.cannotDo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        ToviCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Pause when app opens", style = MaterialTheme.typography.titleSmall)
                    Text("Uses Accessibility to ask before chosen apps open.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                ToviSwitch(checked = state.preferences.instantAppInterventionEnabled, onCheckedChange = onToggleInstantIntervention)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Re-check while scrolling", style = MaterialTheme.typography.titleSmall)
                    Text("Checks back in after your grace window passes.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                ToviSwitch(checked = state.preferences.reInterventionEnabled, onCheckedChange = onToggleReIntervention)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Quiet pings during sessions", style = MaterialTheme.typography.titleSmall)
                    Text("Snoozes notifications from Wallet apps only (never reads text).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                ToviSwitch(checked = state.preferences.quietPingsDuringSession, onCheckedChange = onToggleQuietPings)
            }
        }

        SectionHeading(
            title = "Protection health",
            subtitle = "${state.health.activeCount} of 5 device switches active"
        )

        HealthRow(
            title = "Instant app pause (Accessibility)",
            subtitle = "Detects chosen apps right as they open. Never reads screen text.",
            isHealthy = state.health.hasAccessibilityEnabled,
            actionLabel = "Turn on",
            icon = Icons.Outlined.AccessibilityNew,
            onAction = onOpenAccessibility
        )
        HealthRow(
            title = "Usage Access",
            subtitle = "Tracks real daily app time for your Time Wallet & Insights.",
            isHealthy = state.health.hasUsageAccess,
            actionLabel = "Allow",
            icon = Icons.Outlined.QueryStats,
            onAction = onOpenUsageAccess
        )
        HealthRow(
            title = "Notifications",
            subtitle = "Posts friendly return cues and active session timers.",
            isHealthy = state.health.hasNotificationPermission,
            actionLabel = "Allow",
            icon = Icons.Outlined.NotificationsActive,
            onAction = onRequestNotifications
        )

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Optional extras",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        HealthRow(
            title = "Quiet notifications (optional)",
            subtitle = "Counts pings from Wallet apps only (${state.health.quietPingCountToday} today). Never reads message text.",
            isHealthy = state.health.hasNotificationListener,
            actionLabel = "Allow",
            icon = Icons.Outlined.NotificationsPaused,
            onAction = onOpenNotificationListener
        )
        HealthRow(
            title = "Unrestricted battery (optional)",
            subtitle = "Prevents Android from stopping active session timers.",
            isHealthy = state.health.isBatteryUnrestricted,
            actionLabel = "Adjust",
            icon = Icons.Outlined.BatterySaver,
            onAction = onOpenBatterySettings
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InterruptionsSettingsPane(
    state: ToviUiState,
    onSelectStyle: (InterruptionStyle) -> Unit,
    onPreviewPause: () -> Unit,
    onScrollThresholdChange: (Int) -> Unit,
    onCoolingOffChange: (Int) -> Unit,
    onScrollToggle: (Boolean) -> Unit,
    onOpenCreateSchedule: () -> Unit,
    onToggleSchedule: (InterventionScheduleEntity) -> Unit,
    onDeleteSchedule: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ToviCard {
            Text("Default pause style", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                state.preferences.interruptionStyle.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InterruptionStyle.entries.forEach { style ->
                    val selected = state.preferences.interruptionStyle == style
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onSelectStyle(style) }
                            .testTag("settings_style_${style.name.lowercase()}"),
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Box(
                            modifier = Modifier.height(48.dp).padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                style.shortLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedButton(
                onClick = onPreviewPause,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_preview_pause_button"),
                shape = CircleShape
            ) {
                Icon(Icons.Outlined.SelfImprovement, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Preview pause screen")
            }
        }

        ToviCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Scroll interruption", style = MaterialTheme.typography.titleSmall)
                    Text("Nudge after continuous time in a wallet app.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                ToviSwitch(checked = state.preferences.scrollInterruptionEnabled, onCheckedChange = onScrollToggle)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Scroll threshold", style = MaterialTheme.typography.labelLarge)
                Text("${state.preferences.scrollThresholdMinutes}m", color = ToviTheme.colors.softBotanical)
            }
            ToviSlider(
                value = state.preferences.scrollThresholdMinutes.toFloat(),
                onValueChange = { onScrollThresholdChange(it.toInt().coerceIn(5, 60)) },
                valueRange = 5f..60f
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Cooling-off pause", style = MaterialTheme.typography.labelLarge)
                Text("${state.preferences.coolingOffSeconds}s", color = ToviTheme.colors.softBotanical)
            }
            ToviSlider(
                value = state.preferences.coolingOffSeconds.toFloat(),
                onValueChange = { onCoolingOffChange(it.toInt().coerceIn(5, 60)) },
                valueRange = 5f..60f
            )
        }

        SectionHeading(
            title = "Days & hours schedules",
            subtitle = "Choose exact days and times (overnight supported)",
            trailing = {
                Button(
                    onClick = onOpenCreateSchedule,
                    modifier = Modifier.height(48.dp).testTag("settings_add_schedule_button"),
                    shape = CircleShape
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Schedule")
                }
            }
        )

        if (state.schedules.isEmpty()) {
            ToviCard {
                Text("No custom schedules yet", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Without a schedule, TOVI gently checks chosen apps any time of day.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            state.schedules.forEach { schedule ->
                ToviCard {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(schedule.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${ScheduleEvaluator.formatDaysSummary(schedule.daysCsv)} · ${ScheduleEvaluator.formatMinuteOfDay(schedule.startMinuteOfDay)}–${ScheduleEvaluator.formatMinuteOfDay(schedule.endMinuteOfDay)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            StatusPill(
                                label = InterruptionStyle.entries.firstOrNull { it.name == schedule.preferredStyle }?.shortLabel ?: "Breathe"
                            )
                        }
                        ToviSwitch(checked = schedule.isEnabled, onCheckedChange = { onToggleSchedule(schedule) })
                        IconButton(onClick = { onDeleteSchedule(schedule.id) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete schedule")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CuesSettingsPane(
    state: ToviUiState,
    onToggleCuesEnabled: (Boolean) -> Unit,
    onUpdateQuietHours: (enabled: Boolean, startMinute: Int, endMinute: Int) -> Unit,
    onTestCue: () -> Unit,
    onOpenCreateCue: () -> Unit,
    onToggleCue: (ReturnCueEntity) -> Unit,
    onDeleteCue: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ToviCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Quiet hours", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${ScheduleEvaluator.formatMinuteOfDay(state.preferences.quietHoursStartMinute)} – ${ScheduleEvaluator.formatMinuteOfDay(state.preferences.quietHoursEndMinute)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ToviSwitch(
                    checked = state.preferences.quietHoursEnabled,
                    onCheckedChange = {
                        onUpdateQuietHours(it, state.preferences.quietHoursStartMinute, state.preferences.quietHoursEndMinute)
                    }
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text("Start quiet hours", style = MaterialTheme.typography.labelMedium)
            ToviSlider(
                value = state.preferences.quietHoursStartMinute.toFloat(),
                onValueChange = {
                    val snapped = ((it.toInt() / 30) * 30).coerceIn(0, 1410)
                    onUpdateQuietHours(state.preferences.quietHoursEnabled, snapped, state.preferences.quietHoursEndMinute)
                },
                valueRange = 0f..1410f
            )
            Text("End quiet hours", style = MaterialTheme.typography.labelMedium)
            ToviSlider(
                value = state.preferences.quietHoursEndMinute.toFloat(),
                onValueChange = {
                    val snapped = ((it.toInt() / 30) * 30).coerceIn(0, 1410)
                    onUpdateQuietHours(state.preferences.quietHoursEnabled, state.preferences.quietHoursStartMinute, snapped)
                },
                valueRange = 0f..1410f
            )
        }

        ToviCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Return cues", style = MaterialTheme.typography.titleMedium)
                    Text("Kind reminders that bring you back to what you chose.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                ToviSwitch(checked = state.preferences.returnCuesEnabled, onCheckedChange = onToggleCuesEnabled)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onOpenCreateCue, modifier = Modifier.height(48.dp), shape = CircleShape) {
                    Text("Add cue")
                }
                OutlinedButton(onClick = onTestCue, modifier = Modifier.height(48.dp), shape = CircleShape) {
                    Text("Send test")
                }
            }
        }

        state.returnCues.forEach { cue ->
            ToviCard {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(cue.title, style = MaterialTheme.typography.titleSmall)
                        Text(cue.prompt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(cue.triggerLabel, style = MaterialTheme.typography.labelSmall, color = ToviTheme.colors.softBotanical)
                    }
                    ToviSwitch(checked = cue.isEnabled, onCheckedChange = { onToggleCue(cue) })
                    IconButton(onClick = { onDeleteCue(cue.id) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete return cue")
                    }
                }
            }
        }
    }
}

@Composable
fun AlternativesSettingsPane(
    state: ToviUiState,
    onToggleShowAfterPause: (Boolean) -> Unit,
    onAddAlternative: (title: String, hint: String) -> Unit,
    onToggleAlternative: (HealthyAlternativeEntity) -> Unit,
    onDeleteAlternative: (Long) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var hint by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ToviCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Suggest after pausing", style = MaterialTheme.typography.titleMedium)
                    Text("Show optional offline ideas when you step away.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                ToviSwitch(checked = state.preferences.showHealthyAlternativesAfterPause, onCheckedChange = onToggleShowAfterPause)
            }
        }

        ToviCard {
            Text("Add an alternative", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Idea") },
                placeholder = { Text("e.g. Step outside for fresh air") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = hint,
                onValueChange = { hint = it },
                label = { Text("Short note (optional)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onAddAlternative(title.trim(), hint.trim())
                        title = ""
                        hint = ""
                    }
                },
                modifier = Modifier.height(48.dp),
                shape = CircleShape
            ) {
                Text("Add idea")
            }
        }

        state.alternatives.forEach { alt ->
            ToviCard {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(alt.title, style = MaterialTheme.typography.titleSmall)
                        if (alt.hint.isNotBlank()) {
                            Text(alt.hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    ToviSwitch(checked = alt.isEnabled, onCheckedChange = { onToggleAlternative(alt) })
                    IconButton(onClick = { onDeleteAlternative(alt.id) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete alternative")
                    }
                }
            }
        }
    }
}

@Composable
fun AppearanceSettingsPane(
    state: ToviUiState,
    onSelectTheme: (ThemeMode) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ToviCard {
            Text("Theme", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Forest Calm is designed for quiet focus; Botanical Light brings warm paper daylight.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            ThemeMode.entries.forEach { mode ->
                val selected = state.preferences.themeMode == mode
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelectTheme(mode) }
                        .testTag("settings_theme_${mode.name.lowercase()}"),
                    shape = RoundedCornerShape(18.dp),
                    color = if (selected) ToviTheme.colors.softBotanicalContainer
                    else MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(mode.label, style = MaterialTheme.typography.titleSmall)
                            Text(mode.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (selected) StatusPill(label = "Active")
                    }
                }
            }
        }

        ToviCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ToviLogoMark(size = 44.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("TOVI", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Time, on your terms.",
                        style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                "We're not building TOVI because people lack discipline. We're building it because modern apps are exceptionally good at keeping attention. Let's give that attention back.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun PrivacySettingsPane(
    onOpenPrivacyPolicy: () -> Unit,
    onExportData: () -> Unit,
    onClearAllData: () -> Unit
) {
    var confirmClear by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ToviCard {
            Text("Local-first & private", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "• All usage logs, routines, goals, and journal notes stay strictly on this phone.\n" +
                    "• No account, cloud upload, ads, or analytics tracking.\n" +
                    "• Accessibility checks only which app opened (never reads screen text).\n" +
                    "• Notification Listener counts pings from Wallet apps only (never reads messages).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedButton(
                onClick = onOpenPrivacyPolicy,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_privacy_policy_button"),
                shape = CircleShape
            ) {
                Text("Read Privacy Policy")
            }
        }

        ToviCard {
            Text("Your data", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onExportData,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_export_button"),
                shape = CircleShape
            ) {
                Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Export data as JSON")
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = { confirmClear = true },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_clear_data_button"),
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ToviTheme.colors.emberAccent)
            ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Clear all local data")
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear all local data?") },
            text = { Text("This removes your saved sessions, journal entries, routines, goals, schedules, and Wallet app choices from this phone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClear = false
                        onClearAllData()
                    }
                ) {
                    Text("Clear data", color = ToviTheme.colors.emberAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            }
        )
    }
}
