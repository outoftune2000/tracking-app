package com.tunes.track_app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tunes.track_app.AppDetailStats
import com.tunes.track_app.SharedPrefsManager
import com.tunes.track_app.TimeFrame
import com.tunes.track_app.UsageDetailRepository
import com.tunes.track_app.SessionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DetailUiState(
    val stats: AppDetailStats? = null,
    val isLoading: Boolean = true,
    val error: String? = null,
    val timeFrame: TimeFrame = TimeFrame.TODAY,
    val timeLimitMs: Long = 0L
)

class DetailViewModel(application: Application) : AndroidViewModel(application) {

    private val usageDetailRepository = UsageDetailRepository(application)
    private val sessionRepository = SessionRepository(application)

    private val _uiState = MutableStateFlow(DetailUiState())
    val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()

    private var packageName: String = ""

    fun setPackageName(pkg: String) {
        packageName = pkg
        loadDetailStats()
    }

    fun setTimeFrame(timeFrame: TimeFrame) {
        _uiState.value = _uiState.value.copy(timeFrame = timeFrame)
        loadDetailStats()
    }

    fun loadDetailStats() {
        if (packageName.isEmpty()) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            try {
                usageDetailRepository.setSessionRepository(sessionRepository)
                val stats = withContext(Dispatchers.IO) {
                    usageDetailRepository.getAppDetailStats(packageName, _uiState.value.timeFrame)
                }

                val timeLimitMs = SharedPrefsManager.getTimeLimitMs(getApplication(), packageName)

                _uiState.value = _uiState.value.copy(
                    stats = stats,
                    isLoading = false,
                    timeLimitMs = timeLimitMs
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun setTimeLimit(limitMs: Long) {
        if (packageName.isEmpty()) return
        val app = getApplication<Application>()
        if (limitMs > 0) {
            SharedPrefsManager.setTimeLimitMs(app, packageName, limitMs)
            SharedPrefsManager.clearLimitNotified(app, packageName)
        } else {
            SharedPrefsManager.removeTimeLimit(app, packageName)
        }
        _uiState.value = _uiState.value.copy(timeLimitMs = limitMs)
    }

    fun removeTimeLimit() {
        if (packageName.isEmpty()) return
        val app = getApplication<Application>()
        SharedPrefsManager.removeTimeLimit(app, packageName)
        _uiState.value = _uiState.value.copy(timeLimitMs = 0L)
    }
}