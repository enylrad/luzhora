package es.enylrad.luzhora.core.tariff

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class TariffCalculatorTest {
    @Test
    fun `weekends are always low tariff`() {
        for (day in listOf(Calendar.SATURDAY, Calendar.SUNDAY)) {
            for (hour in 0..23) {
                assertEquals(TariffPeriod.LOW, getTariffPeriod(dayOfWeek = day, hourOfDay = hour))
            }
        }
    }

    @Test
    fun `weekday hours map to expected tariff periods`() {
        for (hour in 0..7) {
            assertEquals(TariffPeriod.LOW, getTariffPeriod(Calendar.MONDAY, hour))
        }
        for (hour in listOf(8, 9, 14, 15, 16, 17, 22, 23)) {
            assertEquals(TariffPeriod.MEDIUM, getTariffPeriod(Calendar.WEDNESDAY, hour))
        }
        for (hour in listOf(10, 11, 12, 13, 18, 19, 20, 21)) {
            assertEquals(TariffPeriod.HIGH, getTariffPeriod(Calendar.FRIDAY, hour))
        }
    }
}
