package com.tunes.track_app

import android.app.usage.UsageEvents
import android.app.usage.UsageStats
import android.app.usage.UsageStatsManager
import android.content.Context
import android.util.Log
import java.util.*

class UsageStatsRepository(private val context: Context) {

    private val usageStatsManager: UsageStatsManager
        get() = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

    companion object {
        private const val TAG = "UsageStatsRepository"
    }

    fun getUsageStats(startTime: Long, endTime: Long): List<UsageStats> {
        return usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            startTime,
            endTime
        )
    }

    fun getTodayUsageStats(): List<UsageStats> {
        val calendar = Calendar.getInstance()
        val endTime = calendar.timeInMillis
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val startTime = calendar.timeInMillis
        return getUsageStats(startTime, endTime)
    }

    fun getWeeklyUsageStats(): List<UsageStats> {
        val calendar = Calendar.getInstance()
        val endTime = calendar.timeInMillis
        calendar.add(Calendar.WEEK_OF_YEAR, -1)
        val startTime = calendar.timeInMillis
        return getUsageStats(startTime, endTime)
    }

    fun getLaunchCounts(startTime: Long, endTime: Long): Map<String, Int> {
        val launchCounts = mutableMapOf<String, Int>()
        val events = usageStatsManager.queryEvents(startTime, endTime)
        while (events.hasNextEvent()) {
            val event = UsageEvents.Event()
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            ) {
                val pkg = event.packageName
                launchCounts[pkg] = (launchCounts[pkg] ?: 0) + 1
            }
        }
        return launchCounts
    }

    fun mapToAppUsage(usageStats: UsageStats, launchCount: Int = 0): AppUsage {
        return AppUsage(
            packageName = usageStats.packageName,
            appName = getAppName(usageStats.packageName),
            icon = getAppIcon(usageStats.packageName),
            timeSpentMs = usageStats.totalTimeInForeground,
            launchCount = launchCount,
            lastUsed = usageStats.lastTimeUsed
        )
    }

    private fun getAppName(packageName: String): String {
        return try {
            context.packageManager.getApplicationLabel(
                context.packageManager.getApplicationInfo(packageName, 0)
            ).toString()
        } catch (e: Exception) {
            Log.w(TAG, "Could not get app name for $packageName", e)
            packageName
        }
    }

    private fun getAppIcon(packageName: String): android.graphics.drawable.Drawable? {
        return try {
            context.packageManager.getApplicationIcon(packageName)
        } catch (e: Exception) {
            Log.w(TAG, "Could not get app icon for $packageName", e)
            null
        }
    }
}