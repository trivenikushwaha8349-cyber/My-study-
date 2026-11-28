package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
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
import com.example.ui.theme.SubjectPaletteHex
import com.example.util.DateUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StudyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    // --- REALTIME OBSERVERS ---

    fun observePlans(uid: String): Flow<List<StudyPlan>> =
        userDoc(uid).collection("plans")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(StudyPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.active }
            }

    fun observeSubjects(uid: String): Flow<List<Subject>> =
        userDoc(uid).collection("subjects")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Subject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.name.lowercase() }
            }

    fun observeChapters(uid: String): Flow<List<Chapter>> =
        userDoc(uid).collection("chapters")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Chapter::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.deadlineDate }
            }

    fun observeDailyTasks(uid: String): Flow<List<DailyTask>> =
        userDoc(uid).collection("dailyTasks")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(DailyTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<DailyTask> { it.date }.thenBy { it.startTime })
            }

    fun observeStudyLogs(uid: String): Flow<List<StudyLog>> =
        userDoc(uid).collection("studyLogs")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(StudyLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.date }
            }

    fun observeGoals(uid: String): Flow<List<GoalItem>> =
        userDoc(uid).collection("goals")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(GoalItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.deadlineDate }
            }

    fun observeRevisions(uid: String): Flow<List<RevisionItem>> =
        userDoc(uid).collection("revisions")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(RevisionItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.scheduledDate }
            }

    fun observeTestResults(uid: String): Flow<List<TestResult>> =
        userDoc(uid).collection("testResults")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(TestResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.testDate }
            }

    // --- STUDY PLANS ---

    suspend fun saveStudyPlan(
        examGoal: String,
        title: String,
        durationType: PlanDurationType,
        durationDays: Long,
        startDate: String,
        examDate: String,
        dailyHours: Double,
        existingPlanId: String? = null,
        aiSummary: String = "",
        weeklyTargets: List<String> = emptyList(),
        monthlyTargets: List<String> = emptyList(),
        yearlyTargets: List<String> = emptyList()
    ): Result<String> {
        var path = "users/unknown/plans"
        return try {
            val uid = requireUserId()
            val cleanGoal = examGoal.trim().take(80)
            val cleanTitle = title.trim().take(140)
            require(cleanGoal.isNotBlank()) { "Exam goal cannot be empty." }
            require(cleanTitle.isNotBlank()) { "Plan title cannot be empty." }
            val boundedDays = durationDays.coerceIn(1L, 3650L)
            val boundedHours = dailyHours.coerceIn(0.5, 24.0)

            val col = userDoc(uid).collection("plans")
            val docRef = if (!existingPlanId.isNullOrBlank()) col.document(existingPlanId) else col.document()
            path = docRef.path

            if (existingPlanId.isNullOrBlank()) {
                val payload = mapOf(
                    "userId" to uid,
                    "examGoal" to cleanGoal,
                    "title" to cleanTitle,
                    "durationType" to durationType.name,
                    "durationDays" to boundedDays,
                    "startDate" to startDate.take(20),
                    "examDate" to examDate.take(20),
                    "dailyStudyHoursTarget" to boundedHours,
                    "active" to true,
                    "aiRoadmapSummary" to aiSummary.take(4000),
                    "weeklyTargets" to weeklyTargets.take(30).map { it.take(300) },
                    "monthlyTargets" to monthlyTargets.take(30).map { it.take(300) },
                    "yearlyTargets" to yearlyTargets.take(10).map { it.take(300) },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "examGoal" to cleanGoal,
                    "title" to cleanTitle,
                    "durationType" to durationType.name,
                    "durationDays" to boundedDays,
                    "startDate" to startDate.take(20),
                    "examDate" to examDate.take(20),
                    "dailyStudyHoursTarget" to boundedHours,
                    "active" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (aiSummary.isNotBlank()) updates["aiRoadmapSummary"] = aiSummary.take(4000)
                if (weeklyTargets.isNotEmpty()) updates["weeklyTargets"] = weeklyTargets.take(30).map { it.take(300) }
                if (monthlyTargets.isNotEmpty()) updates["monthlyTargets"] = monthlyTargets.take(30).map { it.take(300) }
                if (yearlyTargets.isNotEmpty()) updates["yearlyTargets"] = yearlyTargets.take(10).map { it.take(300) }
                docRef.update(updates).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- SUBJECTS ---

    suspend fun saveSubject(
        planId: String,
        name: String,
        colorHex: Long,
        targetDays: Long,
        dailyHoursAllocated: Double,
        deadlineDate: String,
        priority: PriorityLevel,
        existingSubjectId: String? = null
    ): Result<String> {
        var path = "users/unknown/subjects"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(100)
            require(cleanName.isNotBlank()) { "Subject name cannot be empty." }
            val boundedDays = targetDays.coerceIn(1L, 3650L)
            val boundedHours = dailyHoursAllocated.coerceIn(0.0, 24.0)

            val col = userDoc(uid).collection("subjects")
            val docRef = if (!existingSubjectId.isNullOrBlank()) col.document(existingSubjectId) else col.document()
            path = docRef.path

            if (existingSubjectId.isNullOrBlank()) {
                val payload = mapOf(
                    "userId" to uid,
                    "planId" to planId.take(128),
                    "name" to cleanName,
                    "colorHex" to colorHex,
                    "targetDays" to boundedDays,
                    "dailyHoursAllocated" to boundedHours,
                    "deadlineDate" to deadlineDate.take(20),
                    "priority" to priority.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "planId" to planId.take(128),
                        "name" to cleanName,
                        "colorHex" to colorHex,
                        "targetDays" to boundedDays,
                        "dailyHoursAllocated" to boundedHours,
                        "deadlineDate" to deadlineDate.take(20),
                        "priority" to priority.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSubject(subjectId: String): Result<Unit> {
        var path = "users/unknown/subjects/$subjectId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("subjects").document(subjectId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- CHAPTERS ---

    suspend fun saveChapter(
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
    ): Result<String> {
        var path = "users/unknown/chapters"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(150)
            require(cleanTitle.isNotBlank()) { "Chapter title cannot be empty." }
            require(subjectId.isNotBlank()) { "Subject must be selected." }
            val boundedTopics = topicsCount.coerceIn(1L, 500L)
            val boundedDone = topicsCompleted.coerceIn(0L, boundedTopics)
            val boundedDays = estimatedDays.coerceIn(1L, 1000L)
            val boundedHours = dailyHours.coerceIn(0.0, 24.0)

            val col = userDoc(uid).collection("chapters")
            val docRef = if (!existingChapterId.isNullOrBlank()) col.document(existingChapterId) else col.document()
            path = docRef.path

            val cleanTopicNames = topicNames.map { it.trim().take(80) }.filter { it.isNotBlank() }.take(50)

            if (existingChapterId.isNullOrBlank()) {
                val payload = mapOf(
                    "userId" to uid,
                    "subjectId" to subjectId.take(128),
                    "subjectName" to subjectName.trim().take(100),
                    "title" to cleanTitle,
                    "topicsCount" to boundedTopics,
                    "topicsCompleted" to boundedDone,
                    "topicNames" to cleanTopicNames,
                    "estimatedDays" to boundedDays,
                    "dailyHours" to boundedHours,
                    "deadlineDate" to deadlineDate.take(20),
                    "revisionDate" to revisionDate.take(20),
                    "testDate" to testDate.take(20),
                    "status" to status.name,
                    "revisionStage" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "subjectId" to subjectId.take(128),
                        "subjectName" to subjectName.trim().take(100),
                        "title" to cleanTitle,
                        "topicsCount" to boundedTopics,
                        "topicsCompleted" to boundedDone,
                        "topicNames" to cleanTopicNames,
                        "estimatedDays" to boundedDays,
                        "dailyHours" to boundedHours,
                        "deadlineDate" to deadlineDate.take(20),
                        "revisionDate" to revisionDate.take(20),
                        "testDate" to testDate.take(20),
                        "status" to status.name,
                        "revisionStage" to existingRevisionStage.coerceIn(0L, 4L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateChapterProgress(
        chapter: Chapter,
        topicsCompleted: Long,
        status: ChapterStatus
    ): Result<Unit> {
        var path = "users/unknown/chapters/${chapter.id}"
        return try {
            val uid = requireUserId()
            val boundedDone = topicsCompleted.coerceIn(0L, chapter.topicsCount.coerceAtLeast(1L))
            val docRef = userDoc(uid).collection("chapters").document(chapter.id)
            path = docRef.path
            docRef.update(
                mapOf(
                    "topicsCompleted" to boundedDone,
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteChapter(chapterId: String): Result<Unit> {
        var path = "users/unknown/chapters/$chapterId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("chapters").document(chapterId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- DAILY TASKS ---

    suspend fun saveDailyTask(
        date: String,
        startTime: String,
        endTime: String,
        title: String,
        subjectId: String,
        subjectName: String,
        chapterId: String = "",
        taskType: TaskType,
        priority: PriorityLevel,
        plannedMinutes: Long,
        existingTaskId: String? = null,
        existingCompleted: Boolean = false,
        existingReschedules: Long = 0L
    ): Result<String> {
        var path = "users/unknown/dailyTasks"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(180)
            val cleanSubject = subjectName.trim().ifBlank { "General" }.take(100)
            require(cleanTitle.isNotBlank()) { "Task title cannot be empty." }
            val boundedMins = plannedMinutes.coerceIn(5L, 1440L)

            val col = userDoc(uid).collection("dailyTasks")
            val docRef = if (!existingTaskId.isNullOrBlank()) col.document(existingTaskId) else col.document()
            path = docRef.path

            if (existingTaskId.isNullOrBlank()) {
                val payload = mapOf(
                    "userId" to uid,
                    "date" to date.take(20),
                    "startTime" to startTime.trim().ifBlank { "06:00" }.take(20),
                    "endTime" to endTime.trim().ifBlank { "07:00" }.take(20),
                    "title" to cleanTitle,
                    "subjectId" to subjectId.take(128),
                    "subjectName" to cleanSubject,
                    "chapterId" to chapterId.take(128),
                    "taskType" to taskType.name,
                    "priority" to priority.name,
                    "plannedMinutes" to boundedMins,
                    "completed" to false,
                    "reschedulesCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "date" to date.take(20),
                        "startTime" to startTime.trim().ifBlank { "06:00" }.take(20),
                        "endTime" to endTime.trim().ifBlank { "07:00" }.take(20),
                        "title" to cleanTitle,
                        "subjectId" to subjectId.take(128),
                        "subjectName" to cleanSubject,
                        "chapterId" to chapterId.take(128),
                        "taskType" to taskType.name,
                        "priority" to priority.name,
                        "plannedMinutes" to boundedMins,
                        "completed" to existingCompleted,
                        "reschedulesCount" to existingReschedules.coerceIn(0L, 100L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTaskCompleted(taskId: String, completed: Boolean): Result<Unit> {
        var path = "users/unknown/dailyTasks/$taskId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("dailyTasks").document(taskId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDailyTask(taskId: String): Result<Unit> {
        var path = "users/unknown/dailyTasks/$taskId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("dailyTasks").document(taskId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun applyMissedTargetRecovery(
        reschedules: List<AiRescheduledTask>,
        existingTasksById: Map<String, DailyTask>
    ): Result<Int> {
        var path = "users/unknown/dailyTasks"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("dailyTasks")
            val batch = db.batch()
            var count = 0
            for (item in reschedules) {
                val existing = existingTasksById[item.originalTaskId] ?: continue
                val docRef = col.document(existing.id)
                path = docRef.path
                val nextCount = (existing.reschedulesCount + 1L).coerceAtMost(100L)
                batch.update(
                    docRef,
                    mapOf(
                        "date" to item.newDate.take(20),
                        "startTime" to item.newStartTime.take(20),
                        "endTime" to item.newEndTime.take(20),
                        "title" to item.adjustedTitle.ifBlank { existing.title }.take(180),
                        "priority" to item.priority.name,
                        "taskType" to TaskType.RECOVERY.name,
                        "plannedMinutes" to item.plannedMinutes.coerceIn(5L, 1440L),
                        "reschedulesCount" to nextCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                count++
            }
            if (count > 0) {
                batch.commit().await()
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- STUDY TIME LOGS ---

    suspend fun addStudyLog(
        date: String,
        subjectId: String,
        subjectName: String,
        durationMinutes: Long,
        notes: String
    ): Result<String> {
        var path = "users/unknown/studyLogs"
        return try {
            val uid = requireUserId()
            val boundedMins = durationMinutes.coerceIn(1L, 1440L)
            val docRef = userDoc(uid).collection("studyLogs").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "date" to date.take(20),
                    "subjectId" to subjectId.take(128),
                    "subjectName" to subjectName.trim().ifBlank { "General Study" }.take(100),
                    "durationMinutes" to boundedMins,
                    "notes" to notes.trim().take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- GOALS & DEADLINES ---

    suspend fun saveGoal(
        title: String,
        category: GoalCategory,
        subjectId: String,
        targetDays: Long,
        deadlineDate: String,
        progressPercent: Long,
        completed: Boolean,
        existingGoalId: String? = null
    ): Result<String> {
        var path = "users/unknown/goals"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(180)
            require(cleanTitle.isNotBlank()) { "Goal title cannot be empty." }
            val boundedDays = targetDays.coerceIn(1L, 3650L)
            val boundedPct = progressPercent.coerceIn(0L, 100L)

            val col = userDoc(uid).collection("goals")
            val docRef = if (!existingGoalId.isNullOrBlank()) col.document(existingGoalId) else col.document()
            path = docRef.path

            if (existingGoalId.isNullOrBlank()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to cleanTitle,
                        "category" to category.name,
                        "subjectId" to subjectId.take(128),
                        "targetDays" to boundedDays,
                        "deadlineDate" to deadlineDate.take(20),
                        "progressPercent" to boundedPct,
                        "completed" to completed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "category" to category.name,
                        "subjectId" to subjectId.take(128),
                        "targetDays" to boundedDays,
                        "deadlineDate" to deadlineDate.take(20),
                        "progressPercent" to boundedPct,
                        "completed" to completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGoal(goalId: String): Result<Unit> {
        var path = "users/unknown/goals/$goalId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("goals").document(goalId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- REVISIONS (4-STAGE SPACED REPETITION) ---

    suspend fun scheduleFourStageRevisions(
        chapter: Chapter,
        baseDate: String = DateUtils.todayDateString()
    ): Result<Unit> {
        var path = "users/unknown/revisions"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("revisions")
            val stages = listOf(
                RevisionStage.FIRST to 1,
                RevisionStage.SECOND to 7,
                RevisionStage.THIRD to 21,
                RevisionStage.FINAL to 45
            )
            val batch = db.batch()
            for ((stage, offsetDays) in stages) {
                val docRef = col.document()
                path = docRef.path
                batch.set(
                    docRef,
                    mapOf(
                        "userId" to uid,
                        "chapterId" to chapter.id.take(128),
                        "chapterTitle" to chapter.title.take(150),
                        "subjectName" to chapter.subjectName.take(100),
                        "stage" to stage.name,
                        "scheduledDate" to DateUtils.addDays(baseDate, offsetDays),
                        "completed" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addRevision(
        chapterId: String,
        chapterTitle: String,
        subjectName: String,
        stage: RevisionStage,
        scheduledDate: String
    ): Result<String> {
        var path = "users/unknown/revisions"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("revisions").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "chapterId" to chapterId.ifBlank { "manual_${System.currentTimeMillis()}" }.take(128),
                    "chapterTitle" to chapterTitle.trim().take(150),
                    "subjectName" to subjectName.trim().take(100),
                    "stage" to stage.name,
                    "scheduledDate" to scheduledDate.take(20),
                    "completed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleRevisionCompleted(revision: RevisionItem, completed: Boolean): Result<Unit> {
        var path = "users/unknown/revisions/${revision.id}"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("revisions").document(revision.id)
            path = docRef.path
            docRef.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRevision(revisionId: String): Result<Unit> {
        var path = "users/unknown/revisions/$revisionId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("revisions").document(revisionId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- TEST RESULTS ---

    suspend fun addTestResult(
        subjectId: String,
        subjectName: String,
        testTitle: String,
        testDate: String,
        scoredMarks: Double,
        totalMarks: Double,
        notes: String
    ): Result<String> {
        var path = "users/unknown/testResults"
        return try {
            val uid = requireUserId()
            require(totalMarks > 0.0) { "Total marks must be greater than zero." }
            val clampedScore = scoredMarks.coerceIn(0.0, totalMarks)
            val pct = ((clampedScore / totalMarks) * 100.0).coerceIn(0.0, 100.0)
            val docRef = userDoc(uid).collection("testResults").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "subjectId" to subjectId.take(128),
                    "subjectName" to subjectName.trim().ifBlank { "General" }.take(100),
                    "testTitle" to testTitle.trim().take(150),
                    "testDate" to testDate.take(20),
                    "scoredMarks" to clampedScore,
                    "totalMarks" to totalMarks,
                    "percentage" to pct,
                    "notes" to notes.trim().take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTestResult(testId: String): Result<Unit> {
        var path = "users/unknown/testResults/$testId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("testResults").document(testId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- APPLY FULL AI ROADMAP TO FIRESTORE ---

    suspend fun applyAiRoadmap(
        examGoal: String,
        planTitle: String,
        durationType: PlanDurationType,
        durationDays: Long,
        startDate: String,
        examDate: String,
        dailyHours: Double,
        roadmap: AiGeneratedRoadmap
    ): Result<String> {
        var path = "users/unknown/plans"
        return try {
            val uid = requireUserId()
            val batch = db.batch()

            val planRef = userDoc(uid).collection("plans").document()
            path = planRef.path
            batch.set(
                planRef,
                mapOf(
                    "userId" to uid,
                    "examGoal" to examGoal.trim().take(80),
                    "title" to planTitle.trim().take(140),
                    "durationType" to durationType.name,
                    "durationDays" to durationDays.coerceIn(1L, 3650L),
                    "startDate" to startDate.take(20),
                    "examDate" to examDate.take(20),
                    "dailyStudyHoursTarget" to dailyHours.coerceIn(0.5, 24.0),
                    "active" to true,
                    "aiRoadmapSummary" to roadmap.roadmapSummary.take(4000),
                    "weeklyTargets" to roadmap.weeklyTargets.take(30).map { it.take(300) },
                    "monthlyTargets" to roadmap.monthlyTargets.take(30).map { it.take(300) },
                    "yearlyTargets" to roadmap.yearlyTargets.take(10).map { it.take(300) },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val subjectsCol = userDoc(uid).collection("subjects")
            val chaptersCol = userDoc(uid).collection("chapters")
            val revisionsCol = userDoc(uid).collection("revisions")
            val tasksCol = userDoc(uid).collection("dailyTasks")
            val goalsCol = userDoc(uid).collection("goals")

            val subjectIdByName = mutableMapOf<String, String>()
            var opCount = 1

            roadmap.subjects.take(15).forEachIndexed { idx, aiSub ->
                if (opCount >= 400) return@forEachIndexed
                val subRef = subjectsCol.document()
                subjectIdByName[aiSub.name] = subRef.id
                val color = SubjectPaletteHex[idx % SubjectPaletteHex.size]
                val subDeadline = DateUtils.addDays(startDate, aiSub.targetDays.toInt().coerceIn(1, 3650))
                batch.set(
                    subRef,
                    mapOf(
                        "userId" to uid,
                        "planId" to planRef.id,
                        "name" to aiSub.name.take(100),
                        "colorHex" to color,
                        "targetDays" to aiSub.targetDays.coerceIn(1L, 3650L),
                        "dailyHoursAllocated" to aiSub.dailyHoursAllocated.coerceIn(0.25, 24.0),
                        "deadlineDate" to subDeadline,
                        "priority" to aiSub.priority.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                opCount++

                var cumulativeDays = 0
                aiSub.chapters.take(10).forEach { aiChap ->
                    if (opCount >= 400) return@forEach
                    cumulativeDays += aiChap.estimatedDays.toInt().coerceIn(1, 365)
                    val chapDeadline = DateUtils.addDays(startDate, cumulativeDays)
                    val chapRevDate = DateUtils.addDays(chapDeadline, 1)
                    val chapTestDate = DateUtils.addDays(chapDeadline, 3)
                    val chapRef = chaptersCol.document()
                    batch.set(
                        chapRef,
                        mapOf(
                            "userId" to uid,
                            "subjectId" to subRef.id,
                            "subjectName" to aiSub.name.take(100),
                            "title" to aiChap.title.take(150),
                            "topicsCount" to aiChap.topicsCount.coerceIn(1L, 500L),
                            "topicsCompleted" to 0L,
                            "topicNames" to aiChap.topicNames.take(50).map { it.take(80) },
                            "estimatedDays" to aiChap.estimatedDays.coerceIn(1L, 1000L),
                            "dailyHours" to aiChap.dailyHours.coerceIn(0.25, 24.0),
                            "deadlineDate" to chapDeadline,
                            "revisionDate" to chapRevDate,
                            "testDate" to chapTestDate,
                            "status" to ChapterStatus.PENDING.name,
                            "revisionStage" to 0L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    opCount++

                    // Schedule First Revision for each chapter automatically
                    if (opCount < 420) {
                        val revRef = revisionsCol.document()
                        batch.set(
                            revRef,
                            mapOf(
                                "userId" to uid,
                                "chapterId" to chapRef.id,
                                "chapterTitle" to aiChap.title.take(150),
                                "subjectName" to aiSub.name.take(100),
                                "stage" to RevisionStage.FIRST.name,
                                "scheduledDate" to chapRevDate,
                                "completed" to false,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        opCount++
                    }
                }
            }

            roadmap.todayTimetable.take(12).forEach { slot ->
                if (opCount >= 440) return@forEach
                val taskRef = tasksCol.document()
                val matchedSubId = subjectIdByName[slot.subjectName] ?: ""
                batch.set(
                    taskRef,
                    mapOf(
                        "userId" to uid,
                        "date" to startDate,
                        "startTime" to slot.startTime.take(20),
                        "endTime" to slot.endTime.take(20),
                        "title" to slot.title.take(180),
                        "subjectId" to matchedSubId,
                        "subjectName" to slot.subjectName.ifBlank { "General" }.take(100),
                        "chapterId" to "",
                        "taskType" to slot.taskType.name,
                        "priority" to slot.priority.name,
                        "plannedMinutes" to slot.plannedMinutes.coerceIn(5L, 1440L),
                        "completed" to false,
                        "reschedulesCount" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                opCount++
            }

            roadmap.goals.take(8).forEach { goal ->
                if (opCount >= 460) return@forEach
                val goalRef = goalsCol.document()
                val goalDeadline = DateUtils.addDays(startDate, goal.targetDays.toInt().coerceIn(1, 3650))
                batch.set(
                    goalRef,
                    mapOf(
                        "userId" to uid,
                        "title" to goal.title.take(180),
                        "category" to goal.category.name,
                        "subjectId" to "",
                        "targetDays" to goal.targetDays.coerceIn(1L, 3650L),
                        "deadlineDate" to goalDeadline,
                        "progressPercent" to 0L,
                        "completed" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                opCount++
            }

            batch.commit().await()
            Result.success(planRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
