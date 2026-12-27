# Luzhora

An Android app that shows Spain's current electricity tariff period (**Peak / Punta**,
**Standard / Llana**, or **Off-peak / Valle**), live **PVPC** hourly prices, and historical
price analytics from 2021 to today — with an always-up-to-date persistent notification.

<table>
  <tr>
    <td align="center" width="25%">
      <img src="docs/screenshots/home-light.png" width="200"
        alt="Home screen in light Material 3 theme showing the animated energy orb, current PVPC price, best upcoming hour, and 24-hour price chart">
      <br><sub><b>Home (light):</b> live PVPC price and 24h chart</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/home-dark.png" width="200"
        alt="Home screen in dark Material 3 dynamic theme">
      <br><sub><b>Home (dark):</b> Material 3 Dynamic Color</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/history-dark.png" width="200"
        alt="Price history screen showing trends, interactive evolution chart, monthly records, and yearly ranking">
      <br><sub><b>History:</b> trends, evolution and 2021–2026 stats</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/settings-dark.png" width="200"
        alt="Material 3 Settings screen with persistent notification toggle, PCB/CYM tariff zone selector, segmented theme mode, and language">
      <br><sub><b>Settings:</b> notification, zone, theme and language</sub>
    </td>
  </tr>
</table>

## What it does

- **Live PVPC prices:** fetches Spain's daily 24-hour PVPC prices published by Red
  Eléctrica de España (**ESIOS Archive 70**, public JSON without API keys), cached locally once per
  day so it works offline throughout the day.
- **Instant clarity:** an original animated Compose `Canvas` energy orb reflects the active tariff
  period (*Off-peak*, *Standard*, *Peak*), paired with the current `€/kWh` price, a quick usage
  verdict, and the countdown to the next tariff change.
- **Plan your day:** interactive 24-hour price bar chart (tap any hour to inspect its exact price),
  best upcoming hour today for scheduling appliances, and daily cheapest / average / highest
  summary.
- **Price history & statistics (2021–present):** compare whether electricity is cheaper or more
  expensive today, this month, and this year; explore the interactive Evolution chart across
  `7D`, `30D`, `12M`, and `All years`; and check monthly records, yearly ranking, average price per
  tariff period, and cheapest day of the week.
- **Material 3 & Dynamic Color:** adapts automatically to the system wallpaper palette on Android
  12+ (Material You) with smooth screen and tab transitions, while keeping semantic green/amber/red
  tariff colors on charts and indicators.
- **Reliable persistent notification:** displays the active tariff period and current `€/kWh` price
  in the notification bar, updates automatically on hourly boundaries (including across Doze mode,
  app updates, and device reboots), and can be toggled on or off in Settings.
- **Tariff zones & languages:** supports both **PCB** (Peninsula, Balearic & Canary Islands) and
  **CYM** (Ceuta & Melilla), system/light/dark themes, and English, Spanish, and Catalan (with
  Android 13+ per-app language settings).

## Data sources

Luzhora is an independent app. It does not represent any government entity and is not affiliated
with Red Eléctrica, the CNMC or the Government of Spain. Its information comes from:

- **PVPC prices:** [Red Eléctrica (ESIOS)](https://www.esios.ree.es/es/pvpc).
- **Tariff periods:** [CNMC Circular 3/2020 (BOE)](https://www.boe.es/buscar/act.php?id=BOE-A-2020-1066),
  in Spanish.

## Privacy

- **No accounts, no analytics, no ads.**
- Network requests are limited to fetching the public daily PVPC JSON from Red Eléctrica de España
  (`api.esios.ree.es`) and the static historical PVPC dataset published daily on this repository's
  `data` branch. See [privacy.html](docs/privacy.html).

## How it's built

Kotlin and Jetpack Compose with Material 3, `minSdk` 24, targeting Android 17 (API 37).

- **Multi-module, split by feature:** `app` → `feature:*` (`home`, `history`, `settings`) →
  `core:*`, with shared build setup in `build-logic` convention plugins and centralized versions in
  `gradle/libs.versions.toml`.
- **Pure Kotlin tariff engine:** `core:tariff` holds the tariff period and transition logic, fully
  unit-tested on the plain JVM.
- **PVPC & history layer:** `core:prices` parses and caches daily ESIOS Archive 70 prices
  and the 2021–present historical dataset with `kotlinx.serialization` and DataStore.
- **Automated daily history updates:** `.github/workflows/update-prices.yml` runs daily to append
  new ESIOS PVPC summaries to the orphan `data` branch.
- **Checked on every pull request:** unit tests (including `LocalizationTest` and
  `PriceHistoryAnalyzerTest`), `ktlintCheck`, Android Lint, and the debug build run in CI and in
  `.githooks/pre-push`, which skips them when only documents change.

Architecture, conventions, and release flow are documented in [CLAUDE.md](CLAUDE.md).

## Building

Requires Android Studio with its bundled JDK.

```powershell
.\gradlew.bat :app:assembleDebug                    # debug build
.\gradlew.bat testDebugUnitTest :core:tariff:test   # unit tests
.\gradlew.bat ktlintCheck lintDebug                 # code style and Android Lint
.\gradlew.bat ktlintFormat                          # auto-format Kotlin files
.\gradlew.bat :app:bundleRelease                    # release AAB (signed if keystore.properties exists)
```

Release signing reads `keystore.properties` at the project root (never committed). Without it,
release builds stay unsigned.

## Contributing

Found a bug or have an idea? [Open an issue](https://github.com/enylrad/luzhora/issues/new/choose).
Pull requests from outside the project aren't accepted for now; see [CONTRIBUTING.md](CONTRIBUTING.md).
