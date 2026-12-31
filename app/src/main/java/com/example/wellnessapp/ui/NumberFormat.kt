// Author: ajsnh123
package com.example.wellnessapp.ui

fun formatNumber(value: Double): String {
    return if (value % 1 == 0.0) {
        value.toInt().toString()
    } else {
        value.toString()
    }
}

fun roundNumber(value: Double): Double {
    return Math.round(value * 10) / 10.0
}
