package com.tunes.track_app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tunes.track_app.SharedPrefsManager
import com.tunes.track_app.Task
import com.tunes.track_app.TaskCategory
import com.tunes.track_app.TaskDao
import com.tunes.track_app.TaskSortBy
import com.tunes.track_app.data.TrackAppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class TasksUiState(
    val tasks: List<Task> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
    val filterCategory: TaskCategory? = null,
    val sortBy: TaskSortBy = TaskSortBy.PRIORITY_DESC,
    val showCompleted: Boolean = true,
    val pendingCount: Int = 0,
    val totalCount: Int = 0
)

class TasksViewModel(application: Application) : AndroidViewModel(application) {

    private val taskDao = TaskDao.getInstance(application)

    private val _uiState = MutableStateFlow(TasksUiState())
    val uiState: StateFlow<TasksUiState> = _uiState.asStateFlow()

    fun loadTasks() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            try {
                val state = _uiState.value
                val tasks = withContext(Dispatchers.IO) {
                    taskDao.getAll(
                        sortBy = state.sortBy,
                        filterCategory = state.filterCategory,
                        showCompleted = state.showCompleted
                    )
                }
                val totalPending = withContext(Dispatchers.IO) {
                    taskDao.getAll(showCompleted = false).size
                }
                val totalAll = withContext(Dispatchers.IO) {
                    taskDao.getAll().size
                }

                _uiState.value = _uiState.value.copy(
                    tasks = tasks,
                    isLoading = false,
                    pendingCount = totalPending,
                    totalCount = totalAll
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun toggleCompleted(task: Task) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                taskDao.toggleCompleted(task.id)
            }
            loadTasks()
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                taskDao.delete(taskId)
            }
            loadTasks()
        }
    }

    fun insertTask(task: Task) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                taskDao.insert(task)
            }
            loadTasks()
        }
    }

    fun updateTask(task: Task) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                taskDao.update(task)
            }
            loadTasks()
        }
    }

    fun setFilterCategory(category: TaskCategory?) {
        _uiState.value = _uiState.value.copy(filterCategory = category)
        loadTasks()
    }

    fun setSortBy(sortBy: TaskSortBy) {
        _uiState.value = _uiState.value.copy(sortBy = sortBy)
        loadTasks()
    }

    fun setShowCompleted(showCompleted: Boolean) {
        _uiState.value = _uiState.value.copy(showCompleted = showCompleted)
        loadTasks()
    }
}