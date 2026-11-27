package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.VioletSecondary
import kotlin.math.max

data class ChartPoint(
    val label: String,
    val value: Float
)

@Composable
fun WpmTrendChart(
    points: List<ChartPoint>,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val accentColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    if (points.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(160.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Complete a timed test or lesson to chart your WPM trend.",
                style = MaterialTheme.typography.bodyMedium,
                color = labelColor
            )
        }
        return
    }

    val maxVal = max(40f, (points.maxOf { it.value } * 1.15f))

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(155.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            val w = size.width
            val h = size.height

            // Subtle horizontal grid lines
            for (i in 0..3) {
                val y = h * (i / 3f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                )
            }

            if (points.size == 1) {
                val y = h - (points[0].value / maxVal) * h
                drawCircle(color = lineColor, radius = 6.dp.toPx(), center = Offset(w / 2f, y))
                return@Canvas
            }

            val stepX = w / (points.size - 1).coerceAtLeast(1)
            val coords = points.mapIndexed { idx, pt ->
                Offset(
                    x = idx * stepX,
                    y = (h - (pt.value / maxVal) * h).coerceIn(4f, h - 4f)
                )
            }

            val fillPath = Path().apply {
                moveTo(coords.first().x, h)
                coords.forEach { lineTo(it.x, it.y) }
                lineTo(coords.last().x, h)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        lineColor.copy(alpha = 0.28f),
                        accentColor.copy(alpha = 0.04f)
                    )
                )
            )

            val strokePath = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                for (i in 1 until coords.size) {
                    val prev = coords[i - 1]
                    val curr = coords[i]
                    val midX = (prev.x + curr.x) / 2f
                    cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                }
            }
            drawPath(
                path = strokePath,
                brush = Brush.horizontalGradient(listOf(IndigoPrimary, VioletSecondary, CyanAccent)),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            coords.forEach { pt ->
                drawCircle(color = Color.White, radius = 5.dp.toPx(), center = pt)
                drawCircle(color = lineColor, radius = 3.5.dp.toPx(), center = pt)
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val shown = if (points.size <= 5) points else listOf(points.first(), points[points.size / 2], points.last())
            shown.forEach { pt ->
                Text(
                    text = "${pt.label} (${pt.value.toInt()})",
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
            }
        }
    }
}

@Composable
fun DailyPracticeBarChart(
    bars: List<ChartPoint>,
    goalMinutes: Int,
    modifier: Modifier = Modifier
) {
    val barBrush = Brush.verticalGradient(listOf(VioletSecondary, IndigoPrimary))
    val emptyBarColor = MaterialTheme.colorScheme.surfaceVariant
    val goalLineColor = CyanAccent
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    val maxVal = max(goalMinutes.toFloat(), (bars.maxOfOrNull { it.value } ?: 10f) * 1.15f)

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                val w = size.width
                val h = size.height
                if (bars.isEmpty()) return@Canvas

                val goalY = (h - (goalMinutes / maxVal) * h).coerceIn(4f, h - 4f)
                drawLine(
                    color = goalLineColor.copy(alpha = 0.7f),
                    start = Offset(0f, goalY),
                    end = Offset(w, goalY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )

                val slotW = w / bars.size
                val barW = (slotW * 0.52f).coerceAtMost(28.dp.toPx())

                bars.forEachIndexed { idx, pt ->
                    val left = idx * slotW + (slotW - barW) / 2f
                    // Track
                    drawRoundRect(
                        color = emptyBarColor,
                        topLeft = Offset(left, 0f),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                    if (pt.value > 0f) {
                        val barH = ((pt.value / maxVal) * h).coerceAtLeast(6.dp.toPx())
                        drawRoundRect(
                            brush = barBrush,
                            topLeft = Offset(left, h - barH),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            bars.forEach { pt ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${pt.value.toInt()}m",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = labelColor
                    )
                }
            }
        }
    }
}
