package com.tunes.track_app

import android.graphics.drawable.Drawable

/**
 * Data class representing usage statistics for a single app
 */
data class AppUsage(
    val packageName: String,
    val appName: String,
    val icon: Drawable?,
    val timeSpentMs: Long,
    val launchCount: Int,
    val lastUsed: Long
)