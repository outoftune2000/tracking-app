package com.tunes.track_app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tunes.track_app.Goal
import com.tunes.track_app.Streak
import com.tunes.track_app.GoalWithStreak
import androidx.compose.ui.graphics.Color

@Composable
fun GoalsSection(
    goalsWithStreaks: List<GoalWithStreak>,
    modifier: Modifier = Modifier
) {
    if (goalsWithStreaks.isEmpty()) return

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Goals & Streaks",
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.size(12.dp))

            goalsWithStreaks.forEach { item ->
                GoalStreakRow(goal = item.goal, streak = item.streak)
                Spacer(modifier = Modifier.size(8.dp))
            }
        }
    }
}

@Composable
private fun GoalStreakRow(goal: Goal, streak: Streak?) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = goal.type.label,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "${goal.targetMinutes} min${if (goal.isDaily) " daily" else ""}${goal.packageName?.let { " · $it" } ?: ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (streak != null && streak.currentStreak > 0) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.LocalFireDepartment,
                        contentDescription = "Streak",
                        tint = Color(0xFFFF9800),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.size(2.dp))
                    Text(
                        text = "${streak.currentStreak}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFFFF9800)
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(
                        text = "day streak",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Text(
                    text = "No streak",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}