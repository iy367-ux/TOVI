package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.HealthyAlternativeEntity
import com.example.data.local.InterventionScheduleEntity
import com.example.data.local.ReturnCueEntity
import com.example.data.model.InterruptionStyle
import com.example.data.model.ProtectionMode
import com.example.data.model.SettingsSection
import com.example.data.model.ThemeMode
import com.example.ui.ToviUiState
import com.example.ui.components.SectionHeading
import com.example.ui.theme.ToviTheme

@Composable
fun SettingsScreen(
    state: ToviUiState,
    bottomPadding: Dp,
    onSelectSection: (SettingsSection) -> Unit,
    onSelectProtectionMode: (ProtectionMode) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectStyle: (InterruptionStyle) -> Unit,
    onPreviewPause: () -> Unit,
    onUpdateDailyWalletMinutes: (Int) -> Unit,
    onUpdateDailyResetHour: (Int) -> Unit,
    onUpdateSoftCap: (String, Int) -> Unit,
    onRemoveWalletApp: (String) -> Unit,
    onOpenAppPicker: () -> Unit,
    onScrollThresholdChange: (Int) -> Unit,
    onCoolingOffChange: (Int) -> Unit,
    onToggleScrollInterruption: (Boolean) -> Unit,
    onToggleInstantIntervention: (Boolean) -> Unit,
    onToggleReIntervention: (Boolean) -> Unit,
    onToggleQuietPings: (Boolean) -> Unit,
    onOpenCreateSchedule: () -> Unit,
    onToggleSchedule: (InterventionScheduleEntity) -> Unit,
    onDeleteSchedule: (Long) -> Unit,
    onToggleCuesEnabled: (Boolean) -> Unit,
    onUpdateQuietHours: (Boolean, Int, Int) -> Unit,
    onTestCue: () -> Unit,
    onOpenCreateCue: () -> Unit,
    onToggleCue: (ReturnCueEntity) -> Unit,
    onDeleteCue: (Long) -> Unit,
    onToggleShowAlternatives: (Boolean) -> Unit,
    onAddAlternative: (String, String) -> Unit,
    onToggleAlternative: (HealthyAlternativeEntity) -> Unit,
    onDeleteAlternative: (Long) -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenNotificationListener: () -> Unit,
    onRequestNotifications: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onExportData: () -> Unit,
    onClearAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    var compactShowingDetail by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isExpanded = maxWidth >= 840.dp

        if (!isExpanded && compactShowingDetail) {
            BackHandler { compactShowingDetail = false }
        }

        val renderDetail: @Composable (SettingsSection) -> Unit = { section ->
            when (section) {
                SettingsSection.PROTECTION -> ProtectionSettingsPane(
                    state = state,
                    onSelectProtectionMode = onSelectProtectionMode,
                    onToggleInstantIntervention = onToggleInstantIntervention,
                    onToggleReIntervention = onToggleReIntervention,
                    onToggleQuietPings = onToggleQuietPings,
                    onOpenUsageAccess = onOpenUsageAccess,
                    onOpenAccessibility = onOpenAccessibility,
                    onOpenNotificationListener = onOpenNotificationListener,
                    onRequestNotifications = onRequestNotifications,
                    onOpenBatterySettings = onOpenBatterySettings
                )
                SettingsSection.APPS -> WalletContentColumn(
                    state = state,
                    onUpdateDailyWalletMinutes = onUpdateDailyWalletMinutes,
                    onUpdateDailyResetHour = onUpdateDailyResetHour,
                    onUpdateSoftCap = onUpdateSoftCap,
                    onRemoveApp = onRemoveWalletApp,
                    onOpenAppPicker = onOpenAppPicker,
                    onOpenUsageAccess = onOpenUsageAccess
                )
                SettingsSection.INTERRUPTIONS -> InterruptionsSettingsPane(
                    state = state,
                    onSelectStyle = onSelectStyle,
                    onPreviewPause = onPreviewPause,
                    onScrollThresholdChange = onScrollThresholdChange,
                    onCoolingOffChange = onCoolingOffChange,
                    onScrollToggle = onToggleScrollInterruption,
                    onOpenCreateSchedule = onOpenCreateSchedule,
                    onToggleSchedule = onToggleSchedule,
                    onDeleteSchedule = onDeleteSchedule
                )
                SettingsSection.CUES -> CuesSettingsPane(
                    state = state,
                    onToggleCuesEnabled = onToggleCuesEnabled,
                    onUpdateQuietHours = onUpdateQuietHours,
                    onTestCue = onTestCue,
                    onOpenCreateCue = onOpenCreateCue,
                    onToggleCue = onToggleCue,
                    onDeleteCue = onDeleteCue
                )
                SettingsSection.ALTERNATIVES -> AlternativesSettingsPane(
                    state = state,
                    onToggleShowAfterPause = onToggleShowAlternatives,
                    onAddAlternative = onAddAlternative,
                    onToggleAlternative = onToggleAlternative,
                    onDeleteAlternative = onDeleteAlternative
                )
                SettingsSection.APPEARANCE -> AppearanceSettingsPane(
                    state = state,
                    onSelectTheme = onSelectTheme
                )
                SettingsSection.PRIVACY -> PrivacySettingsPane(
                    onOpenPrivacyPolicy = onOpenPrivacyPolicy,
                    onExportData = onExportData,
                    onClearAllData = onClearAllData
                )
            }
        }

        if (isExpanded) {
            Row(
                modifier = Modifier
                    .widthIn(max = 1180.dp)
                    .align(Alignment.TopCenter)
                    .fillMaxSize()
                    .padding(horizontal = 32.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                LazyColumn(
                    modifier = Modifier.weight(0.38f),
                    contentPadding = PaddingValues(bottom = bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        SectionHeading(
                            title = "Settings",
                            subtitle = "Tune TOVI quietly to fit your life"
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    SettingsSection.entries.forEach { section ->
                        item(key = section.name) {
                            SettingsNavRow(
                                section = section,
                                isSelected = state.selectedSettingsSection == section,
                                onClick = { onSelectSection(section) }
                            )
                        }
                    }
                }
                LazyColumn(
                    modifier = Modifier.weight(0.62f),
                    contentPadding = PaddingValues(bottom = bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        SectionHeading(
                            title = state.selectedSettingsSection.title,
                            subtitle = state.selectedSettingsSection.subtitle
                        )
                    }
                    item(key = state.selectedSettingsSection.name) {
                        renderDetail(state.selectedSettingsSection)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .align(Alignment.TopCenter)
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 18.dp,
                    bottom = bottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!compactShowingDetail) {
                    item {
                        SectionHeading(
                            title = "Settings",
                            subtitle = "Controls, timing, themes & privacy"
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    SettingsSection.entries.forEach { section ->
                        item(key = section.name) {
                            SettingsNavRow(
                                section = section,
                                isSelected = false,
                                onClick = {
                                    onSelectSection(section)
                                    compactShowingDetail = true
                                }
                            )
                        }
                    }
                } else {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            IconButton(
                                onClick = { compactShowingDetail = false },
                                modifier = Modifier.size(48.dp).testTag("settings_back_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back to Settings"
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(state.selectedSettingsSection.title, style = MaterialTheme.typography.headlineSmall)
                                Text(
                                    state.selectedSettingsSection.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    item(key = state.selectedSettingsSection.name) {
                        renderDetail(state.selectedSettingsSection)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsNavRow(
    section: SettingsSection,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val icon: ImageVector = when (section) {
        SettingsSection.PROTECTION -> Icons.Outlined.Shield
        SettingsSection.APPS -> Icons.Outlined.AccountBalanceWallet
        SettingsSection.INTERRUPTIONS -> Icons.Outlined.Schedule
        SettingsSection.CUES -> Icons.Outlined.NotificationsActive
        SettingsSection.ALTERNATIVES -> Icons.Outlined.Spa
        SettingsSection.APPEARANCE -> Icons.Outlined.Palette
        SettingsSection.PRIVACY -> Icons.Outlined.Lock
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("settings_section_${section.name.lowercase()}"),
        shape = RoundedCornerShape(20.dp),
        color = if (isSelected) ToviTheme.colors.softBotanicalContainer
        else MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) ToviTheme.colors.softBotanical.copy(alpha = 0.2f)
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isSelected) ToviTheme.colors.softBotanical
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    section.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    section.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
