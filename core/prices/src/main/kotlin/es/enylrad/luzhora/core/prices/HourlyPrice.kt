package es.enylrad.luzhora.core.prices

import kotlinx.serialization.Serializable

/** Hourly PVPC electricity price in EUR per kWh for a 24-hour slot ([hour] in 0..23). */
@Serializable
data class HourlyPrice(
    val hour: Int,
    val priceEurPerKwh: Double,
)
