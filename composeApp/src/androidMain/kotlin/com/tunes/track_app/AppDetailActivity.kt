package com.tunes.track_app

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.NumberPicker
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.components.YAxis
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Date

class AppDetailActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_PACKAGE_NAME = "extra_package_name"
    }

    private lateinit var usageDetailRepository: UsageDetailRepository
    private lateinit var sessionRepository: SessionRepository
    private lateinit var sessionAdapter: SessionAdapter
    private lateinit var lineChart: LineChart
    private lateinit var chipGroup: ChipGroup
    private lateinit var packageName: String
    private lateinit var timeLimitDisplay: TextView
    private lateinit var timeLimitRemaining: TextView
    private lateinit var btnSetLimit: MaterialButton
    private lateinit var btnRemoveLimit: MaterialButton
    private var currentTimeFrame: TimeFrame = TimeFrame.TODAY
    private var sessionsExpanded = true

    override fun onCreate(savedInstanceState: Bundle?) {
        val isDark = SharedPrefsManager.isDarkTheme(this)
        setTheme(if (isDark) R.style.Theme_TrackApp_Dark else R.style.Theme_TrackApp)

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_app_detail)

        val fabBack = findViewById<FloatingActionButton>(R.id.fab_back)
        fabBack.setOnClickListener { finish() }

        usageDetailRepository = UsageDetailRepository(this)
        sessionRepository = SessionRepository(this)
        usageDetailRepository.setSessionRepository(sessionRepository)

        packageName = intent.getStringExtra(EXTRA_PACKAGE_NAME) ?: run {
            finish()
            return
        }

        lineChart = findViewById(R.id.usage_chart)
        chipGroup = findViewById(R.id.time_frame_chips)
        timeLimitDisplay = findViewById(R.id.time_limit_display)
        timeLimitRemaining = findViewById(R.id.time_limit_remaining)
        btnSetLimit = findViewById(R.id.btn_set_limit)
        btnRemoveLimit = findViewById(R.id.btn_remove_limit)

        setupTimeFrameChips()
        setupSessionsToggle()
        setupTimeLimit()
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
        lifecycleScope.launch {
            val stats = withContext(Dispatchers.IO) {
                usageDetailRepository.getAppDetailStats(packageName, currentTimeFrame)
            }
            setupHeader(stats)
            setupTimeCards(stats)
            setupChart(stats)
            setupSessionsList(stats)
        }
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
        val totalTime = findViewById<TextView>(R.id.total_time)

        foregroundTime.text = formatDuration(stats.totalForegroundTimeMs)
        totalTime.text = formatDuration(stats.totalForegroundTimeMs + stats.totalBackgroundTimeMs)
    }

    private fun setupChart(stats: AppDetailStats) {
        val chartData = stats.chartData

        val neonTeal = getColor(R.color.chart_neon_teal)
        val gridColor = getColor(R.color.chart_grid_line)
        val chartBg = getColor(R.color.chart_background)
        val markerGlow = getColor(R.color.chart_marker_glow)
        val textLight = getColor(R.color.text_primary_dark)

        val foregroundEntries = chartData.mapIndexed { index, point ->
            Entry(index.toFloat(), point.foregroundTimeMs / 60000f)
        }

        val fgDataSet = LineDataSet(foregroundEntries, "Foreground (min)").apply {
            color = neonTeal
            setDrawCircles(true)
            setCircleRadius(4f)
            setCircleColor(neonTeal)
            setCircleHoleColor(markerGlow)
            setCircleHoleRadius(2f)
            setDrawValues(false)
            lineWidth = 2.5f
            setMode(LineDataSet.Mode.CUBIC_BEZIER)
            axisDependency = YAxis.AxisDependency.LEFT
            setDrawFilled(false)
        }

        lineChart.data = LineData(fgDataSet)

        lineChart.setBackgroundColor(chartBg)
        lineChart.setDrawGridBackground(false)
        lineChart.setDrawBorders(false)

        val labels = chartData.map { it.label }
        lineChart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
        lineChart.xAxis.position = XAxis.XAxisPosition.BOTTOM
        lineChart.xAxis.granularity = 1f
        lineChart.xAxis.setDrawGridLines(true)
        lineChart.xAxis.enableGridDashedLine(10f, 10f, 0f)
        lineChart.xAxis.gridColor = gridColor
        lineChart.xAxis.gridLineWidth = 0.8f
        lineChart.xAxis.textColor = textLight
        lineChart.xAxis.axisLineColor = gridColor
        lineChart.xAxis.labelRotationAngle = -45f
        lineChart.xAxis.textSize = 10f

        lineChart.axisLeft.axisMinimum = 0f
        lineChart.axisLeft.setDrawGridLines(true)
        lineChart.axisLeft.enableGridDashedLine(10f, 10f, 0f)
        lineChart.axisLeft.gridColor = gridColor
        lineChart.axisLeft.gridLineWidth = 0.8f
        lineChart.axisLeft.textColor = neonTeal
        lineChart.axisLeft.axisLineColor = neonTeal
        lineChart.axisLeft.textSize = 11f

        lineChart.axisRight.isEnabled = false

        lineChart.description.isEnabled = false
        lineChart.legend.isEnabled = false
        lineChart.extraBottomOffset = 24f
        lineChart.extraTopOffset = 8f

        lineChart.setTouchEnabled(true)
        lineChart.setPinchZoom(true)
        lineChart.invalidate()
    }

    private fun setupSessionsToggle() {
        val sessionsHeader = findViewById<LinearLayout>(R.id.sessions_header)
        sessionsHeader.setOnClickListener {
            sessionsExpanded = !sessionsExpanded
            val sessionsCard = findViewById<View>(R.id.sessions_card)
            val toggleIcon = findViewById<ImageView>(R.id.sessions_toggle)
            if (sessionsExpanded) {
                sessionsCard.visibility = View.VISIBLE
                toggleIcon.setImageResource(android.R.drawable.arrow_down_float)
            } else {
                sessionsCard.visibility = View.GONE
                toggleIcon.setImageResource(android.R.drawable.arrow_up_float)
            }
        }
    }

    private fun setupSessionsList(stats: AppDetailStats) {
        val recyclerView = findViewById<RecyclerView>(R.id.sessions_recycler)
        recyclerView.layoutManager = LinearLayoutManager(this)
        sessionAdapter = SessionAdapter(stats.sessions.toMutableList())
        recyclerView.adapter = sessionAdapter
    }

    private fun setupTimeLimit() {
        val limitMs = SharedPrefsManager.getTimeLimitMs(this, packageName)
        updateTimeLimitDisplay(limitMs)

        btnSetLimit.setOnClickListener { showSetLimitDialog() }
        btnRemoveLimit.setOnClickListener {
            SharedPrefsManager.removeTimeLimit(this, packageName)
            updateTimeLimitDisplay(0L)
        }
    }

    private fun updateTimeLimitDisplay(limitMs: Long) {
        if (limitMs > 0L) {
            val hours = limitMs / 3_600_000L
            val minutes = (limitMs % 3_600_000L) / 60_000L
            timeLimitDisplay.text = if (hours > 0 && minutes > 0) {
                getString(R.string.time_limit_format, hours, minutes)
            } else if (hours > 0) {
                getString(R.string.time_limit_hours_only, hours)
            } else {
                getString(R.string.time_limit_minutes_only, minutes)
            }
            btnSetLimit.visibility = View.GONE
            btnRemoveLimit.visibility = View.VISIBLE

            lifecycleScope.launch {
                val stats = withContext(Dispatchers.IO) {
                    usageDetailRepository.getAppDetailStats(packageName, TimeFrame.TODAY)
                }
                val usedMs = stats.totalForegroundTimeMs
                val remainingMs = limitMs - usedMs
                if (remainingMs > 0) {
                    timeLimitRemaining.visibility = View.VISIBLE
                    timeLimitRemaining.text = getString(R.string.time_remaining_format, formatDuration(remainingMs))
                    timeLimitRemaining.setTextColor(getColor(android.R.color.holo_green_dark))
                } else {
                    timeLimitRemaining.visibility = View.VISIBLE
                    timeLimitRemaining.text = getString(R.string.time_limit_exceeded)
                    timeLimitRemaining.setTextColor(getColor(android.R.color.holo_red_dark))
                }
            }
        } else {
            timeLimitDisplay.text = getString(R.string.no_limit_set)
            btnSetLimit.visibility = View.VISIBLE
            btnRemoveLimit.visibility = View.GONE
            timeLimitRemaining.visibility = View.GONE
        }
    }

    private fun showSetLimitDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_set_time_limit, null)
        val hoursPicker = dialogView.findViewById<NumberPicker>(R.id.hours_picker)
        val minutesPicker = dialogView.findViewById<NumberPicker>(R.id.minutes_picker)

        hoursPicker.minValue = 0
        hoursPicker.maxValue = 23
        hoursPicker.value = 1
        hoursPicker.setFormatter { i -> String.format("%02d", i) }

        minutesPicker.minValue = 0
        minutesPicker.maxValue = 59
        minutesPicker.value = 0
        minutesPicker.setFormatter { i -> String.format("%02d", i) }

        AlertDialog.Builder(this)
            .setTitle(R.string.set_time_limit)
            .setView(dialogView)
            .setPositiveButton(R.string.save) { _, _ ->
                val hours = hoursPicker.value
                val minutes = minutesPicker.value
                if (hours == 0 && minutes == 0) {
                    SharedPrefsManager.removeTimeLimit(this, packageName)
                    updateTimeLimitDisplay(0L)
                } else {
                    val limitMs = (hours * 3_600_000L) + (minutes * 60_000L)
                    SharedPrefsManager.setTimeLimitMs(this, packageName, limitMs)
                    SharedPrefsManager.clearLimitNotified(this, packageName)
                    updateTimeLimitDisplay(limitMs)
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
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