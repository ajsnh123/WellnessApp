package com.example.wellnessapp.data

import android.content.Context
import com.example.wellnessapp.model.LoginResponse

// Author: ajsnh123
class SessionManager(context: Context) {

    private val prefs = context.getSharedPreferences("session", Context.MODE_PRIVATE)

    fun save(response: LoginResponse){
        with(prefs.edit()){
            putString("token", response.token)
            putString("display_name", response.user.displayName ?: response.user.username)
            apply()
        }
    }

    fun getToken(): String? {
        return prefs.getString("token", null)
    }

    fun getDisplayName(): String? {
        return prefs.getString("display_name", null)
    }

    fun isLoggedIn(): Boolean {
        return getToken() != null
    }

    fun clear() {
        with(prefs.edit()) {
            clear()
            apply()
        }
    }

}