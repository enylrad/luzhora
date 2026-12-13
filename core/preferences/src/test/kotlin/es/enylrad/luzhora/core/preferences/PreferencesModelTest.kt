package es.enylrad.luzhora.core.preferences

import org.junit.Assert.assertEquals
import org.junit.Test

class PreferencesModelTest {

    @Test
    fun themeModeParsesKnownValuesAndFallsBackToSystem() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromName("SYSTEM"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromName("LIGHT"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromName("DARK"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromName("UNKNOWN"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromName(null))
    }

    @Test
    fun tariffZoneParsesKnownCodesAndFallsBackToPcb() {
        assertEquals(TariffZone.PCB, TariffZone.fromCode("PCB"))
        assertEquals(TariffZone.CYM, TariffZone.fromCode("CYM"))
        assertEquals(TariffZone.PCB, TariffZone.fromCode("INVALID"))
        assertEquals(TariffZone.PCB, TariffZone.fromCode(null))
    }
}
