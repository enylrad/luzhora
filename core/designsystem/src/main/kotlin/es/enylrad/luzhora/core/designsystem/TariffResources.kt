package es.enylrad.luzhora.core.designsystem

import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import es.enylrad.luzhora.core.tariff.TariffPeriod

@StringRes
fun TariffPeriod.labelRes(): Int = when (this) {
    TariffPeriod.HIGH -> R.string.high
    TariffPeriod.MEDIUM -> R.string.medium
    TariffPeriod.LOW -> R.string.low
}

@ColorRes
fun TariffPeriod.colorRes(): Int = when (this) {
    TariffPeriod.HIGH -> R.color.red
    TariffPeriod.MEDIUM -> R.color.yellow
    TariffPeriod.LOW -> R.color.green
}
