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
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.RoutineEntity
import com.example.data.local.RoutineItemEntity
import com.example.data.model.RoutinePeriod
import com.example.ui.components.SectionHeading
import com.example.ui.components.StatusPill
import com.example.ui.components.ToviCard
import com.example.ui.components.ToviSwitch
import com.example.ui.theme.ToviTheme

@Composable
fun RoutinesContentColumn(
    routines: List<RoutineEntity>,
    items: List<RoutineItemEntity>,
    todayDateKey: String,
    onAddRoutineClick: () -> Unit,
    onToggleRoutine: (RoutineEntity) -> Unit,
    onDeleteRoutine: (Long) -> Unit,
    onAddItem: (routineId: Long, title: String, durationMinutes: Int) -> Unit,
    onToggleItemDone: (RoutineItemEntity) -> Unit,
    onSkipItem: (RoutineItemEntity) -> Unit,
    onMoveItemUp: (RoutineItemEntity) -> Unit,
    onMoveItemDown: (RoutineItemEntity) -> Unit,
    onDeleteItem: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionHeading(
            title = "Routines",
            subtitle = "Optional rhythm — skip any step anytime",
            trailing = {
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onAddRoutineClick)
                        .testTag("routines_add_button"),
                    shape = CircleShape,
                    color = ToviTheme.colors.softBotanicalContainer
                ) {
                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = null,
                            tint = ToviTheme.colors.softBotanical,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "New",
                            style = MaterialTheme.typography.labelLarge,
                            color = ToviTheme.colors.softBotanical
                        )
                    }
                }
            }
        )

        if (routines.isEmpty()) {
            ToviCard {
                Text("No routines yet", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Build a calm morning or evening sequence without pressure or streaks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            routines.forEach { routine ->
                val routineItems = remember(items, routine.id) {
                    items.filter { it.routineId == routine.id }
                        .sortedWith(compareBy({ it.sortOrder }, { it.id }))
                }
                RoutineCard(
                    routine = routine,
                    items = routineItems,
                    todayDateKey = todayDateKey,
                    onToggleRoutine = { onToggleRoutine(routine) },
                    onDeleteRoutine = { onDeleteRoutine(routine.id) },
                    onAddItem = { title, mins -> onAddItem(routine.id, title, mins) },
                    onToggleItemDone = onToggleItemDone,
                    onSkipItem = onSkipItem,
                    onMoveItemUp = onMoveItemUp,
                    onMoveItemDown = onMoveItemDown,
                    onDeleteItem = onDeleteItem
                )
            }
        }
    }
}

@Composable
private fun RoutineCard(
    routine: RoutineEntity,
    items: List<RoutineItemEntity>,
    todayDateKey: String,
    onToggleRoutine: () -> Unit,
    onDeleteRoutine: () -> Unit,
    onAddItem: (title: String, durationMinutes: Int) -> Unit,
    onToggleItemDone: (RoutineItemEntity) -> Unit,
    onSkipItem: (RoutineItemEntity) -> Unit,
    onMoveItemUp: (RoutineItemEntity) -> Unit,
    onMoveItemDown: (RoutineItemEntity) -> Unit,
    onDeleteItem: (Long) -> Unit
) {
    var addingStep by remember { mutableStateOf(false) }
    var newStepTitle by remember { mutableStateOf("") }
    var newStepMinutes by remember { mutableIntStateOf(5) }

    ToviCard(modifier = Modifier.alpha(if (routine.isEnabled) 1f else 0.72f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        routine.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                val subtitle = buildString {
                    append(routine.period.lowercase().replaceFirstChar { it.uppercase() })
                    if (routine.scheduledTimeLabel.isNotBlank()) append(" · ${routine.scheduledTimeLabel}")
                }
                StatusPill(label = subtitle)
            }
            ToviSwitch(
                checked = routine.isEnabled,
                onCheckedChange = { onToggleRoutine() }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        items.forEachIndexed { index, item ->
            val isDone = item.lastCompletedDateKey == todayDateKey
            val isSkipped = item.isSkippedToday
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .alpha(if (isSkipped) 0.55f else 1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onToggleItemDone(item) }
                        .testTag("routine_item_check_${item.id}"),
                    shape = CircleShape,
                    color = if (isDone) ToviTheme.colors.softBotanicalContainer
                    else MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isDone) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = "Done",
                                tint = ToviTheme.colors.softBotanical,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(ToviTheme.colors.quietText.copy(alpha = 0.45f))
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            textDecoration = if (isDone || isSkipped) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = when {
                            isSkipped -> "Skipped today"
                            isDone -> "Done today"
                            else -> "${item.durationMinutes}m"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                var menuExpanded by remember { mutableStateOf(false) }
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("routine_item_menu_${item.id}")
                    ) {
                        Icon(
                            Icons.Outlined.MoreVert,
                            contentDescription = "Step options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (isSkipped) "Restore step" else "Skip today") },
                            leadingIcon = { Icon(Icons.Outlined.SkipNext, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onSkipItem(item)
                            }
                        )
                        if (index > 0) {
                            DropdownMenuItem(
                                text = { Text("Move up") },
                                leadingIcon = { Icon(Icons.Outlined.ArrowUpward, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onMoveItemUp(item)
                                }
                            )
                        }
                        if (index < items.lastIndex) {
                            DropdownMenuItem(
                                text = { Text("Move down") },
                                leadingIcon = { Icon(Icons.Outlined.ArrowDownward, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onMoveItemDown(item)
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Delete", color = ToviTheme.colors.emberAccent) },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    tint = ToviTheme.colors.emberAccent
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDeleteItem(item.id)
                            }
                        )
                    }
                }
            }
        }

        if (addingStep) {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = newStepTitle,
                onValueChange = { newStepTitle = it },
                label = { Text("Step name") },
                placeholder = { Text("e.g. Drink a glass of water") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(2, 5, 10, 15).forEach { mins ->
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { newStepMinutes = mins },
                            shape = CircleShape,
                            color = if (newStepMinutes == mins) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "${mins}m",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (newStepMinutes == mins) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                Button(
                    onClick = {
                        if (newStepTitle.isNotBlank()) {
                            onAddItem(newStepTitle.trim(), newStepMinutes)
                            newStepTitle = ""
                            addingStep = false
                        }
                    },
                    modifier = Modifier.height(48.dp),
                    shape = CircleShape
                ) {
                    Text("Add")
                }
            }
        } else {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { addingStep = true },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add step", style = MaterialTheme.typography.labelMedium)
                    }
                }
                IconButton(
                    onClick = onDeleteRoutine,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete routine",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateRoutineOverlay(
    onSave: (name: String, period: String, timeLabel: String, firstStep: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var period by remember { mutableStateOf(RoutinePeriod.MORNING) }
    var timeLabel by remember { mutableStateOf("") }
    var firstStep by remember { mutableStateOf("") }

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
                Text("New routine", style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close")
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Routine name") },
                placeholder = { Text("e.g. Evening wind-down") },
                modifier = Modifier.fillMaxWidth().testTag("routine_name_input"),
                shape = RoundedCornerShape(16.dp),
                singleLine = true
            )

            Text("Time of day", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RoutinePeriod.entries.forEach { p ->
                    val selected = period == p
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { period = p },
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                p.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = timeLabel,
                onValueChange = { timeLabel = it },
                label = { Text("Suggested time (optional)") },
                placeholder = { Text("e.g. 9:30 PM") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                singleLine = true
            )

            OutlinedTextField(
                value = firstStep,
                onValueChange = { firstStep = it },
                label = { Text("First gentle step (optional)") },
                placeholder = { Text("e.g. Leave phone outside bedroom") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                singleLine = true
            )

            Button(
                onClick = {
                    onSave(
                        name.trim().ifBlank { "${period.label} rhythm" },
                        period.name,
                        timeLabel.trim(),
                        firstStep.trim()
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("routine_save_button"),
                shape = CircleShape
            ) {
                Text("Save routine", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
