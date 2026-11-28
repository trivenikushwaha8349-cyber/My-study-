package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DailyTask
import com.example.model.PlanDurationType
import com.example.ui.components.EmptyMissionState
import com.example.ui.components.MissionLinearProgress
import com.example.ui.components.StatMetricCard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.util.DateUtils
import com.example.util.ThemeMode
import com.example.viewmodel.DashboardSnapshot

@Composable
fun DashboardScreen(
    snapshot: DashboardSnapshot,
    userEmail: String?,
    themeMode: ThemeMode,
    onChangeThemeMode: (ThemeMode) -> Unit,
    onToggleTask: (DailyTask) -> Unit,
    onOpenAiPlanWizard: () -> Unit,
    onOpenPlannerTab: () -> Unit,
    onOpenTimerTab: () -> Unit,
    onRecoverMissedTargets: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSettingsDialog by remember { mutableStateOf(false) }

    val plan = snapshot.activePlan
    val examGoalText = plan?.examGoal?.ifBlank { "Set Your Target Exam" } ?: "Set Your Target Exam"
    val examDateText = plan?.examDate?.let { DateUtils.formatDisplayDate(it) } ?: "Not set"
    val durationLabel = plan?.let {
        "${PlanDurationType.fromRaw(it.durationType).label} (${it.durationDays}d)"
    } ?: "Create Plan"
    val dailyTargetHrs = plan?.dailyStudyHoursTarget ?: 0.0
    val todayProgressFraction = if (snapshot.todayTasks.isNotEmpty()) {
        snapshot.todayCompletedCount.toFloat() / snapshot.todayTasks.size.toFloat()
    } else 0f

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Top Mission Hero Card
        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_study_mission),
                        contentDescription = "Study Mission Banner",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0x990F172A),
                                        Color(0xEE0F172A)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "MY STUDY MISSION",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF22D3EE)
                                )
                                Text(
                                    text = examGoalText,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = Color(0x33F59E0B),
                                    shape = RoundedCornerShape(50.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.LocalFireDepartment,
                                            contentDescription = "Study streak",
                                            tint = Color(0xFFFBBF24),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "${snapshot.studyStreakDays}d streak",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color(0xFFFBBF24)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { showSettingsDialog = true },
                                    modifier = Modifier.testTag("dashboard_settings_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.Settings,
                                        contentDescription = "Settings and Theme",
                                        tint = Color.White
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            HeroMetaChip("Exam Date", examDateText)
                            HeroMetaChip("Duration", durationLabel)
                            HeroMetaChip("Days Left", "${snapshot.daysRemaining} days")
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Overall Syllabus Completion",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFE2E8F0)
                                )
                                Text(
                                    text = "${snapshot.syllabusCompletionPercent}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFF22D3EE),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            MissionLinearProgress(
                                progress = snapshot.syllabusCompletionPercent / 100f,
                                color = Color(0xFF22D3EE),
                                trackColor = Color(0x33FFFFFF)
                            )
                        }
                    }
                }
            }
        }

        // 2. Quick Actions Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenAiPlanWizard,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("dashboard_ai_plan_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("AI Plan", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onOpenTimerTab,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("dashboard_timer_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Study Timer", maxLines = 1)
                }
            }
        }

        // 3. Missed Target Recovery Alert Banner (if missed tasks exist)
        if (snapshot.missedTasks.isNotEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = "Missed Targets",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${snapshot.missedTasks.size} Missed Target(s) Detected",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "Let AI rebalance missed tasks into upcoming days without breaking your mission.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Button(
                            onClick = onRecoverMissedTargets,
                            modifier = Modifier.testTag("dashboard_recover_button")
                        ) {
                            Text("Recover")
                        }
                    }
                }
            }
        }

        // 4. Core KPI Grid (2x2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatMetricCard(
                        title = "Daily Study Target",
                        value = if (dailyTargetHrs > 0) "${dailyTargetHrs} hrs" else "Not set",
                        subtitle = "Today: ${DateUtils.formatMinutesAsHoursMinutes(snapshot.todayStudiedMinutes)}",
                        icon = Icons.Rounded.Schedule,
                        accentColor = CyanAccent,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        title = "Total Studied",
                        value = DateUtils.formatMinutesAsHoursMinutes(snapshot.totalStudiedMinutes),
                        subtitle = "${snapshot.studyLogs.size} focus sessions",
                        icon = Icons.Rounded.TrendingUp,
                        accentColor = EmeraldSuccess,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatMetricCard(
                        title = "Today's Progress",
                        value = "${snapshot.todayCompletedCount}/${snapshot.todayTasks.size}",
                        subtitle = "${(todayProgressFraction * 100).toInt()}% completed today",
                        icon = Icons.Rounded.Event,
                        accentColor = AmberGold,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        title = "Targets Completed",
                        value = "${snapshot.totalCompletedTargets}",
                        subtitle = "${snapshot.subjects.size} subjects • ${snapshot.chapters.size} chapters",
                        icon = Icons.Rounded.Flag,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 5. Today's Target & Progress List
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Today's Study Targets (${DateUtils.formatShortDate(DateUtils.todayDateString())})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onOpenPlannerTab) {
                    Text("Full Timetable")
                }
            }
        }

        if (snapshot.todayTasks.isEmpty()) {
            item {
                EmptyMissionState(
                    title = if (plan == null) "Start Your Study Mission" else "No Tasks Scheduled Today",
                    description = if (plan == null) {
                        "Create your 6-month, 1-year, or 2-year study plan manually or let AI generate your complete timetable."
                    } else {
                        "Open the Daily Planner to add time slots like 06:00–08:00 Physics or generate targets with AI."
                    },
                    actionLabel = if (plan == null) "Create AI Study Plan" else "Open Daily Planner",
                    onAction = if (plan == null) onOpenAiPlanWizard else onOpenPlannerTab
                )
            }
        } else {
            items(snapshot.todayTasks, key = { it.id }) { task ->
                DashboardTaskRow(
                    task = task,
                    onToggle = { onToggleTask(task) }
                )
            }
        }

        // 6. Weekly / Monthly / Yearly Roadmap Milestones (if present)
        if (plan != null && (plan.weeklyTargets.isNotEmpty() || plan.monthlyTargets.isNotEmpty() || plan.yearlyTargets.isNotEmpty())) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Roadmap Targets (Weekly / Monthly / Yearly)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (plan.aiRoadmapSummary.isNotBlank()) {
                            Text(
                                text = plan.aiRoadmapSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (plan.weeklyTargets.isNotEmpty()) {
                            Text("Weekly Targets", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            plan.weeklyTargets.take(3).forEach { target ->
                                Text("• $target", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        if (plan.monthlyTargets.isNotEmpty()) {
                            Text("Monthly Targets", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                            plan.monthlyTargets.take(3).forEach { target ->
                                Text("• $target", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        if (plan.yearlyTargets.isNotEmpty()) {
                            Text("Yearly Milestones", style = MaterialTheme.typography.labelLarge, color = EmeraldSuccess)
                            plan.yearlyTargets.take(2).forEach { target ->
                                Text("• $target", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            icon = { Icon(Icons.Rounded.DarkMode, contentDescription = null) },
            title = { Text("Appearance & Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "Signed in as: ${userEmail ?: "Google Student"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("App Theme Mode", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onChangeThemeMode(mode) },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            showSettingsDialog = false
                            onSignOut()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Sign Out")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text("Done")
                }
            }
        )
    }
}

@Composable
private fun HeroMetaChip(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF94A3B8)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun DashboardTaskRow(
    task: DailyTask,
    onToggle: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .testTag("dashboard_task_${task.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(
                onClick = onToggle,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("complete_task_btn_${task.id}")
            ) {
                Icon(
                    imageVector = if (task.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (task.completed) "Completed" else "Mark Complete",
                    tint = if (task.completed) EmeraldSuccess else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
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
                    text = "${task.startTime} – ${task.endTime} • ${task.subjectName} • ${task.plannedMinutes}m",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = task.taskType,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}
