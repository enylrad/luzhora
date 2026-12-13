package es.enylrad.luzhora.core.prices

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PriceHistoryAnalyzerTest {

    private val sampleDays = listOf(
        DailyPriceSummary("2024-04-01", min = 0.05, avg = 0.09, max = 0.14, low = 0.06, med = 0.09, high = 0.13),
        DailyPriceSummary("2024-04-02", min = 0.06, avg = 0.10, max = 0.15, low = 0.07, med = 0.10, high = 0.14),
        DailyPriceSummary("2025-01-10", min = 0.18, avg = 0.25, max = 0.34, low = 0.19, med = 0.25, high = 0.32),
        DailyPriceSummary("2025-01-11", min = 0.15, avg = 0.21, max = 0.28, low = 0.21, med = null, high = null),
        DailyPriceSummary("2026-11-15", min = 0.12, avg = 0.18, max = 0.26, low = 0.18, med = null, high = null),
        DailyPriceSummary("2026-12-12", min = 0.10, avg = 0.14, max = 0.20, low = 0.14, med = null, high = null),
        DailyPriceSummary("2026-12-13", min = 0.09, avg = 0.12, max = 0.18, low = 0.12, med = null, high = null),
    )

    @Test
    fun `computes cheapest and most expensive months and years across all history`() {
        val stats = PriceHistoryAnalyzer.analyze(sampleDays, HistoryRange.ALL_YEARS)
        assertNotNull(stats)
        stats!!

        assertEquals("2024-04", stats.cheapestMonth!!.yearMonth)
        assertEquals("2025-01", stats.mostExpensiveMonth!!.yearMonth)
        assertEquals(2024, stats.cheapestYear!!.year)
        assertEquals(2025, stats.mostExpensiveYear!!.year)
        assertEquals(3, stats.yearlyRanking.size)
        assertEquals(3, stats.chartPoints.size)
    }

    @Test
    fun `computes negative trend when current month and year are cheaper than previous`() {
        val stats = PriceHistoryAnalyzer.analyze(
            days = sampleDays,
            range = HistoryRange.LAST_30_DAYS,
            todayPriceAvg = 0.10,
        )!!

        assertTrue(stats.todayVs30Days!!.percentChange < 0.0)
        assertTrue(stats.thisMonthVsLastMonth!!.percentChange < 0.0)
        assertTrue(stats.thisYearVsLastYear!!.percentChange < 0.0)
    }

    @Test
    fun `computes tariff averages and weekday breakdown`() {
        val stats = PriceHistoryAnalyzer.analyze(sampleDays, HistoryRange.ALL_YEARS)!!

        assertNotNull(stats.tariffAverages.low)
        assertNotNull(stats.tariffAverages.medium)
        assertNotNull(stats.tariffAverages.high)
        assertTrue(stats.tariffAverages.low!! < stats.tariffAverages.high!!)
        assertNotNull(stats.cheapestWeekday)
    }
}
