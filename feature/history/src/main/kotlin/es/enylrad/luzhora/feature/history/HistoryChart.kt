package es.enylrad.luzhora.feature.history

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import es.enylrad.luzhora.core.designsystem.TariffHighColor
import es.enylrad.luzhora.core.designsystem.TariffLowColor
import es.enylrad.luzhora.core.designsystem.TariffMediumColor
import es.enylrad.luzhora.core.prices.ChartPoint

@Composable
internal fun HistoryChart(
    points: List<ChartPoint>,
    averagePrice: Double,
    selectedIndex: Int?,
    onSelectPoint: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (points.isEmpty()) return

    val maxPrice = points.maxOf { it.avgPrice }.coerceAtLeast(MIN_SCALE_PRICE)
    val highlightedIndex = selectedIndex ?: points.lastIndex
    val averageLineColor = MaterialTheme.colors.onSurface.copy(alpha = AVERAGE_LINE_ALPHA)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(ChartHeight)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        val slotWidth = size.width / points.size.toFloat()
                        val index = (offset.x / slotWidth).toInt().coerceIn(0, points.lastIndex)
                        onSelectPoint(index)
                    }
                },
        ) {
            val slotWidth = size.width / points.size.toFloat()
            val barWidth = (slotWidth * BAR_WIDTH_RATIO).coerceAtLeast(MIN_BAR_WIDTH_PX)
            val horizontalInset = (slotWidth - barWidth) / 2f
            val cornerRadius = CornerRadius(BAR_CORNER_PX, BAR_CORNER_PX)

            points.forEachIndexed { index, point ->
                val baseColor = when {
                    point.avgPrice <= averagePrice * CHEAP_RATIO -> TariffLowColor
                    point.avgPrice >= averagePrice * EXPENSIVE_RATIO -> TariffHighColor
                    else -> TariffMediumColor
                }
                val isHighlighted = index == highlightedIndex
                val barColor = if (isHighlighted) baseColor else baseColor.copy(alpha = INACTIVE_BAR_ALPHA)

                val normalizedHeight = (point.avgPrice / maxPrice).toFloat().coerceIn(MIN_BAR_RATIO, 1f)
                val barHeight = size.height * normalizedHeight
                val left = index * slotWidth + horizontalInset
                val top = size.height - barHeight

                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = cornerRadius,
                )
            }

            if (averagePrice > 0.0) {
                val avgY = size.height * (1f - (averagePrice / maxPrice).toFloat().coerceIn(0f, 1f))
                drawLine(
                    color = averageLineColor,
                    start = Offset(0f, avgY),
                    end = Offset(size.width, avgY),
                    strokeWidth = AVERAGE_STROKE_PX,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(DASH_ON_PX, DASH_OFF_PX), 0f),
                )
            }
        }

        Spacer(modifier = Modifier.height(AxisTopSpacing))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val axisLabels = buildAxisLabels(points)
            axisLabels.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.caption,
                    color = MaterialTheme.colors.onSurface.copy(alpha = AXIS_LABEL_ALPHA),
                )
            }
        }
    }
}

private fun buildAxisLabels(points: List<ChartPoint>): List<String> {
    if (points.size <= MAX_DIRECT_LABELS) return points.map { it.label }
    val step = (points.lastIndex.toFloat() / (TARGET_AXIS_LABELS - 1)).coerceAtLeast(1f)
    return (0 until TARGET_AXIS_LABELS).map { slot ->
        val index = (slot * step).toInt().coerceIn(0, points.lastIndex)
        points[index].label
    }
}

private val ChartHeight = 140.dp
private val AxisTopSpacing = 6.dp
private const val MIN_SCALE_PRICE = 0.05
private const val BAR_WIDTH_RATIO = 0.68f
private const val MIN_BAR_WIDTH_PX = 4f
private const val BAR_CORNER_PX = 6f
private const val MIN_BAR_RATIO = 0.08f
private const val INACTIVE_BAR_ALPHA = 0.45f
private const val CHEAP_RATIO = 0.92
private const val EXPENSIVE_RATIO = 1.10
private const val AVERAGE_LINE_ALPHA = 0.45f
private const val AVERAGE_STROKE_PX = 2.5f
private const val DASH_ON_PX = 10f
private const val DASH_OFF_PX = 8f
private const val AXIS_LABEL_ALPHA = 0.65f
private const val MAX_DIRECT_LABELS = 7
private const val TARGET_AXIS_LABELS = 5
