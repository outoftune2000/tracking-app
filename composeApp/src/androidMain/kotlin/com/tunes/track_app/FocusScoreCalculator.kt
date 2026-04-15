package com.tunes.track_app

import androidx.compose.ui.graphics.Color

object FocusScoreCalculator {

    fun calculate(
        timeLimitsMet: Int,
        totalLimits: Int,
        productiveMinutes: Int,
        totalMinutes: Int,
        appSwitches: Int
    ): Int {
        if (totalMinutes == 0) return 0
        if (totalLimits == 0) {
            val limitsScore = 40
            val productivityRatio = productiveMinutes.toFloat() / totalMinutes.toFloat()
            val productivityScore = (productivityRatio * 50).toInt()
            val switchPenalty = minOf(appSwitches / 2, 10)
            return (limitsScore + productivityScore - switchPenalty).coerceIn(0, 100)
        }

        val limitsRatio = timeLimitsMet.toFloat() / totalLimits.toFloat()
        val limitsScore = (limitsRatio * 40).toInt()

        val productivityRatio = if (totalMinutes > 0) {
            productiveMinutes.toFloat() / totalMinutes.toFloat()
        } else 0f
        val productivityScore = (productivityRatio * 50).toInt()

        val switchPenalty = minOf(appSwitches / 2, 10)

        return (limitsScore + productivityScore - switchPenalty).coerceIn(0, 100)
    }

    fun getScoreLabel(score: Int): String {
        return when {
            score >= 90 -> "Excellent"
            score >= 75 -> "Great"
            score >= 60 -> "Good"
            score >= 40 -> "Fair"
            score >= 20 -> "Needs Work"
            else -> "Low Focus"
        }
    }

    fun getScoreColor(score: Int): Color {
        return when {
            score >= 75 -> Color(0xFF4CAF50)
            score >= 50 -> Color(0xFFFF9800)
            else -> Color(0xFFF44336)
        }
    }
}