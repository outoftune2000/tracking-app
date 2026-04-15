package com.tunes.track_app

import android.content.Context
import android.content.SharedPreferences

object SharedPrefsManager {

    private const val PREFS_NAME = "track_app_prefs"
    private const val KEY_DARK_THEME = "dark_theme"
    private const val KEY_TRACKED_APPS = "tracked_apps"
    private const val KEY_TIME_LIMITS = "time_limits_ms"
    private const val KEY_NOTIFIED_LIMITS = "notified_limits"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun isDarkTheme(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_DARK_THEME, false)
    }

    fun setDarkTheme(context: Context, isDark: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_DARK_THEME, isDark).apply()
    }

    fun getTrackedApps(context: Context): Set<String> {
        return getPrefs(context).getStringSet(KEY_TRACKED_APPS, emptySet()) ?: emptySet()
    }

    fun setTrackedApps(context: Context, apps: Set<String>) {
        getPrefs(context).edit().putStringSet(KEY_TRACKED_APPS, apps).apply()
    }

    fun addTrackedApp(context: Context, packageName: String) {
        val current = getTrackedApps(context).toMutableSet()
        current.add(packageName)
        setTrackedApps(context, current)
    }

    fun removeTrackedApp(context: Context, packageName: String) {
        val current = getTrackedApps(context).toMutableSet()
        current.remove(packageName)
        setTrackedApps(context, current)
        removeTimeLimit(context, packageName)
    }

    fun getTimeLimitMs(context: Context, packageName: String): Long {
        return getPrefs(context).getLong(KEY_TIME_LIMITS + "_" + packageName, 0L)
    }

    fun setTimeLimitMs(context: Context, packageName: String, limitMs: Long) {
        getPrefs(context).edit().putLong(KEY_TIME_LIMITS + "_" + packageName, limitMs).apply()
    }

    fun removeTimeLimit(context: Context, packageName: String) {
        getPrefs(context).edit().remove(KEY_TIME_LIMITS + "_" + packageName).apply()
        clearLimitNotified(context, packageName)
    }

    fun hasTimeLimit(context: Context, packageName: String): Boolean {
        return getTimeLimitMs(context, packageName) > 0L
    }

    fun hasBeenNotifiedForLimit(context: Context, packageName: String): Boolean {
        return getPrefs(context).getBoolean(KEY_NOTIFIED_LIMITS + "_" + packageName, false)
    }

    fun markLimitNotified(context: Context, packageName: String) {
        getPrefs(context).edit().putBoolean(KEY_NOTIFIED_LIMITS + "_" + packageName, true).apply()
    }

    fun clearLimitNotified(context: Context, packageName: String) {
        getPrefs(context).edit().remove(KEY_NOTIFIED_LIMITS + "_" + packageName).apply()
    }
}