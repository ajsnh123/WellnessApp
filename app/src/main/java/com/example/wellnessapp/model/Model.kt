package com.example.wellnessapp.model

// Author: ajsnh123
data class RegisterRequest(
    val username: String,
    val password: String,
    val displayName: String? = null
)

// Author: ajsnh123
data class LoginRequest(
    val username: String,
    val password: String
)

// Author: ajsnh123
data class UserDto(
    val id: Long,
    val username: String,
    val displayName: String? = null
)

// Author: ajsnh123
data class LoginResponse(
    val token: String,
    val expiresAt: String,
    val user: UserDto
)

// Author: ajsnh123
data class ProblemDetails(
    val status: Int? = null,
    val title: String? = null,
    val errors: Map<String, List<String>>? = null
)

// Author: ajsnh123
data class HealthRecord(
    val id: Long,
    val recordType: String,
    val recordDate: String,
    val value: Double,
    val unit: String,
    val sleepKind: String? = null,
    val bedTime: String? = null,
    val wakeTime: String? = null,
    val exerciseType: String? = null,
    val note: String? = null,
    val sleepDetail: SleepDetail? = null,
    val createdAt: String,
    val updatedAt: String
)

// Author: ajsnh123
data class SleepDetail(
    val lightMinutes: Int? = null,
    val deepMinutes: Int? = null,
    val remMinutes: Int? = null,
    val deepContinuityScore: Int? = null,
    val awakeCount: Int? = null,
    val dataSource: String? = null
)

// Author: ajsnh123
data class RecordRequest(
    val recordType: String,
    val recordDate: String,
    val value: Double,
    val sleepKind: String? = null,
    val note: String? = null,
    val exerciseType: String? = null
)

// Author: ajsnh123
data class ChatRequest(
    val message: String
)

// Author: ajsnh123
data class ChatSource(
    val title: String,
    val page: Int?
)

// Author: ajsnh123
data class ChatResponse(
    val id: Long,
    val reply: String,
    val sources: List<ChatSource>,
    val createdAt: String
)

// Author: ajsnh123
data class ChatMessage(
    val id: Long,
    val role: String,
    val content: String,
    val sources: List<ChatSource>,
    val createdAt: String
)

// Author: ajsnh123
data class SummaryResponse(
    val from: String,
    val to: String,
    val days: List<SummaryDay>,
    val averages: SummaryAverages
)

// Author: ajsnh123
data class SummaryDay(
    val date: String,
    val sleepHours: Double,
    val napHours: Double,
    val exerciseMinutes: Double,
    val waterMl: Double,
    val mood: Double?
)

// Author: ajsnh123
data class SummaryAverages(
    val sleepHours: Double?,
    val sleepDays: Int,
    val exerciseMinutesPerWeek: Double,
    val waterMl: Double?,
    val waterDays: Int
)

// Author: ajsnh123
data class Goal(
    val goalType: String,
    val targetValue: Double,
    val unit: String,
    val active: Boolean
)

// Author: ajsnh123
data class GoalRequest(
    val goalType: String,
    val targetValue: Double,
    val active: Boolean
)

// Author: ajsnh123
data class AnalyseRequest(
    val focus: String? = null
)

// Author: ajsnh123
data class AgentRun(
    val runId: Long,
    val status: String,
    var summary: String?,
    val createdReminderIds: List<Long>,
    val pendingActionIds: List<Long>
)

// Author: ajsnh123
data class PendingAction(
    val id: Long,
    val actionType: String,
    val description: String,
    val status: String
)

// Author: ajsnh123
data class Reminder(
    val id: Long,
    val title: String,
    val remindTime: String,
    val repeatDaily: Boolean,
    val source: String
)

// Author: ajsnh123
data class Preferences(
    val allowAutoReminders: Boolean,
    val allowNotifications: Boolean,
    val reminderWindowStart: String,
    val reminderWindowEnd: String
)
