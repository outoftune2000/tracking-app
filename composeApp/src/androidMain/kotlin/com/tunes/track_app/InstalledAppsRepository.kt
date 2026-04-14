package com.tunes.track_app

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable

data class InstalledApp(
    val packageName: String,
    val appName: String,
    val icon: Drawable,
    val isTracked: Boolean
)

class InstalledAppsRepository(private val context: Context) {

    fun getInstalledApps(): List<InstalledApp> {
        val trackedApps = SharedPrefsManager.getTrackedApps(context)
        val pm = context.packageManager

        val launchIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val launchableApps = pm.queryIntentActivities(launchIntent, 0)
            .mapNotNull { resolveInfo ->
                val packageName = resolveInfo.activityInfo.packageName
                val appInfo = try {
                    pm.getApplicationInfo(packageName, 0)
                } catch (e: Exception) {
                    null
                }
                appInfo ?: return@mapNotNull null

                InstalledApp(
                    packageName = packageName,
                    appName = pm.getApplicationLabel(appInfo).toString(),
                    icon = try { pm.getApplicationIcon(appInfo) } catch (_: Exception) { pm.defaultActivityIcon },
                    isTracked = trackedApps.contains(packageName)
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.appName.lowercase() }

        return launchableApps
    }
}