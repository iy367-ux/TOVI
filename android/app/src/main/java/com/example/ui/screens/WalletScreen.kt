package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.WalletAppEntity
import com.example.data.model.InstalledAppInfo
import com.example.platform.ScheduleEvaluator
import com.example.ui.ToviUiState
import com.example.ui.components.SectionHeading
import com.example.ui.components.ToviCard
import com.example.ui.components.ToviProgressTrack
import com.example.ui.components.ToviSlider
import com.example.ui.components.WalletArcGauge
import com.example.ui.components.formatMinutesCompact
import com.example.ui.theme.ToviTheme

@Composable
fun WalletDetailOverlay(
    state: ToviUiState,
    onUpdateDailyWalletMinutes: (Int) -> Unit,
    onUpdateDailyResetHour: (Int) -> Unit,
    onUpdateSoftCap: (packageName: String, softCapMinutes: Int) -> Unit,
    onRemoveApp: (String) -> Unit,
    onOpenAppPicker: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Shared Time Wallet", style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close wallet")
                }
            }
            WalletContentColumn(
                state = state,
                onUpdateDailyWalletMinutes = onUpdateDailyWalletMinutes,
                onUpdateDailyResetHour = onUpdateDailyResetHour,
                onUpdateSoftCap = onUpdateSoftCap,
                onRemoveApp = onRemoveApp,
                onOpenAppPicker = onOpenAppPicker,
                onOpenUsageAccess = onOpenUsageAccess
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WalletContentColumn(
    state: ToviUiState,
    onUpdateDailyWalletMinutes: (Int) -> Unit,
    onUpdateDailyResetHour: (Int) -> Unit,
    onUpdateSoftCap: (packageName: String, softCapMinutes: Int) -> Unit,
    onRemoveApp: (String) -> Unit,
    onOpenAppPicker: () -> Unit,
    onOpenUsageAccess: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
    ToviCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            WalletArcGauge(
                fractionUsed = if (state.health.hasUsageAccess) state.walletUsageFraction else 0f,
                remainingMinutes = if (state.health.hasUsageAccess) state.walletMinutesRemaining else state.preferences.dailyWalletMinutes,
                budgetMinutes = state.preferences.dailyWalletMinutes,
                isDepleted = state.isWalletDepleted,
                size = 138.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "${formatMinutesCompact(state.walletMinutesUsed)} used today",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    "One shared daily pool for your chosen apps. Resets at ${ScheduleEvaluator.formatResetHour(state.preferences.dailyResetHour)}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!state.health.hasUsageAccess) {
                    OutlinedButton(
                        onClick = onOpenUsageAccess,
                        modifier = Modifier.height(48.dp),
                        shape = CircleShape
                    ) {
                        Text("Allow Usage Access")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Daily shared allowance", style = MaterialTheme.typography.labelLarge)
            Text(
                formatMinutesCompact(state.preferences.dailyWalletMinutes),
                style = MaterialTheme.typography.titleMedium,
                color = ToviTheme.colors.softBotanical
            )
        }
        ToviSlider(
            value = state.preferences.dailyWalletMinutes.toFloat(),
            onValueChange = { onUpdateDailyWalletMinutes(((it.toInt() / 5) * 5).coerceIn(15, 300)) },
            valueRange = 15f..240f
        )

        Spacer(modifier = Modifier.height(10.dp))
        Text("Daily reset hour", style = MaterialTheme.typography.labelLarge)
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(0, 3, 4, 5, 6).forEach { hour ->
                val selected = state.preferences.dailyResetHour == hour
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onUpdateDailyResetHour(hour) }
                        .testTag("wallet_reset_hour_$hour"),
                    shape = CircleShape,
                    color = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Box(
                        modifier = Modifier.height(48.dp).padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            ScheduleEvaluator.formatResetHour(hour),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }

    SectionHeading(
        title = "Protected apps",
        subtitle = "Optional soft cap per app, or share the full pool",
        trailing = {
            Button(
                onClick = onOpenAppPicker,
                modifier = Modifier.height(48.dp).testTag("wallet_add_apps_button"),
                shape = CircleShape
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Apps")
            }
        }
    )

    if (state.walletApps.isEmpty()) {
        ToviCard {
            Text(
                "No apps selected yet.",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Pick the apps you want TOVI to gently pause and track in your shared Time Wallet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        state.walletApps.forEach { app ->
            WalletAppRowCard(
                app = app,
                usedMinutes = state.perAppMinutesToday[app.packageName] ?: 0,
                dailyBudget = state.preferences.dailyWalletMinutes,
                onUpdateSoftCap = { onUpdateSoftCap(app.packageName, it) },
                onRemove = { onRemoveApp(app.packageName) }
            )
        }
    }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WalletAppRowCard(
    app: WalletAppEntity,
    usedMinutes: Int,
    dailyBudget: Int,
    onUpdateSoftCap: (Int) -> Unit,
    onRemove: () -> Unit
) {
    var editingCap by remember { mutableStateOf(false) }

    ToviCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(app.appLabel, style = MaterialTheme.typography.titleMedium)
                Text(
                    if (app.softCapMinutes > 0) "Today ${formatMinutesCompact(usedMinutes)} · Soft cap ${formatMinutesCompact(app.softCapMinutes)}"
                    else "Today ${formatMinutesCompact(usedMinutes)} · Shared pool only",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (app.softCapMinutes > 0 && usedMinutes >= app.softCapMinutes) ToviTheme.colors.emberAccent
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(
                onClick = { editingCap = !editingCap },
                modifier = Modifier.height(48.dp),
                shape = CircleShape
            ) {
                Text(if (app.softCapMinutes > 0) "${app.softCapMinutes}m" else "Cap")
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = "Remove ${app.appLabel}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        val denom = (if (app.softCapMinutes > 0) app.softCapMinutes else dailyBudget).coerceAtLeast(1)
        ToviProgressTrack(
            progress = usedMinutes.toFloat() / denom.toFloat(),
            color = if (app.softCapMinutes > 0 && usedMinutes >= app.softCapMinutes) ToviTheme.colors.emberAccent
            else ToviTheme.colors.softBotanical
        )

        if (editingCap) {
            Spacer(modifier = Modifier.height(12.dp))
            Text("Optional soft cap for ${app.appLabel}", style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(0, 15, 30, 45, 60, 90).forEach { cap ->
                    val selected = app.softCapMinutes == cap
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                onUpdateSoftCap(cap)
                                editingCap = false
                            },
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Box(
                            modifier = Modifier.height(48.dp).padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (cap == 0) "Shared" else "${cap}m",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppPickerOverlay(
    installedApps: List<InstalledAppInfo>,
    isLoading: Boolean,
    onToggleApp: (InstalledAppInfo) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(installedApps, query) {
        if (query.isBlank()) installedApps
        else installedApps.filter {
            it.label.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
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
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Choose apps", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "${installedApps.count { it.isSelectedInWallet }} selected for TOVI",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.height(48.dp).testTag("app_picker_done_button"),
                    shape = CircleShape
                ) {
                    Text("Done")
                }
            }
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search installed apps") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth().testTag("app_picker_search"),
                shape = CircleShape,
                singleLine = true
            )
            Spacer(modifier = Modifier.height(14.dp))

            if (isLoading) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ToviTheme.colors.softBotanical)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onToggleApp(app) }
                                .testTag("app_picker_item_${app.packageName}"),
                            shape = RoundedCornerShape(18.dp),
                            color = if (app.isSelectedInWallet) ToviTheme.colors.softBotanicalContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.label, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        if (app.todayUsageMinutes > 0) "${formatMinutesCompact(app.todayUsageMinutes)} today"
                                        else app.packageName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (app.isSelectedInWallet) ToviTheme.colors.softBotanical
                                            else MaterialTheme.colorScheme.surfaceContainerHigh
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (app.isSelectedInWallet) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
