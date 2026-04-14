package com.tunes.track_app

import android.content.Context
import android.content.SharedPreferences

object SharedPrefsManager {

    private const val PREFS_NAME = "track_app_prefs"
    private const val KEY_DARK_THEME = "dark_theme"
    private const val KEY_TRACKED_APPS = "tracked_apps"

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
    }
}