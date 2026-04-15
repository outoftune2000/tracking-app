package com.tunes.track_app.ui.screens

import android.text.format.DateFormat
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.tunes.track_app.ChartDataPoint
import com.tunes.track_app.R
import com.tunes.track_app.SharedPrefsManager
import com.tunes.track_app.TimeFrame
import com.tunes.track_app.UsageSession
import com.tunes.track_app.ui.util.toImageBitmap
import com.tunes.track_app.viewmodel.DetailViewModel
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDetailScreen(
    packageName: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val viewModel = remember { DetailViewModel(context.applicationContext as android.app.Application) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var showLimitDialog by remember { mutableStateOf(false) }

    LaunchedEffect(packageName) {
        viewModel.setPackageName(packageName)
    }

    if (showLimitDialog) {
        SetLimitDialog(
            currentLimitMs = uiState.timeLimitMs,
            onDismiss = { showLimitDialog = false },
            onConfirm = { limitMs ->
                viewModel.setTimeLimit(limitMs)
                showLimitDialog = false
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(uiState.stats?.appName ?: "") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (uiState.stats != null) {
            val stats = uiState.stats!!
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        stats.icon?.let { drawable ->
                            Image(
                                bitmap = remember(drawable) { drawable.toImageBitmap() },
                                contentDescription = stats.appName,
                                modifier = Modifier.size(56.dp)
                            )
                        }
                        Spacer(modifier = Modifier.size(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stats.appName, style = MaterialTheme.typography.headlineSmall)
                            if (stats.lastUsedMs > 0) {
                                val dateFormat = DateFormat.getDateFormat(context)
                                val timeFormat = DateFormat.getTimeFormat(context)
                                val dateStr = dateFormat.format(Date(stats.lastUsedMs)) + " " + timeFormat.format(Date(stats.lastUsedMs))
                                Text(context.getString(R.string.last_used, dateStr), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                Text(context.getString(R.string.not_used_today), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.size(16.dp)) }

                item {
                    Card(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
                        Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(formatDuration(stats.totalForegroundTimeMs), style = MaterialTheme.typography.titleMedium)
                                Text(context.getString(R.string.foreground), style = MaterialTheme.typography.bodySmall)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(formatDuration(stats.totalForegroundTimeMs + stats.totalBackgroundTimeMs), style = MaterialTheme.typography.titleMedium)
                                Text(context.getString(R.string.total), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                item {
                    Card(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(context.getString(R.string.daily_limit), style = MaterialTheme.typography.titleSmall)
                                    Text(formatLimitDisplay(uiState.timeLimitMs), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (uiState.timeLimitMs > 0) {
                                    Button(
                                        onClick = { viewModel.removeTimeLimit() },
                                        colors = ButtonDefaults.textButtonColors()
                                    ) { Text(context.getString(R.string.remove_limit)) }
                                } else {
                                    Button(
                                        onClick = { showLimitDialog = true },
                                        colors = ButtonDefaults.textButtonColors()
                                    ) { Text(context.getString(R.string.set_limit)) }
                                }
                            }
                            if (uiState.timeLimitMs > 0) {
                                val remainingMs = uiState.timeLimitMs - stats.totalForegroundTimeMs
                                Spacer(modifier = Modifier.size(4.dp))
                                if (remainingMs > 0) {
                                    Text(context.getString(R.string.time_remaining_format, formatDuration(remainingMs)), style = MaterialTheme.typography.bodySmall, color = Color(0xFF4CAF50))
                                } else {
                                    Text(context.getString(R.string.time_limit_exceeded), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TimeFrame.entries.forEach { tf ->
                            FilterChip(
                                selected = uiState.timeFrame == tf,
                                onClick = { viewModel.setTimeFrame(tf) },
                                label = { Text(tf.label) }
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.size(8.dp)) }

                item {
                    Card(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), shape = RoundedCornerShape(16.dp), elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)) {
                        AppDetailLineChart(
                            chartData = stats.chartData,
                            isDark = SharedPrefsManager.isDarkTheme(context)
                        )
                    }
                }

                if (stats.sessions.isNotEmpty()) {
                    item {
                        Text(
                            text = context.getString(R.string.recent_sessions),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    items(stats.sessions.take(10).size) { index ->
                        val session = stats.sessions[index]
                        SessionRow(session = session)
                        Spacer(modifier = Modifier.size(4.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SetLimitDialog(
    currentLimitMs: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val initialHours = if (currentLimitMs > 0) (currentLimitMs / 3_600_000L).toInt() else 1
    val initialMinutes = if (currentLimitMs > 0) ((currentLimitMs % 3_600_000L) / 60_000L).toInt() else 0
    val nearestMinute = (initialMinutes / 5) * 5

    var hours by remember { mutableIntStateOf(initialHours) }
    var minutes by remember { mutableIntStateOf(nearestMinute) }
    var hoursExpanded by remember { mutableStateOf(false) }
    var minutesExpanded by remember { mutableStateOf(false) }

    val hourOptions = (0..23).toList()
    val minuteOptions = (0..55 step 5).toList()

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set daily time limit") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Choose how much time you want to allow for this app each day", style = MaterialTheme.typography.bodyMedium)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ExposedDropdownMenuBox(
                        expanded = hoursExpanded,
                        onExpandedChange = { hoursExpanded = !hoursExpanded },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = "$hours hr${if (hours != 1) "s" else ""}",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Hours") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = hoursExpanded) },
                            modifier = Modifier.menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = hoursExpanded,
                            onDismissRequest = { hoursExpanded = false }
                        ) {
                            hourOptions.forEach { h ->
                                DropdownMenuItem(
                                    text = { Text("$h hr${if (h != 1) "s" else ""}") },
                                    onClick = {
                                        hours = h
                                        hoursExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    ExposedDropdownMenuBox(
                        expanded = minutesExpanded,
                        onExpandedChange = { minutesExpanded = !minutesExpanded },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = "$minutes min",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Minutes") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = minutesExpanded) },
                            modifier = Modifier.menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = minutesExpanded,
                            onDismissRequest = { minutesExpanded = false }
                        ) {
                            minuteOptions.forEach { m ->
                                DropdownMenuItem(
                                    text = { Text("$m min") },
                                    onClick = {
                                        minutes = m
                                        minutesExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val totalMs = hours * 3_600_000L + minutes * 60_000L
                if (totalMs > 0) onConfirm(totalMs) else onConfirm(0L)
            }) { Text("Save") }
        },
        dismissButton = {
            Button(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AppDetailLineChart(
    chartData: List<ChartDataPoint>,
    isDark: Boolean
) {
    if (chartData.isEmpty()) return

    val context = LocalContext.current
    val neonTeal = if (isDark) context.getColor(R.color.chart_neon_teal) else context.getColor(R.color.chart_bar_color)
    val gridColor = if (isDark) context.getColor(R.color.chart_grid_line) else 0xFFCCCCCC.toInt()
    val textLight = if (isDark) context.getColor(R.color.text_primary_dark) else 0xFF333333.toInt()

    AndroidView(
        factory = { ctx ->
            LineChart(ctx).apply {
                description.isEnabled = false
                legend.isEnabled = false
                setTouchEnabled(true)
                setPinchZoom(true)
                xAxis.position = XAxis.XAxisPosition.BOTTOM
                xAxis.granularity = 1f
                xAxis.setDrawGridLines(true)
                xAxis.enableGridDashedLine(10f, 10f, 0f)
                xAxis.gridColor = gridColor
                xAxis.gridLineWidth = 0.8f
                xAxis.textColor = textLight
                xAxis.textSize = 10f
                xAxis.labelRotationAngle = -45f
                axisLeft.axisMinimum = 0f
                axisLeft.setDrawGridLines(true)
                axisLeft.enableGridDashedLine(10f, 10f, 0f)
                axisLeft.gridColor = gridColor
                axisLeft.gridLineWidth = 0.8f
                axisLeft.textColor = neonTeal
                axisLeft.textSize = 11f
                axisLeft.valueFormatter = object : com.github.mikephil.charting.formatter.ValueFormatter() {
                    override fun getFormattedValue(value: Float): String = "${value.toInt()}m"
                }
                axisRight.isEnabled = false
                extraBottomOffset = 24f
                extraTopOffset = 8f
            }
        },
        modifier = Modifier.fillMaxWidth().height(260.dp)
    ) { chart ->
        val entries = chartData.mapIndexed { index, point ->
            Entry(index.toFloat(), point.foregroundTimeMs / 60000f)
        }
        val labels = chartData.map { it.label }

        val dataSet = LineDataSet(entries, "Usage (min)").apply {
            color = neonTeal
            setDrawCircles(true)
            setCircleRadius(4f)
            setCircleColor(neonTeal)
            setDrawValues(false)
            lineWidth = 2.5f
            setMode(LineDataSet.Mode.CUBIC_BEZIER)
            setDrawFilled(true)
            fillColor = neonTeal
            fillAlpha = 40
        }

        chart.data = LineData(dataSet)
        chart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
        chart.invalidate()
    }
}

@Composable
private fun SessionRow(session: UsageSession) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                val timeFormat = DateFormat.getTimeFormat(LocalContext.current)
                val startStr = timeFormat.format(Date(session.startTimeMs))
                val endStr = timeFormat.format(Date(session.endTimeMs))
                Text("$startStr - $endStr", style = MaterialTheme.typography.bodyMedium)
            }
            Text(formatDuration(session.durationMs), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalMinutes = ms / 60000
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
        hours > 0 -> "${hours}h"
        minutes > 0 -> "${minutes}m"
        else -> "${ms / 1000}s"
    }
}

private fun formatLimitDisplay(limitMs: Long): String {
    if (limitMs <= 0) return "No limit set"
    val hours = limitMs / 3_600_000L
    val minutes = (limitMs % 3_600_000L) / 60_000L
    return when {
        hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
        hours > 0 -> "${hours}h"
        else -> "${minutes}m"
    }
}

private fun android.content.Context.getColor(resId: Int): Int = androidx.core.content.ContextCompat.getColor(this, resId)