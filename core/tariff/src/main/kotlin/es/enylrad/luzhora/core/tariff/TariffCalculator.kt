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
