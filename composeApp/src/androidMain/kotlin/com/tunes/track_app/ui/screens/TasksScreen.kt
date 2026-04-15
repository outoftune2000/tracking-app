package com.tunes.track_app.ui.screens

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tunes.track_app.R
import com.tunes.track_app.Task
import com.tunes.track_app.TaskCategory
import com.tunes.track_app.TaskPriority
import com.tunes.track_app.TaskSortBy
import com.tunes.track_app.viewmodel.TasksViewModel
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    fabEvent: Long = 0L,
    bottomPadding: PaddingValues = PaddingValues()
) {
    val context = LocalContext.current
    val viewModel = remember { TasksViewModel(context.applicationContext as android.app.Application) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var showAddDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.loadTasks()
    }

    LaunchedEffect(fabEvent) {
        if (fabEvent > 0L) {
            showAddDialog = true
        }
    }

    if (showAddDialog) {
        AddTaskDialog(
            existingTask = null,
            onDismiss = { showAddDialog = false },
            onConfirm = { task ->
                viewModel.insertTask(task)
                showAddDialog = false
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(context.getString(R.string.tasks)) })
        }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding).padding(bottom = bottomPadding.calculateBottomPadding())) {
            Text(
                text = context.getString(R.string.task_count_format, uiState.pendingCount, uiState.totalCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = uiState.filterCategory == null,
                    onClick = { viewModel.setFilterCategory(null) },
                    label = { Text(context.getString(R.string.category_all)) }
                )
                TaskCategory.entries.forEach { category ->
                    FilterChip(
                        selected = uiState.filterCategory == category,
                        onClick = { viewModel.setFilterCategory(category) },
                        label = { Text(category.label) }
                    )
                }
            }

            Spacer(modifier = Modifier.size(4.dp))

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val sortOptions = mapOf(
                    TaskSortBy.PRIORITY_DESC to context.getString(R.string.sort_priority),
                    TaskSortBy.DUE_DATE to context.getString(R.string.sort_due_date),
                    TaskSortBy.CREATED_NEWEST to context.getString(R.string.sort_newest),
                    TaskSortBy.CREATED_OLDEST to context.getString(R.string.sort_oldest)
                )
                sortOptions.forEach { (sortBy, label) ->
                    FilterChip(
                        selected = uiState.sortBy == sortBy,
                        onClick = { viewModel.setSortBy(sortBy) },
                        label = { Text(label) }
                    )
                }
            }

            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Switch(
                    checked = !uiState.showCompleted,
                    onCheckedChange = { viewModel.setShowCompleted(!it) }
                )
                Text(context.getString(R.string.hide_completed), style = MaterialTheme.typography.bodyMedium)
            }

            when {
                uiState.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                uiState.tasks.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(96.dp), tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f))
                            Spacer(modifier = Modifier.size(16.dp))
                            Text(context.getString(R.string.no_tasks_title), style = MaterialTheme.typography.headlineSmall)
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(context.getString(R.string.no_tasks_message), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 32.dp))
                        }
                    }
                }
                else -> {
                    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
                        items(uiState.tasks, key = { it.id }) { task ->
                            TaskItem(
                                task = task,
                                onChecked = { viewModel.toggleCompleted(task) },
                                onDelete = { viewModel.deleteTask(task.id) },
                                onClick = { showAddDialog = true }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TaskItem(
    task: Task,
    onChecked: (Task) -> Unit,
    onDelete: () -> Unit,
    onClick: () -> Unit
) {
    val priorityColor = when (task.priority) {
        TaskPriority.HIGH -> MaterialTheme.colorScheme.error
        TaskPriority.MEDIUM -> MaterialTheme.colorScheme.tertiary
        TaskPriority.LOW -> MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = { onChecked(task) }
            )
            androidx.compose.foundation.Canvas(
                modifier = Modifier.size(8.dp)
            ) {
                drawCircle(color = priorityColor)
            }
            Spacer(modifier = Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (task.isCompleted) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onSurface
                )
                if (task.description.isNotBlank()) {
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (task.isCompleted) 0.5f else 1f)
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = task.category.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    task.dueDate?.let { dueDate ->
                        val dateFormat = DateFormat.getDateFormat(LocalContext.current)
                        val isOverdue = !task.isCompleted && dueDate < System.currentTimeMillis()
                        Text(
                            text = dateFormat.format(java.util.Date(dueDate)),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun AddTaskDialog(
    existingTask: Task?,
    onDismiss: () -> Unit,
    onConfirm: (Task) -> Unit
) {
    var title by remember { mutableStateOf(existingTask?.title ?: "") }
    var description by remember { mutableStateOf(existingTask?.description ?: "") }
    var selectedCategory by remember { mutableStateOf(existingTask?.category ?: TaskCategory.PERSONAL) }
    var selectedPriority by remember { mutableStateOf(existingTask?.priority ?: TaskPriority.MEDIUM) }
    var selectedDueDate by remember { mutableStateOf(existingTask?.dueDate) }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingTask != null) "Edit Task" else "Add Task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true
                )
                androidx.compose.material3.OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    maxLines = 3
                )
                Text("Category", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TaskCategory.entries.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(category.label) }
                        )
                    }
                }
                Text("Priority", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    mapOf(
                        TaskPriority.LOW to "Low",
                        TaskPriority.MEDIUM to "Medium",
                        TaskPriority.HIGH to "High"
                    ).forEach { (priority, label) ->
                        FilterChip(
                            selected = selectedPriority == priority,
                            onClick = { selectedPriority = priority },
                            label = { Text(label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(
                onClick = {
                    if (title.isNotBlank()) {
                        onConfirm(
                            if (existingTask != null) {
                                existingTask.copy(
                                    title = title,
                                    description = description,
                                    category = selectedCategory,
                                    priority = selectedPriority,
                                    dueDate = selectedDueDate
                                )
                            } else {
                                Task(
                                    title = title,
                                    description = description,
                                    category = selectedCategory,
                                    priority = selectedPriority,
                                    dueDate = selectedDueDate
                                )
                            }
                        )
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}