package com.tunes.track_app

data class Goal(
    val id: Long = 0,
    val type: GoalType,
    val targetMinutes: Int,
    val isDaily: Boolean = true,
    val packageName: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

enum class GoalType(val label: String) {
    DAILY_SCREEN_TIME("Daily screen time"),
    APP_LIMIT("App time limit"),
    PRODUCTIVE_TIME("Productive time")
}