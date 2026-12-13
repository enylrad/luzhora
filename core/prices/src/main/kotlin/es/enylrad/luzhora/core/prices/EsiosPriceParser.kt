package es.enylrad.luzhora.core.prices

import es.enylrad.luzhora.core.preferences.TariffZone
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Parses Red Eléctrica ESIOS Archive 70 JSON (`download_json`) into [DailyPrices]. */
object EsiosPriceParser {

    private val json = Json { ignoreUnknownKeys = true }

    fun parse(rawJson: String, isoDate: String, zone: TariffZone): DailyPrices {
        val payload = json.decodeFromString<EsiosArchivePayload>(rawJson)
        val hours = payload.pvpc.mapNotNull { entry ->
            val hour = parseStartHour(entry.hourRange) ?: return@mapNotNull null
            val rawPrice = when (zone) {
                TariffZone.PCB -> entry.pcb
                TariffZone.CYM -> entry.cym
            }
            val eurPerMwh = rawPrice?.replace(',', '.')?.toDoubleOrNull() ?: return@mapNotNull null
            HourlyPrice(hour = hour, priceEurPerKwh = eurPerMwh / MWH_TO_KWH)
        }
            .distinctBy { it.hour }
            .sortedBy { it.hour }

        require(hours.isNotEmpty()) { "ESIOS payload contained no valid PVPC hours for $isoDate ($zone)" }
        return DailyPrices(date = isoDate, zoneCode = zone.code, hours = hours)
    }

    private fun parseStartHour(hourRange: String?): Int? {
        val startToken = hourRange?.substringBefore('-')?.trim() ?: return null
        val hour = startToken.toIntOrNull() ?: return null
        return hour.takeIf { it in MIN_HOUR..MAX_HOUR }
    }

    @Serializable
    private data class EsiosArchivePayload(
        @SerialName("PVPC")
        val pvpc: List<EsiosPvpcEntry> = emptyList(),
    )

    @Serializable
    private data class EsiosPvpcEntry(
        @SerialName("Hora")
        val hourRange: String? = null,
        @SerialName("PCB")
        val pcb: String? = null,
        @SerialName("CYM")
        val cym: String? = null,
    )

    private const val MWH_TO_KWH = 1000.0
    private const val MIN_HOUR = 0
    private const val MAX_HOUR = 23
}
