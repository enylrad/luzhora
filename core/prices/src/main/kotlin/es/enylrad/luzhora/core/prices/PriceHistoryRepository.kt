package es.enylrad.luzhora.core.prices

import android.content.Context
import es.enylrad.luzhora.core.preferences.TariffZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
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
        val currentYear = calendar.get(Calendar.YEAR)
        val cached = readCache(zone)
        if (!forceRefresh && cached != null && cached.fetchedDate == today) {
            return@withContext Result.success(cached.dataset)
        }
        runCatching {
            fetchIncrementalDataset(zone, currentYear, today, cached)
        }.recoverCatching { error ->
            cached?.dataset ?: throw error
        }
    }

    private fun fetchIncrementalDataset(
        zone: TariffZone,
        currentYear: Int,
        today: String,
        cached: CachedHistory?,
    ): PriceHistoryDataset {
        val zoneKey = zone.code.lowercase(Locale.US)
        val indexUrl = "$BASE_URL/history-$zoneKey-index.json"
        val indexEtag = if (cached != null) readTextOrNull(etagFile(zoneKey, "index")) else null

        val indexResponse = fetchWithEtag(indexUrl, indexEtag)
        if (indexResponse == null && cached != null) {
            // 304 Not Modified on index: nothing changed on the data branch.
            writeText(metaFile(zone), today)
            return cached.dataset
        }

        val index = if (indexResponse != null) {
            json.decodeFromString<PriceHistoryIndex>(indexResponse.body)
        } else {
            return fetchMonolithicFallback(zone, today)
        }

        val mergedDays = mutableListOf<DailyPriceSummary>()
        for (year in index.years.sorted()) {
            val yearDataset = loadOrFetchYear(zoneKey, year, currentYear)
            mergedDays.addAll(yearDataset.days)
        }

        val dataset = PriceHistoryDataset(
            zone = index.zone,
            updatedAt = index.updatedAt,
            days = mergedDays.sortedBy { it.date },
        )
        writeCache(zone, json.encodeToString(dataset), today)
        indexResponse.etag?.let { writeText(etagFile(zoneKey, "index"), it) }
        return dataset
    }

    private fun loadOrFetchYear(
        zoneKey: String,
        year: Int,
        currentYear: Int,
    ): PriceHistoryDataset {
        val file = yearFile(zoneKey, year)
        val cachedYear = readYearCache(file)
        if (year < currentYear && cachedYear != null) {
            // Completed past years are immutable; never re-download once cached.
            return cachedYear
        }

        val url = "$BASE_URL/history-$zoneKey-$year.json"
        val etag = if (cachedYear != null) readTextOrNull(etagFile(zoneKey, year.toString())) else null
        val response = fetchWithEtag(url, etag)
            ?: return cachedYear ?: throw IOException("Received HTTP 304 without cached year $year")

        val parsed = json.decodeFromString<PriceHistoryDataset>(response.body)
        writeText(file, response.body)
        response.etag?.let { writeText(etagFile(zoneKey, year.toString()), it) }
        return parsed
    }

    private fun fetchMonolithicFallback(zone: TariffZone, today: String): PriceHistoryDataset {
        val zoneKey = zone.code.lowercase(Locale.US)
        val url = "$BASE_URL/history-$zoneKey.json"
        val response = fetchWithEtag(url, etag = null)
            ?: throw IOException("Unexpected HTTP 304 for monolithic history dataset")
        val parsed = json.decodeFromString<PriceHistoryDataset>(response.body)
        writeCache(zone, response.body, today)
        return parsed
    }

    /** Returns `null` on HTTP 304 Not Modified, or the body + optional ETag on HTTP 200. */
    private fun fetchWithEtag(url: String, etag: String?): HttpBody? {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MILLIS
            readTimeout = TIMEOUT_MILLIS
            setRequestProperty("Accept", "application/json")
            if (!etag.isNullOrBlank()) {
                setRequestProperty("If-None-Match", etag)
            }
        }
        try {
            val statusCode = connection.responseCode
            if (statusCode == HttpURLConnection.HTTP_NOT_MODIFIED) {
                return null
            }
            if (statusCode != HttpURLConnection.HTTP_OK) {
                throw IOException("History endpoint $url returned HTTP $statusCode")
            }
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val newEtag = connection.getHeaderField("ETag")?.trim()
            return HttpBody(body = body, etag = newEtag)
        } finally {
            connection.disconnect()
        }
    }

    private fun readYearCache(file: File): PriceHistoryDataset? {
        if (!file.isFile) return null
        return runCatching {
            json.decodeFromString<PriceHistoryDataset>(file.readText(Charsets.UTF_8))
        }.getOrNull()
    }

    private fun readCache(zone: TariffZone): CachedHistory? {
        val dataFile = dataFile(zone)
        if (!dataFile.isFile) return null
        val dataset = runCatching {
            json.decodeFromString<PriceHistoryDataset>(dataFile.readText(Charsets.UTF_8))
        }.getOrNull() ?: return null
        val fetchedDate = readTextOrNull(metaFile(zone)).orEmpty()
        return CachedHistory(dataset = dataset, fetchedDate = fetchedDate)
    }

    private fun writeCache(zone: TariffZone, rawJson: String, fetchedDate: String) {
        writeText(dataFile(zone), rawJson)
        writeText(metaFile(zone), fetchedDate)
    }

    private fun readTextOrNull(file: File): String? =
        file.takeIf { it.isFile }?.readText(Charsets.UTF_8)?.trim()

    private fun writeText(file: File, content: String) {
        cacheDir.mkdirs()
        file.writeText(content, Charsets.UTF_8)
    }

    private fun dataFile(zone: TariffZone): File =
        File(cacheDir, "history-${zone.code.lowercase(Locale.US)}.json")

    private fun metaFile(zone: TariffZone): File =
        File(cacheDir, "history-${zone.code.lowercase(Locale.US)}.meta")

    private fun yearFile(zoneKey: String, year: Int): File =
        File(cacheDir, "history-$zoneKey-$year.json")

    private fun etagFile(zoneKey: String, key: String): File =
        File(cacheDir, "history-$zoneKey-$key.etag")

    private fun formatIsoDate(calendar: Calendar): String =
        SimpleDateFormat(ISO_DATE_PATTERN, Locale.US).apply {
            timeZone = calendar.timeZone
        }.format(calendar.time)

    private data class HttpBody(
        val body: String,
        val etag: String?,
    )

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
