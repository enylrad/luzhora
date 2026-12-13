package es.enylrad.luzhora.core.tariff

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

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

    @Test
    fun `nextTariffChangeMillis returns exact top of hour for weekday transition`() {
        // Monday 2026-12-14 09:55 (MEDIUM) -> Monday 2026-12-14 10:00 (HIGH)
        val now = utcCalendar(2026, Calendar.DECEMBER, 14, 9, 55)
        val expected = utcCalendar(2026, Calendar.DECEMBER, 14, 10, 0)
        assertEquals(expected.timeInMillis, nextTariffChangeMillis(now))
    }

    @Test
    fun `nextTariffChangeMillis transitions Friday night to Saturday midnight`() {
        // Friday 2026-12-18 23:30 (MEDIUM) -> Saturday 2026-12-19 00:00 (LOW)
        val now = utcCalendar(2026, Calendar.DECEMBER, 18, 23, 30)
        val expected = utcCalendar(2026, Calendar.DECEMBER, 19, 0, 0)
        assertEquals(expected.timeInMillis, nextTariffChangeMillis(now))
    }

    @Test
    fun `nextTariffChangeMillis skips entire weekend to Monday 08 00`() {
        // Saturday 2026-12-19 14:15 (LOW) -> Monday 2026-12-21 08:00 (MEDIUM)
        val now = utcCalendar(2026, Calendar.DECEMBER, 19, 14, 15)
        val expected = utcCalendar(2026, Calendar.DECEMBER, 21, 8, 0)
        assertEquals(expected.timeInMillis, nextTariffChangeMillis(now))
    }

    private fun utcCalendar(year: Int, month: Int, day: Int, hour: Int, minute: Int): Calendar =
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(year, month, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }
}
