package com.tunes.track_app

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import java.text.SimpleDateFormat
import java.util.*

class UsageDetailRepository(private val context: Context) {

    private val usageStatsManager: UsageStatsManager
        get() = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

    companion object {
        private const val TAG = "UsageDetailRepository"
    }

    fun getAppDetailStats(packageName: String, timeFrame: TimeFrame = TimeFrame.TWENTY_FOUR_HOURS): AppDetailStats {
        val appName = getAppName(packageName)
        val icon = getAppIcon(packageName)
        val now = System.currentTimeMillis()
        val startTime = now - timeFrame.durationMs

        val sessions = getSessions(packageName, startTime, now)
        val chartData = getChartData(packageName, timeFrame, startTime, now)
        val totalForeground = getForegroundTimeInRange(packageName, startTime, now)
        val totalBackground = estimateBackgroundTime(packageName, startTime, now, sessions)
        val lastUsed = getLastUsedTime(packageName, startTime, now)

        return AppDetailStats(
            packageName = packageName,
            appName = appName,
            icon = icon,
            totalForegroundTimeMs = totalForeground,
            totalBackgroundTimeMs = totalBackground,
            sessions = sessions,
            chartData = chartData,
            lastUsedMs = lastUsed
        )
    }

    fun getSessions(packageName: String, startTime: Long, endTime: Long): List<UsageSession> {
        val sessions = mutableListOf<UsageSession>()
        val events = usageStatsManager.queryEvents(startTime, endTime)
        var currentStart: Long = 0
        var inForeground = false

        while (events.hasNextEvent()) {
            val event = UsageEvents.Event()
            events.getNextEvent(event)

            if (event.packageName != packageName) continue

            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED,
                UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                    currentStart = event.timeStamp
                    inForeground = true
                }
                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                    if (inForeground && currentStart > 0) {
                        sessions.add(
                            UsageSession(
                                packageName = packageName,
                                startTimeMs = currentStart,
                                endTimeMs = event.timeStamp,
                                durationMs = event.timeStamp - currentStart
                            )
                        )
                        inForeground = false
                    }
                }
            }
        }

        return sessions.sortedByDescending { it.startTimeMs }
    }

    fun getChartData(packageName: String, timeFrame: TimeFrame, startTime: Long, endTime: Long): List<ChartDataPoint> {
        return when (timeFrame) {
            TimeFrame.ONE_HOUR -> getChartDataHourly(packageName, startTime, endTime, 5)
            TimeFrame.SIX_HOURS -> getChartDataHourly(packageName, startTime, endTime, 30)
            TimeFrame.TWELVE_HOURS -> getChartDataHourly(packageName, startTime, endTime, 60)
            TimeFrame.TWENTY_FOUR_HOURS -> getChartDataHourly(packageName, startTime, endTime, 120)
            TimeFrame.ONE_WEEK -> getChartDataDaily(packageName, 7)
            TimeFrame.TWO_WEEKS -> getChartDataDaily(packageName, 14)
            TimeFrame.ONE_MONTH -> getChartDataDaily(packageName, 30)
        }
    }

    private fun getChartDataHourly(packageName: String, startTime: Long, endTime: Long, intervalMinutes: Int): List<ChartDataPoint> {
        val result = mutableListOf<ChartDataPoint>()
        val intervalMs = intervalMinutes * 60_000L
        val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
        val cal = Calendar.getInstance()
        cal.timeInMillis = startTime
        cal.set(Calendar.MILLISECOND, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MINUTE, (cal.get(Calendar.MINUTE) / intervalMinutes) * intervalMinutes)

        var slotStart = cal.timeInMillis

        while (slotStart < endTime) {
            val slotEnd = minOf(slotStart + intervalMs, endTime)

            val events = usageStatsManager.queryEvents(slotStart, slotEnd)
            var fgTime = 0L
            var sessionStart: Long = 0
            var inFg = false

            while (events.hasNextEvent()) {
                val event = UsageEvents.Event()
                events.getNextEvent(event)
                if (event.packageName != packageName) continue

                when (event.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED,
                    UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                        sessionStart = event.timeStamp
                        inFg = true
                    }
                    UsageEvents.Event.ACTIVITY_PAUSED,
                    UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                        if (inFg && sessionStart > 0) {
                            fgTime += (event.timeStamp - sessionStart)
                            inFg = false
                        }
                    }
                }
            }

            result.add(
                ChartDataPoint(
                    label = timeFormat.format(Date(slotStart)),
                    foregroundTimeMs = fgTime,
                    backgroundTimeMs = 0L
                )
            )
            slotStart = slotEnd
        }

        return result
    }

    private fun getChartDataDaily(packageName: String, days: Int): List<ChartDataPoint> {
        val dayFormat = SimpleDateFormat("EEE", Locale.getDefault())
        val result = mutableListOf<ChartDataPoint>()
        val cal = Calendar.getInstance()

        for (i in days - 1 downTo 0) {
            val cal2 = Calendar.getInstance()
            cal2.add(Calendar.DAY_OF_YEAR, -i)
            cal2.set(Calendar.HOUR_OF_DAY, 0)
            cal2.set(Calendar.MINUTE, 0)
            cal2.set(Calendar.SECOND, 0)
            cal2.set(Calendar.MILLISECOND, 0)
            val dayStart = cal2.timeInMillis
            val dayEnd = dayStart + 86_400_000L

            val stats = usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                dayStart,
                dayEnd
            )

            val appStat = stats.find { it.packageName == packageName }
            val fgTime = appStat?.totalTimeInForeground ?: 0L

            result.add(
                ChartDataPoint(
                    label = dayFormat.format(Date(dayStart)),
                    foregroundTimeMs = fgTime,
                    backgroundTimeMs = 0L
                )
            )
        }

        return result
    }

    private fun getForegroundTimeInRange(packageName: String, startTime: Long, endTime: Long): Long {
        val stats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            startTime,
            endTime
        )
        return stats.filter { it.packageName == packageName }
            .sumOf { it.totalTimeInForeground }
    }

    private fun estimateBackgroundTime(packageName: String, startTime: Long, endTime: Long, sessions: List<UsageSession>): Long {
        if (sessions.isEmpty()) return 0L

        val events = usageStatsManager.queryEvents(startTime, endTime)
        var bgStart: Long = 0
        var totalBg = 0L

        while (events.hasNextEvent()) {
            val event = UsageEvents.Event()
            events.getNextEvent(event)

            if (event.packageName != packageName) continue

            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                    bgStart = event.timeStamp
                }
                UsageEvents.Event.ACTIVITY_RESUMED,
                UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                    if (bgStart > 0) {
                        totalBg += (event.timeStamp - bgStart)
                        bgStart = 0
                    }
                }
            }
        }

        if (bgStart > 0) {
            totalBg += (System.currentTimeMillis() - bgStart)
        }

        val totalFg = sessions.sumOf { it.durationMs }
        val totalFromSystem = getForegroundTimeInRange(packageName, startTime, endTime)
        if (totalFromSystem > totalFg + totalBg) {
            totalBg = totalFromSystem - totalFg
        }

        return maxOf(0L, totalBg)
    }

    private fun getLastUsedTime(packageName: String, startTime: Long, endTime: Long): Long {
        val stats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            startTime,
            endTime
        )
        return stats.filter { it.packageName == packageName }
            .maxOfOrNull { it.lastTimeUsed } ?: 0L
    }

    private fun getAppName(packageName: String): String {
        return try {
            context.packageManager.getApplicationLabel(
                context.packageManager.getApplicationInfo(packageName, 0)
            ).toString()
        } catch (e: Exception) {
            packageName
        }
    }

    private fun getAppIcon(packageName: String): android.graphics.drawable.Drawable? {
        return try {
            context.packageManager.getApplicationIcon(packageName)
        } catch (e: Exception) {
            null
        }
    }
}