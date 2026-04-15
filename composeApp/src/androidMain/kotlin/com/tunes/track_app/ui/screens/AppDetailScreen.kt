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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tunes.track_app.ui.util.toImageBitmap
import com.tunes.track_app.R
import com.tunes.track_app.SharedPrefsManager
import com.tunes.track_app.TimeFrame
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

    LaunchedEffect(packageName) {
        viewModel.setPackageName(packageName)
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    stats.icon?.let { drawable ->
                        Image(
                            bitmap = remember(drawable) {
                                drawable.toImageBitmap()
                            },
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

                Spacer(modifier = Modifier.size(16.dp))

                Card(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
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

                Card(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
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
                                    onClick = { },
                                    colors = ButtonDefaults.textButtonColors()
                                ) { Text(context.getString(R.string.set_limit)) }
                            }
                        }
                    }
                }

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