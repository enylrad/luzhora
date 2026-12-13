package es.enylrad.luzhora.core.preferences

/** Spanish PVPC electricity tariff zone reported by Red Eléctrica (ESIOS). */
enum class TariffZone(val code: String) {
    /** Peninsula, Balearic Islands, and Canary Islands. */
    PCB("PCB"),

    /** Ceuta and Melilla. */
    CYM("CYM"),
    ;

    companion object {
        fun fromCode(code: String?): TariffZone = entries.firstOrNull { it.code == code } ?: PCB
    }
}
