package es.enylrad.luzhora.core.prices

import android.content.Context
import es.enylrad.luzhora.core.preferences.TariffZone
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class PriceRepository(
    context: Context,
    private val dataSource: EsiosPriceDataSource = EsiosPriceDataSource(),
) {
    private val cache = PriceCache(context)

    suspend fun getTodayPrices(
        zone: TariffZone,
        forceRefresh: Boolean = false,
        calendar: Calendar = Calendar.getInstance(),
    ): Result<DailyPrices> = getPricesForDate(
        isoDate = formatIsoDate(calendar),
        zone = zone,
        forceRefresh = forceRefresh,
    )

    suspend fun getCachedTodayPrices(
        zone: TariffZone,
        calendar: Calendar = Calendar.getInstance(),
    ): DailyPrices? = cache.get(formatIsoDate(calendar), zone)

    suspend fun getPricesForDate(
        isoDate: String,
        zone: TariffZone,
        forceRefresh: Boolean = false,
    ): Result<DailyPrices> {
        if (!forceRefresh) {
            cache.get(isoDate, zone)?.let { return Result.success(it) }
        }
        return runCatching {
            val fresh = dataSource.fetchDailyPrices(isoDate, zone)
            cache.put(fresh)
            fresh
        }.recoverCatching { error ->
            cache.get(isoDate, zone) ?: throw error
        }
    }

    private fun formatIsoDate(calendar: Calendar): String =
        SimpleDateFormat(ISO_DATE_PATTERN, Locale.US).apply {
            timeZone = calendar.timeZone
        }.format(calendar.time)

    private companion object {
        const val ISO_DATE_PATTERN = "yyyy-MM-dd"
    }
}
