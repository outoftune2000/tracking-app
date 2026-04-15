package com.tunes.track_app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

enum class TrendTimeFrame(val label: String, val days: Int) {
    ONE_WEEK("1W", 7),
    TWO_WEEKS("2W", 14),
    ONE_MONTH("1M", 30)
}

@Composable
fun TimeFrameSelector(
    selected: TrendTimeFrame,
    onSelected: (TrendTimeFrame) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.padding(vertical = 4.dp)
    ) {
        TrendTimeFrame.entries.forEach { timeFrame ->
            FilterChip(
                selected = selected == timeFrame,
                onClick = { onSelected(timeFrame) },
                label = { Text(timeFrame.label) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    }
}