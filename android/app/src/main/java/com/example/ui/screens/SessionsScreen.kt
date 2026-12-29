package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.RoutineEntity
import com.example.data.local.RoutineItemEntity
import com.example.ui.ToviUiState
import com.example.ui.components.BreathingRing
import com.example.ui.components.SectionHeading
import com.example.ui.components.StatusPill
import com.example.ui.components.ToviCard
import com.example.ui.components.ToviSegmentedControl
import com.example.ui.components.ToviSlider
import com.example.ui.components.formatMinutesCompact
import com.example.ui.components.formatSecondsTimer
import com.example.ui.theme.ToviTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val SessionCategories = listOf(
    "Studying",
    "Working",
    "Reading",
    "Family time",
    "Rest",
    "Exercise",
    "Personal"
)

private enum class SessionsSubTab(val label: String) {
    SESSIONS("Sessions"),
    ROUTINES("Routines")
}

@Composable
fun SessionsScreen(
    state: ToviUiState,
    bottomPadding: Dp,
    onOpenCreateSession: () -> Unit,
    onQuickStartSession: (intention: String, category: String, minutes: Int, description: String) -> Unit,
    onTogglePause: () -> Unit,
    onEndSession: (completed: Boolean, reflection: String, mood: String) -> Unit,
    onDeleteSession: (Long) -> Unit,
    onOpenCreateRoutine: () -> Unit,
    onToggleRoutine: (RoutineEntity) -> Unit,
    onDeleteRoutine: (Long) -> Unit,
    onAddRoutineItem: (Long, String, Int) -> Unit,
    onToggleRoutineItemDone: (RoutineItemEntity) -> Unit,
    onSkipRoutineItem: (RoutineItemEntity) -> Unit,
    onMoveRoutineItemUp: (RoutineItemEntity) -> Unit,
    onMoveRoutineItemDown: (RoutineItemEntity) -> Unit,
    onDeleteRoutineItem: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSubTab by remember { mutableStateOf(SessionsSubTab.SESSIONS) }
    var showFinishDialog by remember { mutableStateOf(false) }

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
                    title = "Sessions & Routines",
                    subtitle = "Choose your focus, pause anytime, keep it yours"
                )
            }

            if (!isExpanded) {
                item {
                    ToviSegmentedControl(
                        options = SessionsSubTab.entries,
                        selectedOption = selectedSubTab,
                        labelProvider = { it.label },
                        testTagProvider = { "sessions_subtab_${it.name.lowercase()}" },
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
                            SessionsCoreColumn(
                                state = state,
                                onOpenCreateSession = onOpenCreateSession,
                                onQuickStartSession = onQuickStartSession,
                                onTogglePause = onTogglePause,
                                onRequestFinish = { showFinishDialog = true },
                                onDeleteSession = onDeleteSession
                            )
                        }
                        Column(
                            modifier = Modifier.weight(0.95f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            RoutinesContentColumn(
                                routines = state.routines,
                                items = state.routineItems,
                                todayDateKey = state.todayDateKey,
                                onAddRoutineClick = onOpenCreateRoutine,
                                onToggleRoutine = onToggleRoutine,
                                onDeleteRoutine = onDeleteRoutine,
                                onAddItem = onAddRoutineItem,
                                onToggleItemDone = onToggleRoutineItemDone,
                                onSkipItem = onSkipRoutineItem,
                                onMoveItemUp = onMoveRoutineItemUp,
                                onMoveItemDown = onMoveRoutineItemDown,
                                onDeleteItem = onDeleteRoutineItem
                            )
                        }
                    }
                }
            } else if (selectedSubTab == SessionsSubTab.SESSIONS) {
                item {
                    SessionsCoreColumn(
                        state = state,
                        onOpenCreateSession = onOpenCreateSession,
                        onQuickStartSession = onQuickStartSession,
                        onTogglePause = onTogglePause,
                        onRequestFinish = { showFinishDialog = true },
                        onDeleteSession = onDeleteSession
                    )
                }
            } else {
                item {
                    RoutinesContentColumn(
                        routines = state.routines,
                        items = state.routineItems,
                        todayDateKey = state.todayDateKey,
                        onAddRoutineClick = onOpenCreateRoutine,
                        onToggleRoutine = onToggleRoutine,
                        onDeleteRoutine = onDeleteRoutine,
                        onAddItem = onAddRoutineItem,
                        onToggleItemDone = onToggleRoutineItemDone,
                        onSkipItem = onSkipRoutineItem,
                        onMoveItemUp = onMoveRoutineItemUp,
                        onMoveItemDown = onMoveRoutineItemDown,
                        onDeleteItem = onDeleteRoutineItem
                    )
                }
            }
        }
    }

    if (showFinishDialog && state.activeSession != null) {
        SessionReflectionDialog(
            intention = state.activeSession.intention,
            onConfirm = { reflection, mood ->
                showFinishDialog = false
                onEndSession(true, reflection, mood)
            },
            onDismiss = { showFinishDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SessionsCoreColumn(
    state: ToviUiState,
    onOpenCreateSession: () -> Unit,
    onQuickStartSession: (intention: String, category: String, minutes: Int, description: String) -> Unit,
    onTogglePause: () -> Unit,
    onRequestFinish: () -> Unit,
    onDeleteSession: (Long) -> Unit
) {
    val active = state.activeSession
    val dateFormat = remember { SimpleDateFormat("EEE, MMM d · h:mm a", Locale.getDefault()) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
    if (active != null) {
        ToviCard(borderColor = ToviTheme.colors.softBotanical.copy(alpha = 0.5f)) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                StatusPill(
                    label = if (active.isPaused) "Paused · ${active.category}" else active.category,
                    accentColor = if (active.isPaused) ToviTheme.colors.emberAccent else ToviTheme.colors.softBotanical,
                    containerColor = if (active.isPaused) MaterialTheme.colorScheme.tertiaryContainer
                    else ToviTheme.colors.softBotanicalContainer
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(active.intention, style = MaterialTheme.typography.headlineSmall)
                if (active.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        active.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
                BreathingRing(
                    progress = active.progress,
                    isPaused = active.isPaused,
                    centerLabel = formatSecondsTimer(active.remainingSeconds),
                    centerCaption = if (active.isPaused) "Take your time" else "Stay with what matters"
                )
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onTogglePause,
                        modifier = Modifier.weight(1f).height(52.dp).testTag("session_pause_button"),
                        shape = CircleShape
                    ) {
                        Icon(
                            if (active.isPaused) Icons.Outlined.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (active.isPaused) "Resume" else "Pause")
                    }
                    OutlinedButton(
                        onClick = onRequestFinish,
                        modifier = Modifier.weight(1f).height(52.dp).testTag("session_finish_button"),
                        shape = CircleShape
                    ) {
                        Text("Finish")
                    }
                }
            }
        }
    } else {
        ToviCard {
            Text("Start a purposeful session", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Give the next block of time a clear, calm purpose.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple("Read quietly", "Reading", 25),
                    Triple("Deep study", "Studying", 40),
                    Triple("Unplugged meal", "Family time", 30),
                    Triple("Rest & recharge", "Rest", 20)
                ).forEach { (title, category, mins) ->
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onQuickStartSession(title, category, mins, "") },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier
                                .height(48.dp)
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "$title · ${mins}m",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onOpenCreateSession,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("sessions_create_button"),
                shape = CircleShape
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Custom session")
            }
        }
    }

    val history = state.sessions.filter { it.status != "ACTIVE" }
    SectionHeading(
        title = "Recent sessions",
        subtitle = if (history.isEmpty()) "Your saved sessions appear here"
        else "${history.size} recorded privately on this phone"
    )

    if (history.isEmpty()) {
        ToviCard {
            Text(
                "No completed sessions yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        history.take(15).forEach { session ->
            ToviCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            session.intention,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            "${session.category} · ${formatMinutesCompact((session.actualSeconds / 60).coerceAtLeast(1))} · ${dateFormat.format(Date(session.startedAtMillis))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (session.reflection.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "“${session.reflection}”",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = { onDeleteSession(session.id) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete session",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SessionReflectionDialog(
    intention: String,
    onConfirm: (reflection: String, mood: String) -> Unit,
    onDismiss: () -> Unit
) {
    var note by remember { mutableStateOf("") }
    var selectedMood by remember { mutableStateOf("") }
    val moods = listOf("Calm", "Clear", "Tired", "Restless", "Grateful")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Finish “$intention”") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Optional check-in saved privately in your journal.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    moods.forEach { mood ->
                        val active = selectedMood == mood
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { selectedMood = if (active) "" else mood },
                            shape = CircleShape,
                            color = if (active) ToviTheme.colors.softBotanicalContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    mood,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) ToviTheme.colors.softBotanical
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    placeholder = { Text("Anything you noticed?") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(note.trim(), selectedMood) }) {
                Text("Save & finish")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Keep going")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateSessionOverlay(
    onStart: (intention: String, category: String, targetMinutes: Int, description: String) -> Unit,
    onDismiss: () -> Unit
) {
    var intention by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(SessionCategories.first()) }
    var duration by remember { mutableIntStateOf(25) }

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
                Text("Plan a session", style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close")
                }
            }

            OutlinedTextField(
                value = intention,
                onValueChange = { intention = it },
                label = { Text("What are you making time for?") },
                placeholder = { Text("e.g. Read chapter 4") },
                modifier = Modifier.fillMaxWidth().testTag("session_intention_input"),
                shape = RoundedCornerShape(16.dp),
                singleLine = true
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Short note (optional)") },
                placeholder = { Text("e.g. Phone in another room") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                maxLines = 2
            )

            Text("Category", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SessionCategories.forEach { cat ->
                    val active = category == cat
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { category = cat },
                        shape = CircleShape,
                        color = if (active) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                cat,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Length", style = MaterialTheme.typography.labelLarge)
                    Text(
                        formatMinutesCompact(duration),
                        style = MaterialTheme.typography.titleMedium,
                        color = ToviTheme.colors.softBotanical
                    )
                }
                ToviSlider(
                    value = duration.toFloat(),
                    onValueChange = { duration = ((it.toInt() / 5) * 5).coerceIn(5, 180) },
                    valueRange = 5f..120f
                )
            }

            Button(
                onClick = { onStart(intention.trim().ifBlank { category }, category, duration, description.trim()) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("session_start_confirm_button"),
                shape = CircleShape
            ) {
                Text("Begin session", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
