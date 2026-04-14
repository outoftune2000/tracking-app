package com.tunes.track_app

import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import java.util.Date

class AppDetailActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_PACKAGE_NAME = "extra_package_name"
    }

    private lateinit var usageDetailRepository: UsageDetailRepository
    private lateinit var sessionAdapter: SessionAdapter
    private lateinit var lineChart: LineChart
    private lateinit var chipGroup: ChipGroup
    private lateinit var packageName: String
    private var currentTimeFrame: TimeFrame = TimeFrame.TWENTY_FOUR_HOURS

    override fun onCreate(savedInstanceState: Bundle?) {
        val isDark = SharedPrefsManager.isDarkTheme(this)
        setTheme(if (isDark) R.style.Theme_TrackApp_Dark else R.style.Theme_TrackApp)

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_app_detail)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        toolbar.setNavigationOnClickListener { finish() }
        toolbar.title = ""

        usageDetailRepository = UsageDetailRepository(this)

        packageName = intent.getStringExtra(EXTRA_PACKAGE_NAME) ?: run {
            finish()
            return
        }

        lineChart = findViewById(R.id.usage_chart)
        chipGroup = findViewById(R.id.time_frame_chips)
        setupTimeFrameChips()
        refreshData()
    }

    private fun setupTimeFrameChips() {
        for (timeFrame in TimeFrame.entries) {
            val chip = Chip(this).apply {
                text = timeFrame.label
                isCheckable = true
                setOnClickListener { onTimeFrameSelected(timeFrame) }
            }
            if (timeFrame == currentTimeFrame) {
                chip.isChecked = true
            }
            chipGroup.addView(chip)
        }
    }

    private fun onTimeFrameSelected(timeFrame: TimeFrame) {
        currentTimeFrame = timeFrame
        refreshData()
    }

    private fun refreshData() {
        val stats = usageDetailRepository.getAppDetailStats(packageName, currentTimeFrame)
        setupHeader(stats)
        setupTimeCards(stats)
        setupChart(stats)
        setupSessionsList(stats)
    }

    private fun setupHeader(stats: AppDetailStats) {
        val appIcon = findViewById<ImageView>(R.id.app_icon)
        val appName = findViewById<TextView>(R.id.app_name)
        val lastUsed = findViewById<TextView>(R.id.last_used)

        stats.icon?.let { appIcon.setImageDrawable(it) }
        appName.text = stats.appName

        if (stats.lastUsedMs > 0) {
            val dateFormat = android.text.format.DateFormat.getDateFormat(this)
            val timeFormat = android.text.format.DateFormat.getTimeFormat(this)
            val dateStr = dateFormat.format(Date(stats.lastUsedMs)) + " " + timeFormat.format(Date(stats.lastUsedMs))
            lastUsed.text = getString(R.string.last_used, dateStr)
        } else {
            lastUsed.text = getString(R.string.not_used_today)
        }
    }

    private fun setupTimeCards(stats: AppDetailStats) {
        val foregroundTime = findViewById<TextView>(R.id.foreground_time)
        val backgroundTime = findViewById<TextView>(R.id.background_time)
        val totalTime = findViewById<TextView>(R.id.total_time)

        foregroundTime.text = formatDuration(stats.totalForegroundTimeMs)
        backgroundTime.text = formatDuration(stats.totalBackgroundTimeMs)
        totalTime.text = formatDuration(stats.totalForegroundTimeMs + stats.totalBackgroundTimeMs)
    }

    private fun setupChart(stats: AppDetailStats) {
        val chartData = stats.chartData

        val foregroundEntries = chartData.mapIndexed { index, point ->
            Entry(index.toFloat(), point.foregroundTimeMs / 60000f)
        }

        val fgDataSet = LineDataSet(foregroundEntries, "Foreground (min)").apply {
            color = getColor(R.color.chart_bar_color)
            setDrawCircles(true)
            setCircleRadius(3f)
            setCircleColor(getColor(R.color.chart_bar_color))
            setDrawValues(false)
            lineWidth = 2.5f
            setDrawFilled(true)
            setMode(LineDataSet.Mode.CUBIC_BEZIER)
        }

        val data = LineData(fgDataSet)
        lineChart.data = data

        val labels = chartData.map { it.label }
        lineChart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
        lineChart.xAxis.position = XAxis.XAxisPosition.BOTTOM
        lineChart.xAxis.granularity = 1f
        lineChart.xAxis.setDrawGridLines(false)
        lineChart.xAxis.labelRotationAngle = -45f

        lineChart.axisLeft.axisMinimum = 0f
        lineChart.axisLeft.setDrawGridLines(true)
        lineChart.axisRight.isEnabled = false

        lineChart.description.isEnabled = false
        lineChart.legend.isEnabled = true
        lineChart.setTouchEnabled(true)
        lineChart.setPinchZoom(true)
        lineChart.invalidate()
    }

    private fun setupSessionsList(stats: AppDetailStats) {
        val recyclerView = findViewById<RecyclerView>(R.id.sessions_recycler)
        recyclerView.layoutManager = LinearLayoutManager(this)
        sessionAdapter = SessionAdapter(stats.sessions.toMutableList())
        recyclerView.adapter = sessionAdapter
    }

    private fun formatDuration(ms: Long): String {
        val totalMinutes = ms / 60000
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60

        return when {
            hours > 0 -> "${hours}h ${minutes}m"
            minutes > 0 -> "${minutes}m"
            else -> {
                val seconds = ms / 1000
                "${seconds}s"
            }
        }
    }
}