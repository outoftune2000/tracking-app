package com.tunes.track_app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tunes.track_app.AppUsage
import com.tunes.track_app.SharedPrefsManager
import com.tunes.track_app.UsageStatsRepository
import com.tunes.track_app.SessionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class HomeUiState(
    val appUsageList: List<AppUsage> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
    val hasTrackedApps: Boolean = true
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val usageStatsRepository = UsageStatsRepository(application)
    private val sessionRepository = SessionRepository(application)

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    fun loadUsageData() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            try {
                withContext(Dispatchers.IO) {
                    sessionRepository.syncAndPruneAll()
                }

                val trackedApps = SharedPrefsManager.getTrackedApps(getApplication())

                if (trackedApps.isEmpty()) {
                    _uiState.value = HomeUiState(isLoading = false, hasTrackedApps = false)
                    return@launch
                }

                val appUsageList = withContext(Dispatchers.IO) {
                    val calendar = java.util.Calendar.getInstance()
                    val endTime = calendar.timeInMillis
                    calendar.set(java.util.Calendar.HOUR_OF_DAY, 0)
                    calendar.set(java.util.Calendar.MINUTE, 0)
                    calendar.set(java.util.Calendar.SECOND, 0)
                    calendar.set(java.util.Calendar.MILLISECOND, 0)
                    val startTime = calendar.timeInMillis

                    val usageStatsList = usageStatsRepository.getTodayUsageStats()
                    val launchCounts = usageStatsRepository.getLaunchCounts(startTime, endTime)

                    usageStatsList
                        .filter { trackedApps.contains(it.packageName) }
                        .groupBy { it.packageName }
                        .mapValues { entries -> entries.value.maxByOrNull { it.lastTimeUsed }!! }
                        .values
                        .map { stat ->
                            val launches = launchCounts[stat.packageName] ?: 0
                            usageStatsRepository.mapToAppUsage(stat, launches)
                        }
                        .sortedByDescending { it.timeSpentMs }
                }

                _uiState.value = HomeUiState(
                    appUsageList = appUsageList,
                    isLoading = false,
                    hasTrackedApps = true
                )
            } catch (e: Exception) {
                _uiState.value = HomeUiState(isLoading = false, error = e.message)
            }
        }
    }
}