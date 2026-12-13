package es.enylrad.luzhora.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import es.enylrad.luzhora.core.preferences.TariffZone
import es.enylrad.luzhora.core.preferences.UserPreferencesRepository
import es.enylrad.luzhora.core.prices.PriceRepository
import es.enylrad.luzhora.core.tariff.getTariffPeriod
import es.enylrad.luzhora.core.tariff.nextTariffChangeMillis
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

class HomeViewModel(
    private val priceRepository: PriceRepository,
    private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private var clockJob: Job? = null
    private var lastLoadedDate: String? = null
    private var activeZone: TariffZone = TariffZone.PCB

    private val _uiState = MutableStateFlow(buildClockSnapshot(HomeUiState()))
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.preferences
                .map { it.tariffZone }
                .distinctUntilChanged()
                .collect { zone ->
                    activeZone = zone
                    _uiState.update { it.copy(zone = zone) }
                    loadTodayPrices(forceRefresh = false)
                }
        }
    }

    fun startProcessCheckPrice() {
        if (clockJob?.isActive == true) return
        clockJob = viewModelScope.launch {
            while (isActive) {
                val now = Calendar.getInstance()
                _uiState.update { buildClockSnapshot(it, now) }
                val todayKey = isoDateKey(now)
                if (lastLoadedDate != null && lastLoadedDate != todayKey) {
                    loadTodayPrices(forceRefresh = true)
                }
                delay(CLOCK_TICK_MS)
            }
        }
    }

    fun pauseProcessCheckPrice() {
        clockJob?.cancel()
        clockJob = null
    }

    fun refreshPrices() {
        loadTodayPrices(forceRefresh = true)
    }

    fun selectHour(hour: Int?) {
        _uiState.update { current ->
            val toggled = if (current.selectedHour == hour) null else hour
            current.copy(selectedHour = toggled)
        }
    }

    private fun loadTodayPrices(forceRefresh: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, hasError = false) }
            val result = priceRepository.getTodayPrices(zone = activeZone, forceRefresh = forceRefresh)
            result.onSuccess { dailyPrices ->
                lastLoadedDate = dailyPrices.date
                _uiState.update { state ->
                    buildClockSnapshot(
                        state.copy(
                            dailyPrices = dailyPrices,
                            isLoading = false,
                            hasError = false,
                        ),
                    )
                }
            }.onFailure {
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        hasError = state.dailyPrices == null,
                    )
                }
            }
        }
    }

    private fun buildClockSnapshot(
        state: HomeUiState,
        now: Calendar = Calendar.getInstance(),
    ): HomeUiState {
        val currentPeriod = getTariffPeriod(now)
        val nextChangeMillis = nextTariffChangeMillis(now)
        val nextCalendar = (now.clone() as Calendar).apply { timeInMillis = nextChangeMillis }
        val nextPeriod = getTariffPeriod(nextCalendar)
        val remainingMinutes = TimeUnit.MILLISECONDS.toMinutes(
            (nextChangeMillis - now.timeInMillis).coerceAtLeast(0L),
        )
        val hours = remainingMinutes / MINUTES_PER_HOUR
        val minutes = remainingMinutes % MINUTES_PER_HOUR
        val countdown = if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"

        return state.copy(
            period = currentPeriod,
            currentHour = now.get(Calendar.HOUR_OF_DAY),
            dayOfWeek = now.get(Calendar.DAY_OF_WEEK),
            nextPeriod = nextPeriod,
            nextChangeHourText = formatShortHour(nextCalendar.get(Calendar.HOUR_OF_DAY)),
            nextChangeCountdownText = countdown,
        )
    }

    private fun isoDateKey(calendar: Calendar): String = String.format(
        Locale.US,
        "%04d-%02d-%02d",
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH) + 1,
        calendar.get(Calendar.DAY_OF_MONTH),
    )

    companion object {
        private val CLOCK_TICK_MS = TimeUnit.SECONDS.toMillis(15)
        private const val MINUTES_PER_HOUR = 60L

        fun factory(
            priceRepository: PriceRepository,
            preferencesRepository: UserPreferencesRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                HomeViewModel(priceRepository, preferencesRepository) as T
        }
    }
}
