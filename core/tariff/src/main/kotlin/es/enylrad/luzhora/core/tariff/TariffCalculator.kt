package es.enylrad.luzhora.core.tariff

import java.util.Calendar

/** Returns the active [TariffPeriod] for the given [calendar] instant. */
fun getTariffPeriod(calendar: Calendar = Calendar.getInstance()): TariffPeriod =
    getTariffPeriod(
        dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK),
        hourOfDay = calendar.get(Calendar.HOUR_OF_DAY),
    )

/** Returns the active [TariffPeriod] for a [Calendar.DAY_OF_WEEK] and 24-hour [hourOfDay]. */
fun getTariffPeriod(dayOfWeek: Int, hourOfDay: Int): TariffPeriod {
    if (dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY) {
        return TariffPeriod.LOW
    }
    return when (hourOfDay) {
        in TariffPeriod.HIGH.weekdayHours -> TariffPeriod.HIGH
        in TariffPeriod.MEDIUM.weekdayHours -> TariffPeriod.MEDIUM
        else -> TariffPeriod.LOW
    }
}

/**
 * Returns the epoch timestamp in milliseconds of the next hour boundary when the active
 * [TariffPeriod] changes relative to [calendar].
 */
fun nextTariffChangeMillis(calendar: Calendar = Calendar.getInstance()): Long {
    val currentPeriod = getTariffPeriod(calendar)
    val next = (calendar.clone() as Calendar).apply {
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.HOUR_OF_DAY, 1)
    }

    var hoursChecked = 0
    while (getTariffPeriod(next) == currentPeriod && hoursChecked < MAX_SEARCH_HOURS) {
        next.add(Calendar.HOUR_OF_DAY, 1)
        hoursChecked++
    }
    return next.timeInMillis
}

private const val MAX_SEARCH_HOURS = 24 * 7
