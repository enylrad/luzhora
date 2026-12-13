package es.enylrad.luzhora.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import es.enylrad.luzhora.core.designsystem.accentColor
import es.enylrad.luzhora.core.designsystem.theme.LuzhoraTheme
import es.enylrad.luzhora.core.prices.HourlyPrice
import es.enylrad.luzhora.core.tariff.getTariffPeriod
import java.util.Calendar

@Composable
internal fun TodayPriceChart(
    hours: List<HourlyPrice>,
    dayOfWeek: Int,
    currentHour: Int,
    selectedHour: Int?,
    averagePrice: Double?,
    onSelectHour: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (hours.isEmpty()) return

    val maxPrice = hours.maxOf { it.priceEurPerKwh }.coerceAtLeast(MIN_SCALE_PRICE)
    val highlightedHour = selectedHour ?: currentHour
    val averageLineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = AVERAGE_LINE_ALPHA)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(ChartHeight)
                .pointerInput(hours) {
                    detectTapGestures { offset ->
                        val slotWidth = size.width / hours.size.toFloat()
                        val index = (offset.x / slotWidth).toInt().coerceIn(0, hours.lastIndex)
                        onSelectHour(hours[index].hour)
                    }
                },
        ) {
            val slotWidth = size.width / hours.size.toFloat()
            val barWidth = (slotWidth * BAR_WIDTH_RATIO).coerceAtLeast(MIN_BAR_WIDTH_PX)
            val horizontalInset = (slotWidth - barWidth) / 2f
            val cornerRadius = CornerRadius(BAR_CORNER_PX, BAR_CORNER_PX)

            hours.forEachIndexed { index, entry ->
                val period = getTariffPeriod(dayOfWeek = dayOfWeek, hourOfDay = entry.hour)
                val baseColor = period.accentColor()
                val isHighlighted = entry.hour == highlightedHour
                val barColor = if (isHighlighted) baseColor else baseColor.copy(alpha = INACTIVE_BAR_ALPHA)

                val normalizedHeight = (entry.priceEurPerKwh / maxPrice).toFloat().coerceIn(MIN_BAR_RATIO, 1f)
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

            if (averagePrice != null && averagePrice > 0.0) {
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
            AXIS_LABELS.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun TodayPriceChartPreview() {
    val sampleHours = (0..23).map { hour ->
        val price = when (hour) {
            in 0..7 -> 0.11 + hour * 0.004
            in 10..13, in 18..21 -> 0.24 + (hour % 4) * 0.015
            else -> 0.16 + (hour % 3) * 0.010
        }
        HourlyPrice(hour = hour, priceEurPerKwh = price)
    }
    LuzhoraTheme(dynamicColor = false) {
        Surface {
            TodayPriceChart(
                hours = sampleHours,
                dayOfWeek = Calendar.MONDAY,
                currentHour = 19,
                selectedHour = null,
                averagePrice = 0.175,
                onSelectHour = {},
                modifier = Modifier.padding(PreviewPadding),
            )
        }
    }
}

private val ChartHeight = 124.dp
private val AxisTopSpacing = 6.dp
private val PreviewPadding = 16.dp
private const val MIN_SCALE_PRICE = 0.05
private const val BAR_WIDTH_RATIO = 0.68f
private const val MIN_BAR_WIDTH_PX = 4f
private const val BAR_CORNER_PX = 6f
private const val MIN_BAR_RATIO = 0.08f
private const val INACTIVE_BAR_ALPHA = 0.42f
private const val AVERAGE_LINE_ALPHA = 0.45f
private const val AVERAGE_STROKE_PX = 2.5f
private const val DASH_ON_PX = 10f
private const val DASH_OFF_PX = 8f
private val AXIS_LABELS = listOf("00h", "06h", "12h", "18h", "23h")
