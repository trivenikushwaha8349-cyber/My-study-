package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PlanDurationType(val label: String, val defaultDays: Long) {
    SIX_MONTHS("6 Months", 180L),
    ONE_YEAR("1 Year", 365L),
    TWO_YEARS("2 Years", 730L),
    CUSTOM("Custom", 90L);

    companion object {
        fun fromRaw(raw: String): PlanDurationType =
            entries.firstOrNull { it.name == raw } ?: ONE_YEAR
    }
}

enum class PriorityLevel(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low");

    companion object {
        fun fromRaw(raw: String): PriorityLevel =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class ChapterStatus(val label: String) {
    PENDING("Pending"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed");

    companion object {
        fun fromRaw(raw: String): ChapterStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class TaskType(val label: String) {
    STUDY("Study"),
    REVISION("Revision"),
    MOCK_TEST("Mock Test"),
    RECOVERY("Recovery");

    companion object {
        fun fromRaw(raw: String): TaskType =
            entries.firstOrNull { it.name == raw } ?: STUDY
    }
}

enum class GoalCategory(val label: String) {
    SUBJECT("Subject"),
    SYLLABUS("Syllabus"),
    EXAM("Exam"),
    REVISION("Revision");

    companion object {
        fun fromRaw(raw: String): GoalCategory =
            entries.firstOrNull { it.name == raw } ?: SUBJECT
    }
}

enum class RevisionStage(val label: String, val stepNumber: Int) {
    FIRST("1st Revision", 1),
    SECOND("2nd Revision", 2),
    THIRD("3rd Revision", 3),
    FINAL("Final Revision", 4);

    companion object {
        fun fromRaw(raw: String): RevisionStage =
            entries.firstOrNull { it.name == raw } ?: FIRST
    }
}

@Keep
@IgnoreExtraProperties
data class StudyPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val examGoal: String = "",
    val title: String = "",
    val durationType: String = PlanDurationType.ONE_YEAR.name,
    val durationDays: Long = 365L,
    val startDate: String = "",
    val examDate: String = "",
    val dailyStudyHoursTarget: Double = 6.0,
    val active: Boolean = true,
    val aiRoadmapSummary: String = "",
    val weeklyTargets: List<String> = emptyList(),
    val monthlyTargets: List<String> = emptyList(),
    val yearlyTargets: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Subject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val planId: String = "",
    val name: String = "",
    val colorHex: Long = 0xFF06B6D4L,
    val targetDays: Long = 30L,
    val dailyHoursAllocated: Double = 2.0,
    val deadlineDate: String = "",
    val priority: String = PriorityLevel.MEDIUM.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Chapter(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val title: String = "",
    val topicsCount: Long = 5L,
    val topicsCompleted: Long = 0L,
    val topicNames: List<String> = emptyList(),
    val estimatedDays: Long = 5L,
    val dailyHours: Double = 1.5,
    val deadlineDate: String = "",
    val revisionDate: String = "",
    val testDate: String = "",
    val status: String = ChapterStatus.PENDING.name,
    val revisionStage: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val title: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val chapterId: String = "",
    val taskType: String = TaskType.STUDY.name,
    val priority: String = PriorityLevel.MEDIUM.name,
    val plannedMinutes: Long = 60L,
    val completed: Boolean = false,
    val reschedulesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val durationMinutes: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GoalItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = GoalCategory.SUBJECT.name,
    val subjectId: String = "",
    val targetDays: Long = 30L,
    val deadlineDate: String = "",
    val progressPercent: Long = 0L,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RevisionItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val chapterId: String = "",
    val chapterTitle: String = "",
    val subjectName: String = "",
    val stage: String = RevisionStage.FIRST.name,
    val scheduledDate: String = "",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TestResult(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val testTitle: String = "",
    val testDate: String = "",
    val scoredMarks: Double = 0.0,
    val totalMarks: Double = 100.0,
    val percentage: Double = 0.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
