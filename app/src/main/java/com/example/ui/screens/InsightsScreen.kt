package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.notifications.StudyReminderScheduler
import com.example.ui.components.MissionLinearProgress
import com.example.ui.components.StatMetricCard
import com.example.ui.components.StudyBarChart
import com.example.ui.components.TestTrendLineChart
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.util.AppPreferences
import com.example.util.DateUtils
import com.example.viewmodel.DashboardSnapshot

@Composable
fun InsightsScreen(
    snapshot: DashboardSnapshot,
    preferences: AppPreferences,
    onUpdateReminder: (Boolean, Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Calendar & Alerts") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Analytics & Charts") })
        }

        when (selectedTab) {
            0 -> CalendarAndRemindersTab(
                snapshot = snapshot,
                preferences = preferences,
                onUpdateReminder = onUpdateReminder
            )
            1 -> AnalyticsReportTab(snapshot = snapshot)
        }
    }
}

@Composable
private fun CalendarAndRemindersTab(
    snapshot: DashboardSnapshot,
    preferences: AppPreferences,
    onUpdateReminder: (Boolean, Int, Int) -> Unit
) {
    val context = LocalContext.current
    val initialYm = remember { DateUtils.currentYearMonth() }
    var year by remember { mutableIntStateOf(initialYm.first) }
    var month by remember { mutableIntStateOf(initialYm.second) }
    var selectedDay by remember { mutableStateOf(DateUtils.todayDateString()) }
    var permissionDeniedNote by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNote = false
            onUpdateReminder(true, preferences.reminderHour, preferences.reminderMinute)
            StudyReminderScheduler.scheduleDailyReminder(context, preferences.reminderHour, preferences.reminderMinute)
            val today = DateUtils.todayDateString()
            val pendingToday = snapshot.dailyTasks.count { it.date == today && !it.completed }
            val dueRevs = snapshot.revisions.count { it.scheduledDate <= today && !it.completed }
            StudyReminderScheduler.sendImmediatePreviewNotification(context, pendingToday, dueRevs)
        } else {
            permissionDeniedNote = true
        }
    }

    val monthCells = remember(year, month) { DateUtils.buildMonthGrid(year, month) }
    val today = remember { DateUtils.todayDateString() }

    val dayTasks = snapshot.dailyTasks.filter { it.date == selectedDay }
    val dayRevisions = snapshot.revisions.filter { it.scheduledDate == selectedDay }
    val dayDeadlines = snapshot.goals.filter { it.deadlineDate == selectedDay } +
        snapshot.chapters.filter { it.deadlineDate == selectedDay }.map { it.title }
    val dayTests = snapshot.testResults.filter { it.testDate == selectedDay }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Monthly Calendar Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            if (month == 0) {
                                month = 11; year--
                            } else month--
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous Month")
                        }
                        Text(
                            text = DateUtils.monthYearTitle(year, month),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = {
                            if (month == 11) {
                                month = 0; year++
                            } else month++
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next Month")
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                            Text(
                                text = d,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    monthCells.chunked(7).forEach { weekRow ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            weekRow.forEach { cellDate ->
                                if (cellDate == null) {
                                    Spacer(Modifier.weight(1f).aspectRatio(1f))
                                } else {
                                    val isSelected = cellDate == selectedDay
                                    val isToday = cellDate == today
                                    val hasTasks = snapshot.dailyTasks.any { it.date == cellDate }
                                    val hasDeadline = snapshot.goals.any { it.deadlineDate == cellDate } ||
                                        snapshot.chapters.any { it.deadlineDate == cellDate } ||
                                        snapshot.activePlan?.examDate == cellDate
                                    val hasRev = snapshot.revisions.any { it.scheduledDate == cellDate }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .padding(2.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                when {
                                                    isSelected -> MaterialTheme.colorScheme.primary
                                                    isToday -> MaterialTheme.colorScheme.primaryContainer
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .clickable { selectedDay = cellDate },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = cellDate.takeLast(2).toIntOrNull()?.toString() ?: cellDate,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                            if (hasTasks || hasDeadline || hasRev) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    if (hasTasks) DotIndicator(if (isSelected) Color.White else CyanAccent)
                                                    if (hasRev) DotIndicator(if (isSelected) Color.White else EmeraldSuccess)
                                                    if (hasDeadline) DotIndicator(if (isSelected) Color.White else CoralError)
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
        }

        // Selected Date Agenda
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Agenda for ${DateUtils.formatDisplayDate(selectedDay)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (dayTasks.isEmpty() && dayRevisions.isEmpty() && dayDeadlines.isEmpty() && dayTests.isEmpty()) {
                        Text(
                            text = "No tasks, revisions, or deadlines on this date.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    dayTasks.forEach { t ->
                        Text("• [${t.startTime}-${t.endTime}] ${t.title} (${if (t.completed) "Done" else "Pending"})", style = MaterialTheme.typography.bodySmall)
                    }
                    dayRevisions.forEach { r ->
                        Text("• Revision: ${r.chapterTitle} (${r.subjectName})", style = MaterialTheme.typography.bodySmall, color = EmeraldSuccess)
                    }
                    dayDeadlines.forEach { d ->
                        val label = if (d is com.example.model.GoalItem) d.title else d.toString()
                        Text("• Deadline: $label", style = MaterialTheme.typography.bodySmall, color = CoralError)
                    }
                    dayTests.forEach { test ->
                        Text("• Test Score: ${test.testTitle} (${test.percentage.toInt()}%)", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Notifications & Daily Study Reminder Settings
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Daily Study Notifications", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = String.format("Scheduled at %02d:%02d daily", preferences.reminderHour, preferences.reminderMinute),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = preferences.reminderEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onUpdateReminder(true, preferences.reminderHour, preferences.reminderMinute)
                                        StudyReminderScheduler.scheduleDailyReminder(context, preferences.reminderHour, preferences.reminderMinute)
                                    }
                                } else {
                                    onUpdateReminder(false, preferences.reminderHour, preferences.reminderMinute)
                                    StudyReminderScheduler.cancelDailyReminder(context)
                                }
                            },
                            modifier = Modifier.testTag("reminder_switch")
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(6, 7, 9, 18, 20).forEach { hr ->
                            FilterChip(
                                selected = preferences.reminderHour == hr,
                                onClick = {
                                    onUpdateReminder(preferences.reminderEnabled, hr, 0)
                                    if (preferences.reminderEnabled) {
                                        StudyReminderScheduler.scheduleDailyReminder(context, hr, 0)
                                    }
                                },
                                label = { Text("${hr}:00") }
                            )
                        }
                    }

                    if (permissionDeniedNote) {
                        Text(
                            text = "Notification permission was denied. Enable notifications in Android Settings to receive alerts.",
                            style = MaterialTheme.typography.labelSmall,
                            color = CoralError
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val pendingToday = snapshot.dailyTasks.count { it.date == today && !it.completed }
                                val dueRevs = snapshot.revisions.count { it.scheduledDate <= today && !it.completed }
                                StudyReminderScheduler.sendImmediatePreviewNotification(context, pendingToday, dueRevs)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Send Test Study Reminder Now")
                    }
                }
            }
        }
    }
}

@Composable
private fun DotIndicator(color: Color) {
    Box(
        modifier = Modifier
            .size(5.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
private fun AnalyticsReportTab(snapshot: DashboardSnapshot) {
    val totalTasks = snapshot.dailyTasks.size
    val completedTasks = snapshot.dailyTasks.count { it.completed }
    val targetCompletionRate = if (totalTasks > 0) (completedTasks * 100) / totalTasks else 0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatMetricCard(
                    title = "Syllabus Done",
                    value = "${snapshot.syllabusCompletionPercent}%",
                    subtitle = "${snapshot.chapters.size} total chapters",
                    icon = Icons.Rounded.Percent,
                    accentColor = CyanAccent,
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    title = "Target Rate",
                    value = "$targetCompletionRate%",
                    subtitle = "$completedTasks/$totalTasks tasks",
                    icon = Icons.Rounded.TaskAlt,
                    accentColor = EmeraldSuccess,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatMetricCard(
                    title = "Study Streak",
                    value = "${snapshot.studyStreakDays} Days",
                    subtitle = "Consecutive study days",
                    icon = Icons.Rounded.LocalFireDepartment,
                    accentColor = AmberGold,
                    modifier = Modifier.weight(1f)
                )
                StatMetricCard(
                    title = "Total Study Time",
                    value = DateUtils.formatMinutesAsHoursMinutes(snapshot.totalStudiedMinutes),
                    subtitle = "${snapshot.studyLogs.size} sessions",
                    icon = Icons.Rounded.Schedule,
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Daily Study Hours Chart (Last 7 Days)
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Daily Study Hours (Last 7 Days)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    StudyBarChart(
                        data = snapshot.dailyChart7d,
                        barColor = CyanAccent
                    )
                }
            }
        }

        // Weekly & Monthly Study Hours Charts
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Weekly Study Hours (Last 4 Weeks)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    StudyBarChart(
                        data = snapshot.weeklyChart4w,
                        barColor = EmeraldSuccess
                    )
                }
            }
        }

        if (snapshot.monthlyChart6m.isNotEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Monthly Study Hours", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        StudyBarChart(
                            data = snapshot.monthlyChart6m,
                            barColor = AmberGold
                        )
                    }
                }
            }
        }

        // Subject-wise Progress Bars
        if (snapshot.subjectStats.isNotEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Subject-wise Progress", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        snapshot.subjectStats.forEach { stat ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stat.subject.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${stat.progressPercent}% • ${DateUtils.formatMinutesAsHoursMinutes(stat.studiedMinutes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                MissionLinearProgress(
                                    progress = stat.progressPercent / 100f,
                                    color = Color(stat.subject.colorHex)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Test Performance Trend Chart
        if (snapshot.testResults.isNotEmpty()) {
            item {
                val points = snapshot.testResults.sortedBy { it.testDate }.takeLast(6).map {
                    it.subjectName.take(6) to it.percentage.toFloat()
                }
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Test Performance Trend (%)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        TestTrendLineChart(
                            points = points,
                            lineColor = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
