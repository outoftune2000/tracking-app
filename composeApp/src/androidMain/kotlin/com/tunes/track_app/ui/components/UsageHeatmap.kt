package com.tunes.track_app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tunes.track_app.HeatmapCell

@Composable
fun UsageHeatmap(
    cells: List<HeatmapCell>,
    maxMinutes: Long = 480L,
    modifier: Modifier = Modifier,
    cellSize: Dp = 14.dp,
    cellGap: Dp = 3.dp,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    if (cells.isEmpty()) return

    val weeks = (cells.size + 6) / 7

    Column(modifier = modifier) {
        Box(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            Canvas(
                modifier = Modifier
                    .size(
                        width = (weeks * (cellSize.value + cellGap.value)).dp,
                        height = (cellSize * 7 + cellGap * 6)
                    )
            ) {
                val cellPx = cellSize.toPx()
                val gapPx = cellGap.toPx()

                for ((index, cell) in cells.withIndex()) {
                    val week = index / 7
                    val day = index % 7
                    val x = week * (cellPx + gapPx)
                    val y = day * (cellPx + gapPx)

                    val intensity = if (maxMinutes > 0) {
                        (cell.totalMinutes.toFloat() / maxMinutes.toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    val color = when {
                        cell.totalMinutes == 0L -> Color(0xFF161B22)
                        intensity < 0.25f -> accentColor.copy(alpha = 0.2f)
                        intensity < 0.5f -> accentColor.copy(alpha = 0.4f)
                        intensity < 0.75f -> accentColor.copy(alpha = 0.65f)
                        else -> accentColor
                    }

                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x, y),
                        size = Size(cellPx, cellPx),
                        cornerRadius = CornerRadius(2.dp.toPx())
                    )
                }
            }
        }

        Spacer(modifier = Modifier.size(4.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End,
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            Text("Less", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.size(4.dp))
            listOf(0f, 0.2f, 0.4f, 0.65f, 1f).forEach { alpha ->
                Canvas(modifier = Modifier.size(cellSize)) {
                    drawRoundRect(
                        color = if (alpha == 0f) Color(0xFF161B22) else accentColor.copy(alpha = alpha),
                        cornerRadius = CornerRadius(2.dp.toPx())
                    )
                }
                Spacer(modifier = Modifier.size(2.dp))
            }
            Text("More", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}