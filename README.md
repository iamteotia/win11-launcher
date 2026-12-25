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
- **Vertical snap-scrolling Start grid** (4-column unit grid) supporting **Small (1×1)**, **Medium (2×2)**, **Wide (4×2)**, and **Large (4×4)** tiles with header-aware row snapping and deterministic bin-packing.
- **Edit Mode** (long-press any tile): smooth drag-to-reorder (in-memory preview with single commit on drop), cycle tile size, customize label/accent/live content, unpin, and add apps, **Live Folders**, built-in live tiles, or Android widgets (with a touch shield over widgets while arranging).
- **Windows 10 Mobile Live Folders**: group many apps inside a single resizable folder tile with an animated mini-icon mosaic, aggregated notification badge count, and an inline expanding folder drawer directly below the tile row (add/remove multiple apps, rename, customize accent, and predictive Back close).
- **AMOLED Tile-Only Wallpaper**: pick any gallery image (or import your system wallpaper) in **WinChair Settings** so the wallpaper shines *exclusively inside the tiles* with gentle scroll parallax while the Start background stays pure `#000000` AMOLED black.
- **Windows-style monochrome tile glyphs**: extracts Android 13+ `AdaptiveIconDrawable.monochrome` vector layers as bold pure-white silhouettes inside colored tiles (with automatic full-color fallback and a toggle in **WinChair Settings**).
- **Acrylic / Fluent material styling**: translucent tinted tiles with specular border highlight and subtle glass sheen, adjustable opacity, corner radius (`0dp` Metro to `16dp` Fluent), tile spacing, frosted pager indicator pill, and pure OLED black backdrop option.
- **Accent color picker**: curated Metro/Fluent presets (including **Nothing Red**), **Wallpaper-derived** accent colors, or **System** Material You colors.
- **Live Tile states**:
  - **9 Built-in Live Tiles**: **Folder**, **Clock & Date** (live time, date & next alarm), **Photos** (cycles recent gallery photos), **People / Contacts** (animated photo/initials mosaic), **Calendar & Agenda** (today's date + upcoming events), **Now Playing** (album art, track & artist from active media sessions), **Device Status** (dual Battery & RAM gauges, charging state, temperature, refresh rate, and free storage), **Storage** (used/free space gauge), and **Flashlight** (live one-tap torch toggle).
  - **Auto-animated pinned app tiles**: existing pinned **Photos/Gallery**, **Calendar**, **Contacts**, and music players (**Spotify**, **YMusic**, **YouTube Music**, **Poweramp**, **Apple Music**, **JioSaavn**, **SoundCloud**, etc.) automatically display live content—including album art, animated equalizer bars, playback progress, last-played persistence, and interactive **Prev / Play-Pause / Next** controls via `MediaSessionManager`.
  - **Notification badge counts & live snippets** via Lawnchair's `NotificationListenerService` bridge (gracefully falls back when permission is not granted).
  - **Battery-friendly refresh**: lifecycle-aware ticker pauses automatically when the launcher is not resumed; zero polling wakelocks.
- **Embedded Android widgets**: host standard Android `AppWidgetHostView` widgets inside Fluent tile containers with dynamic corner-radius clipping, normalized drawable corners, zero dead margins, responsive dp sizing, and ghost-widget protection across restarts.

### All-Apps List (`AppList`)
- Swipe horizontally between **Start** and **AppList** (or tap **All apps →**).
- Instant search bar (press Enter/Go to launch the top match, with clean empty-search state).
- **Recently used & installed** horizontal strip.
- Alphabetized sections with accented square/rounded Metro headers, full-screen **A–Z Jump Index overlay**, and a **thumb-scrubbable right-edge A–Z rail** with crisp hardware haptic ticks (`SEGMENT_TICK` / `CLOCK_TICK` + `VibrationEffect` fallback) and an opaque floating letter preview tile.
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

> **Google Play Protect note (India & Enhanced Fraud Protection regions):** Because WinChair declares `BIND_NOTIFICATION_LISTENER_SERVICE` (for Live Tile badges/snippets) and `BIND_ACCESSIBILITY_SERVICE` (inherited from Lawnchair for optional gestures), tapping the `.apk` directly inside Chrome/GitHub may trigger *"App blocked to protect your device"*. Recommended developer install:
> ```bash
> adb install winchair-debug-universal.apk
> ```
> Alternatively, for your own trusted build, temporarily pause **Play Store → Profile → Play Protect → ⚙ → Scan apps with Play Protect**, install the APK, and turn it right back **ON**.

1. Download `winchair-debug-universal.apk` from the [`latest` release](https://github.com/iamteotia/win11-launcher/releases/tag/latest) and install via `adb install` (or enable **Install unknown apps** if installing on-device).
2. Open **WinChair** and set it as your default home app:
   - **Settings → Apps → Default apps → Home app → WinChair (Debug)** (or **WinChair Settings → Default home app**).
3. *(Optional)* Enable **Live Tile Sources & Permissions** in **WinChair Settings → WinChair Live Tiles**:
   - **Photos**, **People / Contacts**, and **Calendar & Agenda** runtime permissions power real gallery photos, the People Hub mosaic, and upcoming events (also promptable directly by tapping a tile).
   - **Notification Access** enables badge counts, live message snippets, and **Now Playing** media album art.
   - **Android 13–15 / Nothing OS sideload tip:** If Notification Access is greyed out with *"Restricted setting"*, open **Settings → Apps → WinChair (Debug) → ⋮ (top right) → Allow restricted settings**, then return and enable it.
4. *(Optional)* Switch back to the classic Lawnchair workspace anytime via **WinChair Settings → WinChair Live Tiles → Enable Windows 10/11 Start screen**.

---

## Upstream Credit & License

WinChair is based on **Lawnchair 16** and **AOSP Launcher3** under the [Apache License 2.0](LICENSE.txt).
- Upstream repository: [LawnchairLauncher/lawnchair](https://github.com/LawnchairLauncher/lawnchair)
- Upstream docs: [docs.lawnchair.app](https://docs.lawnchair.app/)
