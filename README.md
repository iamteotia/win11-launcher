# WinChair (Windows 10/11 Mobile Launcher)

[![Build WinChair APK](https://github.com/iamteotia/win11-launcher/actions/workflows/build-apk.yml/badge.svg)](https://github.com/iamteotia/win11-launcher/actions/workflows/build-apk.yml)

**WinChair** is a Windows 10/11 Mobile (Metro / Fluent) style Android launcher forked from [Lawnchair 16](https://github.com/LawnchairLauncher/lawnchair). It keeps Lawnchair's app store, icon packs, search, backup/restore, widget hosting, and Launcher3 stability intact while replacing the home experience with a vertical **Live Tile** Start screen and an alphabetized **AppList**.

> **Co-installable with stock Lawnchair:** WinChair uses package ID `app.winchair.launcher` (`app.winchair.launcher.debug` for debug builds) and its own intent actions (`app.winchair.*`) and settings deep link scheme (`winchair://settings`), so you can install it side-by-side with stock Lawnchair without conflicts.

---

## Screenshots

*Running on Nothing Phone (1):*

<table>
  <tr>
    <td align="center"><b>Start (Live Tiles)</b></td>
    <td align="center"><b>Start (Scrolled)</b></td>
    <td align="center"><b>All Apps List</b></td>
    <td align="center"><b>A–Z Jump Index</b></td>
  </tr>
  <tr>
    <td><img src="docs/assets/screenshots/winchair-start-top.png" alt="WinChair Start screen with Clock and Date wide tile, Phone, Chrome, Messages, Camera, Device Status battery tile, and 1x1 small tiles" width="210"></td>
    <td><img src="docs/assets/screenshots/winchair-start-scrolled.png" alt="WinChair scrolled Start screen showing Photos wide tile, Gmail, Spotify, YMusic, Maps tiles, and All apps button" width="210"></td>
    <td><img src="docs/assets/screenshots/winchair-applist.png" alt="WinChair alphabetized All apps list with instant search bar, recently used and installed strip, accented letter headers, and right-edge A-Z rail" width="210"></td>
    <td><img src="docs/assets/screenshots/winchair-alphabet-jump.png" alt="WinChair Windows 10 Mobile style A-Z Jump to letter overlay grid with active letters highlighted in Fluent Blue" width="210"></td>
  </tr>
</table>

---

## Features

### Windows 10/11 Mobile Home Screen (Live Tiles)
- **Vertical snap-scrolling Start grid** (4-column unit grid) supporting **Small (1×1)**, **Medium (2×2)**, **Wide (4×2)**, and **Large (4×4)** tiles with deterministic bin-packing.
- **Edit Mode** (long-press any tile): drag-to-reorder live on the grid, cycle tile size, customize label/accent/live content, unpin, and add apps, built-in live tiles, or Android widgets.
- **Acrylic / Fluent material styling**: translucent tinted tiles with specular border highlight, adjustable opacity, corner radius (sharp `0dp` Metro to rounded `16dp` Fluent), tile spacing, and pure OLED black backdrop option.
- **Accent color picker**: choose from curated Metro/Fluent presets (including **Nothing Red**), **Wallpaper-derived** accent colors, or **System** Material You colors.
- **Live Tile states**:
  - **Built-in Live Tiles**: Clock & Date (`4×2` / `2×2` / `1×1`) and Device Status (real battery %, charging state, temperature).
  - **Notification badge counts & live snippets** via Lawnchair's `NotificationListenerService` bridge (gracefully falls back when permission is not granted).
  - **Battery-friendly refresh**: lifecycle-aware ticker pauses automatically when the launcher is not resumed; zero polling wakelocks.
- **Embedded Android widgets**: host standard Android `AppWidgetHostView` widgets inside Fluent tile containers.

### All-Apps List (`AppList`)
- Swipe horizontally between **Start** and **AppList** (or tap **All apps →**).
- Instant search bar (press Enter/Go to launch the top match).
- **Recently used & installed** horizontal strip.
- Alphabetized sections with accented square/rounded Metro headers, full-screen **A–Z Jump Index overlay**, and a slim right-edge **A–Z quick-scrub rail**.
- **Hidden apps toggle** synced directly with Lawnchair's Hidden Apps preference.
- Long-press context menu: **Pin/Unpin to Start**, **Customize Tile**, **App Info**, **Hide/Unhide**, **Uninstall**, and **WinChair Settings**.

### Nothing Phone (1) & Android 14–16 Compatibility
- Built as a universal APK (includes `arm64-v8a` for Nothing Phone (1) Snapdragon 778G+).
- Respects `WindowInsets` (`statusBars`, `displayCutout`, `navigationBars`, `ime`) so tiles, headers, and the A–Z rail clear the Nothing Phone (1) top-left punch-hole camera and gesture pill.
- Pure OLED black background option and lightweight animations tuned for 120Hz OLED displays.
- Integrates with Launcher3's `BackPressHandler` for Android 14/15/16+ **predictive back** (dismisses jump overlay, exits Edit Mode, or returns from AppList to Start).
- Preserves **Lawnchair Settings**, **Icon Packs / Themed Icons**, and **Lawnchair Backup & Restore** (including `winchair_prefs.xml`, backwards-compatible with legacy Lawnchair backups).

---

## Quickstep / Root Caveats

- On unrooted devices—including **Nothing Phone (1) running stock Nothing OS**—WinChair runs as a standard third-party `CATEGORY_HOME` launcher without root.
- Full **Quickstep / Recents** integration (seamless app-close animations and replacing the system Recents overview) requires **root + QuickSwitch** because Android restricts `config_recentsComponentName` to privileged system apps. WinChair gracefully disables Quickstep hooks when not installed via QuickSwitch.

---

## Download & Build APK

### Option 1: Direct Download (GitHub Releases — Recommended for phones)
Every push to `16-dev` / `main` / `master` builds and publishes a direct-download universal APK to the rolling **`latest`** release (no zip extraction needed):
- **Releases page:** [WinChair Latest Release](https://github.com/iamteotia/win11-launcher/releases/tag/latest)
- Direct assets: `winchair-debug-universal.apk` (and `winchair-release-universal.apk` when triggered via `workflow_dispatch`)

### Option 2: GitHub Actions Artifacts
Manual runs via **Actions → Build WinChair APK → Run workflow** also compile and upload artifacts via [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml):
- `winchair-debug-apk` — `winchair-debug-universal.apk` (installable immediately)
- `winchair-release-apk` — `winchair-release-universal.apk` (selectable via `workflow_dispatch`; signed with `KEYSTORE` secrets if configured, otherwise falls back to debug signing)

### Option 3: Local Build (Android Studio / CLI)
Requirements: **JDK 21**, **Android SDK Platform 37.2**, **Build Tools 37.0.0**, and initialized git submodules.

```bash
git submodule update --init --recursive
./gradlew assembleLawnWithQuickstepGithubDebug
```

Output path:
```text
build/outputs/apk/lawnWithQuickstepGithub/debug/WinChair.*.github.debug.apk
```

---

## Installing on Android (Nothing Phone 1 / Nothing OS)

1. Download the `.apk` file to your phone (from the build artifact or GitHub Actions).
2. Tap the downloaded APK in your file manager or browser.
   - If prompted, enable **Install unknown apps** for that app (**Settings → Apps → Special app access → Install unknown apps**).
3. Tap **Install** and open **WinChair**.
4. Set WinChair as your default home app:
   - Open **Settings → Apps → Default apps → Home app → WinChair** (or **WinChair Settings → Default home app**).
5. *(Optional)* Enable **Notification Access** for Live Tile badges and notification snippets:
   - Go to **WinChair Settings → WinChair Live Tiles → Enable Notification Access**.
   - **Android 13–15 / Nothing OS sideload tip:** If the toggle is greyed out with *"Restricted setting"*, open **Settings → Apps → WinChair (Debug) → ⋮ (top right) → Allow restricted settings**, then return and enable Notification Access.
6. *(Optional)* Switch back to the classic Lawnchair workspace anytime via **WinChair Settings → WinChair Live Tiles → Enable Windows 10/11 Start screen**.

---

## Upstream Credit & License

WinChair is based on **Lawnchair 16** and **AOSP Launcher3** under the [Apache License 2.0](LICENSE.txt).
- Upstream repository: [LawnchairLauncher/lawnchair](https://github.com/LawnchairLauncher/lawnchair)
- Upstream docs: [docs.lawnchair.app](https://docs.lawnchair.app/)
