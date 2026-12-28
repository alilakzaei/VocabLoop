package com.vocabloop.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.vocabloop.app.domain.model.DailyActivityPoint
import com.vocabloop.app.domain.model.VocabularyGrowthPoint
import kotlin.math.max

@Composable
fun WeeklyActivityBarChart(
    points: List<DailyActivityPoint>,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceVariant
    val maxVal = max(1, points.maxOfOrNull { it.newWordsLearned + it.reviewsCompleted + it.quizzesCompleted } ?: 1)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            if (points.isEmpty()) return@Canvas
            val slotWidth = size.width / points.size
            val barWidth = (slotWidth * 0.45f).coerceAtMost(36f)

            points.forEachIndexed { index, pt ->
                val total = pt.newWordsLearned + pt.reviewsCompleted + pt.quizzesCompleted
                val ratio = total.toFloat() / maxVal.toFloat()
                val left = index * slotWidth + (slotWidth - barWidth) / 2f

                // Background track
                drawRoundRect(
                    color = track,
                    topLeft = Offset(left, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(10f, 10f)
                )

                // Active bar
                if (total > 0) {
                    val barHeight = (size.height * ratio).coerceAtLeast(10f)
                    drawRoundRect(
                        color = primary,
                        topLeft = Offset(left, size.height - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            points.forEach { pt ->
                val total = pt.newWordsLearned + pt.reviewsCompleted + pt.quizzesCompleted
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$total",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = pt.labelFa,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun VocabularyGrowthLineChart(
    points: List<VocabularyGrowthPoint>,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val maxVal = max(1, points.maxOfOrNull { it.cumulativeLearned } ?: 1)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            if (points.size < 2) return@Canvas
            // Subtle horizontal grid lines
            for (i in 0..2) {
                val y = size.height * i / 2f
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.5f
                )
            }

            val stepX = size.width / (points.size - 1)
            val path = Path()
            val coords = points.mapIndexed { idx, pt ->
                val x = idx * stepX
                val y = size.height - (pt.cumulativeLearned.toFloat() / maxVal.toFloat()) * size.height
                Offset(x, y)
            }

            coords.forEachIndexed { idx, offset ->
                if (idx == 0) path.moveTo(offset.x, offset.y)
                else path.lineTo(offset.x, offset.y)
            }

            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 5f, cap = StrokeCap.Round)
            )

            coords.forEach { offset ->
                drawCircle(color = Color.White, radius = 7f, center = offset)
                drawCircle(color = lineColor, radius = 5f, center = offset)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEach { pt ->
                Text(
                    text = pt.labelFa,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
