package es.enylrad.luzhora.core.prices

import es.enylrad.luzhora.core.preferences.TariffZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class EsiosPriceDataSource {

    suspend fun fetchDailyPrices(isoDate: String, zone: TariffZone): DailyPrices = withContext(Dispatchers.IO) {
        val endpoint = "$BASE_URL?locale=es&date=$isoDate"
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MILLIS
            readTimeout = TIMEOUT_MILLIS
            setRequestProperty("Accept", "application/json")
        }
        try {
            val statusCode = connection.responseCode
            if (statusCode != HttpURLConnection.HTTP_OK) {
                throw IOException("ESIOS Archive 70 returned HTTP $statusCode for $isoDate")
            }
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            EsiosPriceParser.parse(body, isoDate, zone)
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val BASE_URL = "https://api.esios.ree.es/archives/70/download_json"
        const val TIMEOUT_MILLIS = 10_000
    }
}
