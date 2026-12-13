package es.enylrad.luzhora.feature.home

import es.enylrad.luzhora.core.prices.DailyPrices
import es.enylrad.luzhora.core.prices.HourlyPrice
import es.enylrad.luzhora.core.tariff.TariffPeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class HomeUiStateTest {

    private val samplePrices = DailyPrices(
        date = "2026-12-13",
        zoneCode = "PCB",
        hours = listOf(
            HourlyPrice(hour = 0, priceEurPerKwh = 0.100),
            HourlyPrice(hour = 10, priceEurPerKwh = 0.200),
            HourlyPrice(hour = 14, priceEurPerKwh = 0.180),
            HourlyPrice(hour = 20, priceEurPerKwh = 0.320),
        ),
    )

    @Test
    fun adviceUsesPriceRatioWhenDailyPricesAvailable() {
        // Average is 0.200 €/kWh -> <= 0.180 is GOOD, >= 0.230 is EXPENSIVE, between is AVERAGE
        val goodState = HomeUiState(currentHour = 0, dailyPrices = samplePrices)
        val averageState = HomeUiState(currentHour = 10, dailyPrices = samplePrices)
        val expensiveState = HomeUiState(currentHour = 20, dailyPrices = samplePrices)

        assertEquals(PriceAdvice.GOOD, goodState.advice)
        assertEquals(PriceAdvice.AVERAGE, averageState.advice)
        assertEquals(PriceAdvice.EXPENSIVE, expensiveState.advice)
    }

    @Test
    fun adviceFallsBackToTariffPeriodWhenOffline() {
        assertEquals(PriceAdvice.GOOD, HomeUiState(period = TariffPeriod.LOW).advice)
        assertEquals(PriceAdvice.AVERAGE, HomeUiState(period = TariffPeriod.MEDIUM).advice)
        assertEquals(PriceAdvice.EXPENSIVE, HomeUiState(period = TariffPeriod.HIGH).advice)
    }

    @Test
    fun summaryAndInspectedHoursResolveCorrectly() {
        val state = HomeUiState(currentHour = 10, selectedHour = 20, dailyPrices = samplePrices)

        assertEquals(0.200, state.currentHourlyPrice!!.priceEurPerKwh, 0.0001)
        assertEquals(0.320, state.inspectedHourlyPrice!!.priceEurPerKwh, 0.0001)
        assertEquals(0.200, state.averagePriceEurPerKwh!!, 0.0001)
        assertEquals(0, state.cheapestHour?.hour)
        assertEquals(20, state.mostExpensiveHour?.hour)
        assertEquals(14, state.bestUpcomingHour?.hour)
    }

    @Test
    fun inspectedHourDefaultsToCurrentHourWhenUnselected() {
        val state = HomeUiState(currentHour = 14, selectedHour = null, dailyPrices = samplePrices)
        assertEquals(14, state.inspectedHourlyPrice?.hour)
        assertNull(HomeUiState(currentHour = 14, dailyPrices = null).inspectedHourlyPrice)
    }

    @Test
    fun formattingHelpersHandleMidnightWrapAndLocale() {
        assertEquals("0.144 €/kWh", formatEurPerKwh(0.144, Locale.US))
        assertEquals("08:00 – 09:00", formatHourSlot(8))
        assertEquals("23:00 – 00:00", formatHourSlot(23))
        assertEquals("05:00", formatShortHour(5))
    }
}
