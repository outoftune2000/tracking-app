package com.tunes.track_app

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat

class UsageTrackerService : Service() {

    companion object {
        private const val TAG = "UsageTrackerService"
        private const val CHECK_INTERVAL_MS = 60_000L
        private const val FOREGROUND_NOTIFICATION_ID = 1001
    }

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var usageStatsRepository: UsageStatsRepository
    private lateinit var sessionRepository: SessionRepository

    private val checkLimitsRunnable = object : Runnable {
        override fun run() {
            checkTimeLimits()
            handler.postDelayed(this, CHECK_INTERVAL_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "UsageTrackerService created")
        NotificationHelper.createNotificationChannel(this)
        usageStatsRepository = UsageStatsRepository(this)
        sessionRepository = SessionRepository(this)
        handler.post(checkLimitsRunnable)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "UsageTrackerService started")
        startForeground(FOREGROUND_NOTIFICATION_ID, createForegroundNotification())
        return START_STICKY
    }

    private fun createForegroundNotification(): Notification {
        return NotificationCompat.Builder(this, NotificationHelper.CHANNEL_ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.notification_tracking_active))
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(checkLimitsRunnable)
        Log.d(TAG, "UsageTrackerService destroyed")
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    private fun checkTimeLimits() {
        val trackedApps = SharedPrefsManager.getTrackedApps(this)

        for (packageName in trackedApps) {
            val limitMs = SharedPrefsManager.getTimeLimitMs(this, packageName)
            if (limitMs <= 0L) continue

            val usageStatsList = usageStatsRepository.getTodayUsageStats()
            val appStats = usageStatsList.find { it.packageName == packageName }
            val usedMs = appStats?.totalTimeInForeground ?: 0L

            if (usedMs >= limitMs) {
                if (!SharedPrefsManager.hasBeenNotifiedForLimit(this, packageName)) {
                    val appName = try {
                        packageManager.getApplicationLabel(
                            packageManager.getApplicationInfo(packageName, 0)
                        ).toString()
                    } catch (_: Exception) {
                        packageName
                    }

                    val limitFormatted = formatLimit(limitMs)
                    val notificationId = packageName.hashCode()
                    NotificationHelper.showLimitExceededNotification(
                        this,
                        appName,
                        packageName,
                        limitFormatted,
                        notificationId
                    )
                    SharedPrefsManager.markLimitNotified(this, packageName)
                }
            } else {
                SharedPrefsManager.clearLimitNotified(this, packageName)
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