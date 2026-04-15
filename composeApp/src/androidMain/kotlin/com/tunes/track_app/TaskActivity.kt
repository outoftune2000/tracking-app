package com.tunes.track_app

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.floatingactionbutton.FloatingActionButton
import android.text.format.DateFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

class TaskActivity : AppCompatActivity() {

    private lateinit var taskDao: TaskDao
    private lateinit var taskAdapter: TaskAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyState: View
    private lateinit var categoryChipGroup: ChipGroup
    private lateinit var sortChipGroup: ChipGroup
    private lateinit var hideCompletedToggle: com.google.android.material.switchmaterial.SwitchMaterial
    private lateinit var taskCountText: TextView

    private var currentFilter: TaskCategory? = null
    private var currentSort: TaskSortBy = TaskSortBy.PRIORITY_DESC
    private var showCompleted: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        val isDark = SharedPrefsManager.isDarkTheme(this)
        setTheme(if (isDark) R.style.Theme_TrackApp_Dark else R.style.Theme_TrackApp)

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tasks)

        val fabBack = findViewById<FloatingActionButton>(R.id.fab_back)
        fabBack.setOnClickListener { finish() }

        taskDao = TaskDao.getInstance(this)

        recyclerView = findViewById(R.id.tasks_recycler)
        emptyState = findViewById(R.id.empty_state)
        categoryChipGroup = findViewById(R.id.category_chip_group)
        sortChipGroup = findViewById(R.id.sort_chip_group)
        hideCompletedToggle = findViewById(R.id.hide_completed_toggle)
        taskCountText = findViewById(R.id.task_count)

        val fab = findViewById<FloatingActionButton>(R.id.fab_add_task)

        recyclerView.layoutManager = LinearLayoutManager(this)
        taskAdapter = TaskAdapter(
            mutableListOf(),
            onTaskChecked = { task -> toggleTaskCompletion(task) },
            onTaskClicked = { task -> showEditTaskDialog(task) },
            onTaskLongPressed = { task -> confirmDeleteTask(task) }
        )
        recyclerView.adapter = taskAdapter

        setupCategoryChips()
        setupSortChips()

        hideCompletedToggle.setOnCheckedChangeListener { _, isChecked ->
            showCompleted = !isChecked
            loadTasks()
        }

        fab.setOnClickListener { showAddTaskDialog() }

        loadTasks()
    }

    override fun onResume() {
        super.onResume()
        loadTasks()
    }

    private fun setupCategoryChips() {
        val allChip = Chip(this).apply {
            text = getString(R.string.category_all)
            isCheckable = true
            isChecked = true
            setOnClickListener {
                currentFilter = null
                loadTasks()
            }
        }
        categoryChipGroup.addView(allChip)

        for (category in TaskCategory.entries) {
            val chip = Chip(this).apply {
                text = category.label
                isCheckable = true
                setOnClickListener {
                    currentFilter = category
                    loadTasks()
                }
            }
            categoryChipGroup.addView(chip)
        }
    }

    private fun setupSortChips() {
        val sortOptions = mapOf(
            TaskSortBy.PRIORITY_DESC to getString(R.string.sort_priority),
            TaskSortBy.DUE_DATE to getString(R.string.sort_due_date),
            TaskSortBy.CREATED_NEWEST to getString(R.string.sort_newest),
            TaskSortBy.CREATED_OLDEST to getString(R.string.sort_oldest)
        )

        sortOptions.entries.forEach { (sortBy, label) ->
            val chip = Chip(this).apply {
                text = label
                isCheckable = true
                if (sortBy == TaskSortBy.PRIORITY_DESC) isChecked = true
                setOnClickListener {
                    currentSort = sortBy
                    loadTasks()
                }
            }
            sortChipGroup.addView(chip)
        }
    }

    private fun loadTasks() {
        lifecycleScope.launch {
            val tasks = withContext(Dispatchers.IO) {
                taskDao.getAll(
                    sortBy = currentSort,
                    filterCategory = currentFilter,
                    showCompleted = showCompleted
                ).toMutableList()
            }

            taskAdapter.updateData(tasks)

            val totalPending = withContext(Dispatchers.IO) {
                taskDao.getAll(showCompleted = false).size
            }
            val totalAll = withContext(Dispatchers.IO) {
                taskDao.getAll().size
            }
            taskCountText.text = getString(R.string.task_count_format, totalPending, totalAll)

            if (tasks.isEmpty()) {
                recyclerView.visibility = View.GONE
                emptyState.visibility = View.VISIBLE
            } else {
                recyclerView.visibility = View.VISIBLE
                emptyState.visibility = View.GONE
            }
        }
    }

    private fun toggleTaskCompletion(task: Task) {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                taskDao.toggleCompleted(task.id)
            }
            loadTasks()
        }
    }

    private fun confirmDeleteTask(task: Task): Boolean {
        AlertDialog.Builder(this)
            .setTitle(R.string.delete_task)
            .setMessage(getString(R.string.delete_task_confirm, task.title))
            .setPositiveButton(R.string.delete) { _, _ ->
                lifecycleScope.launch {
                    withContext(Dispatchers.IO) {
                        taskDao.delete(task.id)
                    }
                    taskAdapter.removeTask(task.id)
                    loadTasks()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
        return true
    }

    private fun showAddTaskDialog() {
        showTaskDialog(null)
    }

    private fun showEditTaskDialog(task: Task) {
        showTaskDialog(task)
    }

    private fun showTaskDialog(existingTask: Task?) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_task, null)
        val titleInput = dialogView.findViewById<EditText>(R.id.input_task_title)
        val descInput = dialogView.findViewById<EditText>(R.id.input_task_description)
        val categoryGroup = dialogView.findViewById<ChipGroup>(R.id.dialog_category_chip_group)
        val priorityGroup = dialogView.findViewById<ChipGroup>(R.id.dialog_priority_chip_group)
        val dueDateText = dialogView.findViewById<TextView>(R.id.due_date_text)
        val clearDateBtn = dialogView.findViewById<TextView>(R.id.clear_date_btn)

        var selectedCategory: TaskCategory = existingTask?.category ?: TaskCategory.PERSONAL
        var selectedPriority: TaskPriority = existingTask?.priority ?: TaskPriority.MEDIUM
        var selectedDueDate: Long? = existingTask?.dueDate

        for (category in TaskCategory.entries) {
            val chip = Chip(this).apply {
                text = category.label
                isCheckable = true
                isChecked = category == selectedCategory
                setOnClickListener { selectedCategory = category }
            }
            categoryGroup.addView(chip)
        }

        val priorityLabels = mapOf(
            TaskPriority.LOW to getString(R.string.priority_low),
            TaskPriority.MEDIUM to getString(R.string.priority_medium),
            TaskPriority.HIGH to getString(R.string.priority_high)
        )

        for ((priority, label) in priorityLabels) {
            val chip = Chip(this).apply {
                text = label
                isCheckable = true
                isChecked = priority == selectedPriority
                setOnClickListener { selectedPriority = priority }
            }
            priorityGroup.addView(chip)
        }

        if (selectedDueDate != null) {
            dueDateText.text = DateFormat.getDateFormat(this).format(java.util.Date(selectedDueDate))
            clearDateBtn.visibility = View.VISIBLE
        }

        dueDateText.setOnClickListener {
            val calendar = Calendar.getInstance()
            if (selectedDueDate != null) {
                calendar.timeInMillis = selectedDueDate!!
            }
            DatePickerDialog(
                this,
                { _, year, month, dayOfMonth ->
                    calendar.set(year, month, dayOfMonth)
                    selectedDueDate = calendar.timeInMillis
                    val date = selectedDueDate
                    if (date != null) {
                        dueDateText.text = DateFormat.getDateFormat(this).format(java.util.Date(date))
                    }
                    clearDateBtn.visibility = View.VISIBLE
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        clearDateBtn.setOnClickListener {
            selectedDueDate = null
            dueDateText.text = getString(R.string.set_due_date)
            clearDateBtn.visibility = View.GONE
        }

        existingTask?.let {
            titleInput.setText(it.title)
            descInput.setText(it.description)
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle(if (existingTask != null) getString(R.string.edit_task) else getString(R.string.add_task))
            .setView(dialogView)
            .setPositiveButton(if (existingTask != null) getString(R.string.save) else getString(R.string.add_task_add)) { _, _ ->
                val title = titleInput.text.toString().trim()
                if (title.isNotBlank()) {
                    val description = descInput.text.toString().trim()
                    if (existingTask != null) {
                        val updated = existingTask.copy(
                            title = title,
                            description = description,
                            category = selectedCategory,
                            priority = selectedPriority,
                            dueDate = selectedDueDate
                        )
                        lifecycleScope.launch {
                            withContext(Dispatchers.IO) {
                                taskDao.update(updated)
                            }
                            loadTasks()
                        }
                    } else {
                        val newTask = Task(
                            title = title,
                            description = description,
                            category = selectedCategory,
                            priority = selectedPriority,
                            dueDate = selectedDueDate
                        )
                        lifecycleScope.launch {
                            withContext(Dispatchers.IO) {
                                taskDao.insert(newTask)
                            }
                            loadTasks()
                        }
                    }
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .create()

        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.9).toInt(),
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }
}