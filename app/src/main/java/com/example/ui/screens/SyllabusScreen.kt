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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Remove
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Chapter
import com.example.model.ChapterStatus
import com.example.model.GoalCategory
import com.example.model.GoalItem
import com.example.model.PlanDurationType
import com.example.model.PriorityLevel
import com.example.model.Subject
import com.example.ui.components.EmptyMissionState
import com.example.ui.components.MissionLinearProgress
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.SubjectPaletteHex
import com.example.util.DateUtils
import com.example.viewmodel.DashboardSnapshot
import kotlin.math.roundToInt

private val QuickExamPresets = listOf("UPSC", "MPPSC", "SSC", "Railway", "MP Police", "B.Tech")
private val QuickSubjectPresets = listOf(
    "Physics", "Chemistry", "Mathematics", "Biology",
    "History", "Geography", "Polity", "Economics", "Current Affairs"
)

@Composable
fun SyllabusScreen(
    snapshot: DashboardSnapshot,
    initialSubTab: Int = 0,
    onSavePlan: (
        examGoal: String,
        title: String,
        durationType: PlanDurationType,
        durationDays: Long,
        startDate: String,
        examDate: String,
        dailyHours: Double,
        existingPlanId: String?
    ) -> Unit,
    onGenerateAiPlan: (
        examGoal: String,
        title: String,
        durationType: PlanDurationType,
        durationDays: Long,
        startDate: String,
        examDate: String,
        dailyHours: Double,
        syllabusInput: String
    ) -> Unit,
    onSaveSubject: (
        planId: String,
        name: String,
        colorHex: Long,
        targetDays: Long,
        dailyHours: Double,
        deadlineDate: String,
        priority: PriorityLevel,
        existingSubjectId: String?
    ) -> Unit,
    onDeleteSubject: (String) -> Unit,
    onSaveChapter: (
        subjectId: String,
        subjectName: String,
        title: String,
        topicsCount: Long,
        topicsCompleted: Long,
        topicNames: List<String>,
        estimatedDays: Long,
        dailyHours: Double,
        deadlineDate: String,
        revisionDate: String,
        testDate: String,
        status: ChapterStatus,
        existingChapterId: String?,
        existingRevisionStage: Long
    ) -> Unit,
    onUpdateChapterTopics: (Chapter, Long) -> Unit,
    onDeleteChapter: (String) -> Unit,
    onScheduleRevisions: (Chapter) -> Unit,
    onSaveGoal: (
        title: String,
        category: GoalCategory,
        subjectId: String,
        targetDays: Long,
        deadlineDate: String,
        progressPercent: Long,
        existingGoalId: String?
    ) -> Unit,
    onUpdateGoalProgress: (GoalItem, Long) -> Unit,
    onDeleteGoal: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Subjects") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Goals") }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Plan & AI") }
            )
        }

        when (selectedTab) {
            0 -> SubjectsChaptersTab(
                snapshot = snapshot,
                onSaveSubject = onSaveSubject,
                onDeleteSubject = onDeleteSubject,
                onSaveChapter = onSaveChapter,
                onUpdateChapterTopics = onUpdateChapterTopics,
                onDeleteChapter = onDeleteChapter,
                onScheduleRevisions = onScheduleRevisions
            )
            1 -> GoalsDeadlinesTab(
                snapshot = snapshot,
                onSaveGoal = onSaveGoal,
                onUpdateGoalProgress = onUpdateGoalProgress,
                onDeleteGoal = onDeleteGoal
            )
            2 -> StudyPlanCreatorTab(
                snapshot = snapshot,
                onSavePlan = onSavePlan,
                onGenerateAiPlan = onGenerateAiPlan
            )
        }
    }
}

@Composable
private fun StudyPlanCreatorTab(
    snapshot: DashboardSnapshot,
    onSavePlan: (String, String, PlanDurationType, Long, String, String, Double, String?) -> Unit,
    onGenerateAiPlan: (String, String, PlanDurationType, Long, String, String, Double, String) -> Unit
) {
    val active = snapshot.activePlan
    val today = remember { DateUtils.todayDateString() }
    var examGoal by remember(active?.id) { mutableStateOf(active?.examGoal ?: "UPSC") }
    var planTitle by remember(active?.id) { mutableStateOf(active?.title ?: "My 1-Year Study Mission") }
    var durationType by remember(active?.id) {
        mutableStateOf(PlanDurationType.fromRaw(active?.durationType ?: PlanDurationType.ONE_YEAR.name))
    }
    var customDaysText by remember(active?.id) { mutableStateOf((active?.durationDays ?: 365L).toString()) }
    var dailyHoursText by remember(active?.id) { mutableStateOf((active?.dailyStudyHoursTarget ?: 6.0).toString()) }
    var syllabusInput by remember {
        mutableStateOf("Physics, Chemistry, Mathematics, History, Geography, Polity, Economics, Current Affairs")
    }

    val computedDays = when (durationType) {
        PlanDurationType.CUSTOM -> customDaysText.toLongOrNull()?.coerceIn(1L, 3650L) ?: 90L
        else -> durationType.defaultDays
    }
    val computedExamDate = DateUtils.addDays(today, computedDays.toInt())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Create or Update Study Plan",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text("Target Exam", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(QuickExamPresets) { preset ->
                            FilterChip(
                                selected = examGoal.equals(preset, ignoreCase = true),
                                onClick = {
                                    examGoal = preset
                                    planTitle = "$preset ${durationType.label} Mission"
                                },
                                label = { Text(preset) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = examGoal,
                        onValueChange = { examGoal = it },
                        label = { Text("Main Goal / Exam Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = planTitle,
                        onValueChange = { planTitle = it },
                        label = { Text("Mission Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Plan Duration", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(PlanDurationType.entries) { type ->
                            FilterChip(
                                selected = durationType == type,
                                onClick = {
                                    durationType = type
                                    if (type != PlanDurationType.CUSTOM) {
                                        customDaysText = type.defaultDays.toString()
                                    }
                                },
                                label = { Text(type.label) }
                            )
                        }
                    }
                    if (durationType == PlanDurationType.CUSTOM) {
                        OutlinedTextField(
                            value = customDaysText,
                            onValueChange = { customDaysText = it.filter { c -> c.isDigit() } },
                            label = { Text("Custom Duration (Days)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = dailyHoursText,
                        onValueChange = { dailyHoursText = it },
                        label = { Text("Daily Study Hours Available") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Target Exam Date: ${DateUtils.formatDisplayDate(computedExamDate)} ($computedDays days)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Button(
                        onClick = {
                            val hrs = dailyHoursText.toDoubleOrNull()?.coerceIn(0.5, 24.0) ?: 6.0
                            onSavePlan(
                                examGoal.ifBlank { "Target Exam" },
                                planTitle.ifBlank { "$examGoal Mission" },
                                durationType,
                                computedDays,
                                today,
                                computedExamDate,
                                hrs,
                                active?.id
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_study_plan_button")
                    ) {
                        Text(if (active == null) "Save Manual Study Plan" else "Update Current Study Plan")
                    }
                }
            }
        }

        // AI Automatic Target Generator Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "AI Automatic Target Generator",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Enter your syllabus or subjects below. Gemini AI will divide the syllabus, allocate hours per subject, set chapter deadlines, and generate Daily, Weekly, Monthly, Yearly, Revision & Mock Test targets.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = syllabusInput,
                        onValueChange = { syllabusInput = it },
                        label = { Text("Syllabus & Subjects") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val hrs = dailyHoursText.toDoubleOrNull()?.coerceIn(0.5, 24.0) ?: 6.0
                            onGenerateAiPlan(
                                examGoal.ifBlank { "Competitive Exam" },
                                planTitle.ifBlank { "$examGoal AI Mission" },
                                durationType,
                                computedDays,
                                today,
                                computedExamDate,
                                hrs,
                                syllabusInput.ifBlank { examGoal }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("generate_ai_roadmap_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Generate Complete AI Roadmap")
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectsChaptersTab(
    snapshot: DashboardSnapshot,
    onSaveSubject: (String, String, Long, Long, Double, String, PriorityLevel, String?) -> Unit,
    onDeleteSubject: (String) -> Unit,
    onSaveChapter: (String, String, String, Long, Long, List<String>, Long, Double, String, String, String, ChapterStatus, String?, Long) -> Unit,
    onUpdateChapterTopics: (Chapter, Long) -> Unit,
    onDeleteChapter: (String) -> Unit,
    onScheduleRevisions: (Chapter) -> Unit
) {
    var showSubjectDialog by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<Subject?>(null) }
    var addChapterForSubject by remember { mutableStateOf<Subject?>(null) }
    var editingChapter by remember { mutableStateOf<Chapter?>(null) }
    var expandedSubjectId by remember { mutableStateOf<String?>(null) }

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
                        text = "Subjects & Chapters (${snapshot.subjects.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Add unlimited subjects, chapters, topics, revision & test dates.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showSubjectDialog = true },
                    modifier = Modifier.testTag("add_subject_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Subject")
                }
            }
        }

        if (snapshot.subjects.isEmpty()) {
            item {
                EmptyMissionState(
                    title = "No Subjects Added Yet",
                    description = "Add Physics, Chemistry, Maths, History, Polity, Current Affairs or any custom subjects.",
                    actionLabel = "Add First Subject",
                    onAction = { showSubjectDialog = true }
                )
            }
        } else {
            items(snapshot.subjects, key = { it.id }) { subject ->
                val subChapters = snapshot.chapters.filter { it.subjectId == subject.id }
                val isExpanded = expandedSubjectId == subject.id || snapshot.subjects.size <= 3
                val accent = Color(subject.colorHex)

                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    expandedSubjectId = if (expandedSubjectId == subject.id) null else subject.id
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = subject.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${subChapters.size} chapters • ${subject.targetDays}d • ${subject.dailyHoursAllocated}h/day • ${PriorityLevel.fromRaw(subject.priority).label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { editingSubject = subject }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit Subject", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteSubject(subject.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete Subject", modifier = Modifier.size(18.dp))
                            }
                            Icon(
                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = "Expand"
                            )
                        }

                        if (isExpanded) {
                            subChapters.forEach { chapter ->
                                ChapterItemCard(
                                    chapter = chapter,
                                    onDecrementTopic = {
                                        onUpdateChapterTopics(chapter, (chapter.topicsCompleted - 1).coerceAtLeast(0L))
                                    },
                                    onIncrementTopic = {
                                        onUpdateChapterTopics(chapter, (chapter.topicsCompleted + 1).coerceAtMost(chapter.topicsCount))
                                    },
                                    onScheduleRevisions = { onScheduleRevisions(chapter) },
                                    onEdit = { editingChapter = chapter },
                                    onDelete = { onDeleteChapter(chapter.id) }
                                )
                            }
                            FilledTonalButton(
                                onClick = { addChapterForSubject = subject },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("add_chapter_${subject.id}")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Chapter to ${subject.name}")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSubjectDialog || editingSubject != null) {
        SubjectEditorDialog(
            planId = snapshot.activePlan?.id ?: "default_plan",
            existingSubject = editingSubject,
            nextColorIndex = snapshot.subjects.size,
            onDismiss = {
                showSubjectDialog = false
                editingSubject = null
            },
            onSave = { planId, name, color, days, hrs, deadline, priority ->
                onSaveSubject(planId, name, color, days, hrs, deadline, priority, editingSubject?.id)
                showSubjectDialog = false
                editingSubject = null
            }
        )
    }

    if (addChapterForSubject != null || editingChapter != null) {
        val targetSubId = editingChapter?.subjectId ?: addChapterForSubject!!.id
        val targetSubName = editingChapter?.subjectName ?: addChapterForSubject!!.name
        ChapterEditorDialog(
            subjectId = targetSubId,
            subjectName = targetSubName,
            existingChapter = editingChapter,
            onDismiss = {
                addChapterForSubject = null
                editingChapter = null
            },
            onSave = { title, topicsCount, topicsDone, topicNames, estDays, hrs, deadline, revDate, testDate, status ->
                onSaveChapter(
                    targetSubId,
                    targetSubName,
                    title,
                    topicsCount,
                    topicsDone,
                    topicNames,
                    estDays,
                    hrs,
                    deadline,
                    revDate,
                    testDate,
                    status,
                    editingChapter?.id,
                    editingChapter?.revisionStage ?: 0L
                )
                addChapterForSubject = null
                editingChapter = null
            }
        )
    }
}

@Composable
private fun ChapterItemCard(
    chapter: Chapter,
    onDecrementTopic: () -> Unit,
    onIncrementTopic: () -> Unit,
    onScheduleRevisions: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = chapter.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${chapter.estimatedDays}d • ${chapter.dailyHours}h/day • Due ${DateUtils.formatShortDate(chapter.deadlineDate)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit Chapter", modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete Chapter", modifier = Modifier.size(16.dp))
                }
            }

            if (chapter.topicNames.isNotEmpty()) {
                Text(
                    text = "Topics: ${chapter.topicNames.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Topics: ${chapter.topicsCompleted}/${chapter.topicsCount}",
                    style = MaterialTheme.typography.labelMedium
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDecrementTopic, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease completed topics")
                    }
                    IconButton(onClick = onIncrementTopic, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase completed topics")
                    }
                }
            }

            val pct = if (chapter.topicsCount > 0) chapter.topicsCompleted.toFloat() / chapter.topicsCount else 0f
            MissionLinearProgress(progress = pct, color = EmeraldSuccess)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val revText = if (chapter.revisionDate.isNotBlank()) "Rev: ${DateUtils.formatShortDate(chapter.revisionDate)}" else ""
                val testText = if (chapter.testDate.isNotBlank()) "Test: ${DateUtils.formatShortDate(chapter.testDate)}" else ""
                Text(
                    text = listOf(revText, testText).filter { it.isNotBlank() }.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onScheduleRevisions,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Rounded.EventRepeat, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("4-Stage Revisions", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun GoalsDeadlinesTab(
    snapshot: DashboardSnapshot,
    onSaveGoal: (String, GoalCategory, String, Long, String, Long, String?) -> Unit,
    onUpdateGoalProgress: (GoalItem, Long) -> Unit,
    onDeleteGoal: (String) -> Unit
) {
    var showGoalDialog by remember { mutableStateOf(false) }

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
                        text = "Goals & Deadlines",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Track subject deadlines (30d Physics, 60d Chemistry, 6M Syllabus).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showGoalDialog = true },
                    modifier = Modifier.testTag("add_goal_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Goal")
                }
            }
        }

        if (snapshot.goals.isEmpty()) {
            item {
                EmptyMissionState(
                    title = "No Goals & Deadlines Yet",
                    description = "Set concrete milestones like 'Complete Physics in 30 days' or 'Finish Syllabus in 6 Months'.",
                    actionLabel = "Add First Goal",
                    onAction = { showGoalDialog = true }
                )
            }
        } else {
            items(snapshot.goals, key = { it.id }) { goal ->
                var sliderVal by remember(goal.id, goal.progressPercent) {
                    mutableStateOf(goal.progressPercent.toFloat())
                }
                val daysLeft = DateUtils.daysRemainingFromToday(goal.deadlineDate)
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                Icon(Icons.Rounded.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text(goal.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${GoalCategory.fromRaw(goal.category).label} • Due ${DateUtils.formatShortDate(goal.deadlineDate)} ($daysLeft days left)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteGoal(goal.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete Goal")
                            }
                        }

                        MissionLinearProgress(
                            progress = sliderVal / 100f,
                            color = if (sliderVal >= 100f) EmeraldSuccess else MaterialTheme.colorScheme.primary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Slider(
                                value = sliderVal,
                                onValueChange = { sliderVal = it },
                                onValueChangeFinished = {
                                    onUpdateGoalProgress(goal, sliderVal.roundToInt().toLong())
                                },
                                valueRange = 0f..100f,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${sliderVal.roundToInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showGoalDialog) {
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(GoalCategory.SUBJECT) }
        var daysText by remember { mutableStateOf("30") }

        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            title = { Text("New Goal & Deadline") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Goal Title") },
                        placeholder = { Text("e.g. Complete Physics in 30 days") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = daysText,
                        onValueChange = { daysText = it.filter { c -> c.isDigit() } },
                        label = { Text("Target Days") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Category", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(GoalCategory.entries) { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.label) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val days = daysText.toLongOrNull()?.coerceIn(1L, 3650L) ?: 30L
                        val deadline = DateUtils.addDays(DateUtils.todayDateString(), days.toInt())
                        onSaveGoal(title.ifBlank { "Study Milestone" }, category, "", days, deadline, 0L, null)
                        showGoalDialog = false
                    },
                    enabled = title.isNotBlank()
                ) {
                    Text("Save Goal")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showGoalDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SubjectEditorDialog(
    planId: String,
    existingSubject: Subject?,
    nextColorIndex: Int,
    onDismiss: () -> Unit,
    onSave: (String, String, Long, Long, Double, String, PriorityLevel) -> Unit
) {
    var name by remember { mutableStateOf(existingSubject?.name ?: "") }
    var daysText by remember { mutableStateOf((existingSubject?.targetDays ?: 30L).toString()) }
    var hoursText by remember { mutableStateOf((existingSubject?.dailyHoursAllocated ?: 2.0).toString()) }
    var priority by remember { mutableStateOf(PriorityLevel.fromRaw(existingSubject?.priority ?: PriorityLevel.MEDIUM.name)) }
    val colorHex = existingSubject?.colorHex ?: SubjectPaletteHex[nextColorIndex % SubjectPaletteHex.size]

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingSubject == null) "Add Subject" else "Edit Subject") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (existingSubject == null) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(QuickSubjectPresets) { preset ->
                            FilterChip(
                                selected = name.equals(preset, ignoreCase = true),
                                onClick = { name = preset },
                                label = { Text(preset) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Subject Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = daysText,
                    onValueChange = { daysText = it.filter { c -> c.isDigit() } },
                    label = { Text("Target Completion Days") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = hoursText,
                    onValueChange = { hoursText = it },
                    label = { Text("Daily Hours Allocated") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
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
                    val days = daysText.toLongOrNull()?.coerceIn(1L, 3650L) ?: 30L
                    val hrs = hoursText.toDoubleOrNull()?.coerceIn(0.25, 24.0) ?: 2.0
                    val deadline = DateUtils.addDays(DateUtils.todayDateString(), days.toInt())
                    onSave(planId, name.trim(), colorHex, days, hrs, deadline, priority)
                },
                enabled = name.isNotBlank()
            ) {
                Text("Save Subject")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ChapterEditorDialog(
    subjectId: String,
    subjectName: String,
    existingChapter: Chapter?,
    onDismiss: () -> Unit,
    onSave: (String, Long, Long, List<String>, Long, Double, String, String, String, ChapterStatus) -> Unit
) {
    val today = remember { DateUtils.todayDateString() }
    var title by remember { mutableStateOf(existingChapter?.title ?: "") }
    var topicsCountText by remember { mutableStateOf((existingChapter?.topicsCount ?: 5L).toString()) }
    var topicNamesText by remember { mutableStateOf(existingChapter?.topicNames?.joinToString(", ") ?: "") }
    var daysText by remember { mutableStateOf((existingChapter?.estimatedDays ?: 7L).toString()) }
    var dailyHoursText by remember { mutableStateOf((existingChapter?.dailyHours ?: 1.5).toString()) }
    var revDateText by remember { mutableStateOf(existingChapter?.revisionDate?.ifBlank { DateUtils.addDays(today, 8) } ?: DateUtils.addDays(today, 8)) }
    var testDateText by remember { mutableStateOf(existingChapter?.testDate?.ifBlank { DateUtils.addDays(today, 10) } ?: DateUtils.addDays(today, 10)) }
    var status by remember { mutableStateOf(ChapterStatus.fromRaw(existingChapter?.status ?: ChapterStatus.PENDING.name)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${if (existingChapter == null) "Add" else "Edit"} Chapter ($subjectName)") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Chapter Title") },
                    placeholder = { Text("e.g. Chapter 1: Mechanics") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = daysText,
                        onValueChange = { daysText = it.filter { c -> c.isDigit() } },
                        label = { Text("Days") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dailyHoursText,
                        onValueChange = { dailyHoursText = it },
                        label = { Text("Hrs/Day") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = topicsCountText,
                        onValueChange = { topicsCountText = it.filter { c -> c.isDigit() } },
                        label = { Text("Topics") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = topicNamesText,
                    onValueChange = { topicNamesText = it },
                    label = { Text("Topic Names (comma separated)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = revDateText,
                        onValueChange = { revDateText = it },
                        label = { Text("Revision Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = testDateText,
                        onValueChange = { testDateText = it },
                        label = { Text("Test Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Status", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ChapterStatus.entries) { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val estDays = daysText.toLongOrNull()?.coerceIn(1L, 1000L) ?: 7L
                    val tCount = topicsCountText.toLongOrNull()?.coerceIn(1L, 500L) ?: 5L
                    val hrs = dailyHoursText.toDoubleOrNull()?.coerceIn(0.25, 24.0) ?: 1.5
                    val topicsList = topicNamesText.split(",").map { it.trim() }.filter { it.isNotBlank() }
                    val deadline = DateUtils.addDays(today, estDays.toInt())
                    val done = (existingChapter?.topicsCompleted ?: 0L).coerceIn(0L, tCount)
                    onSave(
                        title.trim(),
                        tCount,
                        done,
                        topicsList,
                        estDays,
                        hrs,
                        deadline,
                        revDateText.trim(),
                        testDateText.trim(),
                        status
                    )
                },
                enabled = title.isNotBlank() && subjectId.isNotBlank()
            ) {
                Text("Save Chapter")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
