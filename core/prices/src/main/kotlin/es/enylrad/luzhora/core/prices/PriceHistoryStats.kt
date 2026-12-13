package es.enylrad.luzhora.core.prices

enum class HistoryRange {
    LAST_7_DAYS,
    LAST_30_DAYS,
    LAST_12_MONTHS,
    ALL_YEARS,
}

data class ChartPoint(
    val label: String,
    val detailLabel: String,
    val avgPrice: Double,
    val minPrice: Double,
    val maxPrice: Double,
)

data class MonthStat(
    val yearMonth: String,
    val avgPrice: Double,
)

data class YearStat(
    val year: Int,
    val avgPrice: Double,
)

/** [isoDayOfWeek] is 1 (Monday) through 7 (Sunday). */
data class WeekdayStat(
    val isoDayOfWeek: Int,
    val avgPrice: Double,
)

data class TrendDelta(
    val currentAvg: Double,
    val referenceAvg: Double,
    val percentChange: Double,
)

data class TariffAverages(
    val low: Double?,
    val medium: Double?,
    val high: Double?,
)

data class PriceHistoryStats(
    val range: HistoryRange,
    val totalDays: Int,
    val chartPoints: List<ChartPoint>,
    val rangeAverage: Double,
    val todayVs30Days: TrendDelta?,
    val thisMonthVsLastMonth: TrendDelta?,
    val thisYearVsLastYear: TrendDelta?,
    val cheapestMonth: MonthStat?,
    val mostExpensiveMonth: MonthStat?,
    val yearlyRanking: List<YearStat>,
    val cheapestYear: YearStat?,
    val mostExpensiveYear: YearStat?,
    val tariffAverages: TariffAverages,
    val weekdayAverages: List<WeekdayStat>,
    val cheapestWeekday: WeekdayStat?,
)
