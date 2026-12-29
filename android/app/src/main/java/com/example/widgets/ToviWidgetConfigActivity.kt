package com.example.widgets

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ToviApplication
import com.example.data.model.ThemeMode
import com.example.ui.components.StatusPill
import com.example.ui.components.ToviCard
import com.example.ui.components.ToviLogoMark
import com.example.ui.theme.ToviTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Native Android AppWidget configuration activity launched when placing or reconfiguring
 * any TOVI home-screen widget.
 */
class ToviWidgetConfigActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        setResult(RESULT_CANCELED)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        setContent {
            val scope = rememberCoroutineScope()
            var themeChoice by remember { mutableStateOf(WidgetThemeChoice.MATCH_APP) }
            var defaultMinutes by remember { mutableIntStateOf(25) }
            var appThemeMode by remember { mutableStateOf(ThemeMode.FOREST_CALM) }

            LaunchedEffect(appWidgetId) {
                val existing = ToviWidgetPreferences.getConfig(this@ToviWidgetConfigActivity, appWidgetId)
                themeChoice = existing.themeChoice
                defaultMinutes = existing.quickSessionMinutes
                val app = applicationContext as ToviApplication
                appThemeMode = app.container.preferences.preferencesFlow.first().themeMode
            }

            val previewMode = when (themeChoice) {
                WidgetThemeChoice.FOREST_CALM -> ThemeMode.FOREST_CALM
                WidgetThemeChoice.BOTANICAL_LIGHT -> ThemeMode.BOTANICAL_LIGHT
                WidgetThemeChoice.SYSTEM -> ThemeMode.SYSTEM
                WidgetThemeChoice.MATCH_APP -> appThemeMode
            }

            ToviTheme(themeMode = previewMode) {
                WidgetConfigScreen(
                    themeChoice = themeChoice,
                    quickSessionMinutes = defaultMinutes,
                    onSelectTheme = { themeChoice = it },
                    onSelectMinutes = { defaultMinutes = it },
                    onCancel = { finish() },
                    onSave = {
                        scope.launch {
                            ToviWidgetPreferences.saveConfig(
                                context = this@ToviWidgetConfigActivity,
                                appWidgetId = appWidgetId,
                                config = WidgetInstanceConfig(
                                    themeChoice = themeChoice,
                                    quickSessionMinutes = defaultMinutes
                                )
                            )
                            ToviWidgetUpdater.refreshAllWidgets(this@ToviWidgetConfigActivity)
                            setResult(
                                RESULT_OK,
                                Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                            )
                            finish()
                        }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WidgetConfigScreen(
    themeChoice: WidgetThemeChoice,
    quickSessionMinutes: Int,
    onSelectTheme: (WidgetThemeChoice) -> Unit,
    onSelectMinutes: (Int) -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit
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
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ToviLogoMark(size = 36.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        "Customize TOVI widget",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        "Match your home screen calmly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            ToviCard {
                Text("Appearance", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                WidgetThemeChoice.entries.forEach { choice ->
                    val selected = choice == themeChoice
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectTheme(choice) }
                            .testTag("widget_config_theme_${choice.name.lowercase()}"),
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) ToviTheme.colors.softBotanicalContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(choice.label, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    choice.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) StatusPill(label = "Selected")
                        }
                    }
                }
            }

            ToviCard {
                Text("Quick session length", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Used by Start buttons on Session and Daily Overview widgets.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(15, 25, 40, 60).forEach { mins ->
                        val selected = quickSessionMinutes == mins
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onSelectMinutes(mins) }
                                .testTag("widget_config_duration_$mins"),
                            shape = CircleShape,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .padding(horizontal = 18.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "${mins} min",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(0.4f).height(52.dp),
                    shape = CircleShape
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = onSave,
                    modifier = Modifier
                        .weight(0.6f)
                        .height(52.dp)
                        .testTag("widget_config_save_button"),
                    shape = CircleShape
                ) {
                    Text("Save widget")
                }
            }
        }
    }
}
