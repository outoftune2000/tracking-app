package com.tunes.track_app

import android.content.ContentValues
import android.content.Context
import com.tunes.track_app.data.TrackAppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class TaskDao private constructor(private val context: Context) {

    private val dbHelper: TrackAppDatabase by lazy { TrackAppDatabase.getInstance(context) }

    companion object {
        @Volatile
        private var INSTANCE: TaskDao? = null

        fun getInstance(context: Context): TaskDao {
            return INSTANCE ?: synchronized(this) {
                TaskDao(context.applicationContext).also { INSTANCE = it }
            }
        }

        const val TABLE_TASKS = "tasks"
        const val COLUMN_TASK_ID = "id"
        const val COLUMN_TASK_TITLE = "title"
        const val COLUMN_TASK_DESCRIPTION = "description"
        const val COLUMN_TASK_CATEGORY = "category"
        const val COLUMN_TASK_PRIORITY = "priority"
        const val COLUMN_TASK_COMPLETED = "isCompleted"
        const val COLUMN_TASK_CREATED_AT = "createdAt"
        const val COLUMN_TASK_DUE_DATE = "dueDate"

        const val CREATE_TABLE_TASKS = """
            CREATE TABLE IF NOT EXISTS $TABLE_TASKS (
                $COLUMN_TASK_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_TASK_TITLE TEXT NOT NULL,
                $COLUMN_TASK_DESCRIPTION TEXT NOT NULL DEFAULT '',
                $COLUMN_TASK_CATEGORY INTEGER NOT NULL DEFAULT 1,
                $COLUMN_TASK_PRIORITY INTEGER NOT NULL DEFAULT 1,
                $COLUMN_TASK_COMPLETED INTEGER NOT NULL DEFAULT 0,
                $COLUMN_TASK_CREATED_AT INTEGER NOT NULL,
                $COLUMN_TASK_DUE_DATE INTEGER
            )
        """

        const val CREATE_INDEX_TASKS_COMPLETED = """
            CREATE INDEX IF NOT EXISTS idx_tasks_completed
            ON $TABLE_TASKS ($COLUMN_TASK_COMPLETED)
        """

        const val CREATE_INDEX_TASKS_CATEGORY = """
            CREATE INDEX IF NOT EXISTS idx_tasks_category
            ON $TABLE_TASKS ($COLUMN_TASK_CATEGORY)
        """

        const val CREATE_INDEX_TASKS_PRIORITY = """
            CREATE INDEX IF NOT EXISTS idx_tasks_priority
            ON $TABLE_TASKS ($COLUMN_TASK_PRIORITY)
        """
    }

    suspend fun insert(task: Task): Long = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_TASK_TITLE, task.title)
            put(COLUMN_TASK_DESCRIPTION, task.description)
            put(COLUMN_TASK_CATEGORY, task.category.ordinal)
            put(COLUMN_TASK_PRIORITY, task.priority.ordinal)
            put(COLUMN_TASK_COMPLETED, if (task.isCompleted) 1 else 0)
            put(COLUMN_TASK_CREATED_AT, task.createdAt)
            put(COLUMN_TASK_DUE_DATE, task.dueDate)
        }
        db.insert(TABLE_TASKS, null, values)
    }

    suspend fun update(task: Task) = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_TASK_TITLE, task.title)
            put(COLUMN_TASK_DESCRIPTION, task.description)
            put(COLUMN_TASK_CATEGORY, task.category.ordinal)
            put(COLUMN_TASK_PRIORITY, task.priority.ordinal)
            put(COLUMN_TASK_COMPLETED, if (task.isCompleted) 1 else 0)
            put(COLUMN_TASK_CREATED_AT, task.createdAt)
            put(COLUMN_TASK_DUE_DATE, task.dueDate)
        }
        db.update(TABLE_TASKS, values, "$COLUMN_TASK_ID = ?", arrayOf(task.id.toString()))
    }

    suspend fun delete(taskId: Long) = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        db.delete(TABLE_TASKS, "$COLUMN_TASK_ID = ?", arrayOf(taskId.toString()))
    }

    suspend fun getAll(
        sortBy: TaskSortBy = TaskSortBy.PRIORITY_DESC,
        filterCategory: TaskCategory? = null,
        showCompleted: Boolean = true
    ): List<Task> = withContext(Dispatchers.IO) {
        val db = dbHelper.readableDatabase

        val selection = buildString {
            if (!showCompleted) {
                append("$COLUMN_TASK_COMPLETED = 0")
            }
            if (filterCategory != null) {
                if (isNotEmpty()) append(" AND ")
                append("$COLUMN_TASK_CATEGORY = ${filterCategory.ordinal}")
            }
        }

        val orderBy = when (sortBy) {
            TaskSortBy.PRIORITY_DESC -> "$COLUMN_TASK_PRIORITY DESC, $COLUMN_TASK_CREATED_AT DESC"
            TaskSortBy.PRIORITY_ASC -> "$COLUMN_TASK_PRIORITY ASC, $COLUMN_TASK_CREATED_AT DESC"
            TaskSortBy.DUE_DATE -> "$COLUMN_TASK_DUE_DATE ASC, $COLUMN_TASK_PRIORITY DESC"
            TaskSortBy.CREATED_NEWEST -> "$COLUMN_TASK_CREATED_AT DESC"
            TaskSortBy.CREATED_OLDEST -> "$COLUMN_TASK_CREATED_AT ASC"
        }

        val cursor = db.query(
            TABLE_TASKS,
            null,
            selection.ifEmpty { null },
            null,
            null,
            null,
            orderBy
        )

        val tasks = mutableListOf<Task>()
        cursor.use {
            while (it.moveToNext()) {
                tasks.add(taskFromCursor(it))
            }
        }
        tasks
    }

    suspend fun toggleCompleted(taskId: Long): Task? = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        val cursor = db.query(
            TABLE_TASKS,
            null,
            "$COLUMN_TASK_ID = ?",
            arrayOf(taskId.toString()),
            null, null, null
        )

        var task: Task? = null
        cursor.use {
            if (it.moveToFirst()) {
                task = taskFromCursor(it)
            }
        }

        task?.let { t ->
            val updated = t.copy(isCompleted = !t.isCompleted)
            update(updated)
            updated
        }
    }

    private fun taskFromCursor(cursor: android.database.Cursor): Task {
        return Task(
            id = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_TASK_ID)),
            title = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TASK_TITLE)),
            description = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TASK_DESCRIPTION)),
            category = TaskCategory.fromOrdinal(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_TASK_CATEGORY))),
            priority = TaskPriority.fromOrdinal(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_TASK_PRIORITY))),
            isCompleted = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_TASK_COMPLETED)) == 1,
            createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_TASK_CREATED_AT)),
            dueDate = cursor.getColumnIndexOrThrow(COLUMN_TASK_DUE_DATE).let { idx ->
                if (cursor.isNull(idx)) null else cursor.getLong(idx)
            }
        )
    }
}

enum class TaskSortBy {
    PRIORITY_DESC,
    PRIORITY_ASC,
    DUE_DATE,
    CREATED_NEWEST,
    CREATED_OLDEST
}