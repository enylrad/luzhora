package es.enylrad.luzhora.core.designsystem

import androidx.compose.ui.graphics.Color
import es.enylrad.luzhora.core.tariff.TariffPeriod

val TariffLowColor = Color(0xFF2E9E47)
val TariffMediumColor = Color(0xFFE69A17)
val TariffHighColor = Color(0xFFD93025)

fun TariffPeriod.accentColor(): Color = when (this) {
    TariffPeriod.LOW -> TariffLowColor
    TariffPeriod.MEDIUM -> TariffMediumColor
    TariffPeriod.HIGH -> TariffHighColor
}
