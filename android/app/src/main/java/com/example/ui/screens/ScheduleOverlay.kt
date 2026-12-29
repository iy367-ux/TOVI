package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.InterruptionStyle
import com.example.platform.ScheduleEvaluator
import com.example.ui.components.ToviCard
import com.example.ui.components.ToviSlider
import com.example.ui.theme.ToviTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateScheduleOverlay(
    onSave: (
        name: String,
        daysCsv: String,
        startMinuteOfDay: Int,
        endMinuteOfDay: Int,
        style: InterruptionStyle
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedDays by remember { mutableStateOf(setOf(1, 2, 3, 4, 5)) }
    var startHour by remember { mutableIntStateOf(9) }
    var startMinute by remember { mutableIntStateOf(0) }
    var endHour by remember { mutableIntStateOf(17) }
    var endMinute by remember { mutableIntStateOf(0) }
    var preferredStyle by remember { mutableStateOf(InterruptionStyle.BREATHE) }

    val startTotal = startHour * 60 + startMinute
    val endTotal = endHour * 60 + endMinute
    val isOvernight = startTotal > endTotal

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .align(Alignment.TopCenter)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("New timing schedule", style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close")
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Schedule name") },
                placeholder = { Text("e.g. Study mornings or Wind-down") },
                modifier = Modifier.fillMaxWidth().testTag("schedule_name_input"),
                shape = RoundedCornerShape(16.dp),
                singleLine = true
            )

            Text("Days", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (1..7).forEach { isoDay ->
                    val selected = isoDay in selectedDays
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                selectedDays = if (selected && selectedDays.size > 1) selectedDays - isoDay
                                else selectedDays + isoDay
                            }
                            .testTag("schedule_day_$isoDay"),
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Box(
                            modifier = Modifier.height(48.dp).padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                ScheduleEvaluator.labelForIsoDay(isoDay),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { selectedDays = setOf(1, 2, 3, 4, 5) },
                    modifier = Modifier.height(48.dp),
                    shape = CircleShape
                ) { Text("Weekdays") }
                OutlinedButton(
                    onClick = { selectedDays = setOf(6, 7) },
                    modifier = Modifier.height(48.dp),
                    shape = CircleShape
                ) { Text("Weekends") }
                OutlinedButton(
                    onClick = { selectedDays = setOf(1, 2, 3, 4, 5, 6, 7) },
                    modifier = Modifier.height(48.dp),
                    shape = CircleShape
                ) { Text("Every day") }
            }

            ToviCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Starts", style = MaterialTheme.typography.labelLarge)
                    Text(
                        ScheduleEvaluator.formatMinuteOfDay(startTotal),
                        style = MaterialTheme.typography.titleMedium,
                        color = ToviTheme.colors.softBotanical
                    )
                }
                ToviSlider(
                    value = startTotal.toFloat(),
                    onValueChange = {
                        val snapped = ((it.toInt() / 15) * 15).coerceIn(0, 1425)
                        startHour = snapped / 60
                        startMinute = snapped % 60
                    },
                    valueRange = 0f..1425f
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Ends", style = MaterialTheme.typography.labelLarge)
                    Text(
                        ScheduleEvaluator.formatMinuteOfDay(endTotal) + if (isOvernight) " (next day)" else "",
                        style = MaterialTheme.typography.titleMedium,
                        color = ToviTheme.colors.softBotanical
                    )
                }
                ToviSlider(
                    value = endTotal.toFloat(),
                    onValueChange = {
                        val snapped = ((it.toInt() / 15) * 15).coerceIn(0, 1425)
                        endHour = snapped / 60
                        endMinute = snapped % 60
                    },
                    valueRange = 0f..1425f
                )
            }

            Text("Pause style during this window", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InterruptionStyle.entries.forEach { style ->
                    val selected = preferredStyle == style
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { preferredStyle = style },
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
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val daysCsv = selectedDays.sorted().joinToString(",")
                    onSave(
                        name.trim().ifBlank { ScheduleEvaluator.formatDaysSummary(daysCsv) },
                        daysCsv,
                        startTotal,
                        endTotal,
                        preferredStyle
                    )
                },
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("schedule_save_button"),
                shape = CircleShape
            ) {
                Text("Save schedule", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
fun CreateCueOverlay(
    onSave: (title: String, prompt: String, triggerLabel: String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var prompt by remember { mutableStateOf("") }
    var triggerLabel by remember { mutableStateOf("Evening") }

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("New return cue", style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close")
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Reminder title") },
                placeholder = { Text("e.g. Back to your book") },
                modifier = Modifier.fillMaxWidth().testTag("cue_title_input"),
                shape = RoundedCornerShape(16.dp),
                singleLine = true
            )

            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text("Kind message") },
                placeholder = { Text("e.g. Put the phone down for ten calm minutes.") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                maxLines = 2
            )

            OutlinedTextField(
                value = triggerLabel,
                onValueChange = { triggerLabel = it },
                label = { Text("When") },
                placeholder = { Text("e.g. After 20 minutes or 9:00 PM") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                singleLine = true
            )

            Button(
                onClick = {
                    onSave(
                        title.trim().ifBlank { "Gentle return cue" },
                        prompt.trim().ifBlank { "Take one slow breath and decide what you want next." },
                        triggerLabel.trim().ifBlank { "Anytime" }
                    )
                },
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("cue_save_button"),
                shape = CircleShape
            ) {
                Text("Save return cue", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
