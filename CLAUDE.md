# Working on Luzhora

Rules for anyone, people or AI assistants, changing this repository. Claude Code loads this file on
its own; other tools read `AGENTS.md`, which points here.

## Purpose

Luzhora is an Android app that shows the current Spanish electricity tariff period (**Punta**,
**Llana**, or **Valle**) clearly at a glance, with an animated visual indicator and a persistent
notification updated automatically every hour.

Constraints that shape every feature:

- **Instant clarity.** The user opens the app or glances at the notification bar and immediately
  knows whether electricity is currently cheap (*Valle*), medium (*Llana*), or expensive (*Punta*).
- **Private and offline-first.** No accounts, no analytics, no tracking, and no unnecessary
  permissions.
- **Reliable background notification.** Hourly status updates run through `PriceForegroundService`
  (`foregroundServiceType="specialUse"` with `PROPERTY_SPECIAL_USE_FGS_SUBTYPE`), respecting
  Android 13+ notification permissions and Android 14–17 foreground service rules.
- **Target the latest stable Android API level without subversions** (currently Android 17 / API 37,
  base SDK only — never minor SDK subversions like `37.2` or preview/beta APIs).

## Branches

| Branch | Holds | Who writes to it |
| --- | --- | --- |
| `master` | Released versions only. Every commit on it is a tagged release. | Release merges from `develop`. |
| `develop` | The next version, always building and with tests passing. | Merged pull requests. |
| `feature/<name>` | One feature in progress, branched from `develop`. | The developer. |
| `fix/<name>` | One bug fix in progress, branched from `develop`. | The developer. |
| `chore/<name>` | Tooling, CI, docs or maintenance, branched from `develop`. | The developer. |

- **Every change starts as a new branch** from an up-to-date `develop`:
  ```
  git checkout develop
  git pull
  git checkout -b feature/<short-kebab-name>      # fix/<name> for bug fixes
  ```
- **Never commit directly to `develop` or `master`.** A branch reaches `develop` through a pull
  request, once CI passes and the owner has reviewed it.
  ```
  git push -u origin feature/<name>
  gh pr create --base develop          # fill in the template; --draft while it isn't ready
  ```
- **The owner approves and merges every pull request.** AI assistants open pull requests when asked
  and answer review comments with new commits; they never approve, merge or turn on auto-merge.
- `gh` must act as the `enylrad` account: `$env:GH_TOKEN = gh auth token -u enylrad`.
- Keep a branch focused: one feature or fix, its tests and its strings. Unrelated refactors get
  their own branch.

### Pull requests

Every pull request is read line by line, so it has to be reviewable in one sitting:

- **About 400 hand-written changed lines at most.** Generated files and the `values-es`/`values-ca`
  copies of new strings don't count. When a change will go past that, plan the split before writing
  it.
- **One topic per pull request.** Mechanical changes (formatting, renames, moves, version bumps)
  go in a pull request of their own.
- **Stack only when needed:** a pull request is based on another one's branch only when it can't
  build without it; anything else goes against `develop`, and what fits in one pull request isn't
  split into a chain. A stack is merged in order: `data` / domain logic and tests
  → UI / screen.
- **`develop` takes squash merges only**, so a merged branch's commits aren't in `develop`'s
  history and the next pull request of the stack shows them again. When one is merged, AI assistants
  merge `develop` into the next branch, up the stack, and push; no branch is rebased.
- **Every commit builds on its own** and does one thing; after review, changes go in as new commits.
- **The description is the template** (`.github/pull_request_template.md`), filled in: what and
  why, how to review it, how it was tested, screenshots when the change shows,
  and the line for the release notes. Never `gh pr create --fill`.
- **A new or changed screen or component carries its previews** in light and dark
  (`@PreviewLightDark`).
- **Screenshots only when a change shows:** a pull request that changes what a screen shows carries
  that screen in light and in dark in its *Screenshots* table, with a *before* only if the screen
  already existed. Previews cover its other states. `gh` can't upload images, so an
  AI assistant takes them, opens the pull request as a draft and hands the files to the owner to
  drag into the table; it stays a draft until they are there.

## Commits

- English only, [Conventional Commits](https://www.conventionalcommits.org): `type(scope): summary`.
- **Types:** `feat`, `fix`, `refactor`, `perf`, `docs`, `test`, `build`, `ci`, `chore`.
- **Scopes** (optional): an area or component, such as `app`, `tariff`, `notification`, `service`,
  `ui`, `i18n`, `ci`, `release`.
- **Summary:** lowercase, imperative ("add", not "added"), no final period, 72 characters at most.
- **Body** (optional): plain technical prose that explains what changed and why, wrapped at 72
  characters.
- **One commit per logical change.** Don't mix a feature with an unrelated refactor.
- **No attribution lines.** No `Co-Authored-By`, no "Generated with…", no mention of an AI tool, in
  commits or pull requests.
- Commit and push only when asked. Never rewrite pushed history unless the owner asks for it.

Examples:

```
fix(app): ensure Android 17 (API 37) and FGS specialUse compliance
feat(ui): show next tariff change countdown
docs: add CLAUDE.md and workflow templates
chore(release): 1.1.0
```

## Versions and releases

**One release per batch of work.** Features land in `develop` and ship together; don't release
after every pull request. **Always ask the owner before publishing.**

Steps, once the owner agrees:

1. **Version**, on a `release/<versionName>` branch from `develop`. In `app/build.gradle`, raise
   `versionCode` and `versionName`:
   - minor (`1.0.x` → `1.1.0`) for new features or significant updates;
   - patch (`1.1.0` → `1.1.1`) for fixes only.
2. **Check.** Unit tests, `ktlintCheck`, `lintDebug`, `assembleDebug`, and `bundleRelease` all pass
   (see *Build and test*).
3. **Commit** `chore(release): <versionName>` and open a pull request into `develop`; the owner
   reviews and merges it.
4. **Into `master` through a pull request, then tag.**
   ```
   gh pr create --base master --head develop --title "chore(release): <versionName>"
   ```
   Once merged, tag the merge commit and push the tag:
   ```
   git checkout master
   git pull
   git tag v<versionName>
   git push origin v<versionName>
   git checkout develop
   ```
5. **Publish to Google Play Console:** build the signed release bundle (`./gradlew.bat bundleRelease`
   → `app/build/outputs/bundle/release/app-release.aab`), verify it on an emulator/device, and
   upload it to Google Play Console (Internal Testing → Production). Ensure the Play Console
   `FOREGROUND_SERVICE_SPECIAL_USE` declaration matches the app's behavior.

### Secrets

- **Never commit** `keystore.properties`, `keystore/`, `*.jks`, `*.keystore`, `local.properties`,
  tokens or other secrets.
- Losing the Play App Signing upload key or local keystore complicates updates: keep a secure
  offline backup outside the repository.

## Architecture

Multi-module, split by feature, with shared build setup in `build-logic` convention plugins:

```
app/                 Assembles the app: Application, MainActivity, launcher icons, signing.
build-logic/         luzhora.android.application / .library / .compose / .feature,
                     luzhora.jvm.library. Shared build settings and ktlint live here.
core/designsystem    Compose theme (LuzhoraTheme, TariffOrb, colors, typography, shapes) and tariff labels.
core/notifications   Notification channel, builder, PriceForegroundService, PriceBroadcastReceiver.
core/preferences     DataStore user preferences (notifications toggle, tariff zone PCB/CYM, theme).
core/prices          Official ESIOS Archive 70 PVPC price client, parser, daily cache, and repository.
core/tariff          Pure Kotlin JVM (no Android): TariffPeriod and TariffCalculator with unit tests.
feature/history      HistoryRoute, HistoryScreen, HistoryViewModel, and 2021–2026 evolution chart/stats.
feature/home         HomeRoute, HomeScreen, HomeViewModel, and interactive 24h TodayPriceChart.
feature/settings     SettingsScreen (notification toggle, tariff zone, theme, language, about).
```

Rules:

- **Dependencies point inwards.** `app` → `feature:*` → `core:*`. Core modules never depend on
  features; nothing depends on `app`.
- **Tariff calculation rules live only in `core:tariff`** (pure Kotlin JVM, unit-tested). Screens
  and services never duplicate hour/weekend tariff logic.
- **ViewModels** expose state cleanly and never hold a `Context` reference.
- **UI** uses Jetpack Compose with edge-to-edge enabled (`enableEdgeToEdge()`) and respects
  `Scaffold` `paddingValues` / `systemBarsPadding()`.
- **Versions** live only in `gradle/libs.versions.toml`. `minSdk` is 24 (Android 7.0); guard newer
  APIs with `Build.VERSION.SDK_INT` checks or AndroidX `Compat` helpers (`ContextCompat`,
  `ServiceCompat`, `NotificationManagerCompat`).
- **SDK policy:** `compileSdk` and `targetSdk` always use the latest stable integer API level
  without minor subversions (currently `37`).

## Code and text

- **Kotlin + Jetpack Compose**, package `es.enylrad.luzhora`. A comment explains *why*, not *what*;
  KDoc on public APIs.
- **Everything about code is in English:** identifiers, comments, commits, branch names, pull
  requests and the repository's docs and templates. Only the translated user-facing strings are in
  other languages.
- **Names say what the value is:** `hour`, `price`, `notification`, never single-letter names
  except `x`/`y` for coordinates, `i` for an index, `it` in a short lambda and `e` in a `catch`.
- **Formatting is ktlint's call** (`intellij_idea` style, rules in `.editorconfig`): run
  `./gradlew.bat ktlintFormat` and don't hand-format against it; `ktlintCheck` runs on `check`.
  Lines are at most 120 characters.
- **No magic numbers.** Name constants or use platform/stdlib APIs (`TimeUnit.HOURS`,
  `kotlin.time.Duration`, etc.).
- **One source of truth.** Avoid duplicating values or logic across UI, service and notifications.
- **Warnings are fixed, not silenced.** Lint, ktlint and compiler warnings get fixed; no unused
  imports, parameters or code are left behind. Run Android Studio's Optimize Imports on changed
  files before committing.
- **When something is fixed, sweep the whole project** for the same pattern before calling it done.
- **Strings.** All user-visible text lives in string resources:
  - `res/values/strings.xml` in English, the default;
  - `res/values-es/strings.xml` in Spanish;
  - `res/values-ca/strings.xml` in Catalan.

  All three should keep matching keys for every new or updated user-visible string. Text that must
  not be translated gets `translatable="false"` (such as the app name). Escape apostrophes (`\'`).

## Build and test

Gradle needs Android Studio's JDK and the Android SDK:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
```

```bash
export JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"     # Git Bash
```

- **Unit tests:** `./gradlew.bat testDebugUnitTest :core:tariff:test`
- **Code style:** `./gradlew.bat ktlintCheck`; `./gradlew.bat ktlintFormat` fixes it.
- **Android Lint:** `./gradlew.bat lintDebug`. Errors fail the build; fix them, never with a baseline.
- **Debug build:** `./gradlew.bat :app:assembleDebug`
- **Release bundle:** `./gradlew.bat :app:bundleRelease` →
  `app/build/outputs/bundle/release/app-release.aab`

**Git hooks** in `.githooks/` stop what would break `develop`: `pre-commit` runs `ktlintCheck`
when Kotlin is staged, and `pre-push` runs the unit tests, `ktlintCheck`, `lintDebug` and
`:app:assembleDebug`, unless only documents change. Turn them on once per clone:

```
git config core.hooksPath .githooks
```

**On GitHub** the same checks run as CI (`.github/workflows/ci.yml`, job `checks`) on every pull
request, whatever its base, and on every push to `develop` and `master`.

Before opening a pull request, `testDebugUnitTest`, `ktlintCheck`, `lintDebug` and `assembleDebug`
must pass.
