package com.tunes.track_app.viewmodel

import android.app.Application
import android.graphics.drawable.Drawable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tunes.track_app.AppCategory
import com.tunes.track_app.AppInsight
import com.tunes.track_app.ChartDataPoint
import com.tunes.track_app.ComparisonData
import com.tunes.track_app.Goal
import com.tunes.track_app.GoalDao
import com.tunes.track_app.GoalType
import com.tunes.track_app.GoalWithStreak
import com.tunes.track_app.HeatmapCell
import com.tunes.track_app.SharedPrefsManager
import com.tunes.track_app.Streak
import com.tunes.track_app.UsageDetailRepository
import com.tunes.track_app.UsageStatsRepository
import com.tunes.track_app.SessionRepository
import com.tunes.track_app.FocusScoreCalculator
import com.tunes.track_app.ui.components.CategorySegment
import com.tunes.track_app.ui.components.TrendTimeFrame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

data class CategoryBreakdown(
    val category: AppCategory,
    val minutes: Long,
    val appName: String
)

data class InsightsUiState(
    val insights: List<AppInsight> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
    val hasTrackedApps: Boolean = true,
    val trendData: List<ChartDataPoint> = emptyList(),
    val selectedTimeFrame: TrendTimeFrame = TrendTimeFrame.ONE_WEEK,
    val categoryBreakdown: List<CategorySegment> = emptyList(),
    val heatmapData: List<HeatmapCell> = emptyList(),
    val focusScore: Int = 0,
    val comparisons: List<ComparisonData> = emptyList(),
    val goalsWithStreaks: List<GoalWithStreak> = emptyList()
)

class InsightsViewModel(application: Application) : AndroidViewModel(application) {

    private val usageStatsRepository = UsageStatsRepository(application)
    private val usageDetailRepository = UsageDetailRepository(application)
    private val sessionRepository = SessionRepository(application)
    private val goalDao = GoalDao.getInstance(application)

    private val _uiState = MutableStateFlow(InsightsUiState())
    val uiState: StateFlow<InsightsUiState> = _uiState.asStateFlow()

    fun loadInsights() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            try {
                val trackedApps = SharedPrefsManager.getTrackedApps(getApplication())

                if (trackedApps.isEmpty()) {
                    _uiState.value = InsightsUiState(isLoading = false, hasTrackedApps = false)
                    return@launch
                }

                withContext(Dispatchers.IO) {
                    sessionRepository.syncAndPruneAll()
                }

                val insights = withContext(Dispatchers.IO) {
                    buildInsights(trackedApps)
                }

                val trendData = withContext(Dispatchers.IO) {
                    buildTrendData(trackedApps, _uiState.value.selectedTimeFrame.days)
                }

                val categoryBreakdown = withContext(Dispatchers.IO) {
                    buildCategoryBreakdown(insights)
                }

                val heatmapData = withContext(Dispatchers.IO) {
                    buildHeatmapData(trackedApps)
                }

                val focusScore = withContext(Dispatchers.IO) {
                    calculateFocusScore(insights, trackedApps)
                }

                val comparisons = withContext(Dispatchers.IO) {
                    buildComparisons(trackedApps)
                }

                val goalsWithStreaks = withContext(Dispatchers.IO) {
                    loadGoalsWithStreaks()
                }

                _uiState.value = InsightsUiState(
                    insights = insights,
                    isLoading = false,
                    hasTrackedApps = true,
                    trendData = trendData,
                    selectedTimeFrame = _uiState.value.selectedTimeFrame,
                    categoryBreakdown = categoryBreakdown,
                    heatmapData = heatmapData,
                    focusScore = focusScore,
                    comparisons = comparisons,
                    goalsWithStreaks = goalsWithStreaks
                )
            } catch (e: Exception) {
                _uiState.value = InsightsUiState(isLoading = false, error = e.message)
            }
        }
    }

    fun setTimeFrame(timeFrame: TrendTimeFrame) {
        _uiState.value = _uiState.value.copy(selectedTimeFrame = timeFrame)
        viewModelScope.launch {
            try {
                val trackedApps = SharedPrefsManager.getTrackedApps(getApplication())
                val trendData = withContext(Dispatchers.IO) {
                    buildTrendData(trackedApps, timeFrame.days)
                }
                _uiState.value = _uiState.value.copy(trendData = trendData)
            } catch (_: Exception) { }
        }
    }

    fun addGoal(type: GoalType, targetMinutes: Int) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                goalDao.insertGoal(Goal(type = type, targetMinutes = targetMinutes, isDaily = true))
            }
            loadInsights()
        }
    }

    fun deleteGoal(goalId: Long) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                goalDao.deleteGoal(goalId)
            }
            loadInsights()
        }
    }

    private suspend fun buildInsights(trackedApps: Set<String>): List<AppInsight> {
        val insights = mutableListOf<AppInsight>()
        val usageStatsList = usageStatsRepository.getTodayUsageStats()
        val app = getApplication<Application>()

        for (pkg in trackedApps) {
            val stat = usageStatsList.filter { it.packageName == pkg }
                .maxByOrNull { it.lastTimeUsed }

            val fgTime = stat?.totalTimeInForeground ?: 0L
            val launches = stat?.let { getLaunchCount(it) } ?: 0

            val sessions = sessionRepository.getSessions(pkg, getStartOfDay(), System.currentTimeMillis())
            val longestSession = sessions.maxOfOrNull { it.durationMs } ?: 0L
            val lastUsed = stat?.lastTimeUsed ?: 0L

            val appName = try {
                app.packageManager.getApplicationLabel(
                    app.packageManager.getApplicationInfo(pkg, 0)
                ).toString()
            } catch (_: Exception) {
                pkg
            }

            val icon = try {
                app.packageManager.getApplicationIcon(pkg)
            } catch (_: Exception) {
                null
            }

            insights.add(
                AppInsight(
                    packageName = pkg,
                    appName = appName,
                    icon = icon,
                    foregroundMs = fgTime,
                    launchCount = launches,
                    longestSessionMs = longestSession,
                    lastUsedMs = lastUsed
                )
            )
        }

        insights.sortByDescending { it.foregroundMs }
        return insights
    }

    private suspend fun buildTrendData(trackedApps: Set<String>, days: Int): List<ChartDataPoint> {
        val cal = Calendar.getInstance()
        val endTime = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, -days)
        val startTime = cal.timeInMillis

        val usageStats = usageStatsRepository.getUsageStats(startTime, endTime)
        val dateFormat = java.text.SimpleDateFormat("EEE", java.util.Locale.getDefault())

        val dayBuckets = mutableMapOf<Long, Long>()

        cal.timeInMillis = System.currentTimeMillis()
        for (i in days - 1 downTo 0) {
            val dayCal = Calendar.getInstance()
            dayCal.add(Calendar.DAY_OF_YEAR, -i)
            dayCal.set(Calendar.HOUR_OF_DAY, 0)
            dayCal.set(Calendar.MINUTE, 0)
            dayCal.set(Calendar.SECOND, 0)
            dayCal.set(Calendar.MILLISECOND, 0)
            val dayStart = dayCal.timeInMillis
            val dayEnd = dayStart + 86_400_000L

            var totalMs = 0L
            for (stat in usageStats) {
                if (trackedApps.contains(stat.packageName)) {
                    if (stat.lastTimeUsed >= dayStart && stat.lastTimeUsed < dayEnd) {
                        totalMs += stat.totalTimeInForeground.coerceAtMost(dayEnd - dayStart)
                    }
                }
            }

            dayBuckets[dayStart] = totalMs
        }

        return dayBuckets.entries.sortedBy { it.key }.map { (dayStart, totalMs) ->
            ChartDataPoint(
                label = dateFormat.format(java.util.Date(dayStart)),
                foregroundTimeMs = totalMs,
                backgroundTimeMs = 0L
            )
        }
    }

    private suspend fun buildCategoryBreakdown(insights: List<AppInsight>): List<CategorySegment> {
        val categoryMinutes = mutableMapOf<AppCategory, Long>()
        for (insight in insights) {
            val category = AppCategory.fromPackageName(insight.packageName)
            categoryMinutes[category] = (categoryMinutes[category] ?: 0L) + insight.foregroundMs / 60000
        }

        val totalMinutes = categoryMinutes.values.sum().toFloat()
        if (totalMinutes == 0f) return emptyList()

        return categoryMinutes.entries.sortedByDescending { it.value }.map { (category, minutes) ->
            CategorySegment(
                label = category.label,
                color = category.color,
                minutes = minutes,
                fraction = minutes.toFloat() / totalMinutes
            )
        }
    }

    private suspend fun buildHeatmapData(trackedApps: Set<String>): List<HeatmapCell> {
        val days = 90
        val cells = mutableListOf<HeatmapCell>()
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val todayStart = cal.timeInMillis

        val startCal = Calendar.getInstance()
        startCal.add(Calendar.DAY_OF_YEAR, -(days - 1))
        startCal.set(Calendar.HOUR_OF_DAY, 0)
        startCal.set(Calendar.MINUTE, 0)
        startCal.set(Calendar.SECOND, 0)
        startCal.set(Calendar.MILLISECOND, 0)

        val usageStats = usageStatsRepository.getUsageStats(startCal.timeInMillis, System.currentTimeMillis())

        for (i in 0 until days) {
            val dayCal = Calendar.getInstance()
            dayCal.add(Calendar.DAY_OF_YEAR, -(days - 1 - i))
            dayCal.set(Calendar.HOUR_OF_DAY, 0)
            dayCal.set(Calendar.MINUTE, 0)
            dayCal.set(Calendar.SECOND, 0)
            dayCal.set(Calendar.MILLISECOND, 0)
            val dayStart = dayCal.timeInMillis
            val dayEnd = dayStart + 86_400_000L

            var totalMs = 0L
            for (stat in usageStats) {
                if (trackedApps.contains(stat.packageName)) {
                    if (stat.lastTimeUsed >= dayStart && stat.lastTimeUsed < dayEnd) {
                        totalMs += stat.totalTimeInForeground.coerceAtMost(86_400_000L)
                    }
                }
            }

            cells.add(
                HeatmapCell(
                    date = dayStart,
                    totalMinutes = totalMs / 60000,
                    isToday = dayStart == todayStart
                )
            )
        }

        return cells
    }

    private suspend fun calculateFocusScore(insights: List<AppInsight>, trackedApps: Set<String>): Int {
        val app = getApplication<Application>()
        var timeLimitsMet = 0
        var totalLimits = 0

        for (pkg in trackedApps) {
            if (SharedPrefsManager.hasTimeLimit(app, pkg)) {
                totalLimits++
                val limitMs = SharedPrefsManager.getTimeLimitMs(app, pkg)
                val insight = insights.find { it.packageName == pkg }
                if (insight != null && insight.foregroundMs <= limitMs) {
                    timeLimitsMet++
                }
            }
        }

        val productiveCategories = setOf(AppCategory.PRODUCTIVITY, AppCategory.EDUCATION, AppCategory.HEALTH)
        val productiveMinutes = insights
            .filter { AppCategory.fromPackageName(it.packageName) in productiveCategories }
            .sumOf { it.foregroundMs / 60000 }
            .toInt()
        val totalMinutes = insights.sumOf { it.foregroundMs / 60000 }.toInt()

        val appSwitches = insights.sumOf { it.launchCount }

        return FocusScoreCalculator.calculate(
            timeLimitsMet = timeLimitsMet,
            totalLimits = totalLimits,
            productiveMinutes = productiveMinutes,
            totalMinutes = totalMinutes,
            appSwitches = appSwitches
        )
    }

    private suspend fun buildComparisons(trackedApps: Set<String>): List<ComparisonData> {
        val app = getApplication<Application>()
        val cal = Calendar.getInstance()
        val currentEnd = cal.timeInMillis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val currentStart = cal.timeInMillis

        cal.timeInMillis = currentStart
        cal.add(Calendar.DAY_OF_YEAR, -7)
        val previousStart = cal.timeInMillis
        val previousEnd = currentStart

        val currentStats = usageStatsRepository.getUsageStats(currentStart, currentEnd)
        val previousStats = usageStatsRepository.getUsageStats(previousStart, previousEnd)

        val currentTotalMs = currentStats
            .filter { trackedApps.contains(it.packageName) }
            .sumOf { it.totalTimeInForeground }

        val previousTotalMs = previousStats
            .filter { trackedApps.contains(it.packageName) }
            .sumOf { it.totalTimeInForeground }

        val currentMostUsed = currentStats
            .filter { trackedApps.contains(it.packageName) }
            .maxByOrNull { it.totalTimeInForeground }?.totalTimeInForeground ?: 0L

        val previousMostUsed = previousStats
            .filter { trackedApps.contains(it.packageName) }
            .maxByOrNull { it.totalTimeInForeground }?.totalTimeInForeground ?: 0L

        val currentLaunches = usageStatsRepository.getLaunchCounts(currentStart, currentEnd)
            .filterKeys { trackedApps.contains(it) }
            .values.sum()

        val previousLaunches = usageStatsRepository.getLaunchCounts(previousStart, previousEnd)
            .filterKeys { trackedApps.contains(it) }
            .values.sum()

        return listOf(
            ComparisonData(
                label = "Screen time",
                currentValue = currentTotalMs,
                previousValue = previousTotalMs,
                lowerIsBetter = true
            ),
            ComparisonData(
                label = "Most used app",
                currentValue = currentMostUsed,
                previousValue = previousMostUsed,
                lowerIsBetter = true
            ),
            ComparisonData(
                label = "App switches",
                currentValue = currentLaunches.toLong(),
                previousValue = previousLaunches.toLong(),
                lowerIsBetter = true
            )
        )
    }

    private suspend fun loadGoalsWithStreaks(): List<GoalWithStreak> {
        val goals = goalDao.getAllGoals()
        return goals.map { goal ->
            val streak = goalDao.getStreakForGoal(goal.id)
            GoalWithStreak(goal = goal, streak = streak)
        }
    }

    private fun getLaunchCount(stat: android.app.usage.UsageStats): Int {
        return try {
            val field = android.app.usage.UsageStats::class.java.getDeclaredField("launchCount")
            field.getInt(stat)
        } catch (_: Exception) {
            0
        }
    }

    private fun getStartOfDay(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }
}