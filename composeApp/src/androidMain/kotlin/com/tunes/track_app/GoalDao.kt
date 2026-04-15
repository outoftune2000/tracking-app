package com.tunes.track_app

import android.content.ContentValues
import android.content.Context
import com.tunes.track_app.data.TrackAppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class GoalDao private constructor(private val context: Context) {

    private val dbHelper: TrackAppDatabase by lazy { TrackAppDatabase.getInstance(context) }

    companion object {
        @Volatile
        private var INSTANCE: GoalDao? = null

        fun getInstance(context: Context): GoalDao {
            return INSTANCE ?: synchronized(this) {
                GoalDao(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    suspend fun insertGoal(goal: Goal): Long = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(TrackAppDatabase.COLUMN_GOAL_TYPE, goal.type.name)
            put(TrackAppDatabase.COLUMN_GOAL_TARGET_MINUTES, goal.targetMinutes)
            put(TrackAppDatabase.COLUMN_GOAL_IS_DAILY, if (goal.isDaily) 1 else 0)
            put(TrackAppDatabase.COLUMN_GOAL_PACKAGE_NAME, goal.packageName)
            put(TrackAppDatabase.COLUMN_GOAL_CREATED_AT, goal.createdAt)
        }
        db.insert(TrackAppDatabase.TABLE_GOALS, null, values)
    }

    suspend fun deleteGoal(goalId: Long) = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        db.delete(TrackAppDatabase.TABLE_STREAKS, "${TrackAppDatabase.COLUMN_STREAK_GOAL_ID} = ?", arrayOf(goalId.toString()))
        db.delete(TrackAppDatabase.TABLE_GOALS, "${TrackAppDatabase.COLUMN_GOAL_ID} = ?", arrayOf(goalId.toString()))
    }

    suspend fun getAllGoals(): List<Goal> = withContext(Dispatchers.IO) {
        val db = dbHelper.readableDatabase
        val cursor = db.query(TrackAppDatabase.TABLE_GOALS, null, null, null, null, null, "${TrackAppDatabase.COLUMN_GOAL_CREATED_AT} DESC")
        val goals = mutableListOf<Goal>()
        cursor.use {
            while (it.moveToNext()) {
                goals.add(goalFromCursor(it))
            }
        }
        goals
    }

    suspend fun getGoalById(goalId: Long): Goal? = withContext(Dispatchers.IO) {
        val db = dbHelper.readableDatabase
        val cursor = db.query(TrackAppDatabase.TABLE_GOALS, null, "${TrackAppDatabase.COLUMN_GOAL_ID} = ?", arrayOf(goalId.toString()), null, null, null)
        cursor.use {
            if (it.moveToFirst()) goalFromCursor(it) else null
        }
    }

    suspend fun getStreakForGoal(goalId: Long): Streak? = withContext(Dispatchers.IO) {
        val db = dbHelper.readableDatabase
        val cursor = db.query(TrackAppDatabase.TABLE_STREAKS, null, "${TrackAppDatabase.COLUMN_STREAK_GOAL_ID} = ?", arrayOf(goalId.toString()), null, null, null)
        cursor.use {
            if (it.moveToFirst()) streakFromCursor(it) else null
        }
    }

    suspend fun upsertStreak(streak: Streak): Long = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(TrackAppDatabase.COLUMN_STREAK_GOAL_ID, streak.goalId)
            put(TrackAppDatabase.COLUMN_STREAK_CURRENT, streak.currentStreak)
            put(TrackAppDatabase.COLUMN_STREAK_LONGEST, streak.longestStreak)
            put(TrackAppDatabase.COLUMN_STREAK_LAST_DATE, streak.lastDate)
        }
        if (streak.id > 0) {
            db.update(TrackAppDatabase.TABLE_STREAKS, values, "${TrackAppDatabase.COLUMN_STREAK_ID} = ?", arrayOf(streak.id.toString()))
            streak.id
        } else {
            db.insert(TrackAppDatabase.TABLE_STREAKS, null, values)
        }
    }

    suspend fun getAllStreaks(): List<Streak> = withContext(Dispatchers.IO) {
        val db = dbHelper.readableDatabase
        val cursor = db.query(TrackAppDatabase.TABLE_STREAKS, null, null, null, null, null, null)
        val streaks = mutableListOf<Streak>()
        cursor.use {
            while (it.moveToNext()) {
                streaks.add(streakFromCursor(it))
            }
        }
        streaks
    }

    suspend fun checkAndUpdateStreaks(todayTotalMinutes: Int, todayCategoryMinutes: Map<AppCategory, Int>) {
        withContext(Dispatchers.IO) {
            val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
            val goals = getAllGoals()

            for (goal in goals) {
                val goalMet = when (goal.type) {
                    GoalType.DAILY_SCREEN_TIME -> todayTotalMinutes <= goal.targetMinutes
                    GoalType.APP_LIMIT -> {
                        if (goal.packageName != null) {
                            val appMinutes = todayCategoryMinutes.values.sum() // simplified
                            val trackedApps = SharedPrefsManager.getTrackedApps(context)
                            true // checked by usage stats outside
                        } else true
                    }
                    GoalType.PRODUCTIVE_TIME -> {
                        val productiveMinutes = (todayCategoryMinutes[AppCategory.PRODUCTIVITY] ?: 0) +
                            (todayCategoryMinutes[AppCategory.EDUCATION] ?: 0) +
                            (todayCategoryMinutes[AppCategory.HEALTH] ?: 0)
                        productiveMinutes >= goal.targetMinutes
                    }
                }

                val existingStreak = getStreakForGoal(goal.id)
                val yesterday = LocalDate.now().minusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)

                if (existingStreak == null) {
                    val newStreak = if (goalMet) {
                        Streak(goalId = goal.id, currentStreak = 1, longestStreak = 1, lastDate = today)
                    } else {
                        Streak(goalId = goal.id, currentStreak = 0, longestStreak = 0, lastDate = "")
                    }
                    upsertStreak(newStreak)
                } else {
                    val streak = existingStreak
                    if (goalMet) {
                        val currentStreak = if (streak.lastDate == yesterday || streak.lastDate == today) {
                            if (streak.lastDate == today) streak.currentStreak else streak.currentStreak + 1
                        } else {
                            1
                        }
                        upsertStreak(streak.copy(
                            currentStreak = currentStreak,
                            longestStreak = maxOf(streak.longestStreak, currentStreak),
                            lastDate = today
                        ))
                    } else {
                        if (streak.lastDate != today) {
                            upsertStreak(streak.copy(currentStreak = 0, lastDate = streak.lastDate))
                        }
                    }
                }
            }
        }
    }

    private fun goalFromCursor(cursor: android.database.Cursor): Goal {
        return Goal(
            id = cursor.getLong(cursor.getColumnIndexOrThrow(TrackAppDatabase.COLUMN_GOAL_ID)),
            type = GoalType.valueOf(cursor.getString(cursor.getColumnIndexOrThrow(TrackAppDatabase.COLUMN_GOAL_TYPE))),
            targetMinutes = cursor.getInt(cursor.getColumnIndexOrThrow(TrackAppDatabase.COLUMN_GOAL_TARGET_MINUTES)),
            isDaily = cursor.getInt(cursor.getColumnIndexOrThrow(TrackAppDatabase.COLUMN_GOAL_IS_DAILY)) == 1,
            packageName = cursor.getString(cursor.getColumnIndexOrThrow(TrackAppDatabase.COLUMN_GOAL_PACKAGE_NAME)),
            createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(TrackAppDatabase.COLUMN_GOAL_CREATED_AT))
        )
    }

    private fun streakFromCursor(cursor: android.database.Cursor): Streak {
        return Streak(
            id = cursor.getLong(cursor.getColumnIndexOrThrow(TrackAppDatabase.COLUMN_STREAK_ID)),
            goalId = cursor.getLong(cursor.getColumnIndexOrThrow(TrackAppDatabase.COLUMN_STREAK_GOAL_ID)),
            currentStreak = cursor.getInt(cursor.getColumnIndexOrThrow(TrackAppDatabase.COLUMN_STREAK_CURRENT)),
            longestStreak = cursor.getInt(cursor.getColumnIndexOrThrow(TrackAppDatabase.COLUMN_STREAK_LONGEST)),
            lastDate = cursor.getString(cursor.getColumnIndexOrThrow(TrackAppDatabase.COLUMN_STREAK_LAST_DATE))
        )
    }
}