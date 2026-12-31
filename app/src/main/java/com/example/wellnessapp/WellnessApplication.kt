package com.example.wellnessapp

import android.app.Application
import com.example.wellnessapp.data.SessionManager

// Author: ajsnh123
class WellnessApplication: Application() {

    override fun onCreate() {
        super.onCreate()
        session = SessionManager(this)
    }

    companion object {
        lateinit var session: SessionManager
    }
}