package com.tunes.track_app

import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.ValueFormatter
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AppInsight(
    val packageName: String,
    val appName: String,
    val icon: Drawable?,
    val foregroundMs: Long,
    val launchCount: Int,
    val longestSessionMs: Long,
    val lastUsedMs: Long
)

class InsightsActivity : AppCompatActivity() {

    private lateinit var usageStatsRepository: UsageStatsRepository
    private lateinit var usageDetailRepository: UsageDetailRepository
    private lateinit var sessionRepository: SessionRepository

    private lateinit var barChart: BarChart
    private lateinit var mostUsedLayout: LinearLayout
    private lateinit var leastUsedLayout: LinearLayout
    private lateinit var mostLaunchedLayout: LinearLayout
    private lateinit var longestSessionLayout: LinearLayout
    private lateinit var emptyState: View
    private lateinit var contentScroll: View

    override fun onCreate(savedInstanceState: Bundle?) {
        val isDark = SharedPrefsManager.isDarkTheme(this)
        setTheme(if (isDark) R.style.Theme_TrackApp_Dark else R.style.Theme_TrackApp)

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_insights)

        val fabBack = findViewById<FloatingActionButton>(R.id.fab_back)
        fabBack.setOnClickListener { finish() }

        usageStatsRepository = UsageStatsRepository(this)
        usageDetailRepository = UsageDetailRepository(this)
        sessionRepository = SessionRepository(this)
        usageDetailRepository.setSessionRepository(sessionRepository)

        barChart = findViewById(R.id.bar_chart)
        mostUsedLayout = findViewById(R.id.stat_most_used)
        leastUsedLayout = findViewById(R.id.stat_least_used)
        mostLaunchedLayout = findViewById(R.id.stat_most_launched)
        longestSessionLayout = findViewById(R.id.stat_longest_session)
        emptyState = findViewById(R.id.insights_empty_state)
        contentScroll = findViewById(R.id.insights_content)

        loadInsights()
    }

    override fun onResume() {
        super.onResume()
        loadInsights()
    }

    private fun loadInsights() {
        val trackedApps = SharedPrefsManager.getTrackedApps(this)
        if (trackedApps.isEmpty()) {
            emptyState.visibility = View.VISIBLE
            contentScroll.visibility = View.GONE
            return
        }

        emptyState.visibility = View.GONE
        contentScroll.visibility = View.VISIBLE

        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                sessionRepository.syncAndPruneAll()
            }

            val insights = buildInsights(trackedApps)
            setupChart(insights)
            setupStats(insights)
        }
    }

    private suspend fun buildInsights(trackedApps: Set<String>): List<AppInsight> {
        val insights = mutableListOf<AppInsight>()
        val usageStatsList = usageStatsRepository.getTodayUsageStats()

        for (pkg in trackedApps) {
            val stat = usageStatsList.filter { it.packageName == pkg }
                .maxByOrNull { it.lastTimeUsed }

            val fgTime = stat?.totalTimeInForeground ?: 0L
            val launches = stat?.let { getLaunchCount(it) } ?: 0

            val sessions = sessionRepository.getSessions(pkg, getStartOfDay(), System.currentTimeMillis())
            val longestSession = sessions.maxOfOrNull { it.durationMs } ?: 0L
            val lastUsed = stat?.lastTimeUsed ?: 0L

            val appName = try {
                packageManager.getApplicationLabel(
                    packageManager.getApplicationInfo(pkg, 0)
                ).toString()
            } catch (_: Exception) {
                pkg
            }

            val icon = try {
                packageManager.getApplicationIcon(pkg)
            } catch (_: Exception) {
                null
            }

            insights.add(
                AppInsight(
                    packageName = pkg,
                    appName = appName,
                    icon = icon,
                    foregroundMs = fgTime,
                    launchCount = launches,
                    longestSessionMs = longestSession,
                    lastUsedMs = lastUsed
                )
            )
        }

        insights.sortByDescending { it.foregroundMs }
        return insights
    }

    private fun getLaunchCount(stat: android.app.usage.UsageStats): Int {
        return try {
            val field = android.app.usage.UsageStats::class.java.getDeclaredField("launchCount")
            field.getInt(stat)
        } catch (_: Exception) {
            0
        }
    }

    private fun getStartOfDay(): Long {
        val cal = java.util.Calendar.getInstance()
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
        cal.set(java.util.Calendar.MINUTE, 0)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun setupChart(insights: List<AppInsight>) {
        val isDark = SharedPrefsManager.isDarkTheme(this)
        val barColor = if (isDark) getColor(R.color.chart_bar_color_dark) else getColor(R.color.chart_bar_color)
        val gridColor = if (isDark) getColor(R.color.chart_grid_line) else 0xFFE0E0E0.toInt()
        val textColor = if (isDark) getColor(R.color.text_primary_dark) else 0xFF333333.toInt()

        val entries = insights.mapIndexed { index, insight ->
            BarEntry(index.toFloat(), insight.foregroundMs / 60000f)
        }

        val dataSet = BarDataSet(entries, getString(R.string.chart_label_minutes)).apply {
            color = barColor
            valueTextColor = textColor
            valueTextSize = 10f
        }

        barChart.data = BarData(dataSet).apply {
            barWidth = 0.7f
        }

        val labels = insights.map { truncateLabel(it.appName, 8) }
        barChart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
        barChart.xAxis.position = XAxis.XAxisPosition.BOTTOM
        barChart.xAxis.granularity = 1f
        barChart.xAxis.setDrawGridLines(false)
        barChart.xAxis.textColor = textColor
        barChart.xAxis.textSize = 10f
        barChart.xAxis.labelRotationAngle = -30f

        barChart.axisLeft.axisMinimum = 0f
        barChart.axisLeft.setDrawGridLines(true)
        barChart.axisLeft.gridColor = gridColor
        barChart.axisLeft.textColor = textColor
        barChart.axisLeft.textSize = 11f
        barChart.axisLeft.valueFormatter = object : ValueFormatter() {
            override fun getFormattedValue(value: Float): String {
                return "${value.toInt()}m"
            }
        }

        barChart.axisRight.isEnabled = false
        barChart.description.isEnabled = false
        barChart.legend.isEnabled = false
        barChart.setFitBars(true)
        barChart.setTouchEnabled(true)
        barChart.isDragEnabled = true
        barChart.setScaleEnabled(false)
        barChart.invalidate()
    }

    private fun setupStats(insights: List<AppInsight>) {
        val mostUsed = insights.maxByOrNull { it.foregroundMs }
        val leastUsed = insights.minByOrNull { it.foregroundMs }
        val mostLaunched = insights.maxByOrNull { it.launchCount }
        val longestSession = insights.maxByOrNull { it.longestSessionMs }

        populateStatCard(mostUsedLayout, mostUsed, getString(R.string.most_used), formatDuration(mostUsed?.foregroundMs ?: 0L))
        populateStatCard(leastUsedLayout, leastUsed, getString(R.string.least_used), formatDuration(leastUsed?.foregroundMs ?: 0L))
        populateStatCard(mostLaunchedLayout, mostLaunched, getString(R.string.most_launched), "${mostLaunched?.launchCount ?: 0}x")
        populateStatCard(longestSessionLayout, longestSession, getString(R.string.longest_session), formatDuration(longestSession?.longestSessionMs ?: 0L))
    }

    private fun populateStatCard(
        layout: LinearLayout,
        insight: AppInsight?,
        title: String,
        value: String
    ) {
        val iconView = layout.findViewById<ImageView>(R.id.stat_icon)
        val titleView = layout.findViewById<TextView>(R.id.stat_title)
        val valueView = layout.findViewById<TextView>(R.id.stat_value)

        if (insight != null) {
            insight.icon?.let { iconView.setImageDrawable(it) }
            iconView.visibility = View.VISIBLE
            titleView.text = insight.appName
            valueView.text = value
        } else {
            iconView.visibility = View.GONE
            titleView.text = title
            valueView.text = getString(R.string.no_data)
        }
    }

    private fun truncateLabel(name: String, maxLen: Int): String {
        return if (name.length > maxLen) name.substring(0, maxLen - 1) + "\u2026" else name
    }

    private fun formatDuration(ms: Long): String {
        val totalMinutes = ms / 60000
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
            hours > 0 -> "${hours}h"
            minutes > 0 -> "${minutes}m"
            else -> {
                val seconds = ms / 1000
                "${seconds}s"
            }
        }
    }
}