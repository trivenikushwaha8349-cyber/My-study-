package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiGeneratedRoadmap
import com.example.data.AiPlannerRepository
import com.example.data.AiRecoveryPlan
import com.example.data.StudyRepository
import com.example.model.AiActionState
import com.example.model.Chapter
import com.example.model.ChapterStatus
import com.example.model.DailyTask
import com.example.model.GoalCategory
import com.example.model.GoalItem
import com.example.model.PlanDurationType
import com.example.model.PriorityLevel
import com.example.model.RevisionItem
import com.example.model.RevisionStage
import com.example.model.StudyLog
import com.example.model.StudyPlan
import com.example.model.Subject
import com.example.model.TaskType
import com.example.model.TestResult
import com.example.model.UiState
import com.example.util.DateUtils
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TimerState(
    val running: Boolean = false,
    val paused: Boolean = false,
    val elapsedSeconds: Long = 0L,
    val subjectId: String = "",
    val subjectName: String = "General Study"
)

data class SubjectProgressStat(
    val subject: Subject,
    val totalChapters: Int,
    val completedChapters: Int,
    val progressPercent: Int,
    val studiedMinutes: Long
)

data class SubjectTestSummary(
    val subjectName: String,
    val testsCount: Int,
    val averagePercent: Double,
    val latestPercent: Double,
    val improvementDelta: Double
)

data class DashboardSnapshot(
    val activePlan: StudyPlan?,
    val subjects: List<Subject>,
    val chapters: List<Chapter>,
    val dailyTasks: List<DailyTask>,
    val studyLogs: List<StudyLog>,
    val goals: List<GoalItem>,
    val revisions: List<RevisionItem>,
    val testResults: List<TestResult>,
    val daysRemaining: Long,
    val totalStudiedMinutes: Long,
    val todayStudiedMinutes: Long,
    val syllabusCompletionPercent: Int,
    val todayTasks: List<DailyTask>,
    val todayCompletedCount: Int,
    val totalCompletedTargets: Int,
    val missedTasks: List<DailyTask>,
    val studyStreakDays: Int,
    val dailyChart7d: List<Pair<String, Float>>,
    val weeklyChart4w: List<Pair<String, Float>>,
    val monthlyChart6m: List<Pair<String, Float>>,
    val subjectStats: List<SubjectProgressStat>,
    val subjectTestSummaries: List<SubjectTestSummary>,
    val weakestSubject: String?,
    val mostImprovedSubject: String?,
    val overallTestAvgPercent: Double
)

class StudyViewModel(
    private val repository: StudyRepository,
    private val aiRepository: AiPlannerRepository,
    val currentUserId: String
) : ViewModel() {

    private companion object {
        const val TAG = "StudyViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }

    private fun <T> Flow<T>.toUiStateFlow(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val plansState = repository.observePlans(currentUserId).toUiStateFlow("study plans")
    val subjectsState = repository.observeSubjects(currentUserId).toUiStateFlow("subjects")
    val chaptersState = repository.observeChapters(currentUserId).toUiStateFlow("chapters")
    val tasksState = repository.observeDailyTasks(currentUserId).toUiStateFlow("daily tasks")
    val logsState = repository.observeStudyLogs(currentUserId).toUiStateFlow("study logs")
    val goalsState = repository.observeGoals(currentUserId).toUiStateFlow("goals")
    val revisionsState = repository.observeRevisions(currentUserId).toUiStateFlow("revisions")
    val testsState = repository.observeTestResults(currentUserId).toUiStateFlow("test results")

    private val _selectedDate = MutableStateFlow(DateUtils.todayDateString())
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val _timerState = MutableStateFlow(TimerState())
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    private val _aiActionState = MutableStateFlow<AiActionState>(AiActionState.Idle)
    val aiActionState: StateFlow<AiActionState> = _aiActionState.asStateFlow()

    private val _pendingRoadmapPreview = MutableStateFlow<PendingRoadmapDraft?>(null)
    val pendingRoadmapPreview: StateFlow<PendingRoadmapDraft?> = _pendingRoadmapPreview.asStateFlow()

    private val _pendingRecoveryPreview = MutableStateFlow<AiRecoveryPlan?>(null)
    val pendingRecoveryPreview: StateFlow<AiRecoveryPlan?> = _pendingRecoveryPreview.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var timerJob: Job? = null

    val dashboardState: StateFlow<UiState<DashboardSnapshot>> = combine(
        plansState,
        subjectsState,
        chaptersState,
        tasksState,
        logsState,
        goalsState,
        revisionsState,
        testsState
    ) { states ->
        @Suppress("UNCHECKED_CAST")
        val pState = states[0] as UiState<List<StudyPlan>>
        @Suppress("UNCHECKED_CAST")
        val sState = states[1] as UiState<List<Subject>>
        @Suppress("UNCHECKED_CAST")
        val cState = states[2] as UiState<List<Chapter>>
        @Suppress("UNCHECKED_CAST")
        val tState = states[3] as UiState<List<DailyTask>>
        @Suppress("UNCHECKED_CAST")
        val lState = states[4] as UiState<List<StudyLog>>
        @Suppress("UNCHECKED_CAST")
        val gState = states[5] as UiState<List<GoalItem>>
        @Suppress("UNCHECKED_CAST")
        val rState = states[6] as UiState<List<RevisionItem>>
        @Suppress("UNCHECKED_CAST")
        val trState = states[7] as UiState<List<TestResult>>

        val firstError = listOf(pState, sState, cState, tState, lState, gState, rState, trState)
            .filterIsInstance<UiState.Error>()
            .firstOrNull()
        if (firstError != null) {
            return@combine firstError
        }

        if (listOf(pState, sState, cState, tState, lState, gState, rState, trState)
                .any { it is UiState.Loading }
        ) {
            return@combine UiState.Loading
        }

        val plans = (pState as UiState.Success).data
        val subjects = (sState as UiState.Success).data
        val chapters = (cState as UiState.Success).data
        val tasks = (tState as UiState.Success).data
        val logs = (lState as UiState.Success).data
        val goals = (gState as UiState.Success).data
        val revisions = (rState as UiState.Success).data
        val tests = (trState as UiState.Success).data

        UiState.Success(
            computeSnapshot(plans, subjects, chapters, tasks, logs, goals, revisions, tests)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
    )

    private fun computeSnapshot(
        plans: List<StudyPlan>,
        subjects: List<Subject>,
        chapters: List<Chapter>,
        tasks: List<DailyTask>,
        logs: List<StudyLog>,
        goals: List<GoalItem>,
        revisions: List<RevisionItem>,
        tests: List<TestResult>
    ): DashboardSnapshot {
        val today = DateUtils.todayDateString()
        val activePlan = plans.firstOrNull { it.active } ?: plans.firstOrNull()
        val daysRemaining = activePlan?.examDate?.let { DateUtils.daysRemainingFromToday(it) } ?: 0L

        val totalStudiedMins = logs.sumOf { it.durationMinutes }
        val todayStudiedMins = logs.filter { it.date == today }.sumOf { it.durationMinutes }

        val totalTopics = chapters.sumOf { it.topicsCount }
        val doneTopics = chapters.sumOf { ch ->
            if (ch.status == ChapterStatus.COMPLETED.name) ch.topicsCount else ch.topicsCompleted
        }
        val syllabusPct = if (totalTopics > 0) {
            ((doneTopics.toDouble() / totalTopics.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        } else 0

        val todayTasks = tasks.filter { it.date == today }.sortedBy { it.startTime }
        val todayCompleted = todayTasks.count { it.completed }
        val totalCompletedTargets = tasks.count { it.completed } + goals.count { it.completed }
        val missedTasks = tasks.filter { it.date < today && !it.completed }

        // Study streak calculation
        val activeDates = (logs.map { it.date } + tasks.filter { it.completed }.map { it.date }).toSet()
        var streak = 0
        var checkDate = if (activeDates.contains(today)) today else DateUtils.addDays(today, -1)
        while (activeDates.contains(checkDate)) {
            streak++
            checkDate = DateUtils.addDays(checkDate, -1)
        }

        // 7-day chart
        val dailyChart = DateUtils.lastNDays(7).map { date ->
            val mins = logs.filter { it.date == date }.sumOf { it.durationMinutes }
            DateUtils.formatDayOfWeek(date) to (mins / 60f)
        }

        // 4-week chart
        val weeklyChart = (3 downTo 0).map { weekOffset ->
            val end = DateUtils.addDays(today, -(weekOffset * 7))
            val start = DateUtils.addDays(end, -6)
            val mins = logs.filter { it.date in start..end }.sumOf { it.durationMinutes }
            val label = if (weekOffset == 0) "This Wk" else "W-${weekOffset}"
            label to (mins / 60f)
        }

        // 6-month chart (group by YYYY-MM)
        val logsByMonth = logs.groupBy { it.date.take(7) }
        val monthlyChart = logsByMonth.entries
            .sortedBy { it.key }
            .takeLast(6)
            .map { (ym, monthLogs) ->
                ym.takeLast(2) + "/" + ym.take(4).takeLast(2) to (monthLogs.sumOf { it.durationMinutes } / 60f)
            }

        // Subject progress stats
        val subjectStats = subjects.map { sub ->
            val subChaps = chapters.filter { it.subjectId == sub.id }
            val tCount = subChaps.sumOf { it.topicsCount }
            val tDone = subChaps.sumOf { ch ->
                if (ch.status == ChapterStatus.COMPLETED.name) ch.topicsCount else ch.topicsCompleted
            }
            val pct = if (tCount > 0) ((tDone.toDouble() / tCount) * 100.0).toInt().coerceIn(0, 100) else 0
            val mins = logs.filter { it.subjectId == sub.id || it.subjectName.equals(sub.name, ignoreCase = true) }
                .sumOf { it.durationMinutes }
            SubjectProgressStat(
                subject = sub,
                totalChapters = subChaps.size,
                completedChapters = subChaps.count { it.status == ChapterStatus.COMPLETED.name },
                progressPercent = pct,
                studiedMinutes = mins
            )
        }

        // Test summaries per subject
        val subjectTestSummaries = tests.groupBy { it.subjectName }.map { (subName, subTests) ->
            val chronological = subTests.sortedBy { it.testDate }
            val avg = chronological.map { it.percentage }.average()
            val latest = chronological.last().percentage
            val delta = if (chronological.size >= 2) {
                latest - chronological[chronological.size - 2].percentage
            } else 0.0
            SubjectTestSummary(
                subjectName = subName,
                testsCount = chronological.size,
                averagePercent = avg,
                latestPercent = latest,
                improvementDelta = delta
            )
        }.sortedBy { it.averagePercent }

        val weakest = subjectTestSummaries.firstOrNull()?.subjectName
        val mostImproved = subjectTestSummaries.filter { it.testsCount >= 2 }
            .maxByOrNull { it.improvementDelta }?.subjectName
        val overallAvg = if (tests.isNotEmpty()) tests.map { it.percentage }.average() else 0.0

        return DashboardSnapshot(
            activePlan = activePlan,
            subjects = subjects,
            chapters = chapters,
            dailyTasks = tasks,
            studyLogs = logs,
            goals = goals,
            revisions = revisions,
            testResults = tests,
            daysRemaining = daysRemaining,
            totalStudiedMinutes = totalStudiedMins,
            todayStudiedMinutes = todayStudiedMins,
            syllabusCompletionPercent = syllabusPct,
            todayTasks = todayTasks,
            todayCompletedCount = todayCompleted,
            totalCompletedTargets = totalCompletedTargets,
            missedTasks = missedTasks,
            studyStreakDays = streak,
            dailyChart7d = dailyChart,
            weeklyChart4w = weeklyChart,
            monthlyChart6m = monthlyChart,
            subjectStats = subjectStats,
            subjectTestSummaries = subjectTestSummaries,
            weakestSubject = weakest,
            mostImprovedSubject = mostImproved,
            overallTestAvgPercent = overallAvg
        )
    }

    // --- UI ACTIONS ---

    fun selectDate(date: String) {
        _selectedDate.value = date
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun clearAiActionState() {
        _aiActionState.value = AiActionState.Idle
    }

    fun dismissRoadmapPreview() {
        _pendingRoadmapPreview.value = null
    }

    fun dismissRecoveryPreview() {
        _pendingRecoveryPreview.value = null
    }

    private fun handleResult(result: Result<*>, successMessage: String) {
        result.onSuccess {
            _snackbarMessage.value = successMessage
        }.onFailure { err ->
            _snackbarMessage.value = err.localizedMessage ?: "Operation failed."
        }
    }

    // --- STUDY PLAN CRUD ---

    fun saveStudyPlan(
        examGoal: String,
        title: String,
        durationType: PlanDurationType,
        durationDays: Long,
        startDate: String,
        examDate: String,
        dailyHours: Double,
        existingPlanId: String? = null
    ) {
        viewModelScope.launch {
            val res = repository.saveStudyPlan(
                examGoal = examGoal,
                title = title,
                durationType = durationType,
                durationDays = durationDays,
                startDate = startDate,
                examDate = examDate,
                dailyHours = dailyHours,
                existingPlanId = existingPlanId
            )
            handleResult(res, "Study plan saved!")
        }
    }

    // --- SUBJECTS & CHAPTERS CRUD ---

    fun saveSubject(
        planId: String,
        name: String,
        colorHex: Long,
        targetDays: Long,
        dailyHoursAllocated: Double,
        deadlineDate: String,
        priority: PriorityLevel,
        existingSubjectId: String? = null
    ) {
        viewModelScope.launch {
            val res = repository.saveSubject(
                planId = planId,
                name = name,
                colorHex = colorHex,
                targetDays = targetDays,
                dailyHoursAllocated = dailyHoursAllocated,
                deadlineDate = deadlineDate,
                priority = priority,
                existingSubjectId = existingSubjectId
            )
            handleResult(res, if (existingSubjectId == null) "Subject added!" else "Subject updated!")
        }
    }

    fun deleteSubject(subjectId: String) {
        viewModelScope.launch {
            handleResult(repository.deleteSubject(subjectId), "Subject removed.")
        }
    }

    fun saveChapter(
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
        existingChapterId: String? = null,
        existingRevisionStage: Long = 0L
    ) {
        viewModelScope.launch {
            val res = repository.saveChapter(
                subjectId = subjectId,
                subjectName = subjectName,
                title = title,
                topicsCount = topicsCount,
                topicsCompleted = topicsCompleted,
                topicNames = topicNames,
                estimatedDays = estimatedDays,
                dailyHours = dailyHours,
                deadlineDate = deadlineDate,
                revisionDate = revisionDate,
                testDate = testDate,
                status = status,
                existingChapterId = existingChapterId,
                existingRevisionStage = existingRevisionStage
            )
            handleResult(res, if (existingChapterId == null) "Chapter added!" else "Chapter updated!")
        }
    }

    fun updateChapterTopics(chapter: Chapter, completedTopics: Long) {
        val nextStatus = when {
            completedTopics >= chapter.topicsCount -> ChapterStatus.COMPLETED
            completedTopics > 0L -> ChapterStatus.IN_PROGRESS
            else -> ChapterStatus.PENDING
        }
        viewModelScope.launch {
            handleResult(
                repository.updateChapterProgress(chapter, completedTopics, nextStatus),
                "Chapter progress updated."
            )
        }
    }

    fun deleteChapter(chapterId: String) {
        viewModelScope.launch {
            handleResult(repository.deleteChapter(chapterId), "Chapter deleted.")
        }
    }

    fun generateFourStageRevisionsForChapter(chapter: Chapter) {
        viewModelScope.launch {
            handleResult(
                repository.scheduleFourStageRevisions(chapter),
                "4-stage revision schedule created for ${chapter.title}!"
            )
        }
    }

    // --- DAILY TASKS CRUD ---

    fun saveDailyTask(
        date: String,
        startTime: String,
        endTime: String,
        title: String,
        subjectId: String,
        subjectName: String,
        taskType: TaskType,
        priority: PriorityLevel,
        plannedMinutes: Long,
        existingTask: DailyTask? = null
    ) {
        viewModelScope.launch {
            val res = repository.saveDailyTask(
                date = date,
                startTime = startTime,
                endTime = endTime,
                title = title,
                subjectId = subjectId,
                subjectName = subjectName,
                chapterId = existingTask?.chapterId ?: "",
                taskType = taskType,
                priority = priority,
                plannedMinutes = plannedMinutes,
                existingTaskId = existingTask?.id,
                existingCompleted = existingTask?.completed ?: false,
                existingReschedules = existingTask?.reschedulesCount ?: 0L
            )
            handleResult(res, if (existingTask == null) "Task scheduled!" else "Task updated!")
        }
    }

    fun toggleTaskCompleted(task: DailyTask) {
        viewModelScope.launch {
            handleResult(
                repository.toggleTaskCompleted(task.id, !task.completed),
                if (!task.completed) "Target completed! Great job." else "Marked incomplete."
            )
        }
    }

    fun deleteDailyTask(taskId: String) {
        viewModelScope.launch {
            handleResult(repository.deleteDailyTask(taskId), "Task deleted.")
        }
    }

    // --- GOALS CRUD ---

    fun saveGoal(
        title: String,
        category: GoalCategory,
        subjectId: String,
        targetDays: Long,
        deadlineDate: String,
        progressPercent: Long,
        existingGoalId: String? = null
    ) {
        viewModelScope.launch {
            val clamped = progressPercent.coerceIn(0L, 100L)
            val res = repository.saveGoal(
                title = title,
                category = category,
                subjectId = subjectId,
                targetDays = targetDays,
                deadlineDate = deadlineDate,
                progressPercent = clamped,
                completed = clamped >= 100L,
                existingGoalId = existingGoalId
            )
            handleResult(res, "Goal saved!")
        }
    }

    fun updateGoalProgress(goal: GoalItem, newPercent: Long) {
        val clamped = newPercent.coerceIn(0L, 100L)
        viewModelScope.launch {
            handleResult(
                repository.saveGoal(
                    title = goal.title,
                    category = GoalCategory.fromRaw(goal.category),
                    subjectId = goal.subjectId,
                    targetDays = goal.targetDays,
                    deadlineDate = goal.deadlineDate,
                    progressPercent = clamped,
                    completed = clamped >= 100L,
                    existingGoalId = goal.id
                ),
                "Goal progress updated to $clamped%."
            )
        }
    }

    fun deleteGoal(goalId: String) {
        viewModelScope.launch {
            handleResult(repository.deleteGoal(goalId), "Goal deleted.")
        }
    }

    // --- REVISIONS CRUD ---

    fun addManualRevision(
        chapterTitle: String,
        subjectName: String,
        stage: RevisionStage,
        scheduledDate: String
    ) {
        viewModelScope.launch {
            handleResult(
                repository.addRevision("", chapterTitle, subjectName, stage, scheduledDate),
                "Revision scheduled!"
            )
        }
    }

    fun toggleRevisionCompleted(revision: RevisionItem) {
        viewModelScope.launch {
            handleResult(
                repository.toggleRevisionCompleted(revision, !revision.completed),
                if (!revision.completed) "${RevisionStage.fromRaw(revision.stage).label} completed!" else "Revision reopened."
            )
        }
    }

    fun deleteRevision(revisionId: String) {
        viewModelScope.launch {
            handleResult(repository.deleteRevision(revisionId), "Revision removed.")
        }
    }

    // --- TEST RESULTS ---

    fun addTestResult(
        subjectId: String,
        subjectName: String,
        testTitle: String,
        testDate: String,
        scoredMarks: Double,
        totalMarks: Double,
        notes: String
    ) {
        viewModelScope.launch {
            handleResult(
                repository.addTestResult(
                    subjectId = subjectId,
                    subjectName = subjectName,
                    testTitle = testTitle,
                    testDate = testDate,
                    scoredMarks = scoredMarks,
                    totalMarks = totalMarks,
                    notes = notes
                ),
                "Test marks recorded!"
            )
        }
    }

    fun deleteTestResult(testId: String) {
        viewModelScope.launch {
            handleResult(repository.deleteTestResult(testId), "Test result removed.")
        }
    }

    // --- STUDY TIMER ---

    fun selectTimerSubject(subjectId: String, subjectName: String) {
        _timerState.value = _timerState.value.copy(
            subjectId = subjectId,
            subjectName = subjectName.ifBlank { "General Study" }
        )
    }

    fun startTimer() {
        if (_timerState.value.running && !_timerState.value.paused) return
        _timerState.value = _timerState.value.copy(running = true, paused = false)
        startTicker()
    }

    fun pauseTimer() {
        if (!_timerState.value.running) return
        timerJob?.cancel()
        _timerState.value = _timerState.value.copy(paused = true)
    }

    fun resumeTimer() {
        if (!_timerState.value.running || !_timerState.value.paused) return
        _timerState.value = _timerState.value.copy(paused = false)
        startTicker()
    }

    fun stopAndSaveTimer(notes: String = "") {
        timerJob?.cancel()
        val current = _timerState.value
        val mins = (current.elapsedSeconds / 60L).coerceAtLeast(if (current.elapsedSeconds >= 10L) 1L else 0L)
        _timerState.value = TimerState(
            running = false,
            paused = false,
            elapsedSeconds = 0L,
            subjectId = current.subjectId,
            subjectName = current.subjectName
        )
        if (mins > 0L) {
            viewModelScope.launch {
                val res = repository.addStudyLog(
                    date = DateUtils.todayDateString(),
                    subjectId = current.subjectId,
                    subjectName = current.subjectName,
                    durationMinutes = mins,
                    notes = notes
                )
                handleResult(res, "Saved $mins min study session for ${current.subjectName}!")
            }
        } else {
            _snackbarMessage.value = "Timer stopped (session under 10s not logged)."
        }
    }

    fun logManualStudyTime(subjectId: String, subjectName: String, minutes: Long, notes: String) {
        viewModelScope.launch {
            handleResult(
                repository.addStudyLog(
                    date = DateUtils.todayDateString(),
                    subjectId = subjectId,
                    subjectName = subjectName,
                    durationMinutes = minutes,
                    notes = notes
                ),
                "Logged ${DateUtils.formatMinutesAsHoursMinutes(minutes)} for $subjectName."
            )
        }
    }

    private fun startTicker() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _timerState.value = _timerState.value.copy(
                    elapsedSeconds = _timerState.value.elapsedSeconds + 1L
                )
            }
        }
    }

    // --- AI AUTOMATIC TARGET GENERATOR ---

    fun generateAiRoadmapPreview(
        examGoal: String,
        planTitle: String,
        durationType: PlanDurationType,
        durationDays: Long,
        startDate: String,
        examDate: String,
        dailyHours: Double,
        syllabusInput: String
    ) {
        viewModelScope.launch {
            _aiActionState.value = AiActionState.Loading("AI is designing your realistic $durationDays-day study roadmap...")
            val result = aiRepository.generateFullStudyRoadmap(
                examGoal = examGoal,
                startDate = startDate,
                examDate = examDate,
                durationDays = durationDays,
                dailyStudyHours = dailyHours,
                syllabusInput = syllabusInput
            )
            result.onSuccess { roadmap ->
                _pendingRoadmapPreview.value = PendingRoadmapDraft(
                    examGoal = examGoal,
                    planTitle = planTitle,
                    durationType = durationType,
                    durationDays = durationDays,
                    startDate = startDate,
                    examDate = examDate,
                    dailyHours = dailyHours,
                    roadmap = roadmap
                )
                _aiActionState.value = AiActionState.Success("AI roadmap ready! Review and approve to apply.")
            }.onFailure { err ->
                _aiActionState.value = AiActionState.Error(
                    err.localizedMessage ?: "Failed to generate AI study plan."
                )
            }
        }
    }

    fun approveAndApplyRoadmap() {
        val draft = _pendingRoadmapPreview.value ?: return
        viewModelScope.launch {
            _aiActionState.value = AiActionState.Loading("Saving your approved study plan to cloud...")
            val res = repository.applyAiRoadmap(
                examGoal = draft.examGoal,
                planTitle = draft.planTitle,
                durationType = draft.durationType,
                durationDays = draft.durationDays,
                startDate = draft.startDate,
                examDate = draft.examDate,
                dailyHours = draft.dailyHours,
                roadmap = draft.roadmap
            )
            res.onSuccess {
                _pendingRoadmapPreview.value = null
                _aiActionState.value = AiActionState.Idle
                _snackbarMessage.value = "AI Study Mission applied & synced!"
            }.onFailure { err ->
                _aiActionState.value = AiActionState.Error(
                    err.localizedMessage ?: "Failed to save AI study plan."
                )
            }
        }
    }

    // --- AI MISSED TARGET RECOVERY SYSTEM ---

    fun generateMissedRecoveryPreview(snapshot: DashboardSnapshot) {
        if (snapshot.missedTasks.isEmpty()) {
            _snackbarMessage.value = "No missed targets found. You are right on schedule!"
            return
        }
        viewModelScope.launch {
            _aiActionState.value = AiActionState.Loading("Analyzing missed targets & rebalancing timetable...")
            val today = DateUtils.todayDateString()
            val upcoming = snapshot.dailyTasks.filter { it.date >= today && !it.completed }
            val result = aiRepository.recoverMissedTargets(
                examGoal = snapshot.activePlan?.examGoal ?: "Competitive Exam",
                todayDate = today,
                examDate = snapshot.activePlan?.examDate ?: DateUtils.addDays(today, 180),
                dailyStudyHours = snapshot.activePlan?.dailyStudyHoursTarget ?: 6.0,
                missedTasks = snapshot.missedTasks,
                upcomingTasks = upcoming
            )
            result.onSuccess { recovery ->
                _pendingRecoveryPreview.value = recovery
                _aiActionState.value = AiActionState.Success("Recovery plan ready for your approval.")
            }.onFailure { err ->
                _aiActionState.value = AiActionState.Error(
                    err.localizedMessage ?: "Failed to build recovery schedule."
                )
            }
        }
    }

    fun approveAndApplyRecovery(currentTasks: List<DailyTask>) {
        val recovery = _pendingRecoveryPreview.value ?: return
        viewModelScope.launch {
            _aiActionState.value = AiActionState.Loading("Updating your timetable...")
            val byId = currentTasks.associateBy { it.id }
            val res = repository.applyMissedTargetRecovery(recovery.rescheduledTasks, byId)
            res.onSuccess { count ->
                _pendingRecoveryPreview.value = null
                _aiActionState.value = AiActionState.Idle
                _snackbarMessage.value = "Rebalanced $count missed target(s) into upcoming days!"
            }.onFailure { err ->
                _aiActionState.value = AiActionState.Error(
                    err.localizedMessage ?: "Failed to apply recovery schedule."
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}

data class PendingRoadmapDraft(
    val examGoal: String,
    val planTitle: String,
    val durationType: PlanDurationType,
    val durationDays: Long,
    val startDate: String,
    val examDate: String,
    val dailyHours: Double,
    val roadmap: AiGeneratedRoadmap
)
