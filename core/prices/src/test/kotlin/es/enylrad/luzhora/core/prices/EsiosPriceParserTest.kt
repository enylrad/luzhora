package es.enylrad.luzhora.core.prices

import es.enylrad.luzhora.core.preferences.TariffZone
import org.junit.Assert.assertEquals
import org.junit.Test

class EsiosPriceParserTest {

    private val sampleJson = """
        {
          "PVPC": [
            {"Dia":"13/12/2026","Hora":"00-01","PCB":"228,15","CYM":"210,50"},
            {"Dia":"13/12/2026","Hora":"01-02","PCB":"150,00","CYM":"140,00"},
            {"Dia":"13/12/2026","Hora":"14-15","PCB":"112,40","CYM":"105,00"},
            {"Dia":"13/12/2026","Hora":"20-21","PCB":"312,80","CYM":"290,20"}
          ]
        }
    """.trimIndent()

    @Test
    fun `parses PCB prices and converts EUR per MWh to EUR per kWh`() {
        val daily = EsiosPriceParser.parse(sampleJson, "2026-12-13", TariffZone.PCB)

        assertEquals("2026-12-13", daily.date)
        assertEquals("PCB", daily.zoneCode)
        assertEquals(4, daily.hours.size)
        assertEquals(0.22815, daily.priceForHour(0)!!.priceEurPerKwh, 0.00001)
        assertEquals(14, daily.cheapestHour()!!.hour)
        assertEquals(20, daily.mostExpensiveHour()!!.hour)
        assertEquals(14, daily.cheapestUpcomingHour(fromHour = 10)!!.hour)
        assertEquals(20, daily.cheapestUpcomingHour(fromHour = 18)!!.hour)
    }

    @Test
    fun `parses CYM zone prices independently from PCB`() {
        val daily = EsiosPriceParser.parse(sampleJson, "2026-12-13", TariffZone.CYM)

        assertEquals("CYM", daily.zoneCode)
        assertEquals(0.21050, daily.priceForHour(0)!!.priceEurPerKwh, 0.00001)
        assertEquals(0.29020, daily.priceForHour(20)!!.priceEurPerKwh, 0.00001)
    }
}
