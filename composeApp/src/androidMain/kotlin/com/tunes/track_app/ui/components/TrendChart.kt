package com.tunes.track_app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tunes.track_app.ChartDataPoint

@Composable
fun TrendChart(
    data: List<ChartDataPoint>,
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    gradientFillColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
    height: androidx.compose.ui.unit.Dp = 220.dp,
    showLabels: Boolean = true
) {
    if (data.isEmpty()) return

    val labelStyle = MaterialTheme.typography.labelSmall.copy(
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)

    Box(modifier = modifier.fillMaxWidth().height(height)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(height).padding(horizontal = 32.dp, vertical = 16.dp)) {
            val chartWidth = size.width
            val chartHeight = size.height - 24.dp.toPx()
            val chartBottom = chartHeight

            val maxMinutes = data.maxOfOrNull { it.foregroundTimeMs / 60000 }?.toFloat()?.coerceAtLeast(1f) ?: 1f

            val points = data.mapIndexed { index, point ->
                val x = if (data.size > 1) {
                    (index.toFloat() / (data.size - 1)) * chartWidth
                } else chartWidth / 2
                val y = chartBottom - (point.foregroundTimeMs / 60000f / maxMinutes) * chartHeight
                Offset(x, y)
            }

            if (points.size > 1) {
                val path = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 1 until points.size) {
                        val prevPoint = points[i - 1]
                        val currPoint = points[i]
                        val controlX1 = (prevPoint.x + currPoint.x) / 2
                        val controlY1 = prevPoint.y
                        val controlX2 = (prevPoint.x + currPoint.x) / 2
                        val controlY2 = currPoint.y
                        cubicTo(controlX1, controlY1, controlX2, controlY2, currPoint.x, currPoint.y)
                    }
                }

                drawPath(
                    path = path,
                    color = lineColor,
                    style = Stroke(
                        width = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                val fillPath = Path().apply {
                    addPath(path)
                    lineTo(points.last().x, chartBottom)
                    lineTo(points.first().x, chartBottom)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(gradientFillColor, Color.Transparent),
                        startY = 0f,
                        endY = chartBottom
                    )
                )
            }

            if (points.size == 1) {
                drawCircle(
                    color = lineColor,
                    radius = 4.dp.toPx(),
                    center = points.first()
                )
            }

            drawLine(
                color = gridColor,
                start = Offset(0f, chartBottom),
                end = Offset(chartWidth, chartBottom),
                strokeWidth = 1.dp.toPx()
            )
        }

        if (showLabels && data.isNotEmpty()) {
            val labelCount = minOf(data.size, 7)
            val step = if (data.size > labelCount) (data.size - 1) / (labelCount - 1) else 1

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp).align(Alignment.BottomCenter),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                var i = 0
                while (i < data.size) {
                    Text(
                        text = data[i].label,
                        style = labelStyle,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )
                    i += step
                }
            }
        }
    }
}