package com.example.wellnessapp.network

import com.example.wellnessapp.WellnessApplication
import okhttp3.Interceptor
import okhttp3.Response

// Author: ajsnh123
class AuthInterceptor : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val token = WellnessApplication.session.getToken()

        if (token == null) {
            return chain.proceed(chain.request())
        }

        val request = chain.request().newBuilder()
            .addHeader("Authorization", "Bearer $token")
            .build()

        return chain.proceed(request)
    }
}