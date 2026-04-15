package com.tunes.track_app.ui.screens

import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tunes.track_app.InstalledAppsRepository
import com.tunes.track_app.R
import com.tunes.track_app.ui.util.toImageBitmap
import com.tunes.track_app.SharedPrefsManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSelectionScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val installedAppsRepository = remember { InstalledAppsRepository(context) }
    var apps by remember { mutableStateOf(installedAppsRepository.getInstalledApps()) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredApps = if (searchQuery.isBlank()) apps else apps.filter { it.appName.lowercase().contains(searchQuery.lowercase()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(context.getString(R.string.select_apps)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(modifier = Modifier.padding(paddingValues)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text(context.getString(R.string.search_hint)) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                singleLine = true
            )

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(filteredApps) { app ->
                    var isTracked by remember { mutableStateOf(app.isTracked) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                isTracked = !isTracked
                                if (isTracked) {
                                    SharedPrefsManager.addTrackedApp(context, app.packageName)
                                } else {
                                    SharedPrefsManager.removeTrackedApp(context, app.packageName)
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            bitmap = remember(app.appName) {
                                app.icon.toImageBitmap()
                            },
                            contentDescription = app.appName,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.size(16.dp))
                        Text(
                            text = app.appName,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Checkbox(
                            checked = isTracked,
                            onCheckedChange = { checked ->
                                isTracked = checked
                                if (checked) {
                                    SharedPrefsManager.addTrackedApp(context, app.packageName)
                                } else {
                                    SharedPrefsManager.removeTrackedApp(context, app.packageName)
                                }
                            }
                        )
                    }
                }
            }

            Button(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            ) {
                Text(context.getString(R.string.save))
            }
        }
    }
}