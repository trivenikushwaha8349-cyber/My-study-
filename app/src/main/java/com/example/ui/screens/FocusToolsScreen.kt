package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.RevisionItem
import com.example.model.RevisionStage
import com.example.ui.components.EmptyMissionState
import com.example.ui.components.StatMetricCard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.DateUtils
import com.example.viewmodel.DashboardSnapshot
import com.example.viewmodel.TimerState

@Composable
fun FocusToolsScreen(
    snapshot: DashboardSnapshot,
    timerState: TimerState,
    initialSubTab: Int = 0,
    onSelectTimerSubject: (String, String) -> Unit,
    onStartTimer: () -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onStopAndSaveTimer: (String) -> Unit,
    onLogManualStudyTime: (String, String, Long, String) -> Unit,
    onAddManualRevision: (String, String, RevisionStage, String) -> Unit,
    onToggleRevision: (RevisionItem) -> Unit,
    onDeleteRevision: (String) -> Unit,
    onAddTestResult: (String, String, String, String, Double, Double, String) -> Unit,
    onDeleteTestResult: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Timer") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Revisions") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Tests") })
        }

        when (selectedTab) {
            0 -> StudyTimerTab(
                snapshot = snapshot,
                timerState = timerState,
                onSelectSubject = onSelectTimerSubject,
                onStartTimer = onStartTimer,
                onPauseTimer = onPauseTimer,
                onResumeTimer = onResumeTimer,
                onStopAndSaveTimer = onStopAndSaveTimer,
                onLogManualStudyTime = onLogManualStudyTime
            )
            1 -> RevisionManagerTab(
                snapshot = snapshot,
                onAddManualRevision = onAddManualRevision,
                onToggleRevision = onToggleRevision,
                onDeleteRevision = onDeleteRevision
            )
            2 -> TestPerformanceTab(
                snapshot = snapshot,
                onAddTestResult = onAddTestResult,
                onDeleteTestResult = onDeleteTestResult
            )
        }
    }
}

@Composable
private fun StudyTimerTab(
    snapshot: DashboardSnapshot,
    timerState: TimerState,
    onSelectSubject: (String, String) -> Unit,
    onStartTimer: () -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onStopAndSaveTimer: (String) -> Unit,
    onLogManualStudyTime: (String, String, Long, String) -> Unit
) {
    var showManualLogDialog by remember { mutableStateOf(false) }
    var sessionNotes by remember { mutableStateOf("") }

    val today = remember { DateUtils.todayDateString() }
    val weekStart = remember(today) { DateUtils.addDays(today, -6) }
    val monthPrefix = remember { DateUtils.currentYearMonthPrefix() }

    val todayMins = snapshot.studyLogs.filter { it.date == today }.sumOf { it.durationMinutes }
    val weekMins = snapshot.studyLogs.filter { it.date in weekStart..today }.sumOf { it.durationMinutes }
    val monthMins = snapshot.studyLogs.filter { it.date.startsWith(monthPrefix) }.sumOf { it.durationMinutes }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "LIVE STUDY TIMER",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = DateUtils.formatSecondsAsTimer(timerState.elapsedSeconds),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("timer_display_text")
                    )

                    Text(
                        text = "Subject: ${timerState.subjectName}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )

                    if (snapshot.subjects.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(snapshot.subjects) { sub ->
                                FilterChip(
                                    selected = timerState.subjectName.equals(sub.name, ignoreCase = true),
                                    onClick = { onSelectSubject(sub.id, sub.name) },
                                    label = { Text(sub.name) }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = sessionNotes,
                        onValueChange = { sessionNotes = it },
                        label = { Text("Session Focus Note (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!timerState.running) {
                            Button(
                                onClick = onStartTimer,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("start_timer_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Start Study Timer")
                            }
                        } else {
                            if (timerState.paused) {
                                Button(
                                    onClick = onResumeTimer,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("resume_timer_button")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Resume")
                                }
                            } else {
                                FilledTonalButton(
                                    onClick = onPauseTimer,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("pause_timer_button")
                                ) {
                                    Icon(Icons.Rounded.Pause, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pause")
                                }
                            }
                            Button(
                                onClick = {
                                    onStopAndSaveTimer(sessionNotes)
                                    sessionNotes = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CoralError),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("stop_timer_button")
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Stop & Save")
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { showManualLogDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Log Completed Study Time Manually")
                    }
                }
            }
        }

        // Daily, Weekly, Monthly Report
        item {
            Text(
                text = "Study Time Report",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatMetricCard(
                    title = "Daily",
                    value = DateUtils.formatMinutesAsHoursMinutes(todayMins),
                    subtitle = "Today",
                    icon = Icons.Rounded.PlayArrow,
                    accentColor = CyanAccent,
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    title = "Weekly",
                    value = DateUtils.formatMinutesAsHoursMinutes(weekMins),
                    subtitle = "Last 7 days",
                    icon = Icons.Rounded.TrendingUp,
                    accentColor = EmeraldSuccess,
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    title = "Monthly",
                    value = DateUtils.formatMinutesAsHoursMinutes(monthMins),
                    subtitle = "This month",
                    icon = Icons.Rounded.AssignmentTurnedIn,
                    accentColor = AmberGold,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Text(
                text = "Recent Sessions (${snapshot.studyLogs.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        items(snapshot.studyLogs.take(15), key = { it.id }) { log ->
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(log.subjectName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "${DateUtils.formatShortDate(log.date)}${if (log.notes.isNotBlank()) " • ${log.notes}" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = DateUtils.formatMinutesAsHoursMinutes(log.durationMinutes),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }

    if (showManualLogDialog) {
        var minsText by remember { mutableStateOf("60") }
        var notes by remember { mutableStateOf("") }
        var subName by remember { mutableStateOf(timerState.subjectName) }
        var subId by remember { mutableStateOf(timerState.subjectId) }

        AlertDialog(
            onDismissRequest = { showManualLogDialog = false },
            title = { Text("Log Study Session") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = subName,
                        onValueChange = {
                            subName = it
                            subId = snapshot.subjects.firstOrNull { s -> s.name.equals(it, ignoreCase = true) }?.id ?: ""
                        },
                        label = { Text("Subject") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = minsText,
                        onValueChange = { minsText = it.filter { c -> c.isDigit() } },
                        label = { Text("Duration (minutes)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Topics covered") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val mins = minsText.toLongOrNull()?.coerceIn(1L, 1440L) ?: 60L
                        onLogManualStudyTime(subId, subName.ifBlank { "General Study" }, mins, notes)
                        showManualLogDialog = false
                    }
                ) { Text("Save Log") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showManualLogDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun RevisionManagerTab(
    snapshot: DashboardSnapshot,
    onAddManualRevision: (String, String, RevisionStage, String) -> Unit,
    onToggleRevision: (RevisionItem) -> Unit,
    onDeleteRevision: (String) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val today = remember { DateUtils.todayDateString() }
    val dueOrOverdue = snapshot.revisions.filter { !it.completed && it.scheduledDate <= today }
    val upcoming = snapshot.revisions.filter { !it.completed && it.scheduledDate > today }
    val completed = snapshot.revisions.filter { it.completed }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "4-Stage Revision Schedule",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "1st (+1d), 2nd (+7d), 3rd (+21d), Final (+45d) revision tracking.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("add_revision_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }

        if (snapshot.revisions.isEmpty()) {
            item {
                EmptyMissionState(
                    title = "No Revisions Scheduled",
                    description = "Schedule 4-stage revisions directly from any Chapter in Syllabus or add one manually here.",
                    actionLabel = "Schedule Revision",
                    onAction = { showAddDialog = true }
                )
            }
        } else {
            if (dueOrOverdue.isNotEmpty()) {
                item {
                    Text(
                        text = "Due Today / Overdue (${dueOrOverdue.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = CoralError,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(dueOrOverdue, key = { it.id }) { rev ->
                    RevisionRowCard(rev, onToggle = { onToggleRevision(rev) }, onDelete = { onDeleteRevision(rev.id) })
                }
            }
            if (upcoming.isNotEmpty()) {
                item {
                    Text(
                        text = "Upcoming Revisions (${upcoming.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(upcoming, key = { it.id }) { rev ->
                    RevisionRowCard(rev, onToggle = { onToggleRevision(rev) }, onDelete = { onDeleteRevision(rev.id) })
                }
            }
            if (completed.isNotEmpty()) {
                item {
                    Text(
                        text = "Completed Revisions (${completed.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = EmeraldSuccess,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(completed, key = { it.id }) { rev ->
                    RevisionRowCard(rev, onToggle = { onToggleRevision(rev) }, onDelete = { onDeleteRevision(rev.id) })
                }
            }
        }
    }

    if (showAddDialog) {
        var chapterTitle by remember { mutableStateOf("") }
        var subjectName by remember { mutableStateOf(snapshot.subjects.firstOrNull()?.name ?: "Physics") }
        var stage by remember { mutableStateOf(RevisionStage.FIRST) }
        var dateText by remember { mutableStateOf(DateUtils.addDays(today, 1)) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Schedule Chapter Revision") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = chapterTitle,
                        onValueChange = { chapterTitle = it },
                        label = { Text("Chapter Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = subjectName,
                        onValueChange = { subjectName = it },
                        label = { Text("Subject") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = dateText,
                        onValueChange = { dateText = it },
                        label = { Text("Revision Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(RevisionStage.entries) { st ->
                            FilterChip(
                                selected = stage == st,
                                onClick = { stage = st },
                                label = { Text(st.label) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddManualRevision(
                            chapterTitle.trim(),
                            subjectName.ifBlank { "General" },
                            stage,
                            dateText.ifBlank { today }
                        )
                        showAddDialog = false
                    },
                    enabled = chapterTitle.isNotBlank()
                ) { Text("Schedule") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun RevisionRowCard(
    revision: RevisionItem,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val stage = RevisionStage.fromRaw(revision.stage)
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(onClick = onToggle, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = if (revision.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = "Toggle Revision",
                    tint = if (revision.completed) EmeraldSuccess else MaterialTheme.colorScheme.primary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = revision.chapterTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (revision.completed) TextDecoration.LineThrough else TextDecoration.None
                )
                Text(
                    text = "${revision.subjectName} • ${stage.label} • ${DateUtils.formatShortDate(revision.scheduledDate)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Rounded.Delete, contentDescription = "Delete Revision", modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun TestPerformanceTab(
    snapshot: DashboardSnapshot,
    onAddTestResult: (String, String, String, String, Double, Double, String) -> Unit,
    onDeleteTestResult: (String) -> Unit
) {
    var showAddTestDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Test & Performance Tracker",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Record marks to identify weak subjects & track score improvement.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showAddTestDialog = true },
                    modifier = Modifier.testTag("add_test_score_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Log Test")
                }
            }
        }

        if (snapshot.testResults.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatMetricCard(
                        title = "Overall Average",
                        value = "${snapshot.overallTestAvgPercent.toInt()}%",
                        subtitle = "${snapshot.testResults.size} test(s) logged",
                        icon = Icons.Rounded.AssignmentTurnedIn,
                        accentColor = CyanAccent,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        title = "Focus Area",
                        value = snapshot.weakestSubject ?: "—",
                        subtitle = snapshot.mostImprovedSubject?.let { "Improved: $it" } ?: "Add more tests",
                        icon = Icons.Rounded.TrendingDown,
                        accentColor = CoralError,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (snapshot.subjectTestSummaries.isNotEmpty()) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Subject-wise Insight & Improvement",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            snapshot.subjectTestSummaries.forEach { summary ->
                                val deltaText = when {
                                    summary.testsCount < 2 -> "1 test"
                                    summary.improvementDelta >= 0 -> "+${String.format("%.1f", summary.improvementDelta)}% vs prev"
                                    else -> "${String.format("%.1f", summary.improvementDelta)}% vs prev"
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${summary.subjectName} (${summary.testsCount})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "Avg ${summary.averagePercent.toInt()}% • $deltaText",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (summary.improvementDelta >= 0) EmeraldSuccess else CoralError
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(snapshot.testResults, key = { it.id }) { test ->
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(test.testTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${test.subjectName} • ${DateUtils.formatShortDate(test.testDate)} • ${test.scoredMarks}/${test.totalMarks}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (test.notes.isNotBlank()) {
                                Text(test.notes, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Surface(
                            color = if (test.percentage >= 70.0) EmeraldSuccess.copy(alpha = 0.16f) else AmberGold.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "${test.percentage.toInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (test.percentage >= 70.0) EmeraldSuccess else AmberGold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        IconButton(onClick = { onDeleteTestResult(test.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete Test", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        } else {
            item {
                EmptyMissionState(
                    title = "No Test Scores Logged",
                    description = "Enter marks from your subject tests or mock exams to track percentage, weak areas, and improvement.",
                    actionLabel = "Record First Test",
                    onAction = { showAddTestDialog = true }
                )
            }
        }
    }

    if (showAddTestDialog) {
        var testTitle by remember { mutableStateOf("") }
        var subjectName by remember { mutableStateOf(snapshot.subjects.firstOrNull()?.name ?: "Physics") }
        var subjectId by remember { mutableStateOf(snapshot.subjects.firstOrNull()?.id ?: "") }
        var scoredText by remember { mutableStateOf("") }
        var totalText by remember { mutableStateOf("100") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddTestDialog = false },
            title = { Text("Record Test Marks") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = testTitle,
                        onValueChange = { testTitle = it },
                        label = { Text("Test Name") },
                        placeholder = { Text("e.g. Polity Mock Test #2") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = subjectName,
                        onValueChange = {
                            subjectName = it
                            subjectId = snapshot.subjects.firstOrNull { s -> s.name.equals(it, ignoreCase = true) }?.id ?: ""
                        },
                        label = { Text("Subject") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (snapshot.subjects.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(snapshot.subjects) { sub ->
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = scoredText,
                            onValueChange = { scoredText = it },
                            label = { Text("Marks Scored") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = totalText,
                            onValueChange = { totalText = it },
                            label = { Text("Total Marks") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Mistakes / Notes") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val total = totalText.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 100.0
                        val scored = scoredText.toDoubleOrNull()?.coerceIn(0.0, total) ?: 0.0
                        onAddTestResult(
                            subjectId,
                            subjectName.ifBlank { "General" },
                            testTitle.ifBlank { "$subjectName Test" },
                            DateUtils.todayDateString(),
                            scored,
                            total,
                            notes
                        )
                        showAddTestDialog = false
                    },
                    enabled = scoredText.isNotBlank()
                ) { Text("Save Marks") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAddTestDialog = false }) { Text("Cancel") }
            }
        )
    }
}
