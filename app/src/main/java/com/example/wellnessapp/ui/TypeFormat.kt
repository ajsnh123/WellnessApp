// Author: ajsnh123
package com.example.wellnessapp.ui

import com.example.wellnessapp.R
import com.example.wellnessapp.model.SummaryDay

fun formatType(type: String): String {
    return type.lowercase().replaceFirstChar { it.uppercase() }
}

fun getTypeBadge(type: String): Int {
    return when (type) {
        "SLEEP" -> R.drawable.badge_sleep
        "EXERCISE" -> R.drawable.badge_exercise
        "WATER" -> R.drawable.badge_water
        else -> R.drawable.badge_mood
    }
}

fun averageMood(days: List<SummaryDay>): Double? {
    val moods = days.mapNotNull { it.mood }
    return if (moods.size < 3) null else roundNumber(moods.average())
}
