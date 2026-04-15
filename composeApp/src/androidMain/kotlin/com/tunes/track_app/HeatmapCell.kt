package com.tunes.track_app

data class HeatmapCell(
    val date: Long,
    val totalMinutes: Long,
    val isToday: Boolean = false
)