package es.enylrad.luzhora.feature.history

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import es.enylrad.luzhora.core.designsystem.TariffHighColor
import es.enylrad.luzhora.core.designsystem.TariffLowColor
import es.enylrad.luzhora.core.designsystem.TariffMediumColor
import es.enylrad.luzhora.core.designsystem.theme.LuzhoraTheme
import es.enylrad.luzhora.core.prices.DailyPriceSummary
import es.enylrad.luzhora.core.prices.HistoryRange
import es.enylrad.luzhora.core.prices.PriceHistoryAnalyzer
import es.enylrad.luzhora.core.prices.PriceHistoryStats
import es.enylrad.luzhora.core.prices.TariffAverages
import es.enylrad.luzhora.core.prices.TrendDelta
import es.enylrad.luzhora.core.prices.WeekdayStat
import es.enylrad.luzhora.core.prices.YearStat
import java.util.Locale
import kotlin.math.abs

@Composable
fun HistoryRoute(
    viewModel: HistoryViewModel,
    onOpenSettings: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsState()
    HistoryScreen(
        state = state,
        onSelectRange = viewModel::selectRange,
        onSelectPoint = viewModel::selectPoint,
        onRefresh = viewModel::refresh,
        onOpenSettings = onOpenSettings,
    )
}

@Composable
fun HistoryScreen(
    state: HistoryUiState,
    onSelectRange: (HistoryRange) -> Unit = {},
    onSelectPoint: (Int) -> Unit = {},
    onRefresh: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
) {
    Scaffold(modifier = Modifier.fillMaxSize()) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenPadding)
                .padding(bottom = ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(CardSpacing),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.history_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
                Row {
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.history_refresh),
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.history_open_settings),
                        )
                    }
                }
            }

            RangeSelectorRow(
                selected = state.selectedRange,
                onSelect = onSelectRange,
            )

            val contentKey = when {
                state.isLoading && state.stats == null -> "loading"
                state.hasError && state.stats == null -> "error"
                state.stats != null -> "loaded-${state.selectedRange}"
                else -> "empty"
            }

            AnimatedContent(
                targetState = contentKey,
                transitionSpec = {
                    fadeIn(tween(CONTENT_FADE_MS)) togetherWith fadeOut(tween(CONTENT_FADE_MS))
                },
                label = "historyContentTransition",
            ) { targetKey ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(CardSpacing),
                ) {
                    when {
                        targetKey == "loading" -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = LoadingVerticalPadding),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator()
                            }
                        }

                        targetKey == "error" -> {
                            ElevatedCard(
                                modifier = Modifier.fillMaxWidth(),
                                elevation = CardDefaults.elevatedCardElevation(defaultElevation = CardElevation),
                                shape = RoundedCornerShape(CardCornerRadius),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(CardPadding),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = stringResource(R.string.history_error_offline),
                                        style = MaterialTheme.typography.bodyMedium,
                                        textAlign = TextAlign.Center,
                                    )
                                    TextButton(onClick = onRefresh) {
                                        Text(text = stringResource(R.string.history_retry))
                                    }
                                }
                            }
                        }

                        state.stats != null -> {
                            HistoryContent(
                                stats = state.stats,
                                selectedPointIndex = state.selectedPointIndex,
                                zoneCode = state.zone.code,
                                onSelectPoint = onSelectPoint,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RangeSelectorRow(
    selected: HistoryRange,
    onSelect: (HistoryRange) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ChipSpacing),
    ) {
        val options = listOf(
            HistoryRange.LAST_7_DAYS to R.string.history_range_7d,
            HistoryRange.LAST_30_DAYS to R.string.history_range_30d,
            HistoryRange.LAST_12_MONTHS to R.string.history_range_12m,
            HistoryRange.ALL_YEARS to R.string.history_range_all,
        )
        options.forEach { (range, labelRes) ->
            val isSelected = range == selected
            val background by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                animationSpec = tween(CHIP_ANIMATION_MS),
                label = "rangeChipBg",
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = tween(CHIP_ANIMATION_MS),
                label = "rangeChipText",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(ChipCornerRadius))
                    .background(background)
                    .clickable { onSelect(range) }
                    .padding(vertical = ChipVerticalPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = textColor,
                )
            }
        }
    }
}

@Composable
private fun HistoryContent(
    stats: PriceHistoryStats,
    selectedPointIndex: Int?,
    zoneCode: String,
    onSelectPoint: (Int) -> Unit,
) {
    TrendsCard(stats = stats)
    EvolutionChartCard(
        stats = stats,
        selectedPointIndex = selectedPointIndex,
        zoneCode = zoneCode,
        onSelectPoint = onSelectPoint,
    )
    MonthlyRecordsRow(stats = stats)
    if (stats.yearlyRanking.isNotEmpty()) {
        YearlyRankingCard(
            years = stats.yearlyRanking,
            cheapestYear = stats.cheapestYear?.year,
            mostExpensiveYear = stats.mostExpensiveYear?.year,
        )
    }
    TariffBreakdownCard(averages = stats.tariffAverages)
    if (stats.weekdayAverages.isNotEmpty()) {
        WeekdayCard(
            weekdays = stats.weekdayAverages,
            cheapestIsoDay = stats.cheapestWeekday?.isoDayOfWeek,
        )
    }
}

@Composable
private fun TrendsCard(stats: PriceHistoryStats) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = CardElevation),
        shape = RoundedCornerShape(CardCornerRadius),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CardPadding),
            verticalArrangement = Arrangement.spacedBy(TrendRowSpacing),
        ) {
            Text(
                text = stringResource(R.string.history_trends_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            )
            stats.todayVs30Days?.let { delta ->
                TrendRow(
                    label = stringResource(R.string.history_trend_today_vs_30d),
                    delta = delta,
                )
            }
            stats.thisMonthVsLastMonth?.let { delta ->
                TrendRow(
                    label = stringResource(R.string.history_trend_month_vs_last),
                    delta = delta,
                )
            }
            stats.thisYearVsLastYear?.let { delta ->
                TrendRow(
                    label = stringResource(R.string.history_trend_year_vs_last),
                    delta = delta,
                )
            }
        }
    }
}

@Composable
private fun TrendRow(label: String, delta: TrendDelta) {
    val isCheaper = delta.percentChange <= 0.0
    val badgeColor = if (isCheaper) TariffLowColor else TariffHighColor
    val pctText = formatPercentDelta(delta.percentChange)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "${formatPrice(delta.currentAvg)} vs ${formatPrice(delta.referenceAvg)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(BadgeCornerRadius))
                .background(badgeColor.copy(alpha = BADGE_BG_ALPHA))
                .padding(horizontal = BadgeHorizontalPadding, vertical = BadgeVerticalPadding),
        ) {
            Text(
                text = pctText,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = badgeColor,
            )
        }
    }
}

@Composable
private fun EvolutionChartCard(
    stats: PriceHistoryStats,
    selectedPointIndex: Int?,
    zoneCode: String,
    onSelectPoint: (Int) -> Unit,
) {
    val activePoint = stats.chartPoints.getOrNull(selectedPointIndex ?: stats.chartPoints.lastIndex)
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = CardElevation),
        shape = RoundedCornerShape(CardCornerRadius),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CardPadding),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.history_evolution_title, zoneCode),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                )
                if (activePoint != null) {
                    Text(
                        text = "${activePoint.detailLabel} · ${formatPrice(activePoint.avgPrice)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Text(
                text = stringResource(R.string.history_range_average, formatPrice(stats.rangeAverage)),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(ChartTopSpacing))
            HistoryChart(
                points = stats.chartPoints,
                averagePrice = stats.rangeAverage,
                selectedIndex = selectedPointIndex,
                onSelectPoint = onSelectPoint,
            )
        }
    }
}

@Composable
private fun MonthlyRecordsRow(stats: PriceHistoryStats) {
    val cheapest = stats.cheapestMonth
    val expensive = stats.mostExpensiveMonth
    if (cheapest == null && expensive == null) return

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(CardSpacing),
    ) {
        if (cheapest != null) {
            RecordCard(
                title = stringResource(R.string.history_cheapest_month),
                periodLabel = cheapest.yearMonth,
                price = formatPrice(cheapest.avgPrice),
                accent = TariffLowColor,
                modifier = Modifier.weight(1f),
            )
        }
        if (expensive != null) {
            RecordCard(
                title = stringResource(R.string.history_expensive_month),
                periodLabel = expensive.yearMonth,
                price = formatPrice(expensive.avgPrice),
                accent = TariffHighColor,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun RecordCard(
    title: String,
    periodLabel: String,
    price: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(
        modifier = modifier,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = CardElevation),
        shape = RoundedCornerShape(CardCornerRadius),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CardPadding),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(SmallSpacing))
            Text(
                text = price,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = accent,
            )
            Text(
                text = periodLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun YearlyRankingCard(
    years: List<YearStat>,
    cheapestYear: Int?,
    mostExpensiveYear: Int?,
) {
    val maxPrice = years.maxOf { it.avgPrice }.coerceAtLeast(MIN_BAR_SCALE)
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = CardElevation),
        shape = RoundedCornerShape(CardCornerRadius),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CardPadding),
            verticalArrangement = Arrangement.spacedBy(BarRowSpacing),
        ) {
            Text(
                text = stringResource(R.string.history_yearly_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            )
            years.forEach { stat ->
                val color = when (stat.year) {
                    cheapestYear -> TariffLowColor
                    mostExpensiveYear -> TariffHighColor
                    else -> MaterialTheme.colorScheme.primary
                }
                val targetFraction = (stat.avgPrice / maxPrice).toFloat().coerceIn(MIN_FRACTION, 1f)
                val animatedFraction by animateFloatAsState(
                    targetValue = targetFraction,
                    animationSpec = tween(BAR_ANIMATION_MS),
                    label = "yearBar_${stat.year}",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stat.year.toString(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.width(YearLabelWidth),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(HorizontalBarHeight)
                            .clip(RoundedCornerShape(HorizontalBarCorner))
                            .background(color.copy(alpha = BAR_TRACK_ALPHA)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedFraction)
                                .height(HorizontalBarHeight)
                                .clip(RoundedCornerShape(HorizontalBarCorner))
                                .background(color),
                        )
                    }
                    Spacer(modifier = Modifier.width(BarValueSpacing))
                    Text(
                        text = formatPrice(stat.avgPrice),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = color,
                    )
                }
            }
        }
    }
}

@Composable
private fun TariffBreakdownCard(averages: TariffAverages) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = CardElevation),
        shape = RoundedCornerShape(CardCornerRadius),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CardPadding),
            verticalArrangement = Arrangement.spacedBy(SmallSpacing),
        ) {
            Text(
                text = stringResource(R.string.history_tariff_averages_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            )
            Spacer(modifier = Modifier.height(SmallSpacing))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TariffColumn(
                    label = stringResource(R.string.history_tariff_low),
                    price = averages.low,
                    color = TariffLowColor,
                    modifier = Modifier.weight(1f),
                )
                TariffColumn(
                    label = stringResource(R.string.history_tariff_medium),
                    price = averages.medium,
                    color = TariffMediumColor,
                    modifier = Modifier.weight(1f),
                )
                TariffColumn(
                    label = stringResource(R.string.history_tariff_high),
                    price = averages.high,
                    color = TariffHighColor,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun TariffColumn(
    label: String,
    price: Double?,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = price?.let(::formatPrice) ?: "--",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = color,
        )
    }
}

@Composable
private fun WeekdayCard(
    weekdays: List<WeekdayStat>,
    cheapestIsoDay: Int?,
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = CardElevation),
        shape = RoundedCornerShape(CardCornerRadius),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CardPadding),
        ) {
            Text(
                text = stringResource(R.string.history_weekday_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            )
            Spacer(modifier = Modifier.height(BarRowSpacing))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                weekdays.forEach { stat ->
                    val isCheapest = stat.isoDayOfWeek == cheapestIsoDay
                    val accent = if (isCheapest) TariffLowColor else MaterialTheme.colorScheme.onSurface
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = stringResource(weekdayShortRes(stat.isoDayOfWeek)),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isCheapest) FontWeight.Bold else FontWeight.Normal,
                            ),
                            color = accent,
                        )
                        Text(
                            text = formatShortPrice(stat.avgPrice),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isCheapest) FontWeight.Bold else FontWeight.Normal,
                            ),
                            color = if (isCheapest) {
                                TariffLowColor
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }
        }
    }
}

private fun weekdayShortRes(isoDay: Int): Int = when (isoDay) {
    1 -> R.string.weekday_mon
    2 -> R.string.weekday_tue
    3 -> R.string.weekday_wed
    4 -> R.string.weekday_thu
    5 -> R.string.weekday_fri
    6 -> R.string.weekday_sat
    else -> R.string.weekday_sun
}

private fun formatPrice(price: Double): String =
    String.format(Locale.getDefault(), "%.3f €/kWh", price)

private fun formatShortPrice(price: Double): String =
    String.format(Locale.getDefault(), "%.3f", price)

private fun formatPercentDelta(percentChange: Double): String {
    val sign = if (percentChange > 0.0) "+" else "-"
    return String.format(Locale.getDefault(), "%s%.1f%%", sign, abs(percentChange))
}

@PreviewLightDark
@Composable
private fun HistoryScreenPreview() {
    val sampleDays = listOf(
        DailyPriceSummary("2024-04-01", 0.05, 0.09, 0.14, 0.06, 0.09, 0.13),
        DailyPriceSummary("2025-01-10", 0.18, 0.25, 0.34, 0.19, 0.25, 0.32),
        DailyPriceSummary("2026-11-15", 0.12, 0.18, 0.26, 0.18, null, null),
        DailyPriceSummary("2026-12-13", 0.09, 0.14, 0.20, 0.14, null, null),
    )
    LuzhoraTheme(dynamicColor = false) {
        HistoryScreen(
            state = HistoryUiState(
                selectedRange = HistoryRange.ALL_YEARS,
                stats = PriceHistoryAnalyzer.analyze(sampleDays, HistoryRange.ALL_YEARS),
                isLoading = false,
            ),
        )
    }
}

@PreviewLightDark
@Composable
private fun HistoryScreenOfflinePreview() {
    LuzhoraTheme(dynamicColor = false) {
        HistoryScreen(
            state = HistoryUiState(
                selectedRange = HistoryRange.LAST_30_DAYS,
                stats = null,
                isLoading = false,
                hasError = true,
            ),
        )
    }
}

private val ScreenPadding = 16.dp
private val CardSpacing = 12.dp
private val CardPadding = 16.dp
private val CardCornerRadius = 16.dp
private val CardElevation = 2.dp
private val ChipSpacing = 8.dp
private val ChipCornerRadius = 12.dp
private val ChipVerticalPadding = 8.dp
private val TrendRowSpacing = 10.dp
private val BadgeCornerRadius = 50.dp
private val BadgeHorizontalPadding = 10.dp
private val BadgeVerticalPadding = 4.dp
private val ChartTopSpacing = 12.dp
private val SmallSpacing = 4.dp
private val BarRowSpacing = 8.dp
private val YearLabelWidth = 42.dp
private val HorizontalBarHeight = 10.dp
private val HorizontalBarCorner = 5.dp
private val BarValueSpacing = 10.dp
private val LoadingVerticalPadding = 48.dp
private const val CONTENT_FADE_MS = 220
private const val CHIP_ANIMATION_MS = 180
private const val BAR_ANIMATION_MS = 350
private const val BADGE_BG_ALPHA = 0.15f
private const val BAR_TRACK_ALPHA = 0.16f
private const val MIN_BAR_SCALE = 0.05
private const val MIN_FRACTION = 0.08f
