package com.tunes.track_app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.tunes.track_app.TaskDao

class TrackAppDatabase private constructor(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        const val DATABASE_NAME = "track_app_db"
        private const val DATABASE_VERSION = 3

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
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL(TaskDao.CREATE_TABLE_TASKS)
            db.execSQL(TaskDao.CREATE_INDEX_TASKS_COMPLETED)
            db.execSQL(TaskDao.CREATE_INDEX_TASKS_CATEGORY)
            db.execSQL(TaskDao.CREATE_INDEX_TASKS_PRIORITY)
        }
    }

    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }
}