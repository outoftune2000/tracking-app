package com.tunes.track_app.ui.screens

import android.text.format.DateFormat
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.ValueFormatter
import com.tunes.track_app.AppInsight
import com.tunes.track_app.InsightsActivity
import com.tunes.track_app.R
import com.tunes.track_app.ui.util.toImageBitmap
import com.tunes.track_app.viewmodel.InsightsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen() {
    val context = LocalContext.current
    val viewModel = remember { InsightsViewModel(context.applicationContext as android.app.Application) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.loadInsights()
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(context.getString(R.string.insights)) })
        }
    ) { paddingValues ->
        when {
            uiState.isLoading -> {
                Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            !uiState.hasTrackedApps -> {
                Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.BarChart,
                            contentDescription = null,
                            modifier = Modifier.size(96.dp),
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                        )
                        Spacer(modifier = Modifier.size(16.dp))
                        Text(context.getString(R.string.insights_empty_title), style = MaterialTheme.typography.headlineSmall)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(context.getString(R.string.insights_empty_message), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 32.dp))
                    }
                }
            }
            else -> {
                InsightsContent(insights = uiState.insights, modifier = Modifier.padding(paddingValues))
            }
        }
    }
}

@Composable
fun InsightsContent(insights: List<AppInsight>, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val isDark = com.tunes.track_app.SharedPrefsManager.isDarkTheme(context)

    LazyColumn(modifier = modifier.fillMaxSize().padding(16.dp)) {
        item {
            Text(
                text = context.getString(R.string.today_s_usage),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                InsightsBarChart(insights = insights, isDark = isDark)
            }
        }

        item {
            Text(
                text = context.getString(R.string.highlights),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        val mostUsed = insights.maxByOrNull { it.foregroundMs }
        val leastUsed = insights.minByOrNull { it.foregroundMs }
        val mostLaunched = insights.maxByOrNull { it.launchCount }
        val longestSession = insights.maxByOrNull { it.longestSessionMs }

        item {
            StatCard(
                icon = mostUsed?.icon,
                appName = mostUsed?.appName ?: context.getString(R.string.most_used),
                label = context.getString(R.string.most_used),
                value = formatDuration(mostUsed?.foregroundMs ?: 0L)
            )
        }
        item { Spacer(modifier = Modifier.size(8.dp)) }
        item {
            StatCard(
                icon = leastUsed?.icon,
                appName = leastUsed?.appName ?: context.getString(R.string.least_used),
                label = context.getString(R.string.least_used),
                value = formatDuration(leastUsed?.foregroundMs ?: 0L)
            )
        }
        item { Spacer(modifier = Modifier.size(8.dp)) }
        item {
            StatCard(
                icon = mostLaunched?.icon,
                appName = mostLaunched?.appName ?: context.getString(R.string.most_launched),
                label = context.getString(R.string.most_launched),
                value = "${mostLaunched?.launchCount ?: 0}x"
            )
        }
        item { Spacer(modifier = Modifier.size(8.dp)) }
        item {
            StatCard(
                icon = longestSession?.icon,
                appName = longestSession?.appName ?: context.getString(R.string.longest_session),
                label = context.getString(R.string.longest_session),
                value = formatDuration(longestSession?.longestSessionMs ?: 0L)
            )
        }
    }
}

@Composable
fun InsightsBarChart(insights: List<AppInsight>, isDark: Boolean) {
    val context = LocalContext.current
    val barColor = if (isDark) context.getColor(R.color.chart_bar_color_dark) else context.getColor(R.color.chart_bar_color)
    val textColor = if (isDark) context.getColor(R.color.text_primary_dark) else 0xFF333333.toInt()

    val entries = insights.mapIndexed { index, insight ->
        BarEntry(index.toFloat(), insight.foregroundMs / 60000f)
    }

    val labels = insights.map { truncateLabel(it.appName, 8) }

    AndroidView(
        factory = { ctx ->
            BarChart(ctx).apply {
                val dataSet = BarDataSet(entries, context.getString(R.string.chart_label_minutes)).apply {
                    color = barColor
                    valueTextColor = textColor
                    valueTextSize = 10f
                }
                data = BarData(dataSet).apply { barWidth = 0.7f }
                xAxis.valueFormatter = IndexAxisValueFormatter(labels)
                xAxis.position = XAxis.XAxisPosition.BOTTOM
                xAxis.granularity = 1f
                xAxis.setDrawGridLines(false)
                xAxis.textColor = textColor
                xAxis.textSize = 10f
                xAxis.labelRotationAngle = -30f
                axisLeft.axisMinimum = 0f
                axisLeft.textColor = textColor
                axisLeft.textSize = 11f
                axisLeft.valueFormatter = object : ValueFormatter() {
                    override fun getFormattedValue(value: Float): String = "${value.toInt()}m"
                }
                axisRight.isEnabled = false
                description.isEnabled = false
                legend.isEnabled = false
                setFitBars(true)
                invalidate()
            }
        },
        modifier = Modifier.fillMaxWidth().height(280.dp)
    )
}

@Composable
fun StatCard(icon: android.graphics.drawable.Drawable?, appName: String, label: String, value: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                androidx.compose.foundation.Image(
                    bitmap = remember(icon) { icon.toImageBitmap() },
                    contentDescription = appName,
                    modifier = Modifier.size(36.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = appName, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(text = value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        }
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
        else -> "${ms / 1000}s"
    }
}

private fun android.content.Context.getColor(resId: Int): Int = androidx.core.content.ContextCompat.getColor(this, resId)