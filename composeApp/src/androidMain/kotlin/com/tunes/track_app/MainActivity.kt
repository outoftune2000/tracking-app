package com.tunes.track_app

import android.app.AlertDialog
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.appbar.MaterialToolbar

class MainActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var appAdapter: AppAdapter
    private var usageTrackerServiceIntent: Intent? = null
    private lateinit var usageStatsRepository: UsageStatsRepository
    private lateinit var emptyState: View

    companion object {
        private const val REQUEST_CODE_USAGE_ACCESS = 1001
        private const val REQUEST_CODE_APP_SELECTION = 1002
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val isDark = SharedPrefsManager.isDarkTheme(this)
        setTheme(if (isDark) R.style.Theme_TrackApp_Dark else R.style.Theme_TrackApp)

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)

        recyclerView = findViewById(R.id.recycler_view)
        emptyState = findViewById(R.id.empty_state)
        val fab = findViewById<FloatingActionButton>(R.id.fab)

        recyclerView.layoutManager = LinearLayoutManager(this)
        appAdapter = AppAdapter(mutableListOf()) { appUsage ->
            val intent = Intent(this, AppDetailActivity::class.java)
            intent.putExtra(AppDetailActivity.EXTRA_PACKAGE_NAME, appUsage.packageName)
            startActivity(intent)
        }
        recyclerView.adapter = appAdapter

        usageStatsRepository = UsageStatsRepository(this)

        fab.setOnClickListener {
            val intent = Intent(this, AppSelectionActivity::class.java)
            startActivityForResult(intent, REQUEST_CODE_APP_SELECTION)
        }

        if (hasUsageAccessPermission()) {
            startUsageTrackerService()
            loadUsageData()
        } else {
            requestUsageAccessPermission()
        }
    }

    override fun onResume() {
        super.onResume()
        if (hasUsageAccessPermission() && ::usageStatsRepository.isInitialized) {
            loadUsageData()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.action_settings) {
            startActivity(Intent(this, SettingsActivity::class.java))
            return true
        }
        return super.onOptionsItemSelected(item)
        }

    private fun hasUsageAccessPermission(): Boolean {
        val usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()
        val stats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            now - 1000 * 60 * 60 * 24,
            now
        )
        return stats != null && stats.isNotEmpty()
    }

    private fun requestUsageAccessPermission() {
        showPermissionExplanation()
    }

    private fun showPermissionExplanation() {
        AlertDialog.Builder(this)
            .setTitle(R.string.permission_title)
            .setMessage(R.string.permission_message)
            .setPositiveButton(R.string.go_to_settings) { _, _ ->
                val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                startActivityForResult(intent, REQUEST_CODE_USAGE_ACCESS)
            }
            .setNegativeButton(R.string.cancel) { _, _ ->
                Toast.makeText(this, R.string.permission_denied, Toast.LENGTH_LONG).show()
            }
            .setCancelable(false)
            .show()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            REQUEST_CODE_USAGE_ACCESS -> {
                if (hasUsageAccessPermission()) {
                    startUsageTrackerService()
                    loadUsageData()
                } else {
                    Toast.makeText(this, R.string.permission_denied, Toast.LENGTH_LONG).show()
                }
            }
            REQUEST_CODE_APP_SELECTION -> {
                if (resultCode == RESULT_OK) {
                    loadUsageData()
                }
            }
        }
    }

    private fun startUsageTrackerService() {
        usageTrackerServiceIntent = Intent(this, UsageTrackerService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(usageTrackerServiceIntent)
        } else {
            startService(usageTrackerServiceIntent)
        }
    }

    private fun stopUsageTrackerService() {
        usageTrackerServiceIntent?.let { stopService(it) }
    }

    private fun loadUsageData() {
        val trackedApps = SharedPrefsManager.getTrackedApps(this)

        if (trackedApps.isEmpty()) {
            recyclerView.visibility = View.GONE
            emptyState.visibility = View.VISIBLE
            appAdapter.updateData(mutableListOf())
            return
        }

        recyclerView.visibility = View.VISIBLE
        emptyState.visibility = View.GONE

        val usageStatsList = usageStatsRepository.getTodayUsageStats()
        val appUsageList = usageStatsList
            .filter { trackedApps.contains(it.packageName) }
            .map { usageStatsRepository.mapToAppUsage(it) }
            .sortedByDescending { it.timeSpentMs }
            .toMutableList()

        appAdapter.updateData(appUsageList)
    }

    override fun onDestroy() {
        super.onDestroy()
        stopUsageTrackerService()
    }
}