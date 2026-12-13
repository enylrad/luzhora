package es.enylrad.luzhora.core.prices

import android.content.Context
import es.enylrad.luzhora.core.preferences.TariffZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class PriceHistoryRepository(context: Context) {

    private val cacheDir = File(context.applicationContext.filesDir, CACHE_SUBDIR)
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun getHistory(
        zone: TariffZone,
        forceRefresh: Boolean = false,
        calendar: Calendar = Calendar.getInstance(),
    ): Result<PriceHistoryDataset> = withContext(Dispatchers.IO) {
        val today = formatIsoDate(calendar)
        val cached = readCache(zone)
        if (!forceRefresh && cached != null && cached.fetchedDate == today) {
            return@withContext Result.success(cached.dataset)
        }
        runCatching {
            val raw = downloadRawJson(zone)
            val parsed = json.decodeFromString<PriceHistoryDataset>(raw)
            writeCache(zone, raw, today)
            parsed
        }.recoverCatching { error ->
            cached?.dataset ?: throw error
        }
    }

    private fun downloadRawJson(zone: TariffZone): String {
        val url = "$BASE_URL/history-${zone.code.lowercase(Locale.US)}.json"
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MILLIS
            readTimeout = TIMEOUT_MILLIS
            setRequestProperty("Accept", "application/json")
        }
        try {
            val statusCode = connection.responseCode
            if (statusCode != HttpURLConnection.HTTP_OK) {
                throw IOException("History dataset returned HTTP $statusCode for ${zone.code}")
            }
            return connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun readCache(zone: TariffZone): CachedHistory? {
        val dataFile = dataFile(zone)
        val metaFile = metaFile(zone)
        if (!dataFile.isFile) return null
        val dataset = runCatching {
            json.decodeFromString<PriceHistoryDataset>(dataFile.readText(Charsets.UTF_8))
        }.getOrNull() ?: return null
        val fetchedDate = metaFile.takeIf { it.isFile }?.readText(Charsets.UTF_8)?.trim().orEmpty()
        return CachedHistory(dataset = dataset, fetchedDate = fetchedDate)
    }

    private fun writeCache(zone: TariffZone, rawJson: String, fetchedDate: String) {
        cacheDir.mkdirs()
        dataFile(zone).writeText(rawJson, Charsets.UTF_8)
        metaFile(zone).writeText(fetchedDate, Charsets.UTF_8)
    }

    private fun dataFile(zone: TariffZone): File =
        File(cacheDir, "history-${zone.code.lowercase(Locale.US)}.json")

    private fun metaFile(zone: TariffZone): File =
        File(cacheDir, "history-${zone.code.lowercase(Locale.US)}.meta")

    private fun formatIsoDate(calendar: Calendar): String =
        SimpleDateFormat(ISO_DATE_PATTERN, Locale.US).apply {
            timeZone = calendar.timeZone
        }.format(calendar.time)

    private data class CachedHistory(
        val dataset: PriceHistoryDataset,
        val fetchedDate: String,
    )

    private companion object {
        const val BASE_URL = "https://raw.githubusercontent.com/enylrad/luzhora/data"
        const val CACHE_SUBDIR = "price_history"
        const val TIMEOUT_MILLIS = 15_000
        const val ISO_DATE_PATTERN = "yyyy-MM-dd"
    }
}
