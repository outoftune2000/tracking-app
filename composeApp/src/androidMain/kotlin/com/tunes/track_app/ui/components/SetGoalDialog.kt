package com.tunes.track_app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tunes.track_app.GoalType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetGoalDialog(
    onDismiss: () -> Unit,
    onConfirm: (GoalType, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedGoalType by remember { mutableStateOf(GoalType.DAILY_SCREEN_TIME) }
    var goalTypeExpanded by remember { mutableStateOf(false) }
    var hours by remember { mutableIntStateOf(1) }
    var minutes by remember { mutableIntStateOf(0) }
    var hoursExpanded by remember { mutableStateOf(false) }
    var minutesExpanded by remember { mutableStateOf(false) }

    val hourOptions = (0..23).toList()
    val minuteOptions = (0..55 step 5).toList()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set a Goal") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                ExposedDropdownMenuBox(
                    expanded = goalTypeExpanded,
                    onExpandedChange = { goalTypeExpanded = !goalTypeExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedGoalType.label,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = goalTypeExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = goalTypeExpanded,
                        onDismissRequest = { goalTypeExpanded = false }
                    ) {
                        GoalType.entries.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(type.label) },
                                onClick = {
                                    selectedGoalType = type
                                    goalTypeExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.size(16.dp))

                Text("Target time:", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.size(8.dp))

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
            Button(
                onClick = {
                    val totalMinutes = hours * 60 + minutes
                    if (totalMinutes > 0) {
                        onConfirm(selectedGoalType, totalMinutes)
                    }
                }
            ) {
                Text("Set Goal")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}