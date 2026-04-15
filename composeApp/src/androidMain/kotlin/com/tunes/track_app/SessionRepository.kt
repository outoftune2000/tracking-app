package com.tunes.track_app

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ContentValues
import android.content.Context
import com.tunes.track_app.data.TrackAppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SessionRepository(private val context: Context) {

    private val dbHelper by lazy { TrackAppDatabase.getInstance(context) }
    private val usageStatsManager: UsageStatsManager
        get() = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

    companion object {
        private const val TAG = "SessionRepository"
        private const val MAX_RETENTION_DAYS = 30
        private val RETENTION_CUTOFF_MS: Long = MAX_RETENTION_DAYS * 86_400_000L
        private const val MAX_BUDGET_BYTES: Long = 1024L * 1024L * 1024L
        private const val LOW_STORAGE_THRESHOLD_BYTES: Long = 5L * 1024L * 1024L * 1024L
        private const val LOW_STORAGE_BUDGET_FRACTION: Double = 0.15
        private const val ESTIMATED_ROW_BYTES: Long = 200
    }

    suspend fun syncAndPrune(packageName: String) {
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val startTime = now - 30L * 86_400_000L

            val sessions = querySystemSessions(packageName, startTime, now)
            if (sessions.isNotEmpty()) {
                insertAll(sessions)
            }

            val cutoff = System.currentTimeMillis() - RETENTION_CUTOFF_MS
            deleteOlderThan(cutoff)

            val trackedApps = SharedPrefsManager.getTrackedApps(context)
            val perAppLimit = getPerAppMaxSessions(trackedApps.size)
            trimToCount(packageName, perAppLimit)
        }
    }

    suspend fun syncAndPruneAll() {
        withContext(Dispatchers.IO) {
            val trackedApps = SharedPrefsManager.getTrackedApps(context)
            val cutoff = System.currentTimeMillis() - RETENTION_CUTOFF_MS

            deleteOlderThan(cutoff)

            val perAppLimit = getPerAppMaxSessions(trackedApps.size)
            val now = System.currentTimeMillis()
            val startTime = now - 30L * 86_400_000L

            for (pkg in trackedApps) {
                val sessions = querySystemSessions(pkg, startTime, now)
                if (sessions.isNotEmpty()) {
                    insertAll(sessions)
                }
                trimToCount(pkg, perAppLimit)
            }
        }
    }

    suspend fun getSessions(packageName: String, startTime: Long, endTime: Long): List<UsageSession> {
        return withContext(Dispatchers.IO) {
            val db = dbHelper.readableDatabase
            val sessions = mutableListOf<UsageSession>()

            val cursor = db.query(
                TrackAppDatabase.TABLE_SESSIONS,
                null,
                "${TrackAppDatabase.COLUMN_PACKAGE_NAME} = ? AND ${TrackAppDatabase.COLUMN_START_TIME_MS} >= ? AND ${TrackAppDatabase.COLUMN_END_TIME_MS} <= ?",
                arrayOf(packageName, startTime.toString(), endTime.toString()),
                null, null,
                "${TrackAppDatabase.COLUMN_START_TIME_MS} DESC"
            )

            cursor.use {
                while (it.moveToNext()) {
                    sessions.add(
                        UsageSession(
                            packageName = it.getString(it.getColumnIndexOrThrow(TrackAppDatabase.COLUMN_PACKAGE_NAME)),
                            startTimeMs = it.getLong(it.getColumnIndexOrThrow(TrackAppDatabase.COLUMN_START_TIME_MS)),
                            endTimeMs = it.getLong(it.getColumnIndexOrThrow(TrackAppDatabase.COLUMN_END_TIME_MS)),
                            durationMs = it.getLong(it.getColumnIndexOrThrow(TrackAppDatabase.COLUMN_DURATION_MS))
                        )
                    )
                }
            }

            sessions
        }
    }

    suspend fun getTotalForegroundMs(packageName: String, fromTime: Long, toTime: Long): Long {
        return withContext(Dispatchers.IO) {
            val db = dbHelper.readableDatabase
            val cursor = db.query(
                TrackAppDatabase.TABLE_SESSIONS,
                arrayOf("SUM(${TrackAppDatabase.COLUMN_DURATION_MS})"),
                "${TrackAppDatabase.COLUMN_PACKAGE_NAME} = ? AND ${TrackAppDatabase.COLUMN_START_TIME_MS} >= ? AND ${TrackAppDatabase.COLUMN_START_TIME_MS} < ?",
                arrayOf(packageName, fromTime.toString(), toTime.toString()),
                null, null, null
            )
            cursor.use {
                if (it.moveToFirst()) it.getLong(0) else 0L
            }
        }
    }

    private fun insertAll(sessions: List<UsageSession>) {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            for (session in sessions) {
                val values = ContentValues().apply {
                    put(TrackAppDatabase.COLUMN_PACKAGE_NAME, session.packageName)
                    put(TrackAppDatabase.COLUMN_START_TIME_MS, session.startTimeMs)
                    put(TrackAppDatabase.COLUMN_END_TIME_MS, session.endTimeMs)
                    put(TrackAppDatabase.COLUMN_DURATION_MS, session.durationMs)
                }
                db.insertWithOnConflict(
                    TrackAppDatabase.TABLE_SESSIONS,
                    null,
                    values,
                    android.database.sqlite.SQLiteDatabase.CONFLICT_IGNORE
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun deleteOlderThan(cutoffTime: Long): Int {
        val db = dbHelper.writableDatabase
        return db.delete(
            TrackAppDatabase.TABLE_SESSIONS,
            "${TrackAppDatabase.COLUMN_START_TIME_MS} < ?",
            arrayOf(cutoffTime.toString())
        )
    }

    private fun trimToCount(packageName: String, keepCount: Int): Int {
        val db = dbHelper.writableDatabase
        db.execSQL(
            """
            DELETE FROM ${TrackAppDatabase.TABLE_SESSIONS}
            WHERE ${TrackAppDatabase.COLUMN_PACKAGE_NAME} = ?
            AND ${TrackAppDatabase.COLUMN_ID} NOT IN (
                SELECT ${TrackAppDatabase.COLUMN_ID} FROM ${TrackAppDatabase.TABLE_SESSIONS}
                WHERE ${TrackAppDatabase.COLUMN_PACKAGE_NAME} = ?
                ORDER BY ${TrackAppDatabase.COLUMN_START_TIME_MS} DESC
                LIMIT ?
            )
            """.trimIndent(),
            arrayOf(packageName, packageName, keepCount.toString())
        )

        val cursor = db.query(
            TrackAppDatabase.TABLE_SESSIONS,
            arrayOf("COUNT(*)"),
            "${TrackAppDatabase.COLUMN_PACKAGE_NAME} = ?",
            arrayOf(packageName),
            null, null, null
        )
        cursor.use {
            if (it.moveToFirst()) return it.getInt(0)
        }
        return 0
    }

    private fun getPerAppMaxSessions(trackedAppCount: Int): Int {
        if (trackedAppCount == 0) return 0
        val budgetPerApp = getStorageBudgetBytes() / trackedAppCount
        return (budgetPerApp / ESTIMATED_ROW_BYTES).toInt().coerceAtLeast(100)
    }

    private fun getStorageBudgetBytes(): Long {
        val dbFile = context.getDatabasePath(TrackAppDatabase.DATABASE_NAME)
        val stat = android.os.StatFs(dbFile.parentFile?.absolutePath ?: context.filesDir.absolutePath)
        val availableBytes = stat.availableBytes
        return if (availableBytes < LOW_STORAGE_THRESHOLD_BYTES) {
            (availableBytes * LOW_STORAGE_BUDGET_FRACTION).toLong()
        } else {
            MAX_BUDGET_BYTES
        }
    }

    private fun querySystemSessions(packageName: String, startTime: Long, endTime: Long): List<UsageSession> {
        val sessions = mutableListOf<UsageSession>()
        val events = usageStatsManager.queryEvents(startTime, endTime)
        var currentStart: Long = 0
        var inForeground = false

        while (events.hasNextEvent()) {
            val event = UsageEvents.Event()
            events.getNextEvent(event)

            if (event.packageName != packageName) continue

            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED,
                UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                    currentStart = event.timeStamp
                    inForeground = true
                }
                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                    if (inForeground && currentStart > 0) {
                        sessions.add(
                            UsageSession(
                                packageName = packageName,
                                startTimeMs = currentStart,
                                endTimeMs = event.timeStamp,
                                durationMs = event.timeStamp - currentStart
                            )
                        )
                        inForeground = false
                    }
                }
            }
        }

        return sessions
    }
}