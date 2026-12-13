package es.enylrad.luzhora.core.prices

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import es.enylrad.luzhora.core.preferences.TariffZone
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.priceCacheDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "pvpc_price_cache",
)

class PriceCache(context: Context) {

    private val dataStore = context.applicationContext.priceCacheDataStore
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun get(isoDate: String, zone: TariffZone): DailyPrices? {
        val raw = dataStore.data.first()[cacheKey(isoDate, zone)] ?: return null
        return runCatching { json.decodeFromString<DailyPrices>(raw) }.getOrNull()
    }

    suspend fun put(prices: DailyPrices) {
        val key = stringPreferencesKey("${prices.date}_${prices.zoneCode}")
        val encoded = json.encodeToString(prices)
        dataStore.edit { prefs ->
            prefs[key] = encoded
        }
    }

    private fun cacheKey(isoDate: String, zone: TariffZone): Preferences.Key<String> =
        stringPreferencesKey("${isoDate}_${zone.code}")
}
