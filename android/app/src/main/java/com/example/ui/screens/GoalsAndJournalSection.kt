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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.JournalEntryEntity
import com.example.data.local.PersonalGoalEntity
import com.example.ui.components.SectionHeading
import com.example.ui.components.StatusPill
import com.example.ui.components.ToviCard
import com.example.ui.components.ToviProgressTrack
import com.example.ui.components.ToviSlider
import com.example.ui.components.ToviSwitch
import com.example.ui.theme.ToviTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun GoalsAndJournalColumn(
    goals: List<PersonalGoalEntity>,
    journalEntries: List<JournalEntryEntity>,
    onAddGoalClick: () -> Unit,
    onCheckInGoal: (PersonalGoalEntity) -> Unit,
    onToggleGoalActive: (PersonalGoalEntity) -> Unit,
    onDeleteGoal: (Long) -> Unit,
    onAddJournalClick: () -> Unit,
    onDeleteJournalEntry: (Long) -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("EEE, MMM d · h:mm a", Locale.getDefault()) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionHeading(
            title = "Personal goals",
            subtitle = "Gentle weekly check-ins, never streaks",
            trailing = {
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onAddGoalClick)
                        .testTag("goals_add_button"),
                    shape = CircleShape,
                    color = ToviTheme.colors.softBotanicalContainer
                ) {
                    Row(
                        modifier = Modifier.height(48.dp).padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = ToviTheme.colors.softBotanical, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Goal", style = MaterialTheme.typography.labelLarge, color = ToviTheme.colors.softBotanical)
                    }
                }
            }
        )

        if (goals.isEmpty()) {
            ToviCard {
                Text("No personal goals yet", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Add a calm intention like reading more or leaving your phone off the table at dinner.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            goals.forEach { goal ->
                ToviCard(modifier = Modifier.alpha(if (goal.isActive) 1f else 0.7f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(goal.title, style = MaterialTheme.typography.titleMedium)
                            if (goal.note.isNotBlank()) {
                                Text(
                                    goal.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        ToviSwitch(checked = goal.isActive, onCheckedChange = { onToggleGoalActive(goal) })
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    val target = goal.targetDaysPerWeek.coerceAtLeast(1)
                    val progress = (goal.checkInsThisWeek.toFloat() / target.toFloat()).coerceIn(0f, 1f)
                    ToviProgressTrack(progress = progress)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${goal.checkInsThisWeek} of $target check-ins this week",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = { onCheckInGoal(goal) },
                                modifier = Modifier.height(48.dp).testTag("goal_checkin_${goal.id}"),
                                shape = CircleShape
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Log check-in")
                            }
                            IconButton(onClick = { onDeleteGoal(goal.id) }, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete goal",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        SectionHeading(
            title = "Private journal",
            subtitle = "Stored only on this device",
            trailing = {
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onAddJournalClick)
                        .testTag("journal_add_button"),
                    shape = CircleShape,
                    color = ToviTheme.colors.softBotanicalContainer
                ) {
                    Row(
                        modifier = Modifier.height(48.dp).padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = ToviTheme.colors.softBotanical, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Write", style = MaterialTheme.typography.labelLarge, color = ToviTheme.colors.softBotanical)
                    }
                }
            }
        )

        if (journalEntries.isEmpty()) {
            ToviCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = ToviTheme.colors.softBotanical)
                    Text(
                        "No reflections yet. Notes from pauses or sessions stay strictly local here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            journalEntries.take(25).forEach { entry ->
                ToviCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusPill(label = entry.mood.ifBlank { "Check-in" })
                            if (entry.linkedContext.isNotBlank()) {
                                Text(
                                    entry.linkedContext,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ToviTheme.colors.quietText
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteJournalEntry(entry.id) }, modifier = Modifier.size(48.dp)) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete entry",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (entry.intention.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(entry.intention, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (entry.distraction.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Around: ${entry.distraction}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (entry.nextTime.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Next time: ${entry.nextTime}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ToviTheme.colors.softBotanical
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        dateFormat.format(Date(entry.timestampMillis)),
                        style = MaterialTheme.typography.labelSmall,
                        color = ToviTheme.colors.quietText
                    )
                }
            }
        }
    }
}

@Composable
fun CreateGoalOverlay(
    onSave: (title: String, note: String, targetDaysPerWeek: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var targetDays by remember { mutableIntStateOf(4) }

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
                Text("New personal goal", style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close")
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Goal") },
                placeholder = { Text("e.g. No scrolling in bed") },
                modifier = Modifier.fillMaxWidth().testTag("goal_title_input"),
                shape = RoundedCornerShape(16.dp),
                singleLine = true
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Why this matters (optional)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                maxLines = 2
            )

            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Check-ins per week", style = MaterialTheme.typography.labelLarge)
                    Text("$targetDays days", style = MaterialTheme.typography.titleMedium, color = ToviTheme.colors.softBotanical)
                }
                ToviSlider(
                    value = targetDays.toFloat(),
                    onValueChange = { targetDays = it.toInt().coerceIn(1, 7) },
                    valueRange = 1f..7f,
                    steps = 5
                )
            }

            Button(
                onClick = { onSave(title.trim().ifBlank { "Calm daily intention" }, note.trim(), targetDays) },
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("goal_save_button"),
                shape = CircleShape
            ) {
                Text("Save goal")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateJournalOverlay(
    onSave: (mood: String, intention: String, distraction: String, nextTime: String) -> Unit,
    onDismiss: () -> Unit
) {
    val moods = listOf("Calm", "Clear", "Tired", "Bored", "Restless", "Stressed", "Grateful")
    var selectedMood by remember { mutableStateOf("Calm") }
    var intention by remember { mutableStateOf("") }
    var distraction by remember { mutableStateOf("") }
    var nextTime by remember { mutableStateOf("") }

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
                Text("Private reflection", style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close")
                }
            }

            Text(
                "Saved strictly on your phone. Nobody else sees this.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text("How do you feel?", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                moods.forEach { mood ->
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
                            modifier = Modifier.height(48.dp).padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                mood,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = intention,
                onValueChange = { intention = it },
                label = { Text("What felt good or intentional today?") },
                modifier = Modifier.fillMaxWidth().testTag("journal_intention_input"),
                shape = RoundedCornerShape(16.dp),
                maxLines = 3
            )

            OutlinedTextField(
                value = distraction,
                onValueChange = { distraction = it },
                label = { Text("What pulled your attention? (optional)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                singleLine = true
            )

            OutlinedTextField(
                value = nextTime,
                onValueChange = { nextTime = it },
                label = { Text("One kind tweak for next time (optional)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                singleLine = true
            )

            Button(
                onClick = { onSave(selectedMood, intention.trim(), distraction.trim(), nextTime.trim()) },
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("journal_save_button"),
                shape = CircleShape
            ) {
                Text("Save privately")
            }
        }
    }
}
