package com.example.data

import android.util.Log
import com.example.model.DailyTask
import com.example.model.GoalCategory
import com.example.model.PriorityLevel
import com.example.model.TaskType
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class AiGeneratedChapter(
    val title: String,
    val estimatedDays: Long,
    val dailyHours: Double,
    val topicsCount: Long,
    val topicNames: List<String>
)

data class AiGeneratedSubject(
    val name: String,
    val targetDays: Long,
    val dailyHoursAllocated: Double,
    val priority: PriorityLevel,
    val chapters: List<AiGeneratedChapter>
)

data class AiTimetableSlot(
    val startTime: String,
    val endTime: String,
    val title: String,
    val subjectName: String,
    val taskType: TaskType,
    val priority: PriorityLevel,
    val plannedMinutes: Long
)

data class AiGeneratedGoal(
    val title: String,
    val category: GoalCategory,
    val targetDays: Long
)

data class AiGeneratedRoadmap(
    val roadmapSummary: String,
    val yearlyTargets: List<String>,
    val monthlyTargets: List<String>,
    val weeklyTargets: List<String>,
    val subjects: List<AiGeneratedSubject>,
    val todayTimetable: List<AiTimetableSlot>,
    val goals: List<AiGeneratedGoal>
)

data class AiRescheduledTask(
    val originalTaskId: String,
    val newDate: String,
    val newStartTime: String,
    val newEndTime: String,
    val adjustedTitle: String,
    val priority: PriorityLevel,
    val plannedMinutes: Long
)

data class AiRecoveryPlan(
    val recoverySummary: String,
    val rescheduledTasks: List<AiRescheduledTask>
)

class AiPlannerRepository {
    companion object {
        private const val TAG = "AiPlannerRepository"
        private const val MODEL_NAME = "gemini-3.8-flash"
    }

    private val roadmapSchema = Schema.obj(
        properties = mapOf(
            "roadmapSummary" to Schema.string(description = "Concise practical overview of the full exam strategy"),
            "yearlyTargets" to Schema.array(items = Schema.string(), description = "1 to 3 yearly milestones"),
            "monthlyTargets" to Schema.array(items = Schema.string(), description = "4 to 8 monthly milestones"),
            "weeklyTargets" to Schema.array(items = Schema.string(), description = "4 to 8 weekly targets"),
            "subjects" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(),
                        "targetDays" to Schema.integer(),
                        "dailyHoursAllocated" to Schema.double(),
                        "priority" to Schema.enumeration(listOf("HIGH", "MEDIUM", "LOW")),
                        "chapters" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "title" to Schema.string(),
                                    "estimatedDays" to Schema.integer(),
                                    "dailyHours" to Schema.double(),
                                    "topicsCount" to Schema.integer(),
                                    "topicNames" to Schema.array(items = Schema.string())
                                )
                            )
                        )
                    )
                )
            ),
            "todayTimetable" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "startTime" to Schema.string(description = "24h HH:mm format e.g. 06:00"),
                        "endTime" to Schema.string(description = "24h HH:mm format e.g. 08:00"),
                        "title" to Schema.string(),
                        "subjectName" to Schema.string(),
                        "taskType" to Schema.enumeration(listOf("STUDY", "REVISION", "MOCK_TEST")),
                        "priority" to Schema.enumeration(listOf("HIGH", "MEDIUM", "LOW")),
                        "plannedMinutes" to Schema.integer()
                    )
                )
            ),
            "goals" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(),
                        "category" to Schema.enumeration(listOf("SUBJECT", "SYLLABUS", "EXAM", "REVISION")),
                        "targetDays" to Schema.integer()
                    )
                )
            )
        )
    )

    private val recoverySchema = Schema.obj(
        properties = mapOf(
            "recoverySummary" to Schema.string(description = "Clear explanation of how missed tasks were rebalanced realistically"),
            "rescheduledTasks" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "originalTaskId" to Schema.string(),
                        "newDate" to Schema.string(description = "YYYY-MM-DD"),
                        "newStartTime" to Schema.string(description = "24h HH:mm"),
                        "newEndTime" to Schema.string(description = "24h HH:mm"),
                        "adjustedTitle" to Schema.string(),
                        "priority" to Schema.enumeration(listOf("HIGH", "MEDIUM", "LOW")),
                        "plannedMinutes" to Schema.integer()
                    )
                )
            )
        )
    )

    private val roadmapModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = roadmapSchema
            }
        )
    }

    private val recoveryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = recoverySchema
            }
        )
    }

    suspend fun generateFullStudyRoadmap(
        examGoal: String,
        startDate: String,
        examDate: String,
        durationDays: Long,
        dailyStudyHours: Double,
        syllabusInput: String
    ): Result<AiGeneratedRoadmap> {
        return try {
            val prompt = """
                You are an expert Indian & global competitive exam study planner.
                Create a realistic, balanced, actionable study plan based on the student's actual available daily hours.
                Exam Goal: $examGoal
                Start Date: $startDate
                Exam Date: $examDate
                Total Duration: $durationDays days
                Available Daily Study Hours: $dailyStudyHours hours/day
                Student's Syllabus / Subjects:
                $syllabusInput

                Requirements:
                1. Divide the syllabus logically across subjects (3 to 8 subjects based on input; if syllabus is brief, expand with standard core subjects for $examGoal).
                2. Allocate realistic targetDays and dailyHoursAllocated so the sum fits $dailyStudyHours hrs/day and $durationDays total days (leaving time for revision and mock tests before $examDate).
                3. For each subject, provide 3 to 5 chapters with realistic estimatedDays, dailyHours, topicsCount, and concrete topicNames.
                4. Provide today's realistic timetable slots in 24h HH:mm format summing roughly to $dailyStudyHours hours, including at least one REVISION or MOCK_TEST slot.
                5. Provide concrete weeklyTargets (4-6 items), monthlyTargets (4-6 items), yearlyTargets (1-2 items), and measurable deadline goals.
            """.trimIndent()

            val response = withTimeout(60_000L) {
                roadmapModel.generateContent(prompt)
            }
            val rawJson = response.text
                ?: throw IllegalStateException("AI returned an empty study roadmap.")
            Result.success(parseRoadmapJson(rawJson))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI roadmap generation timed out", e)
            Result.failure(Exception("AI planner timed out after 60 seconds. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI roadmap generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun recoverMissedTargets(
        examGoal: String,
        todayDate: String,
        examDate: String,
        dailyStudyHours: Double,
        missedTasks: List<DailyTask>,
        upcomingTasks: List<DailyTask>
    ): Result<AiRecoveryPlan> {
        return try {
            val missedSummary = missedTasks.joinToString("\n") { task ->
                "- id=${task.id}, date=${task.date}, time=${task.startTime}-${task.endTime}, subject=${task.subjectName}, title=${task.title}, mins=${task.plannedMinutes}, priority=${task.priority}"
            }
            val upcomingSummary = upcomingTasks.take(15).joinToString("\n") { task ->
                "- date=${task.date}, time=${task.startTime}-${task.endTime}, title=${task.title}, mins=${task.plannedMinutes}"
            }

            val prompt = """
                You are a smart Missed Target Recovery optimizer for a student preparing for $examGoal (Exam Date: $examDate).
                Today's Date: $todayDate
                Daily Available Study Hours: $dailyStudyHours hours/day

                Incomplete / Missed Tasks to recover:
                $missedSummary

                Existing Upcoming Tasks (avoid overlapping time slots):
                $upcomingSummary

                Instructions:
                1. Reschedule every missed task ID across today ($todayDate) and the next 2 to 5 days so the student's daily workload stays realistic and under $dailyStudyHours hours/day.
                2. Prioritize foundational or HIGH-priority tasks first.
                3. Keep time slots clean in 24h HH:mm format (e.g. 17:00 to 18:00) without clashing with existing upcoming tasks.
                4. Return every missed task's exact originalTaskId in rescheduledTasks.
            """.trimIndent()

            val response = withTimeout(60_000L) {
                recoveryModel.generateContent(prompt)
            }
            val rawJson = response.text
                ?: throw IllegalStateException("AI returned an empty recovery plan.")
            Result.success(parseRecoveryJson(rawJson))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI missed target recovery timed out", e)
            Result.failure(Exception("Recovery optimization timed out after 60 seconds. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI missed target recovery failed", e)
            Result.failure(e)
        }
    }

    private fun parseRoadmapJson(jsonStr: String): AiGeneratedRoadmap {
        val root = JSONObject(jsonStr)
        val summary = root.optString("roadmapSummary", "Balanced exam roadmap generated.")
        val yearly = root.optJSONArray("yearlyTargets")?.let { arr ->
            (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
        } ?: emptyList()
        val monthly = root.optJSONArray("monthlyTargets")?.let { arr ->
            (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
        } ?: emptyList()
        val weekly = root.optJSONArray("weeklyTargets")?.let { arr ->
            (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
        } ?: emptyList()

        val subjects = mutableListOf<AiGeneratedSubject>()
        val subArr = root.optJSONArray("subjects")
        if (subArr != null) {
            for (i in 0 until subArr.length()) {
                val obj = subArr.getJSONObject(i)
                val chapArr = obj.optJSONArray("chapters")
                val chapters = mutableListOf<AiGeneratedChapter>()
                if (chapArr != null) {
                    for (j in 0 until chapArr.length()) {
                        val cObj = chapArr.getJSONObject(j)
                        val topicsArr = cObj.optJSONArray("topicNames")
                        val topicNames = if (topicsArr != null) {
                            (0 until topicsArr.length()).map { topicsArr.optString(it) }.filter { it.isNotBlank() }
                        } else emptyList()
                        chapters.add(
                            AiGeneratedChapter(
                                title = cObj.optString("title", "Chapter ${j + 1}"),
                                estimatedDays = cObj.optLong("estimatedDays", 5L).coerceAtLeast(1L),
                                dailyHours = cObj.optDouble("dailyHours", 1.5).coerceAtLeast(0.5),
                                topicsCount = cObj.optLong("topicsCount", topicNames.size.coerceAtLeast(3).toLong()),
                                topicNames = topicNames
                            )
                        )
                    }
                }
                subjects.add(
                    AiGeneratedSubject(
                        name = obj.optString("name", "Subject ${i + 1}"),
                        targetDays = obj.optLong("targetDays", 30L).coerceAtLeast(1L),
                        dailyHoursAllocated = obj.optDouble("dailyHoursAllocated", 2.0).coerceAtLeast(0.5),
                        priority = PriorityLevel.fromRaw(obj.optString("priority", "MEDIUM")),
                        chapters = chapters
                    )
                )
            }
        }

        val timetable = mutableListOf<AiTimetableSlot>()
        val ttArr = root.optJSONArray("todayTimetable")
        if (ttArr != null) {
            for (i in 0 until ttArr.length()) {
                val tObj = ttArr.getJSONObject(i)
                timetable.add(
                    AiTimetableSlot(
                        startTime = tObj.optString("startTime", "06:00"),
                        endTime = tObj.optString("endTime", "08:00"),
                        title = tObj.optString("title", "Study Session"),
                        subjectName = tObj.optString("subjectName", "General"),
                        taskType = TaskType.fromRaw(tObj.optString("taskType", "STUDY")),
                        priority = PriorityLevel.fromRaw(tObj.optString("priority", "MEDIUM")),
                        plannedMinutes = tObj.optLong("plannedMinutes", 60L).coerceIn(15L, 480L)
                    )
                )
            }
        }

        val goals = mutableListOf<AiGeneratedGoal>()
        val goalsArr = root.optJSONArray("goals")
        if (goalsArr != null) {
            for (i in 0 until goalsArr.length()) {
                val gObj = goalsArr.getJSONObject(i)
                goals.add(
                    AiGeneratedGoal(
                        title = gObj.optString("title", "Complete Milestone"),
                        category = GoalCategory.fromRaw(gObj.optString("category", "SUBJECT")),
                        targetDays = gObj.optLong("targetDays", 30L).coerceAtLeast(1L)
                    )
                )
            }
        }

        return AiGeneratedRoadmap(
            roadmapSummary = summary,
            yearlyTargets = yearly,
            monthlyTargets = monthly,
            weeklyTargets = weekly,
            subjects = subjects,
            todayTimetable = timetable,
            goals = goals
        )
    }

    private fun parseRecoveryJson(jsonStr: String): AiRecoveryPlan {
        val root = JSONObject(jsonStr)
        val summary = root.optString("recoverySummary", "Missed tasks balanced across upcoming days.")
        val items = mutableListOf<AiRescheduledTask>()
        val arr = root.optJSONArray("rescheduledTasks")
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                items.add(
                    AiRescheduledTask(
                        originalTaskId = obj.optString("originalTaskId", ""),
                        newDate = obj.optString("newDate", ""),
                        newStartTime = obj.optString("newStartTime", "17:00"),
                        newEndTime = obj.optString("newEndTime", "18:00"),
                        adjustedTitle = obj.optString("adjustedTitle", ""),
                        priority = PriorityLevel.fromRaw(obj.optString("priority", "HIGH")),
                        plannedMinutes = obj.optLong("plannedMinutes", 60L).coerceIn(15L, 480L)
                    )
                )
            }
        }
        return AiRecoveryPlan(recoverySummary = summary, rescheduledTasks = items)
    }
}
