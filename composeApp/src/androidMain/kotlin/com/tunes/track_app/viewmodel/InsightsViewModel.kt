package com.tunes.track_app.viewmodel

import android.app.Application
import android.graphics.drawable.Drawable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tunes.track_app.AppInsight
import com.tunes.track_app.SharedPrefsManager
import com.tunes.track_app.UsageStatsRepository
import com.tunes.track_app.UsageDetailRepository
import com.tunes.track_app.SessionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class InsightsUiState(
    val insights: List<AppInsight> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
    val hasTrackedApps: Boolean = true
)

class InsightsViewModel(application: Application) : AndroidViewModel(application) {

    private val usageStatsRepository = UsageStatsRepository(application)
    private val usageDetailRepository = UsageDetailRepository(application)
    private val sessionRepository = SessionRepository(application)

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

                _uiState.value = InsightsUiState(
                    insights = insights,
                    isLoading = false,
                    hasTrackedApps = true
                )
            } catch (e: Exception) {
                _uiState.value = InsightsUiState(isLoading = false, error = e.message)
            }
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

    private fun getLaunchCount(stat: android.app.usage.UsageStats): Int {
        return try {
            val field = android.app.usage.UsageStats::class.java.getDeclaredField("launchCount")
            field.getInt(stat)
        } catch (_: Exception) {
            0
        }
    }

    private fun getStartOfDay(): Long {
        val cal = java.util.Calendar.getInstance()
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
        cal.set(java.util.Calendar.MINUTE, 0)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }
}