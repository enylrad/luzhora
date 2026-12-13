# Luzhora

An Android app that shows Spain's current electricity tariff period (**Peak / Punta**,
**Standard / Llana**, or **Off-peak / Valle**) and live official **PVPC** hourly price at a glance,
with an always-up-to-date persistent notification.

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/home-light.png" width="240"
        alt="Home screen in light theme showing the animated energy orb, current PVPC price, best upcoming hour, 24-hour price chart, and daily summary">
      <br><sub><b>Home (light):</b> live PVPC price, 24h chart and daily summary</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/home-dark.png" width="240"
        alt="Home screen in dark theme showing the animated energy orb, current PVPC price, best upcoming hour, 24-hour price chart, and daily summary">
      <br><sub><b>Home (dark):</b> full dark theme support</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/settings-dark.png" width="240"
        alt="Settings screen with persistent notification toggle, PCB/CYM tariff zone selector, theme mode, and per-app language shortcut">
      <br><sub><b>Settings:</b> persistent notification, zone, theme and language</sub>
    </td>
  </tr>
</table>

## What it does

- **Live official PVPC prices:** fetches Spain's daily 24-hour PVPC prices directly from Red
  Eléctrica de España (**ESIOS Archive 70**, public JSON without API keys), cached locally once per
  day so it works offline throughout the day.
- **Instant clarity:** an original animated Compose `Canvas` energy orb reflects the active tariff
  period (*Off-peak*, *Standard*, *Peak*), paired with the current `€/kWh` price, a quick usage
  verdict, and the countdown to the next tariff change.
- **Plan your day:** interactive 24-hour price bar chart (tap any hour to inspect its exact price),
  best upcoming hour today for scheduling appliances, and daily cheapest / average / highest
  summary.
- **Reliable persistent notification:** displays the active tariff period and current `€/kWh` price
  in the notification bar, updates automatically on hourly boundaries (including across Doze mode,
  app updates, and device reboots), and can be toggled on or off in Settings.
- **Tariff zones & languages:** supports both **PCB** (Peninsula, Balearic & Canary Islands) and
  **CYM** (Ceuta & Melilla), light and dark themes, and English, Spanish, and Catalan (with Android
  13+ per-app language settings).

## Privacy

- **No accounts, no analytics, no ads.**
- The only network request is fetching the public daily PVPC JSON file from Red Eléctrica de España
  (`api.esios.ree.es`). See [privacy.html](docs/privacy.html).

## How it's built

Kotlin and Jetpack Compose, `minSdk` 24, targeting Android 17 (API 37).

- **Multi-module, split by feature:** `app` → `feature:*` → `core:*`, with shared build setup in
  `build-logic` convention plugins and centralized versions in `gradle/libs.versions.toml`.
- **Pure Kotlin tariff engine:** `core:tariff` holds the tariff period and transition logic, fully
  unit-tested on the plain JVM.
- **Official PVPC data layer:** `core:prices` parses and caches daily ESIOS Archive 70 prices with
  `kotlinx.serialization` and DataStore.
- **Checked on every pull request:** unit tests (including `LocalizationTest`), `ktlintCheck`,
  Android Lint, and the debug build run in CI and in `.githooks/pre-push`.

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
