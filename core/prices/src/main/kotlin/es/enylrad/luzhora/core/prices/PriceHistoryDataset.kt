package es.enylrad.luzhora.core.prices

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Compact daily PVPC price summary in EUR per kWh. */
@Serializable
data class DailyPriceSummary(
    @SerialName("d")
    val date: String,
    val min: Double,
    val avg: Double,
    val max: Double,
    val low: Double? = null,
    val med: Double? = null,
    val high: Double? = null,
)

/** Full historical PVPC dataset for a single tariff zone (`PCB` or `CYM`). */
@Serializable
data class PriceHistoryDataset(
    val zone: String,
    val updatedAt: String,
    val days: List<DailyPriceSummary>,
)

/** Lightweight index listing the available yearly history partitions for a zone. */
@Serializable
data class PriceHistoryIndex(
    val zone: String,
    val updatedAt: String,
    val years: List<Int>,
)
