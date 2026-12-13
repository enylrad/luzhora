package es.enylrad.luzhora.core.prices

import java.util.Calendar
import java.util.TimeZone

/** Pure statistical engine computing trends, rankings, and chart series from [DailyPriceSummary] records. */
object PriceHistoryAnalyzer {

    fun analyze(
        days: List<DailyPriceSummary>,
        range: HistoryRange,
        todayPriceAvg: Double? = null,
    ): PriceHistoryStats? {
        if (days.isEmpty()) return null
        val sorted = days.sortedBy { it.date }
        val filtered = filterForRange(sorted, range)
        if (filtered.isEmpty()) return null

        val chartPoints = buildChartPoints(filtered, range)
        val rangeAverage = filtered.map { it.avg }.average()

        val last30 = sorted.takeLast(DAYS_IN_MONTH)
        val reference30Avg = last30.map { it.avg }.average()
        val latestAvg = todayPriceAvg ?: sorted.last().avg
        val todayVs30Days = computeDelta(latestAvg, reference30Avg)

        val monthlyStats = computeMonthlyStats(sorted)
        val thisMonthVsLastMonth = if (monthlyStats.size >= 2) {
            computeDelta(
                current = monthlyStats.last().avgPrice,
                reference = monthlyStats[monthlyStats.lastIndex - 1].avgPrice,
            )
        } else {
            null
        }

        val yearlyStats = computeYearlyStats(sorted)
        val thisYearVsLastYear = if (yearlyStats.size >= 2) {
            computeDelta(
                current = yearlyStats.last().avgPrice,
                reference = yearlyStats[yearlyStats.lastIndex - 1].avgPrice,
            )
        } else {
            null
        }

        val filteredMonths = computeMonthlyStats(filtered)
        val cheapestMonth = filteredMonths.minByOrNull { it.avgPrice }
        val mostExpensiveMonth = filteredMonths.maxByOrNull { it.avgPrice }

        val cheapestYear = yearlyStats.minByOrNull { it.avgPrice }
        val mostExpensiveYear = yearlyStats.maxByOrNull { it.avgPrice }

        val tariffAverages = TariffAverages(
            low = filtered.mapNotNull { it.low }.takeIf { it.isNotEmpty() }?.average(),
            medium = filtered.mapNotNull { it.med }.takeIf { it.isNotEmpty() }?.average(),
            high = filtered.mapNotNull { it.high }.takeIf { it.isNotEmpty() }?.average(),
        )

        val weekdayAverages = computeWeekdayStats(filtered)
        val cheapestWeekday = weekdayAverages.minByOrNull { it.avgPrice }

        return PriceHistoryStats(
            range = range,
            totalDays = sorted.size,
            chartPoints = chartPoints,
            rangeAverage = rangeAverage,
            todayVs30Days = todayVs30Days,
            thisMonthVsLastMonth = thisMonthVsLastMonth,
            thisYearVsLastYear = thisYearVsLastYear,
            cheapestMonth = cheapestMonth,
            mostExpensiveMonth = mostExpensiveMonth,
            yearlyRanking = yearlyStats,
            cheapestYear = cheapestYear,
            mostExpensiveYear = mostExpensiveYear,
            tariffAverages = tariffAverages,
            weekdayAverages = weekdayAverages,
            cheapestWeekday = cheapestWeekday,
        )
    }

    private fun filterForRange(
        sorted: List<DailyPriceSummary>,
        range: HistoryRange,
    ): List<DailyPriceSummary> = when (range) {
        HistoryRange.LAST_7_DAYS -> sorted.takeLast(DAYS_IN_WEEK)

        HistoryRange.LAST_30_DAYS -> sorted.takeLast(DAYS_IN_MONTH)

        HistoryRange.LAST_12_MONTHS -> {
            val allMonths = sorted.map { it.date.take(YEAR_MONTH_LENGTH) }.distinct()
            val recentMonths = allMonths.takeLast(MONTHS_IN_YEAR).toSet()
            sorted.filter { it.date.take(YEAR_MONTH_LENGTH) in recentMonths }
        }

        HistoryRange.ALL_YEARS -> sorted
    }

    private fun buildChartPoints(
        filtered: List<DailyPriceSummary>,
        range: HistoryRange,
    ): List<ChartPoint> = when (range) {
        HistoryRange.LAST_7_DAYS, HistoryRange.LAST_30_DAYS -> filtered.map { day ->
            ChartPoint(
                label = day.date.substring(DAY_START_INDEX),
                detailLabel = day.date,
                avgPrice = day.avg,
                minPrice = day.min,
                maxPrice = day.max,
            )
        }

        HistoryRange.LAST_12_MONTHS ->
            filtered
                .groupBy { it.date.take(YEAR_MONTH_LENGTH) }
                .toSortedMap()
                .map { (yearMonth, monthDays) ->
                    ChartPoint(
                        label = yearMonth.substring(MONTH_START_INDEX),
                        detailLabel = yearMonth,
                        avgPrice = monthDays.map { it.avg }.average(),
                        minPrice = monthDays.minOf { it.min },
                        maxPrice = monthDays.maxOf { it.max },
                    )
                }

        HistoryRange.ALL_YEARS ->
            filtered
                .groupBy { it.date.take(YEAR_LENGTH) }
                .toSortedMap()
                .map { (year, yearDays) ->
                    ChartPoint(
                        label = year,
                        detailLabel = year,
                        avgPrice = yearDays.map { it.avg }.average(),
                        minPrice = yearDays.minOf { it.min },
                        maxPrice = yearDays.maxOf { it.max },
                    )
                }
    }

    private fun computeMonthlyStats(days: List<DailyPriceSummary>): List<MonthStat> = days
        .groupBy { it.date.take(YEAR_MONTH_LENGTH) }
        .toSortedMap()
        .map { (yearMonth, group) ->
            MonthStat(yearMonth = yearMonth, avgPrice = group.map { it.avg }.average())
        }

    private fun computeYearlyStats(days: List<DailyPriceSummary>): List<YearStat> = days
        .groupBy { it.date.take(YEAR_LENGTH).toIntOrNull() }
        .filterKeys { it != null }
        .toSortedMap(compareBy { it })
        .map { (year, group) ->
            YearStat(year = year!!, avgPrice = group.map { it.avg }.average())
        }

    private fun computeWeekdayStats(days: List<DailyPriceSummary>): List<WeekdayStat> {
        val grouped = days.groupBy { isoDayOfWeek(it.date) }.filterKeys { it != null }
        return (ISO_MONDAY..ISO_SUNDAY).mapNotNull { isoDay ->
            val entries = grouped[isoDay] ?: return@mapNotNull null
            WeekdayStat(isoDayOfWeek = isoDay, avgPrice = entries.map { it.avg }.average())
        }
    }

    private fun isoDayOfWeek(isoDate: String): Int? {
        val parts = isoDate.split('-')
        if (parts.size != DATE_PARTS_COUNT) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(year, month - 1, day, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return when (calendar.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> ISO_MONDAY
            Calendar.TUESDAY -> ISO_TUESDAY
            Calendar.WEDNESDAY -> ISO_WEDNESDAY
            Calendar.THURSDAY -> ISO_THURSDAY
            Calendar.FRIDAY -> ISO_FRIDAY
            Calendar.SATURDAY -> ISO_SATURDAY
            Calendar.SUNDAY -> ISO_SUNDAY
            else -> null
        }
    }

    private fun computeDelta(current: Double, reference: Double): TrendDelta? {
        if (reference <= 0.0) return null
        val pct = ((current - reference) / reference) * PERCENT_SCALE
        return TrendDelta(currentAvg = current, referenceAvg = reference, percentChange = pct)
    }

    private const val DAYS_IN_WEEK = 7
    private const val DAYS_IN_MONTH = 30
    private const val MONTHS_IN_YEAR = 12
    private const val YEAR_LENGTH = 4
    private const val YEAR_MONTH_LENGTH = 7
    private const val MONTH_START_INDEX = 5
    private const val DAY_START_INDEX = 8
    private const val DATE_PARTS_COUNT = 3
    private const val PERCENT_SCALE = 100.0
    private const val ISO_MONDAY = 1
    private const val ISO_TUESDAY = 2
    private const val ISO_WEDNESDAY = 3
    private const val ISO_THURSDAY = 4
    private const val ISO_FRIDAY = 5
    private const val ISO_SATURDAY = 6
    private const val ISO_SUNDAY = 7
}
