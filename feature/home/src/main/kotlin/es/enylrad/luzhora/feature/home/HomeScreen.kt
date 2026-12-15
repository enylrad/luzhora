package es.enylrad.luzhora.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.Schedule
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
import es.enylrad.luzhora.core.designsystem.DataSourceNotice
import es.enylrad.luzhora.core.designsystem.TariffHighColor
import es.enylrad.luzhora.core.designsystem.TariffLowColor
import es.enylrad.luzhora.core.designsystem.TariffMediumColor
import es.enylrad.luzhora.core.designsystem.TariffOrb
import es.enylrad.luzhora.core.designsystem.accentColor
import es.enylrad.luzhora.core.designsystem.labelRes
import es.enylrad.luzhora.core.designsystem.theme.LuzhoraTheme
import es.enylrad.luzhora.core.prices.DailyPrices
import es.enylrad.luzhora.core.prices.HourlyPrice
import es.enylrad.luzhora.core.tariff.TariffPeriod
import java.util.Calendar

@Composable
fun HomeRoute(
    viewModel: HomeViewModel,
    onOpenSettings: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsState()
    HomeScreen(
        state = state,
        onRefresh = viewModel::refreshPrices,
        onSelectHour = viewModel::selectHour,
        onOpenSettings = onOpenSettings,
    )
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    onRefresh: () -> Unit = {},
    onSelectHour: (Int) -> Unit = {},
    onOpenSettings: () -> Unit = {},
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
    ) { paddingValues ->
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
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.home_refresh),
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.home_open_settings),
                    )
                }
            }

            HeroTariffCard(state = state, onRefresh = onRefresh)

            state.bestUpcomingHour?.let { best ->
                BestUpcomingCard(bestUpcomingHour = best)
            }

            state.dailyPrices?.let { daily ->
                TodayChartCard(
                    state = state,
                    dailyPrices = daily,
                    onSelectHour = onSelectHour,
                )
                DailySummaryRow(state = state)
            }

            DataSourceNotice()
        }
    }
}

private enum class HeroPriceState {
    LOADED,
    LOADING,
    ERROR,
}

@Composable
private fun HeroTariffCard(
    state: HomeUiState,
    onRefresh: () -> Unit,
) {
    val accent = state.period.accentColor()
    val priceState = when {
        state.currentHourlyPrice != null -> HeroPriceState.LOADED
        state.isLoading -> HeroPriceState.LOADING
        else -> HeroPriceState.ERROR
    }
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = CardElevation),
        shape = RoundedCornerShape(CardCornerRadius),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HeroPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TariffOrb(period = state.period)

            Spacer(modifier = Modifier.height(HeroElementSpacing))

            Text(
                text = stringResource(state.period.labelRes()),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = accent,
            )

            Spacer(modifier = Modifier.height(SmallSpacing))

            AnimatedContent(
                targetState = priceState,
                transitionSpec = {
                    fadeIn(tween(CONTENT_FADE_MS)) togetherWith fadeOut(tween(CONTENT_FADE_MS))
                },
                label = "heroPriceContent",
            ) { target ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    when (target) {
                        HeroPriceState.LOADED -> {
                            state.currentHourlyPrice?.let { current ->
                                Text(
                                    text = formatEurPerKwh(current.priceEurPerKwh),
                                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = "${formatHourSlot(state.currentHour)} · ${state.zone.code}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        HeroPriceState.LOADING -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(SmallSpacing),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(LoadingIndicatorSize),
                                    strokeWidth = LoadingStrokeWidth,
                                )
                                Text(
                                    text = stringResource(R.string.home_loading_price),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }

                        HeroPriceState.ERROR -> {
                            if (state.hasError) {
                                Text(
                                    text = stringResource(R.string.home_price_unavailable),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                TextButton(onClick = onRefresh) {
                                    Text(text = stringResource(R.string.home_retry))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(HeroElementSpacing))

            AdvicePill(advice = state.advice)

            Spacer(modifier = Modifier.height(HeroElementSpacing))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SmallSpacing),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(NextChangeIconSize),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(
                        R.string.home_next_change,
                        stringResource(state.nextPeriod.labelRes()),
                        state.nextChangeHourText,
                        state.nextChangeCountdownText,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AdvicePill(advice: PriceAdvice) {
    val (labelRes, pillColor) = when (advice) {
        PriceAdvice.GOOD -> R.string.home_advice_good to TariffLowColor
        PriceAdvice.AVERAGE -> R.string.home_advice_average to TariffMediumColor
        PriceAdvice.EXPENSIVE -> R.string.home_advice_expensive to TariffHighColor
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(PillCornerRadius))
            .background(pillColor.copy(alpha = PILL_BACKGROUND_ALPHA))
            .padding(horizontal = PillHorizontalPadding, vertical = PillVerticalPadding),
    ) {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = pillColor,
        )
    }
}

@Composable
private fun BestUpcomingCard(bestUpcomingHour: HourlyPrice) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = CardElevation),
        shape = RoundedCornerShape(CardCornerRadius),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CardPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_best_upcoming_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = formatHourSlot(bestUpcomingHour.hour),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                )
            }
            Text(
                text = formatEurPerKwh(bestUpcomingHour.priceEurPerKwh),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TariffLowColor,
            )
        }
    }
}

@Composable
private fun TodayChartCard(
    state: HomeUiState,
    dailyPrices: DailyPrices,
    onSelectHour: (Int) -> Unit,
) {
    val inspected = state.inspectedHourlyPrice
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
                    text = stringResource(R.string.home_today_chart_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                )
                if (inspected != null) {
                    Text(
                        text = "${formatShortHour(inspected.hour)} · ${formatEurPerKwh(inspected.priceEurPerKwh)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Spacer(modifier = Modifier.height(ChartTopSpacing))
            TodayPriceChart(
                hours = dailyPrices.hours,
                dayOfWeek = state.dayOfWeek,
                currentHour = state.currentHour,
                selectedHour = state.selectedHour,
                averagePrice = state.averagePriceEurPerKwh,
                onSelectHour = onSelectHour,
            )
        }
    }
}

@Composable
private fun DailySummaryRow(state: HomeUiState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(SummaryCardSpacing),
    ) {
        state.cheapestHour?.let { minHour ->
            SummaryMetricCard(
                label = stringResource(R.string.home_summary_min),
                value = formatEurPerKwh(minHour.priceEurPerKwh),
                subtitle = formatShortHour(minHour.hour),
                accent = TariffLowColor,
                modifier = Modifier.weight(1f),
            )
        }
        state.averagePriceEurPerKwh?.let { avg ->
            SummaryMetricCard(
                label = stringResource(R.string.home_summary_avg),
                value = formatEurPerKwh(avg),
                subtitle = stringResource(R.string.home_summary_today),
                accent = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
        }
        state.mostExpensiveHour?.let { maxHour ->
            SummaryMetricCard(
                label = stringResource(R.string.home_summary_max),
                value = formatEurPerKwh(maxHour.priceEurPerKwh),
                subtitle = formatShortHour(maxHour.hour),
                accent = TariffHighColor,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SummaryMetricCard(
    label: String,
    value: String,
    subtitle: String,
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
                .padding(SummaryCardPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(SmallSpacing))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun HomeScreenLoadedPreview() {
    val sampleHours = (0..23).map { hour ->
        val price = when (hour) {
            in 0..7 -> 0.115 + hour * 0.004
            in 10..13, in 18..21 -> 0.245 + (hour % 4) * 0.018
            else -> 0.165 + (hour % 3) * 0.012
        }
        HourlyPrice(hour = hour, priceEurPerKwh = price)
    }
    LuzhoraTheme(dynamicColor = false) {
        HomeScreen(
            state = HomeUiState(
                period = TariffPeriod.HIGH,
                currentHour = 19,
                dayOfWeek = Calendar.MONDAY,
                nextPeriod = TariffPeriod.MEDIUM,
                nextChangeHourText = "22:00",
                nextChangeCountdownText = "2h 15m",
                dailyPrices = DailyPrices("2026-12-14", "PCB", sampleHours),
                isLoading = false,
            ),
        )
    }
}

@PreviewLightDark
@Composable
private fun HomeScreenOfflinePreview() {
    LuzhoraTheme(dynamicColor = false) {
        HomeScreen(
            state = HomeUiState(
                period = TariffPeriod.LOW,
                currentHour = 12,
                dayOfWeek = Calendar.SUNDAY,
                nextPeriod = TariffPeriod.MEDIUM,
                nextChangeHourText = "08:00",
                nextChangeCountdownText = "19h 30m",
                dailyPrices = null,
                isLoading = false,
                hasError = true,
            ),
        )
    }
}

private val ScreenPadding = 16.dp
private val CardSpacing = 12.dp
private val CardPadding = 16.dp
private val HeroPadding = 20.dp
private val HeroElementSpacing = 12.dp
private val SmallSpacing = 4.dp
private val ChartTopSpacing = 12.dp
private val SummaryCardSpacing = 8.dp
private val SummaryCardPadding = 12.dp
private val CardCornerRadius = 16.dp
private val CardElevation = 2.dp
private val PillCornerRadius = 50.dp
private val PillHorizontalPadding = 12.dp
private val PillVerticalPadding = 6.dp
private val LoadingIndicatorSize = 18.dp
private val LoadingStrokeWidth = 2.dp
private val NextChangeIconSize = 16.dp
private const val CONTENT_FADE_MS = 220
private const val PILL_BACKGROUND_ALPHA = 0.15f
