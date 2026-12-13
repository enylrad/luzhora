package es.enylrad.luzhora.feature.home

import es.enylrad.luzhora.core.preferences.TariffZone
import es.enylrad.luzhora.core.prices.DailyPrices
import es.enylrad.luzhora.core.prices.HourlyPrice
import es.enylrad.luzhora.core.tariff.TariffPeriod
import java.util.Locale

enum class PriceAdvice {
    GOOD,
    AVERAGE,
    EXPENSIVE,
}

data class HomeUiState(
    val period: TariffPeriod = TariffPeriod.LOW,
    val currentHour: Int = 0,
    val dayOfWeek: Int = 1,
    val nextPeriod: TariffPeriod = TariffPeriod.MEDIUM,
    val nextChangeHourText: String = "08:00",
    val nextChangeCountdownText: String = "",
    val dailyPrices: DailyPrices? = null,
    val selectedHour: Int? = null,
    val zone: TariffZone = TariffZone.PCB,
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
) {
    val currentHourlyPrice: HourlyPrice?
        get() = dailyPrices?.priceForHour(currentHour)

    val inspectedHourlyPrice: HourlyPrice?
        get() = dailyPrices?.priceForHour(selectedHour ?: currentHour)

    val averagePriceEurPerKwh: Double?
        get() = dailyPrices?.averagePriceEurPerKwh()

    val cheapestHour: HourlyPrice?
        get() = dailyPrices?.cheapestHour()

    val mostExpensiveHour: HourlyPrice?
        get() = dailyPrices?.mostExpensiveHour()

    val bestUpcomingHour: HourlyPrice?
        get() = dailyPrices?.cheapestUpcomingHour(currentHour)

    val advice: PriceAdvice
        get() {
            val current = currentHourlyPrice?.priceEurPerKwh
            val average = averagePriceEurPerKwh
            if (current != null && average != null && average > 0.0) {
                return when {
                    current <= average * GOOD_PRICE_RATIO -> PriceAdvice.GOOD
                    current >= average * EXPENSIVE_PRICE_RATIO -> PriceAdvice.EXPENSIVE
                    else -> PriceAdvice.AVERAGE
                }
            }
            return when (period) {
                TariffPeriod.LOW -> PriceAdvice.GOOD
                TariffPeriod.MEDIUM -> PriceAdvice.AVERAGE
                TariffPeriod.HIGH -> PriceAdvice.EXPENSIVE
            }
        }

    private companion object {
        const val GOOD_PRICE_RATIO = 0.90
        const val EXPENSIVE_PRICE_RATIO = 1.15
    }
}

fun formatEurPerKwh(price: Double, locale: Locale = Locale.getDefault()): String =
    String.format(locale, "%.3f €/kWh", price)

fun formatHourSlot(hour: Int): String {
    val nextHour = (hour + 1) % HOURS_IN_DAY
    return String.format(Locale.US, "%02d:00 – %02d:00", hour, nextHour)
}

fun formatShortHour(hour: Int): String = String.format(Locale.US, "%02d:00", hour)

private const val HOURS_IN_DAY = 24
