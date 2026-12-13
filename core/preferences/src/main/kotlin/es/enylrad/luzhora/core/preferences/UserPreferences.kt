package es.enylrad.luzhora.core.preferences

data class UserPreferences(
    val notificationsEnabled: Boolean = true,
    val tariffZone: TariffZone = TariffZone.PCB,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
)
