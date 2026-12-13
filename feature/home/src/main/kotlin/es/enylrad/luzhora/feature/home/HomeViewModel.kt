package es.enylrad.luzhora.feature.home

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import es.enylrad.luzhora.core.tariff.TariffPeriod
import es.enylrad.luzhora.core.tariff.getTariffPeriod
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class HomeViewModel : ViewModel() {

    private var checkJob: Job? = null

    private val _currentPeriod = mutableStateOf(getTariffPeriod())
    val currentPeriod: State<TariffPeriod> = _currentPeriod

    fun startProcessCheckPrice() {
        if (checkJob?.isActive == true) return
        checkJob = viewModelScope.launch {
            while (isActive) {
                _currentPeriod.value = getTariffPeriod()
                delay(TimeUnit.SECONDS.toMillis(1))
            }
        }
    }

    fun pauseProcessCheckPrice() {
        checkJob?.cancel()
        checkJob = null
    }
}
