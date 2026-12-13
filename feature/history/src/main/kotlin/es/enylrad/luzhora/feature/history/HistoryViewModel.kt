package es.enylrad.luzhora.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import es.enylrad.luzhora.core.preferences.TariffZone
import es.enylrad.luzhora.core.preferences.UserPreferencesRepository
import es.enylrad.luzhora.core.prices.DailyPriceSummary
import es.enylrad.luzhora.core.prices.HistoryRange
import es.enylrad.luzhora.core.prices.PriceHistoryAnalyzer
import es.enylrad.luzhora.core.prices.PriceHistoryRepository
import es.enylrad.luzhora.core.prices.PriceHistoryStats
import es.enylrad.luzhora.core.prices.PriceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HistoryUiState(
    val selectedRange: HistoryRange = HistoryRange.LAST_30_DAYS,
    val stats: PriceHistoryStats? = null,
    val selectedPointIndex: Int? = null,
    val zone: TariffZone = TariffZone.PCB,
    val updatedAt: String = "",
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
)

class HistoryViewModel(
    private val historyRepository: PriceHistoryRepository,
    private val priceRepository: PriceRepository,
    private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private var cachedDays: List<DailyPriceSummary> = emptyList()
    private var cachedTodayAvg: Double? = null
    private var activeZone: TariffZone = TariffZone.PCB

    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.preferences
                .map { it.tariffZone }
                .distinctUntilChanged()
                .collect { zone ->
                    activeZone = zone
                    _uiState.update { it.copy(zone = zone) }
                    loadHistory(forceRefresh = false)
                }
        }
    }

    fun selectRange(range: HistoryRange) {
        val recomputed = PriceHistoryAnalyzer.analyze(cachedDays, range, cachedTodayAvg)
        _uiState.update {
            it.copy(
                selectedRange = range,
                stats = recomputed,
                selectedPointIndex = null,
            )
        }
    }

    fun selectPoint(index: Int?) {
        _uiState.update { current ->
            val toggled = if (current.selectedPointIndex == index) null else index
            current.copy(selectedPointIndex = toggled)
        }
    }

    fun refresh() {
        loadHistory(forceRefresh = true)
    }

    private fun loadHistory(forceRefresh: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, hasError = false) }
            cachedTodayAvg = priceRepository.getCachedTodayPrices(activeZone)?.averagePriceEurPerKwh()
            val result = historyRepository.getHistory(zone = activeZone, forceRefresh = forceRefresh)
            result.onSuccess { dataset ->
                cachedDays = dataset.days
                val range = _uiState.value.selectedRange
                val stats = PriceHistoryAnalyzer.analyze(dataset.days, range, cachedTodayAvg)
                _uiState.update {
                    it.copy(
                        stats = stats,
                        updatedAt = dataset.updatedAt,
                        selectedPointIndex = null,
                        isLoading = false,
                        hasError = false,
                    )
                }
            }.onFailure {
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        hasError = state.stats == null,
                    )
                }
            }
        }
    }

    companion object {
        fun factory(
            historyRepository: PriceHistoryRepository,
            priceRepository: PriceRepository,
            preferencesRepository: UserPreferencesRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                HistoryViewModel(historyRepository, priceRepository, preferencesRepository) as T
        }
    }
}
