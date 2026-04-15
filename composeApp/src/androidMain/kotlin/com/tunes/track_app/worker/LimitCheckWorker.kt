package com.tunes.track_app.worker

import android.app.usage.UsageStatsManager
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.tunes.track_app.NotificationHelper
import com.tunes.track_app.SharedPrefsManager
import com.tunes.track_app.UsageStatsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LimitCheckWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return withContext(Dispatchers.IO) {
            try {
                checkTimeLimits()
                Result.success()
            } catch (e: Exception) {
                Result.retry()
            }
        }
    }

    private fun checkTimeLimits() {
        val trackedApps = SharedPrefsManager.getTrackedApps(applicationContext)
        val usageStatsRepository = UsageStatsRepository(applicationContext)

        for (packageName in trackedApps) {
            val limitMs = SharedPrefsManager.getTimeLimitMs(applicationContext, packageName)
            if (limitMs <= 0L) continue

            val usageStatsList = usageStatsRepository.getTodayUsageStats()
            val appStats = usageStatsList.find { it.packageName == packageName }
            val usedMs = appStats?.totalTimeInForeground ?: 0L

            if (usedMs >= limitMs) {
                if (!SharedPrefsManager.hasBeenNotifiedForLimit(applicationContext, packageName)) {
                    val appName = try {
                        applicationContext.packageManager.getApplicationLabel(
                            applicationContext.packageManager.getApplicationInfo(packageName, 0)
                        ).toString()
                    } catch (_: Exception) {
                        packageName
                    }

                    val limitFormatted = formatLimit(limitMs)
                    val notificationId = packageName.hashCode()
                    NotificationHelper.showLimitExceededNotification(
                        applicationContext,
                        appName,
                        packageName,
                        limitFormatted,
                        notificationId
                    )
                    SharedPrefsManager.markLimitNotified(applicationContext, packageName)
                }
            } else {
                SharedPrefsManager.clearLimitNotified(applicationContext, packageName)
            }
        }
    }

    private fun formatLimit(limitMs: Long): String {
        val totalMinutes = limitMs / 60_000L
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
            hours > 0 -> "${hours}h"
            else -> "${minutes}m"
        }
    }
}