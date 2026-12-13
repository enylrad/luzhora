package es.enylrad.luzhora.core.prices

import kotlinx.serialization.Serializable

/** Full day's hourly PVPC prices for a given ISO date (`yyyy-MM-dd`) and tariff zone code. */
@Serializable
data class DailyPrices(
    val date: String,
    val zoneCode: String,
    val hours: List<HourlyPrice>,
) {
    fun priceForHour(hour: Int): HourlyPrice? = hours.firstOrNull { it.hour == hour }

    fun averagePriceEurPerKwh(): Double? =
        hours.takeIf { it.isNotEmpty() }?.map { it.priceEurPerKwh }?.average()

    fun cheapestHour(): HourlyPrice? = hours.minByOrNull { it.priceEurPerKwh }

    fun mostExpensiveHour(): HourlyPrice? = hours.maxByOrNull { it.priceEurPerKwh }

    /** Returns the cheapest hour strictly at or after [fromHour] for planning appliances today. */
    fun cheapestUpcomingHour(fromHour: Int): HourlyPrice? =
        hours.filter { it.hour >= fromHour }.minByOrNull { it.priceEurPerKwh }
}
