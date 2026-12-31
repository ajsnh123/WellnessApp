// Author: ajsnh123
package com.example.wellnessapp.network

import com.example.wellnessapp.model.AgentRun
import com.example.wellnessapp.model.AnalyseRequest
import com.example.wellnessapp.model.ChatMessage
import com.example.wellnessapp.model.ChatRequest
import com.example.wellnessapp.model.ChatResponse
import com.example.wellnessapp.model.Goal
import com.example.wellnessapp.model.GoalRequest
import com.example.wellnessapp.model.HealthRecord
import com.example.wellnessapp.model.LoginRequest
import com.example.wellnessapp.model.LoginResponse
import com.example.wellnessapp.model.PendingAction
import com.example.wellnessapp.model.Preferences
import com.example.wellnessapp.model.RecordRequest
import com.example.wellnessapp.model.RegisterRequest
import com.example.wellnessapp.model.Reminder
import com.example.wellnessapp.model.SummaryResponse
import com.example.wellnessapp.model.UserDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface ApiService {
    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<UserDto>

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("api/auth/logout")
    suspend fun logout(): Response<Unit>

    @GET("api/records")
    suspend fun getRecords(): Response<List<HealthRecord>>

    @POST("api/records")
    suspend fun createRecord(@Body request: RecordRequest): Response<HealthRecord>

    @GET("api/records/{id}")
    suspend fun getRecord(@Path("id") id: Long): Response<HealthRecord>

    @PUT("api/records/{id}")
    suspend fun updateRecord(@Path("id") id: Long, @Body request: RecordRequest): Response<HealthRecord>

    @DELETE("api/records/{id}")
    suspend fun deleteRecord(@Path("id") id: Long): Response<Unit>

    @POST("api/chat")
    suspend fun sendMessage(@Body request: ChatRequest): Response<ChatResponse>

    @GET("api/chat/history")
    suspend fun getChatHistory(): Response<List<ChatMessage>>

    @GET("api/records/summary")
    suspend fun getSummary(): Response<SummaryResponse>

    @GET("api/goals")
    suspend fun getGoals(): Response<List<Goal>>

    @PUT("api/goals")
    suspend fun updateGoals(@Body request: List<GoalRequest>): Response<List<Goal>>

    @POST("api/agent/analyse")
    suspend fun analyse(@Body request: AnalyseRequest): Response<AgentRun>

    @GET("api/pending-actions")
    suspend fun getPendingActions(): Response<List<PendingAction>>

    @POST("api/pending-actions/{id}/approve")
    suspend fun approveAction(@Path("id") id: Long): Response<PendingAction>

    @POST("api/pending-actions/{id}/reject")
    suspend fun rejectAction(@Path("id") id: Long): Response<PendingAction>

    @GET("api/reminders")
    suspend fun getReminders(): Response<List<Reminder>>

    @DELETE("api/reminders/{id}")
    suspend fun deleteReminder(@Path("id") id: Long): Response<Unit>

    @GET("api/preferences")
    suspend fun getPreferences(): Response<Preferences>

    @PUT("api/preferences")
    suspend fun updatePreferences(@Body request: Preferences): Response<Preferences>
}
