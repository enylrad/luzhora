package es.enylrad.luzhora.core.tariff

/** Spanish electricity tariff period (Punta, Llana, Valle) with its weekday hours. */
enum class TariffPeriod(val weekdayHours: List<Int>) {
    HIGH(weekdayHours = listOf(10, 11, 12, 13, 18, 19, 20, 21)),
    MEDIUM(weekdayHours = listOf(8, 9, 14, 15, 16, 17, 22, 23)),
    LOW(weekdayHours = listOf(0, 1, 2, 3, 4, 5, 6, 7)),
}
