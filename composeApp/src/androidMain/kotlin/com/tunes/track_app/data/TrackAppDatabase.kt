package com.tunes.track_app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.tunes.track_app.TaskDao

class TrackAppDatabase private constructor(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        const val DATABASE_NAME = "track_app_db"
        private const val DATABASE_VERSION = 4

        @Volatile
        private var INSTANCE: TrackAppDatabase? = null

        fun getInstance(context: Context): TrackAppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = TrackAppDatabase(context.applicationContext)
                INSTANCE = instance
                instance
            }
        }

        const val TABLE_SESSIONS = "sessions"
        const val COLUMN_ID = "id"
        const val COLUMN_PACKAGE_NAME = "packageName"
        const val COLUMN_START_TIME_MS = "startTimeMs"
        const val COLUMN_END_TIME_MS = "endTimeMs"
        const val COLUMN_DURATION_MS = "durationMs"

        const val TABLE_TASKS = "tasks"
        const val COLUMN_TASK_ID = "id"
        const val COLUMN_TASK_TITLE = "title"
        const val COLUMN_TASK_DESCRIPTION = "description"
        const val COLUMN_TASK_CATEGORY = "category"
        const val COLUMN_TASK_PRIORITY = "priority"
        const val COLUMN_TASK_COMPLETED = "isCompleted"
        const val COLUMN_TASK_CREATED_AT = "createdAt"
        const val COLUMN_TASK_DUE_DATE = "dueDate"

        const val TABLE_GOALS = "goals"
        const val COLUMN_GOAL_ID = "id"
        const val COLUMN_GOAL_TYPE = "type"
        const val COLUMN_GOAL_TARGET_MINUTES = "targetMinutes"
        const val COLUMN_GOAL_IS_DAILY = "isDaily"
        const val COLUMN_GOAL_PACKAGE_NAME = "packageName"
        const val COLUMN_GOAL_CREATED_AT = "createdAt"

        const val TABLE_STREAKS = "streaks"
        const val COLUMN_STREAK_ID = "id"
        const val COLUMN_STREAK_GOAL_ID = "goalId"
        const val COLUMN_STREAK_CURRENT = "currentStreak"
        const val COLUMN_STREAK_LONGEST = "longestStreak"
        const val COLUMN_STREAK_LAST_DATE = "lastDate"

        const val CREATE_TABLE_GOALS = """
            CREATE TABLE IF NOT EXISTS goals (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                type TEXT NOT NULL,
                targetMinutes INTEGER NOT NULL,
                isDaily INTEGER NOT NULL DEFAULT 1,
                packageName TEXT,
                createdAt INTEGER NOT NULL
            )
        """

        const val CREATE_TABLE_STREAKS = """
            CREATE TABLE IF NOT EXISTS streaks (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                goalId INTEGER NOT NULL,
                currentStreak INTEGER NOT NULL DEFAULT 0,
                longestStreak INTEGER NOT NULL DEFAULT 0,
                lastDate TEXT NOT NULL,
                FOREIGN KEY(goalId) REFERENCES goals(id) ON DELETE CASCADE
            )
        """
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS $TABLE_SESSIONS (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_PACKAGE_NAME TEXT NOT NULL,
                $COLUMN_START_TIME_MS INTEGER NOT NULL,
                $COLUMN_END_TIME_MS INTEGER NOT NULL,
                $COLUMN_DURATION_MS INTEGER NOT NULL
            )
        """)
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_sessions_package ON $TABLE_SESSIONS ($COLUMN_PACKAGE_NAME)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_sessions_start ON $TABLE_SESSIONS ($COLUMN_START_TIME_MS)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_sessions_package_start ON $TABLE_SESSIONS ($COLUMN_PACKAGE_NAME, $COLUMN_START_TIME_MS)")

        db.execSQL(TaskDao.CREATE_TABLE_TASKS)
        db.execSQL(TaskDao.CREATE_INDEX_TASKS_COMPLETED)
        db.execSQL(TaskDao.CREATE_INDEX_TASKS_CATEGORY)
        db.execSQL(TaskDao.CREATE_INDEX_TASKS_PRIORITY)

        db.execSQL(CREATE_TABLE_GOALS)
        db.execSQL(CREATE_TABLE_STREAKS)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL(TaskDao.CREATE_TABLE_TASKS)
            db.execSQL(TaskDao.CREATE_INDEX_TASKS_COMPLETED)
            db.execSQL(TaskDao.CREATE_INDEX_TASKS_CATEGORY)
            db.execSQL(TaskDao.CREATE_INDEX_TASKS_PRIORITY)
        }
        if (oldVersion < 4) {
            db.execSQL(CREATE_TABLE_GOALS)
            db.execSQL(CREATE_TABLE_STREAKS)
        }
    }

    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }
}