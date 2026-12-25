# Tonal

**Material 3 widgets, made yours.** A native Android widget studio for hand-drawn Material 3 Expressive home-screen widgets — nine built-in designs, five tonal moods each, live wallpaper colour, and a Studio for turning your own ideas into widgets.

[![Latest release](https://img.shields.io/github/v/release/reewaaz/tonal?label=release&color=2F6B4F)](https://github.com/reewaaz/tonal/releases/latest)
[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com/about/versions/oreo)
[![Built with Kotlin & Compose](https://img.shields.io/badge/Kotlin-Compose%20%2B%20Canvas-7F52FF?logo=kotlin&logoColor=white)](https://developer.android.com/jetpack/compose)

![Tonal — Explore, Studio editor, and Mine screens](docs/screenshots/hero.png)

## Install on your phone

1. Open **[Releases](https://github.com/reewaaz/tonal/releases/latest)** on your phone and download the latest `tonal-x.y.z.apk`.
2. Open the APK and allow installing from that source when Android asks.
3. Open **Tonal**, pick a widget in **Explore**, and tap **+** (or open it and press **Add to home screen**). Confirm in your launcher's pin prompt.
4. Long-press a widget on your home screen to resize, move or remove it.

Requires **Android 8.0 (API 26)+**. Built for Android 16 (API 36). No KWGT, no account, no ads.

Already installed an older version? Tonal checks GitHub Releases when it opens (at most once every 10 minutes) and offers a **Download APK** prompt in-app. You can also tap **Mine → Check for updates**. Every release is signed with the same key, so installing over an older Tonal keeps your widgets, text, palette and settings.

## The nine widgets

| Widget | Size | What it does | On the home screen |
| --- | --- | --- | --- |
| **Daylight Clock** | 4 × 2 | Big expressive clock, weekday pill and a tonal date bloom. | Tap to open your alarm clock. Time is native and always exact. |
| **Split Clock** | 2 × 2 | Stacked hours and minutes beside a date bloom and AM/PM (or 24H) pill. | Tap to open your alarm clock. |
| **Battery Bloom** | 2 × 2 | Tonal progress ring with percentage, charging glyph and status pill. | Tap to refresh the reading. |
| **Weather Now** | 4 × 2 | Current temperature, condition, high/low and a drawn sky glyph for any city. | Tap to refresh now · pencil chip edits city and °C/°F. |
| **Month Grid** | 4 × 3 | The current month with weekday letters and today picked out in your palette. | Tap to open your calendar app. |
| **Sip Counter** | 2 × 2 | Tap-to-count glasses with pill markers, a goal badge and midnight rollover. | Tap anywhere to add a glass · reset chip clears today. |
| **Daily Quote** | 4 × 2 | Instrument Serif quote card with a bundled deck or your own words and author. | Tap to shuffle the deck · pencil chip edits your quote. |
| **Daily Note** | 4 × 2 | Handwritten Caveat or clean sans note card for one thought worth keeping. | Tap the note or pencil chip to rewrite it in Tonal. |
| **Countdown** | 2 × 2 | Big days countdown with event title and date; switches to TODAY or days ago. | Tap to edit the event and date. |

![All nine widgets in the Jade palette](docs/screenshots/widgets-light.png)

## Studio: make it yours

- **Five templates** — Write a note, Make a quote card, Start a countdown, Track a habit (water or any tap-to-count goal), Pin the sky (weather).
- **Restyle any built-in** — every widget has **five tone moods**: Night, Tonal, Bloom, Vivid and Soft. Each maps only to Material 3 colour roles, so text and blocks always stay tonal and readable.
- **Live preview** — the Studio stages the real painter output. On interactive previews you can tap the card itself: add a demo glass or shuffle the quote deck before pinning.
- **My widgets** — Save a design without pinning. From **Mine → My widgets** you can edit, add to the home screen or delete it. Removing a widget from your home screen keeps edited designs in your library; untouched defaults from the launcher picker disappear.
- **One look everywhere** — Theme (System / Light / Dark) and Palette in **Mine → Appearance** apply to both the app and every placed widget.

### Palettes

| Choice | What it uses |
| --- | --- |
| **Wallpaper** | Your real Material You colours on Android 12+ (falls back to Jade on Android 8–11). |
| **Jade · Coral · Iris · Amber · Ocean · Rose** | Fixed Material 3 Tonal Spot schemes generated from each seed with Material Color Utilities. |

Every widget follows the palette. Change it in Appearance and placed widgets re-render immediately.

### Editing straight from the home screen

Tapping the pencil chip on Weather, Quote and Note opens Tonal directly in that widget's editor. Tapping Note or Countdown anywhere does the same. Saving from a placed editor updates the widget on the home screen immediately. Hydration and Battery widgets can be restyled or relabelled from **Mine → On your home screen**.

![Studio editor in light and dark](docs/screenshots/editor-note.png)

| Explore in dark (Iris) | Weather editor (Ocean) | Studio in dark (Amber) |
| --- | --- | --- |
| ![Explore dark](docs/screenshots/explore-dark.png) | ![Weather editor](docs/screenshots/editor-weather.png) | ![Studio dark](docs/screenshots/studio-dark.png) |

## Material 3, faithfully

- **Real dynamic colour** — on Android 12+ the app uses `dynamicLightColorScheme` / `dynamicDarkColorScheme` for wallpaper colour. Fixed palettes use Material 3's Tonal Spot roles (primary, secondary, tertiary, neutral, error, containers and fixed accents).
- **Tonal role pairings** — the five widget moods only combine Material 3 roles (`primaryContainer`, `inverseSurface`, `tertiaryContainer`, `surfaceContainerHigh`, etc.). Backgrounds always pair with their matching `on*` role.
- **M3 Expressive geometry** — organic cookies, clovers, sunnies and blooms come from real Material 3 Expressive shape definitions built on `androidx.graphics:graphics-shapes`. Corner radii follow the large/extra-large shape scale.
- **Expressive typography** — Figtree for UI and giant numerals, Caveat for handwritten notes, Instrument Serif for quote cards; rounded shapes, bold contrast and playful colour blocking throughout the app.
- **One renderer, no cheating** — the preview you see in Tonal is produced by the same Kotlin Canvas painters that render the home-screen bitmap. Catalog, Studio, launcher preview PNGs and home widgets all share `WidgetRenderer`.
- **Native live time** — clock digits are layered with Android `TextClock` views, so they stay exact without waking the app. Padding and pixel text size are recalculated per widget size so the digits scale pixel-for-pixel with the painted artwork, even in compact 110 dp cells.
- **Launcher-friendly bitmaps** — each widget renders at the real launcher size, capped around 200k pixels so the RemoteViews bitmap stays comfortably below Binder's 1 MB limit.

## How it stays fresh

- **Periodic work** (WorkManager): local state (battery, calendar day, countdown rollover, date blooms) refreshes about every 15 minutes; weather refreshes about every 45 minutes with a network constraint.
- **Event driven**: power connected/disconnected, time, timezone, date, locale, boot, app update and widget resize all trigger a redraw.
- **On demand**: tapping Battery or Weather refreshes immediately; opening Tonal refreshes placed widgets and fills stale weather caches.
- **Weather**: [Open-Meteo](https://open-meteo.com/) supplies keyless forecasts and city search. Only the chosen city's coordinates are sent. Weather is cached locally per widget.

## Privacy & permissions

- **No account, analytics, ads or tracking.**
- `INTERNET` / `ACCESS_NETWORK_STATE`: weather, city search, GitHub update check.
- `RECEIVE_BOOT_COMPLETED`: restore periodic refresh scheduling after reboot.
- Everything else — widgets, text, palette, cached weather, binding state — lives in app-private storage and Android's cloud backup.

## Building from source

Requirements: **JDK 17**, Android SDK **platform 36** + **build-tools 36.0.0**, and the Gradle wrapper (Gradle 8.14.3, AGP 8.13.2, Kotlin 2.2.21).

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/android-sdk

./gradlew testDebugUnitTest lintDebug assembleRelease
# debug APK:   app/build/outputs/apk/debug/app-debug.apk
# release APK: app/build/outputs/apk/release/app-release.apk
```

Release signing: create `keystore.properties` in the repo root (git-ignored) or export environment variables. Without a release key the release build is debug-signed and will not auto-publish.

```properties
storeFile=/absolute/path/to/tonal-release.jks
storePassword=…
keyAlias=tonal
keyPassword=…
```

| `keystore.properties` | Environment variable (CI) |
| --- | --- |
| `storeFile` | `TONAL_KEYSTORE` |
| `storePassword` | `TONAL_KEYSTORE_PASSWORD` |
| `keyAlias` | `TONAL_KEY_ALIAS` |
| `keyPassword` | `TONAL_KEY_PASSWORD` |

## Shipping updates with GitHub

Tonal updates are **GitHub Releases**: the APK is attached to a `vX.Y.Z` release and the app's built-in updater reads the latest release from `api.github.com/repos/reewaaz/tonal/releases/latest`.

### One-command release (works with a normal `repo`-scoped `gh` login)

1. Bump `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Write `release-notes/vX.Y.Z.md` — this becomes the release body and the in-app update prompt.
3. Commit, then publish:

```powershell
# Windows (PowerShell 5.1 or 7+)
pwsh ./scripts/release.ps1
```

```bash
# macOS / Linux / Git Bash
./scripts/release.sh
```

The script runs unit tests, Android Lint and a signed release build, verifies the keystore is configured, creates or updates the matching GitHub Release with `gh release create` / `gh release upload`, attaches `tonal-X.Y.Z.apk`, marks it latest and appends the APK size + SHA-256 to the notes. Use `-SkipBuild -SkipTests` (PowerShell) or `--skip-build --skip-tests` (bash) to publish an APK you just built.

Installed copies of Tonal see the new version at next launch (or via **Mine → Check for updates**), show the notes and open the APK download in the browser. Because every release uses the same signing key, installing over the old version keeps widgets, text and settings.

### Optional: GitHub Actions automation

A ready-to-use workflow lives at [`ci/android.yml`](ci/android.yml). GitHub only lets OAuth tokens with the **`workflow`** scope create or update files under `.github/workflows/`, so activate it once with a suitably scoped login (or paste it into `.github/workflows/android.yml` in the GitHub web UI):

```bash
gh auth refresh -s workflow
mkdir -p .github/workflows && cp ci/android.yml .github/workflows/android.yml
git add .github/workflows/android.yml && git commit -m "Activate Android CI" && git push
```

From then on every push/PR runs tests, Lint and a release build, and pushes to `main` automatically publish the GitHub Release for the current version. Configure these repository secrets first so CI signs with the same key:

| Secret | Value |
| --- | --- |
| `TONAL_KEYSTORE_BASE64` | Base64 of the release keystore (`base64 -w0 tonal-release.jks`) |
| `TONAL_KEYSTORE_PASSWORD` | Keystore password |
| `TONAL_KEY_ALIAS` | `tonal` |
| `TONAL_KEY_PASSWORD` | Key password |

Keep the release keystore safe. Android only installs an update over an existing app when both are signed with the same key.

## Tests & visual snapshots

```bash
./gradlew testDebugUnitTest
```

33 tests cover storage round-trips, pending-pin binding, deleted-widget cleanup, tap actions (increment, reset, rollover, shuffle), update version comparison, palette contrast roles, renderer smoke tests at compact and resized dimensions, and a live Open-Meteo smoke check that skips gracefully offline. Robolectric's native Skia backend renders real previews, home-widget bitmaps, inflated RemoteViews and Compose screens into `app/build/snapshots/` for visual review.

| Test class | What it checks |
| --- | --- |
| `WidgetLogicTest` | Config store, bindings, pending pins, widget actions, quotes, weather parsing, every widget × tone × light/dark render, palette roles |
| `AppFlowTest` | Compose flows: Studio note creation, restyling a built-in, palette/theme persistence |
| `WidgetSnapshotTest` | Widget contact-sheet renders |
| `RemoteViewsSnapshotTest` | Real RemoteViews inflation, clock overlay scaling, tap-target geometry |
| `AppScreenshotTest` | Full Compose screen renders in light and dark palettes |

## Project map

```
app/src/main/java/com/reewaaz/tonal/
  MainActivity.kt            Edge-to-edge Compose host + edit deep-link intent handling
  TonalApp.kt                Schedules WorkManager jobs
  core/
    Palettes.kt              Dynamic + fixed Tonal Spot colour schemes, five widget tone palettes
    M3Shapes.kt              Material 3 Expressive shapes (cookie, clover, sunny…) as paths
    TonalTheme.kt            M3 typography, shapes, theme
  data/
    WidgetModels.kt          Widget types, styles, configs, defaults, quote deck
    WidgetStore.kt           SharedPreferences persistence for configs, bindings, pending pins, settings
    WeatherRepository.kt     Open-Meteo geocoding + forecast
    SystemState.kt           Sticky battery read + 12/24h preference
  widget/
    WidgetRenderer.kt        Single source of truth for all bitmap rendering
    WidgetPainters.kt        The nine Canvas painters
    CanvasKit.kt             Drawing helpers, glyphs, typeface cache
    WidgetUpdateManager.kt   RemoteViews building, tap wiring, pin requests, sizing
    WidgetSpecs.kt           Provider metadata per widget type
    WidgetActionReceiver.kt  Increment / reset / shuffle / refresh actions
    PinResultReceiver.kt     Binds the widget created by requestPinAppWidget
    SystemEventReceiver.kt   Boot / time / power / package-update refreshes
    WidgetWorkers.kt         Periodic and one-shot WorkManager jobs
    providers/               Nine AppWidgetProvider subclasses
  update/UpdateChecker.kt    GitHub Releases check + semver comparison
  ui/                        Explore, Studio, Editor, Mine, shared components, app state
app/src/main/res/layout/     widget_surface.xml + native TextClock clock layouts
app/src/main/res/xml/        widget_info_*.xml provider metadata
app/src/test/                33 Robolectric + logic tests
scripts/                     release.ps1 / release.sh — build, verify and publish a release
ci/android.yml               Optional GitHub Actions workflow template (see Shipping updates)
release-notes/               vX.Y.Z.md release bodies used when publishing
docs/screenshots/            Images used in this README
```

### Adding the next widget idea

Widgets are intentionally easy to add in one focused change:

1. Add an entry to `WidgetType` (id, title, tagline, category, form, default style) and any default fields in `WidgetDefaults.create`.
2. Write a painter in `WidgetPainters.kt` and call it from `paintWidget`.
3. Add a `WidgetSpec` in `WidgetSpecs.kt` and a small provider subclass in `providers/WidgetProviders.kt`.
4. Register the provider in `AndroidManifest.xml` and add its `res/xml/widget_info_<id>.xml` + preview PNG.
5. Add text fields to the editor in `EditorScreen.kt` if the widget needs input.
6. Run `./gradlew testDebugUnitTest lintDebug assembleRelease`, then publish with the release workflow.

## Design notes

Tonal is an original implementation inspired by the Material 3 Expressive design language and playful Material You widget collections. Its layouts, artwork and code are original; no assets or code from third-party widget apps are bundled. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for fonts, libraries and weather data attribution.

## License

[MIT](LICENSE) © 2026 Riwaj
