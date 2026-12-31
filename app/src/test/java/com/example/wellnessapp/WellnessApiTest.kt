package com.example.wellnessapp

import com.example.wellnessapp.model.LoginRequest
import com.example.wellnessapp.model.RecordRequest
import com.example.wellnessapp.model.RegisterRequest
import com.example.wellnessapp.network.ApiService
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.*
import org.junit.Assume.assumeNotNull
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.time.LocalDate
import java.util.UUID

// Author: Chen Qijiang
class WellnessApiTest {

    @Test
    fun accountAndRecordRoundTrip() {
        val url = System.getenv("WELLNESS_TEST_URL")
        assumeNotNull(url)
        var token = ""
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request().newBuilder()
            if (token.isNotEmpty()) request.header("Authorization", "Bearer $token")
            chain.proceed(request.build())
        }.build()
        val api = Retrofit.Builder()
            .baseUrl(url!!)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)

        runBlocking {
            val username = "test_" + UUID.randomUUID().toString().take(8)
            val password = UUID.randomUUID().toString()
            assertTrue(api.register(RegisterRequest(username, password)).isSuccessful)
            token = api.login(LoginRequest(username, password)).body()!!.token
            assertEquals(3, api.getGoals().body()!!.size)
            assertFalse(api.getPreferences().body()!!.allowAutoReminders)
            val input = RecordRequest("WATER", LocalDate.now().toString(), 250.0)
            val record = api.createRecord(input).body()!!
            assertEquals(input.recordDate, record.recordDate)
            assertEquals("ml", api.getRecord(record.id).body()!!.unit)
            assertTrue(api.updateRecord(record.id, input.copy(value = 500.0)).isSuccessful)
            val summary = api.getSummary().body()!!
            assertEquals(7, summary.days.size)
            assertEquals(500.0, summary.days.last().waterMl, 0.01)
            assertTrue(api.deleteRecord(record.id).isSuccessful)
            assertTrue(api.getRecords().body()!!.isEmpty())
            assertTrue(api.logout().isSuccessful)
            assertEquals(401, api.getRecords().code())
        }
    }
}
