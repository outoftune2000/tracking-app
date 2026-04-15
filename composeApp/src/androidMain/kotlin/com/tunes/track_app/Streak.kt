package com.tunes.track_app

data class Streak(
    val id: Long = 0,
    val goalId: Long,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val lastDate: String = ""
)