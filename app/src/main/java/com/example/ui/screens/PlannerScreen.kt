package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.model.DailyTask
import com.example.model.PriorityLevel
import com.example.model.Subject
import com.example.model.TaskType
import com.example.ui.components.EmptyMissionState
import com.example.ui.components.MissionLinearProgress
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldSuccess
import com.example.util.DateUtils
import com.example.viewmodel.DashboardSnapshot

@Composable
fun PlannerScreen(
    snapshot: DashboardSnapshot,
    selectedDate: String,
    onSelectDate: (String) -> Unit,
    onSaveTask: (
        date: String,
        startTime: String,
        endTime: String,
        title: String,
        subjectId: String,
        subjectName: String,
        taskType: TaskType,
        priority: PriorityLevel,
        plannedMinutes: Long,
        existingTask: DailyTask?
    ) -> Unit,
    onToggleTask: (DailyTask) -> Unit,
    onDeleteTask: (String) -> Unit,
    onRecoverMissedTargets: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editingTask by remember { mutableStateOf<DailyTask?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val today = remember { DateUtils.todayDateString() }
    val dateStrip = remember(today) { (-2..7).map { DateUtils.addDays(today, it) } }

    val dayTasks = remember(snapshot.dailyTasks, selectedDate) {
        snapshot.dailyTasks.filter { it.date == selectedDate }.sortedBy { it.startTime }
    }
    val completedCount = dayTasks.count { it.completed }
    val totalPlannedMinutes = dayTasks.sumOf { it.plannedMinutes }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Daily Study Planner",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Build your daily timetable, complete slots, or recover missed targets.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Interactive Date Strip
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(dateStrip) { dateStr ->
                        val isSelected = dateStr == selectedDate
                        val countForDay = snapshot.dailyTasks.count { it.date == dateStr }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectDate(dateStr) }
                                .testTag("planner_date_${dateStr}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (dateStr == today) "Today" else DateUtils.formatDayOfWeek(dateStr),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = dateStr.takeLast(2),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                                if (countForDay > 0) {
                                    Text(
                                        text = "$countForDay",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Day Summary Progress Card
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = DateUtils.formatDisplayDate(selectedDate),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$completedCount/${dayTasks.size} Done • ${DateUtils.formatMinutesAsHoursMinutes(totalPlannedMinutes)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        val progress = if (dayTasks.isNotEmpty()) completedCount.toFloat() / dayTasks.size else 0f
                        MissionLinearProgress(progress = progress)
                    }
                }
            }

            // Missed Target Recovery Section
            if (snapshot.missedTasks.isNotEmpty()) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Restore, contentDescription = null, tint = CoralError)
                                    Text(
                                        text = "Missed Targets (${snapshot.missedTasks.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Button(
                                    onClick = onRecoverMissedTargets,
                                    modifier = Modifier.testTag("planner_ai_recover_button")
                                ) {
                                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("AI Rebalance")
                                }
                            }
                            snapshot.missedTasks.take(3).forEach { missed ->
                                Text(
                                    text = "• ${DateUtils.formatShortDate(missed.date)}: ${missed.title} (${missed.subjectName})",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            if (dayTasks.isEmpty()) {
                item {
                    EmptyMissionState(
                        title = "No Timetable Slots for ${DateUtils.formatShortDate(selectedDate)}",
                        description = "Add time blocks like 06:00–08:00 Physics, 09:00–11:00 Maths, 16:00–17:00 Revision, or 19:00–20:00 Mock Test.",
                        actionLabel = "Add Time Slot",
                        onAction = { showAddDialog = true }
                    )
                }
            } else {
                items(dayTasks, key = { it.id }) { task ->
                    TimetableTaskCard(
                        task = task,
                        onToggle = { onToggleTask(task) },
                        onEdit = { editingTask = task },
                        onDelete = { onDeleteTask(task.id) }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("add_daily_task_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add Daily Target")
        }
    }

    if (showAddDialog || editingTask != null) {
        DailyTaskEditorDialog(
            initialDate = editingTask?.date ?: selectedDate,
            existingTask = editingTask,
            subjects = snapshot.subjects,
            onDismiss = {
                showAddDialog = false
                editingTask = null
            },
            onSave = { date, start, end, title, subId, subName, type, priority, mins ->
                onSaveTask(date, start, end, title, subId, subName, type, priority, mins, editingTask)
                showAddDialog = false
                editingTask = null
            }
        )
    }
}

@Composable
private fun TimetableTaskCard(
    task: DailyTask,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val priorityColor = when (PriorityLevel.fromRaw(task.priority)) {
        PriorityLevel.HIGH -> CoralError
        PriorityLevel.MEDIUM -> AmberGold
        PriorityLevel.LOW -> EmeraldSuccess
    }
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(52.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(priorityColor)
            )
            Column(
                modifier = Modifier.width(68.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = task.startTime,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = task.endTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                )
                Text(
                    text = "${task.subjectName} • ${TaskType.fromRaw(task.taskType).label} • ${task.plannedMinutes}m",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = "Edit Task", modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = "Delete Task", modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = onToggle,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("planner_complete_${task.id}")
            ) {
                Icon(
                    imageVector = if (task.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (task.completed) "Completed" else "Complete Task",
                    tint = if (task.completed) EmeraldSuccess else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun DailyTaskEditorDialog(
    initialDate: String,
    existingTask: DailyTask?,
    subjects: List<Subject>,
    onDismiss: () -> Unit,
    onSave: (
        date: String,
        startTime: String,
        endTime: String,
        title: String,
        subjectId: String,
        subjectName: String,
        taskType: TaskType,
        priority: PriorityLevel,
        plannedMinutes: Long
    ) -> Unit
) {
    var title by remember { mutableStateOf(existingTask?.title ?: "") }
    var startTime by remember { mutableStateOf(existingTask?.startTime ?: "06:00") }
    var endTime by remember { mutableStateOf(existingTask?.endTime ?: "08:00") }
    var subjectName by remember { mutableStateOf(existingTask?.subjectName ?: subjects.firstOrNull()?.name ?: "Physics") }
    var subjectId by remember { mutableStateOf(existingTask?.subjectId ?: subjects.firstOrNull()?.id ?: "") }
    var taskType by remember { mutableStateOf(TaskType.fromRaw(existingTask?.taskType ?: TaskType.STUDY.name)) }
    var priority by remember { mutableStateOf(PriorityLevel.fromRaw(existingTask?.priority ?: PriorityLevel.MEDIUM.name)) }
    var minutesText by remember { mutableStateOf((existingTask?.plannedMinutes ?: 120L).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingTask == null) "Schedule Daily Target" else "Edit Daily Target") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task / Chapter Target") },
                    placeholder = { Text("e.g. Physics - Mechanics") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text("Start (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = { Text("End (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = subjectName,
                    onValueChange = {
                        subjectName = it
                        subjectId = subjects.firstOrNull { s -> s.name.equals(it, ignoreCase = true) }?.id ?: ""
                    },
                    label = { Text("Subject") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (subjects.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(subjects) { sub ->
                            FilterChip(
                                selected = subjectName.equals(sub.name, ignoreCase = true),
                                onClick = {
                                    subjectName = sub.name
                                    subjectId = sub.id
                                },
                                label = { Text(sub.name) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { minutesText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Duration (minutes)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Task Type", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TaskType.entries) { t ->
                        FilterChip(
                            selected = taskType == t,
                            onClick = { taskType = t },
                            label = { Text(t.label) }
                        )
                    }
                }
                Text("Priority", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PriorityLevel.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val mins = minutesText.toLongOrNull()?.coerceIn(5L, 1440L) ?: 60L
                    onSave(
                        initialDate,
                        startTime.ifBlank { "06:00" },
                        endTime.ifBlank { "08:00" },
                        title.ifBlank { "$subjectName Session" },
                        subjectId,
                        subjectName.ifBlank { "General" },
                        taskType,
                        priority,
                        mins
                    )
                },
                enabled = title.isNotBlank() || subjectName.isNotBlank()
            ) {
                Text("Save Target")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
