package com.tunes.track_app

import android.graphics.drawable.Drawable

enum class TimeFrame(val label: String, val durationMs: Long, val isCalendarDay: Boolean = false) {
    ONE_HOUR("1h", 3_600_000L),
    SIX_HOURS("6h", 21_600_000L),
    TWELVE_HOURS("12h", 43_200_000L),
    TODAY("Today", 86_400_000L, isCalendarDay = true),
    ONE_WEEK("1W", 604_800_000L),
    TWO_WEEKS("2W", 1_209_600_000L),
    ONE_MONTH("1M", 2_592_000_000L)
}

data class UsageSession(
    val packageName: String,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val durationMs: Long
)

data class ChartDataPoint(
    val label: String,
    val foregroundTimeMs: Long,
    val backgroundTimeMs: Long
)

data class AppDetailStats(
    val packageName: String,
    val appName: String,
    val icon: Drawable?,
    val totalForegroundTimeMs: Long,
    val totalBackgroundTimeMs: Long,
    val sessions: List<UsageSession>,
    val chartData: List<ChartDataPoint>,
    val lastUsedMs: Long
)