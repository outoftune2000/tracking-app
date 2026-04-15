package com.tunes.track_app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.tunes.track_app.ComparisonData

@Composable
fun ComparisonCard(
    comparisons: List<ComparisonData>,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Compared to last week",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.size(12.dp))

            comparisons.forEach { comparison ->
                ComparisonRow(comparison)
                Spacer(modifier = Modifier.size(8.dp))
            }
        }
    }
}

@Composable
private fun ComparisonRow(data: ComparisonData) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = data.label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        val changeColor = if (data.isPositiveChange) Color(0xFF4CAF50) else Color(0xFFF44336)
        val arrowIcon = if (data.percentChange >= 0) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = formatValue(data.currentValue, data.unit),
                style = MaterialTheme.typography.titleSmall
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = arrowIcon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = changeColor
            )
            Text(
                text = formatPercentChange(data.percentChange),
                style = MaterialTheme.typography.labelSmall,
                color = changeColor
            )
        }
    }
}

private fun formatValue(value: Long, unit: String): String {
    val hours = value / 60000 / 60
    val minutes = value / 60000 % 60
    return when {
        hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
        hours > 0 -> "${hours}h"
        minutes > 0 -> "${minutes}m"
        else -> "${value / 1000}s"
    } + if (unit.isNotEmpty()) " $unit" else ""
}

private fun formatPercentChange(percent: Float): String {
    val abs = if (percent < 0) -percent else percent
    return if (abs >= 1f) "${abs.toInt()}%" else "<1%"
}