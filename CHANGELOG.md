# Changelog & Feature → Files Map

All notable Matcher releases, with an explicit **Feature → Files Map** so users and AI agents following [`UPDATE.md`](UPDATE.md) can either update everything cleanly or cherry-pick a single feature without re-running debloat or touching personal themes.

---

## 1.3.34 — Home da Amazon visit: Home returns, tile only where Amazon home exists

- HomeKeyService: the v1.3.33 visit assumed the Home key press would reach accessibility filtering to end the visit; on Fire OS it does not (confirmed on device: tile opened and kept the Amazon home, Home never returned). The visit is now a small state machine over window events (`stockHomeVisitOnWindow`, unit-tested): arrival and dwell duplicates stand down, returning from an app opened during the visit stands down, and a repeated stock-home window event while the stock home is already in front — the user pressing Home again — ends the visit and redirects. Where the firmware does deliver the Home key, its press ends the visit immediately (release swallowed). Own home coming to front also ends any visit.
- QuickSettingsActivity: the "Home da Amazon" tile is only created where `com.amazon.tv.launcher` resolves (Fire TV); elsewhere the hardcoded label named a place the device does not have. Saved tile orders stay valid either way.
- Validation before push: diff reviewed against v1.3.33 main, Java parse check clean, state-machine cases added to StockHomeVisitTest. Compilation, JVM suite, lint and APK packaging verification run in the release pipeline; on-device return behavior is pending the user's Fire TV test — not claimed as device-verified here. The overlay .patch artifact remains unregenerated since v1.3.33 (environment security block on processing the cloned upstream).

## 1.3.33 — Home da Amazon tile in Control Center

- QuickSettingsActivity: new reorderable "Home da Amazon" tile (id `amazon_home`, pt-BR literal label like the Gerenciador tile, vector icon `ic_cc_amazon_home`) launching Amazon's stock home explicitly by component (`com.amazon.tv.launcher/.ui.HomeActivity_vNext`, launch-intent fallback, toast when unavailable). The package is protected on current Fire OS and cannot be disabled, so the target always exists there. Existing saved tile orders gain the new tile at the end via the existing loadTileOrder merge.
- HomeKeyService: deliberate stock-home visit. The tile arms `visitStockHome()` before launching; while the visit window is open the window-event stock_home_redirect stands down, so the stock home stays on screen. The Home key path is untouched and still redirects back here, ending the visit; an actual redirect also clears it, and a 4-hour safety expiry bounds a forgotten visit. Decision logic covered by StockHomeVisitTest (registered in both apply-setup scripts, icon likewise).
- Validation before push: full diff reviewed against current main (only the intended hunks), Java parse check clean on both modified files and the new test, icon XML well-formed. Compilation, the JVM suite, lint and the APK packaging verification run in the release pipeline; on-device behavior (tile opens Amazon home, Home returns) is pending the user's Fire TV test — not claimed as device-verified here.

## 1.3.32 — Remapper delivery verified on Fire TV

- Fire OS 8 denies the ADB shell access to the app-specific external directory too. Confirmed on AFTKM: v1.3.31 reported the extracted source as absent, while a shell-delivered copy of the unchanged executable immediately recognized the Amazon remote.
- Native executables now use legacy APK packaging. Android extracts remapd into nativeLibraryDir during installation; ensure copies it from that system-managed location. Verified with a signed in-place update after removing the manual diagnostic copy: remapd and stickd started automatically and saving Prime Video → Willflix completed successfully.
- Watchdog presence detection also checks compatible ABI entries inside APKs; an unextracted payload no longer falsely counts as a build without remapping. Fallback extraction verifies CRC and replaces stale files across supported build hosts.
- Gerenciador is a reorderable Control Center tile with a vector icon. Secondary gear menus group it with settings actions, and Launcher Settings places it under System.
- Release verification now checks the actual APK for the native executable, compression and extractNativeLibs=true. Validation: 410 JVM tests, 3 Python release tests, lint, signed release build and installation on Fire TV.
- Regenerated the complete source overlay diff from the pinned upstream; the previous generated artifact covered only two files. Compiled native binaries and device data remain excluded.

## 1.3.31 — Gerenciador: remapd extracted to the app's external files dir

- Ensure: the APK extraction of libremapd.so now targets getExternalFilesDir("remapd-bin") (Android/data/.../files) instead of the private filesDir. The ensure script runs as the shell user (uid 2000) through the bridge, and Android denies the shell read access to app-private storage (DAC + SELinux app_data_file), so the v1.3.30 extracted copy was still unreachable and the install failed with the source shown as missing on the Status page. Fallback chain kept: nativeLibraryDir file → external files dir → private filesDir → original path with the reason logged to remapd.log. Verified before push: javac exit 0 (226 classes), extraction unit test 6/6 against the real compiled code, and a two-user permission demonstration (private dir blocks another user's cp; world-readable external-style dir copies byte-identically).

## 1.3.30 — Gerenciador: remapd extracted from the APK, gear-modal entry first

- SetupCmds/Ensure: remapd is now extracted from the APK itself during setup instead of copied from the native library dir. The APK stores libremapd.so uncompressed and loads it in place (no extraction), so the old copy source never existed as a file — the copy failed silently since 1.3.27 and remapd was never present in /data/local/tmp/labswill/, leaving button remapping dead while stickd (started from the APK path) worked. If extraction still fails, the reason is written to remapd.log and surfaces on the Status page as "Erro do remapeador".
- QuickSettingsActivity/MainActivity: "Gerenciador" is now the first item of the modal opened by the gear click on Home (the Control Center in the default layout, which the 1.3.29 menu entries did not cover), and first in both gear menus and the launcher settings screen.
- Note: button mappings from the old remapper do not migrate; recreate them in Gerenciador → Controle.

## 1.3.29 — Gerenciador: remapd 32-bit, gear-menu entry, remapd diagnostics

- CI: remapd is built for armeabi-v7a only (like the original Stickman); the arm64-v8a build added in the port did not stay alive on 64-bit Fire TVs, leaving button remapping dead while the rest of the bridge (stickd) worked.
- SetupCmds: remapd startup output now goes to remapd.log; the ensure report appends a flattened REMAPDLOG tail when remapd is down, and the Status page shows it as "Erro do remapeador".
- MainActivity: "Gerenciador" entry in both gear menus (settings menu and top menu), opening ManagerActivity.

## 1.3.28 — Gerenciador: Remote navigation fix

- ManagerActivity: restored the RemoteView focus carve-out in `dispatchKeyEvent` (lost in the port; the drawn remote on the Controle page could not be navigated). Full audit of the bridge chain (AdbKey legacy adoption, BridgeExec, Ensure/EnsureScript, daemon, Trouble classification) against the original found no other functional loss.

## 1.3.27 — Gerenciador (Stickman port) build fixes

- QrConfigServer: restored the installed-apps option list (`appCatalogHint`) for the package-lookup select after the web button editor was retired.
- Manifest: `USE_EXACT_ALARM` added — lint pairs it with the BridgeService `systemExempted` foreground-service type on targetSdk 34.
- FadeOverlay: dynamic receiver now registers with `RECEIVER_NOT_EXPORTED` on API 33+, with the house `noinspection` note on the legacy branch (same pattern as MainActivity).

## Unreleased — Stickman Stage 3: remapd button remapping (replaces the Learn Button remapper)

- Button remapping is now done by **remapd** (native daemon, `patches/stickman-native/`, ported from MohamedNofal/stickman, MIT): it grabs the remote at the input level, clones it over uinput and applies tap/double/hold rules with per-app profiles from `remap.conf`, system-wide. The UI is the manager's new **Gerenciador → Remote** section (`RemotePage`/`RemoteView` + the already-ported `ButtonEditor`, presets and Listen mode); Launcher Settings → *Remote buttons* opens it directly.
- The ensure script installs `libremapd.so` from the APK's native lib dir, writes `remap.conf`, starts remapd and reports its pid; stickd's buddy thread revives it, and the watchdog re-ensures when it is down (never when it was released on purpose — Back held 10 s). Builds without the CI native step have no binary: remapping stays dormant and everything else works.
- **Retired:** the accessibility-based user remapper — `RemoteMapperDialog.java` (deleted), the FeaturePrefs custom-mapping store and its layering into `Config.appKeys`, and the phone QR editor's Remote Buttons card. `RemoteKeys`/`InputKeyService`/`HomeKeyService` stay: they are shared infrastructure (Fire TV Home/startup, the Input button) and now only serve build-time `app_keys` from config/theme.
- Files: `patches/stickman/RemotePage.java`, `RemoteView.java`, `ManagerActivity.java`, `Ensure.java`, `BridgeWorker.java`, `Watchdog.java`, `core/EnsureScript.java`, `core/Liveness.java`, `core/cmd/SetupCmds.java`, `daemon/Stickd.java`, `patches/stickman-native/**`, `Config.java`, `FeaturePrefs.java`, `LauncherFeatureSettings.java`, `QrConfigServer.java`, `NewFeaturesTest.java`, `apply-setup.py`, `apply-setup.ps1`. CI: one extra step in `release.yml` compiles remapd (see the working copy's `staging/release-yml-remapd-snippet.md`).

## Unreleased — Optional Continue Watching on Home

- Continue Watching uses the 20 newest distinct entries across apps, with no per-app quota. Existing hidden items and disabled apps remain respected.
- **Launcher Settings → Content & Discovery → Continue Watching on Home** enables an optional horizontal home rail. It defaults to off. The existing Discover section remains available.
- The home rail observes provider changes only while Home is visible, preserves stable cards/focus, loads artwork for visible cards with two workers, and reuses the existing image cache. No polling service, new permission, or dependency is introduced.
- D-pad links the header, home rail and app grid; OK opens the provider's playback link, and holding OK hides one entry. The provider app decides whether it needs login/profile selection.
- Local preview builds can use `-PlauncherApplicationId=com.gathin.tvhome.preview -PlauncherLabel="Matcher Preview"` to coexist with the installed launcher. Home redirection and accessibility settings are preserved.
- Files: `WatchNextRepository.java`, `HomeWatchNextRow.java`, `MainActivity.java`, `FeaturePrefs.java`, `LauncherFeatureSettings.java`, `ids.xml`, locale strings, overlay copy lists and build label placeholder. Compatibility checks also cover legacy rendering/font API guards.

---

## `v1.2.3` — Out-of-the-Box Standalone Liquid Glass Defaults, On-TV Default Home Setup, Python 3 Scripts, Upstream Sync (`b3ba652`) & 32nd Locale (Hungarian)

### Highlights
- **Out-of-the-Box Standalone APK Visual Defaults (`launcher-config.xml`, `Config.java`, `FeaturePrefs.java`):** Sideloading the standalone launcher APK without pushing `my-theme/config.json` now immediately delivers the showcase Liquid Glass look — round icon-only top buttons (`icon_only_buttons`), status-colored Wi-Fi icon (`wifi_status_color`/`wifi_status_warnings`), 6-column translucent `dock_glass` (`30%` opacity, `dock_even_padding`), `cinematic_home` (`scrim=22`, `art=16`), `app_library` + top-bar Library button, `header_white`, `advanced_effects`, `fade_rows`, `wallpaper_true_color`, deep `#0A0814` cinema background, and *Liquid Clear* glass default. *(Explicit `config.json` overrides and non-glass upstream themes still preserve their own defaults.)*
- **On-TV Default Launcher Setup (Local ADB) & Home Button Redirect (Accessibility) (`LocalAdbClient`, `FeaturePrefs`, `Config`, `HomeKeyService`, `LauncherFeatureSettings`):**
  - **Set as default launcher (ADB):** One-click option in *Launcher Settings → Safety & Recovery* that verifies the Android 14 `setupwraith` Wi-Fi ownership guard first, disables `setupwraith` → stock launcher in safe order (with automatic rollback if firmware blocks it), sets Matcher as Home, grants core permissions (`WRITE_SECURE_SETTINGS`, `ACCESS_FINE_LOCATION`, `GET_USAGE_STATS`, `READ_TV_LISTINGS`), binds `HomeKeyService`, and runs `sync`. Also remembers the exact stock launcher package so *Restore stock launcher* works across all Android TV / Google TV brands.
  - **Home button redirect (Accessibility):** One-click toggle for locked TV boxes that refuse changing the default launcher — auto-detects the device's stock launcher package via `PackageManager` (zero ADB needed), routes `stock_home_redirect` live to `HomeKeyService.reloadConfig()`, and offers a 1-click jump to TV Accessibility settings if `HomeKeyService` isn't enabled yet.
- **Cross-Platform Pure Python 3 Scripts (`apply-setup.py`, `update.py`, `switch-theme.py`, `restore-all.py`):** Full Linux / macOS / Windows parity using pure Python 3 stdlib (zero third-party deps), auto-detecting/downloading OS-appropriate Google Platform-Tools + OpenJDK 17 (`jlink`), plus `--install-addons` in `update.py` for no-SDK signed installs.
- **Launcher Upstream Bugfixes (`Gathin23/cleanyourtv` → `b3ba652f`):**
  - **Low-RAM Tile Release on `onStop()` (PR #4532):** Queries `ActivityManager.getMyMemoryState()` when Home leaves foreground so tile bitmaps are freed under memory pressure even while `HomeKeyService` keeps the process in foreground.
  - **Accurate Idle CPU Stat Line (PR #4671):** Removed the blocking `Thread.sleep(200)` in `readStatsLine()` that sampled inside Home's draw-burst and falsely reported 77–99% idle CPU; extracted `MainActivity.parseProcStatLine()` (guarded by upstream `CpuStatTest`).
  - **Coocaa OS `stock_home_redirect` Support (PR #4313):** Added `STOCK_HOME_CATEGORIES` (`HOME.CC`, `HOME.CC_MAIN`) and `bootHomeActivity()` (`persist.service.homepage.pkg`/`cls`) in `HomeKeyService` (guarded by `HomeKeyServiceTest`).
  - **Upstream Base Improvements:** Slimmer `outfit.ttf` (-9 KB), completed German/Turkish base strings, opt-in `LAUNCHER_APPLICATION_ID` in `launcher/build-and-install.*`, updated TV profiles, `addons/releases` (Sonarr/Radarr), and `themes/bursa`.
- **Bundled Add-on Upstream Bugfixes:**
  - **Sleep Timer (PR #4509, #4510):** Re-arms running sleep timer alarms after a TV reboot (`Timer.restore()` in `ScheduleBootReceiver`), and auto-dismisses the 1-minute `WarningActivity` when the timer is pushed back from the quick bar or picker.
  - **Brightness (PR #4584, #4585):** Keeps `DimService` running when night mode only changes the TV's own picture settings (`tvNightNow` in `Dimming.needsService()` + `DimmingTest`), alongside our existing `stopIfIdle` race guard.
  - **Bluetooth Connect (PR #4578, #4579):** Added `BLUETOOTH_ADMIN` (`maxSdkVersion="30"`) for Android 9–11 support (alongside our existing `pending.clear()` fix in `onPause()`).
  - **Headphones (PR #4580):** Preserves manual mute (`isStreamMute`) so reconnecting headphones no longer unmutes a TV muted by the owner.
- **32nd Locale — Hungarian (`values-hu`) Across Launcher & All 8 Add-ons:** Added complete Hungarian translations (`patches/locales/values-hu/strings_matcher.xml`, `locales_config.xml`, and `values-hu/*.xml` across all 8 add-ons — `399/399` JVM launcher tests + `256/256` add-on locale validations passing).

### Feature → Files Map (`v1.2.3`)
| Feature (for Path D cherry-picking) | Files in `patches/` | Add-ons affected? |
|---|---|---|
| **Standalone APK Out-of-the-Box Visual Defaults** | `launcher-config.xml`, `Config.java`, `FeaturePrefs.java` | No |
| **On-TV Default Launcher (ADB) & Accessibility Home Redirect** | `LocalAdbClient.java`, `FeaturePrefs.java`, `Config.java`, `HomeKeyService.java`, `LauncherFeatureSettings.java`, `LauncherSettingsActivity.java`, `NewFeaturesTest.java`, `patches/locales/values*/strings_matcher.xml` | No |
| **Low-RAM Tile Release (`onStop`) + Idle CPU Stat Fix** | `MainActivity.java` (+ upstream `CpuStatTest.java`) | No |
| **Coocaa OS `stock_home_redirect`** | `HomeKeyService.java` (+ upstream `HomeKeyServiceTest.java`) | No |
| **Sleep Timer Reboot Restore & Warning Dismiss** | — | Yes (`sleep-timer`: `WarningActivity.java` + upstream `Timer.java`, `ScheduleBootReceiver.java`) |
| **Brightness Night TV Picture Service Keep-Alive** | — | Yes (`brightness`: upstream `Dimming.java`, `DimmingTest.java`) |
| **Bluetooth Connect Android 9–11 (`BLUETOOTH_ADMIN`)** | — | Yes (`bluetooth-connect`: `AndroidManifest.xml` + upstream `Link.java`) |
| **Headphones Preserve Manual Mute** | — | Yes (`headphones`: upstream `QuietReceiver.java`) |
| **Hungarian (`hu`, 32nd Locale)** | `locales_config.xml`, `patches/locales/values-hu/strings_matcher.xml` | Yes (all 8 `patches/addons/*/…/values-hu/*.xml`) |

---

## `v1.2.2` — Liquid Clear Glass Style, Matcher Branding, 3-Mode Dock Glow, Recents Add-on Filter, Dock Header Polish & Theme UI Fonts

### Highlights
- **7th Glass Material Style — *Liquid Clear* (`STYLE_LIQUID_CLEAR`, key `"liquid"`):** Full-surface crystal-clear optical glass across the Dock and top-right pills (Cutefish-inspired 4-tap RGSS sharp crystal interior with subtle magnification & diagonal luminous sheen), paired with harmonized modals/menus/add-ons that respect both *Home backdrop blur* and *Nested menu blur* toggles (lighter ~48% Skia backdrop blur `8–20 px`, softer backdrop-matched `uEdgeClarity` `0.62` blurred / `0.86` sharp, reversible 2.6 dp text readability shadow, and unified L2 rounded corners across launcher + all 8 `GlassKit` add-ons).
- **Subtly Wider Liquid Glass Curved Edges Across All Surfaces:** Slightly widened optical Liquid Glass refraction bezels across panels/modals & all 8 add-ons (`27.5 / 20.5 dp`), Dock (`27.5 / 18.5 dp`), and top-right pills (`16.5 / 12 dp`) for richer curved edge optics across every glass style.
- **Official Matcher Branding in Android TV (OTA-Safe):** Displays **Matcher** (`matcher_app_name`, `translatable="false"`) across all 32 locales in Android TV Apps, Default Home picker, and APK installer, paired with a new Liquid Glass **"M"** Android 14 adaptive icon (`mipmap-anydpi-v26/ic_launcher.xml` — zero legacy white frame) and matching `640×360` 16:9 Android TV banner (`drawable-nodpi/banner.jpg`). Keeps `applicationId` `com.gathin.tvhome` and the stable signing key untouched so in-place OTA updates continue seamlessly.
- **3-Mode Dock Ambient Glow (`Full` / `Glow only` / `Off`):** Upgraded *Launcher Settings → Dock ambient glow* (`dock_ambient_glow_mode`, backward-compatible with previous boolean) to control both the single-color `ambient` radial glow **and** the blurred tile/folder artwork wash (`heroArt` / `cinematic_art`) behind the Dock and inside Dock/pill glass live without reload.
- **Add-ons in Recents Filter (`Hidden` / `Module cards` / `Show all`):** Added *Launcher Settings → Add-ons in Recents* (`recents_addons_mode`, default `Hidden`) to keep modular add-ons (all 8 GlassKit add-ons + any upstream `DOCK_CARD` add-on, including `QuickActivity` quick bars) out of the Recents App Switcher — or link visibility directly to *Module Cards* (`cards.json` `HIDDEN` decisions).
- **Right-Aligned Dock Position Dots & Folder Count + `4×3` Stale Count Fix:** Moved dock position dots (`heroDots`) and folder app count / *Last opened* (`heroMeta`) onto the right side of the title bar in one clean horizontal row (pinned dots no longer blink during focus glides; zero extra vertical height across `0–3` rows below dock), and fixed the `4×3` bug where folder app counts froze until reopening a folder.
- **Selectable Theme UI Font (`"font"`: `outfit` | `manrope` | `system`, PR #1 by `@Toasbi`):** Themes can now pick `outfit` (default), `manrope` (bundled SIL OFL 1.1 variable font), or `system` across layout XML (`LayoutInflater.Factory2`, zero cost when default) and code-built text (`UiFont`).
- **31-Locale Parity, Visual Gallery & Unit Tests:** Translated all new UI strings across all 32 launcher locales (`389/389` passing JVM unit tests + `248/248` add-on locale validations) and added the 7-shot `v1.2.2` Liquid Clear showcase gallery in [`docs/GALLERY.md`](docs/GALLERY.md).

### Feature → Files Map (`v1.2.2`)
| Feature (for Path D cherry-picking) | Files in `patches/` | Add-ons affected? |
|---|---|---|
| **7th Glass Style (*Liquid Clear*) + Wider Bezel Optics** | `ExpressiveGlass.java`, `FeaturePrefs.java`, `DockDecoration.java`, `FrostedPillDrawable.java`, `WallpaperPlayer.java`, `MainActivity.java`, `LauncherFeatureSettings.java`, `ExpressiveGlassTest.java`, `patches/locales/values*/strings_matcher.xml` | Yes (`patches/addons/*/…/GlassKit.java`) |
| **Official Matcher Branding (Name, Adaptive Icon & 16:9 Banner)** | `AndroidManifest.xml`, `ic_launcher.jpg`, `ic_launcher_fg.jpg`, `ic_launcher_bg.xml`, `adaptive_ic_launcher.xml`, `banner.jpg`, `patches/locales/values/strings_matcher.xml` (+ `apply-setup.ps1`, `.github/workflows/release.yml`) | No |
| **3-Mode Dock Ambient Glow (`ambient` + `heroArt`)** | `FeaturePrefs.java`, `LauncherFeatureSettings.java`, `MainActivity.java`, `ExpressiveGlassTest.java`, `patches/locales/values*/strings_matcher.xml` | No |
| **Add-ons in Recents Filter (`Hidden` / `Module cards` / `All`)** | `FeaturePrefs.java`, `RecentApps.java`, `LauncherFeatureSettings.java`, `RecentAppsTest.java`, `patches/locales/values*/strings_matcher.xml` | No |
| **Right-Aligned Dock Dots & Folder Count + `4×3` Fix** | `activity_main.xml`, `activity_main-iw.xml`, `MainActivity.java` | No |
| **Theme UI Font Option (`outfit` / `manrope` / `system`)** | `UiFont.java`, `Config.java`, `TvHomeApp.java`, `ClockDream.java`, `launcher-config.xml`, `DiscoverDialog.java`, `LauncherFeatureSettings.java`, `QrSetupDialog.java`, `HaCameraOverlay.java`, `RemoteMapperDialog.java`, `UiFontTest.java`, `manrope.ttf`, `manrope_*.xml`, `MANROPE-OFL.txt` (+ `apply-setup.ps1`, `.github/workflows/release.yml`) | No |

---

## `v1.2.1` — Picsum.photos Web Wallpapers, Sharp Nested Menu Mode, Seamless Tiered Live Reload, Smooth 60 FPS Dock Color Glides & Mirror Control Center Collapse

### Highlights
- **Random Web Wallpapers via `picsum.photos/1920/1080` (`PicsumWallpapers`):** Pick **Random web photo (Picsum)** right at the top of *Launcher Settings → Wallpaper* (plus **Load new web photo now** when active, and a 1-click button in the Phone QR Web Editor). Downloads crisp 1920×1080 CC0/Unsplash photography with strict HTTPS-only redirect validation, JPEG/PNG/WebP magic-byte verification, atomic offline Frame-0 disk cache, and automatic hourly rotation — giving clean APK-only installs instant Liquid Glass vibrancy with zero bundled third-party art.
- **Zero Stale Refraction on "No Wallpaper":** Fixed `WallpaperPlayer` so switching to *No wallpaper* immediately clears `ExpressiveGlass.homeWallpaperRefraction` and resets the Material You seed (`DEFAULT_SEED_RGB`), eliminating lingering ghost reflections on Dock edges and top-right circular pills (while keeping clean ambient tint & neutral glass rims).
- **Silky 60 FPS Dock Color Glides Under Folders & Apps:** Separated Dock ambient color & `HeroArt` wash into a dedicated lightweight `DockTintOverlayView` above the `LAYER_TYPE_HARDWARE` `DockBackdropView` AGSL rim cache, extending folder/app ambient crossfade to a lush `420 ms` cubic S-curve (`PathInterpolator(0.25, 0.10, 0.25, 1.0)`) updated smoothly frame-by-frame with **0 missed vsyncs** and **11 ms GPU p50 / 14 ms p99** on Xiaomi TV Box S 3rd Gen.
- **Symmetrical Control Center Settings Collapse Animation:** Closing the *Settings* drawer in Control Center (`QuickSettingsActivity`) now mirrors the expand animation — smoothly gliding focus back to the *Settings* pill, fading/lifting rows bottom-to-top, and smoothly collapsing panel height & scroll to zero instead of snapping.
- **3-Tier Seamless Launcher Reload & Automatic Post-OTA Recovery:**
  - **Tier 1 (Zero-Flicker In-Place Hot-Reload):** Wallpaper, Picsum, "No wallpaper", QR wallpaper upload, clock format, animations, advanced effects, dock opacity, remote keys, ambient glow, sky, and background color now apply live on `MainActivity.onResume()` with smooth wallpaper crossfade and zero `Activity.recreate()` black flash.
  - **Tier 2 (Seamless Crossfade Rebuild):** Structural layout changes (`columns`, `rowsBelowDock`, `festival`, theme switches) use `smoothRecreate()`, preserving the exact focused tile key/slot, skipping cold-start tile bounce, and crossfading cleanly.
  - **Tier 3 (Graceful `ACTION_RELOAD` + Reliable Post-OTA Recovery):** Added top-level `ReloadReceiver` (`com.gathin.tvhome.ACTION_RELOAD`), an on-TV **Reload launcher** action in Settings, and fixed the Android 14 `onUnbind()` race in `ServiceRepair.forceRebindAfterUpdate()` so `HomeKeyService` + `SleepService` automatically re-bind after `MY_PACKAGE_REPLACED` and relaunch Home with a *"Matcher updated to vX.Y.Z"* confirmation toast.
- **Optional Nested Menu Blur Toggle (`nested_menu_blur`):** Added a live **Nested menu blur** toggle right under *Home backdrop blur* in *Launcher Settings* (`FeaturePrefs.KEY_NESTED_MENU_BLUR`, default `true`) and forwarded `EXTRA_NESTED_MENU_BLUR` across all 8 `GlassKit` add-ons. When disabled, parent modals stay 100% razor-sharp at full opacity behind Layer-3 context menus and sub-dialogs, while the floating context menu/sub-dialog itself automatically engages GPU `RenderNode`-cached opaque frosted interior blur (`uInteriorFill = 1.0f`) + rich style tint + crisp `640×360` optical edge refraction across all 6 Glass Styles — ensuring zero transparent bleed-through.
- **Optional Dock Ambient Glow Toggle (`dock_ambient_glow`):** Added a live **Dock ambient glow** toggle in *Launcher Settings* (`FeaturePrefs.KEY_DOCK_AMBIENT_GLOW`, inheriting theme `ambient_glow` by default) to turn the app-colored radial glow behind the Dock (and its matching Dock/pill ambient tint wash) on or off immediately without reload.
- **Global Liquid Glass Optics Across All 8 Add-ons & Quick Overlays:** Forwarded `EXTRA_LIQUID_OPTICS` (and `EXTRA_LOCALE`) from `MainActivity.attachAddonBackdropExtras` to `GlassKit` across all 8 add-ons (including *Brightness* and *Sleep Timer* `QuickActivity` overlays) and renamed *Home liquid glass optics* → **Liquid Glass optics** across all 32 launcher locales so disabling optical lens refraction applies uniformly everywhere.
- **100% Localized Add-on UIs (`brightness`, `quiet-hours`, `bluetooth-connect`):** Extracted all 81 remaining upstream hardcoded English strings in `brightness`, `quiet-hours`, and `bluetooth-connect` into `R.string.*` and translated them across all 31 locales (`248/248` add-on/locale sets verified), eliminating English screens on localized TVs.
- **Rows-Below-Dock Layout (`4–7 × 0–3`) & Scroll-Clipped Dock Glass:** Scaled hero title spacing proportionally (`44/30/22 sp`), switched `2–3` rows below dock to compact `32 dp` row spacing with collapsed (`View.GONE`) hidden dock labels and an `80 dp` tile width floor, capped `DockDecoration` bottom clearance (`18 dp` / `14 dp`) so the Dock pill never overlaps Row 1, initialized `rowsBelowDock` before hero/shelf layout with shared `syncGridPadding` (`grid` + `hero`), and synced `DockBackdropView` / `DockTintOverlayView` on every scroll frame with strict `setClipBounds` and `TopFade`-matched alpha fade — ensuring all **16** (`4–7 cols × 0–3 rows`) combinations fit 1080p cleanly (`0` rows unchanged) and the Dock glass never overflows above the grid or lingers after its icons fade out.
- **Liquid Glass Dock Opacity (`30%–100%`) Across All 6 Styles:** Wired the existing *Dock bar opacity* setting (`30% / 50% / 70% / 100%`) directly into Liquid Glass docks (`ExpressiveGlass.dockGlassColors(..., opacity)` + `dockBackdropAlpha(opacity)`) with live real-time preview so users can smoothly tune frosted density from airy crystal glass to rich frost across all 6 Glass Styles.
- **Module Cards Hide Icons Cleanly Across Home & App Library:** Fixed *Module Cards* (`Cards.State.HIDDEN`) so toggling a module add-on to *Hidden* hides its launcher icon on **both** Home (grid/dock/folders) and App Library while keeping Control Center, remote shortcuts, and re-enabling via *Module Cards* intact.
- **Scrollable OTA Updates Dialog:** Wrapped update rows in a bounded `ScrollView` with fading edges, `FocusRingController.clipScrollContainers`, and per-APK file size labels so all launcher + 8 add-on updates remain smoothly D-pad scrollable on 1080p/4K TVs.
- **31-Locale Parity & Unit Tests:** Added all 8 new UI strings across all 32 launcher locale files (`values` + 31 `values-<lang>`), guarded by `382/382` passing JVM unit tests (`LocaleIntegrityTest` + `TileFitTest` across all 16 column×row combinations + `PicsumWallpapers`, `nested_menu_blur`, `dock_ambient_glow`, and `Config.requiresStructuralRebuild` tests).

### Feature → Files Map (`v1.2.1`)
| Feature (for Path D cherry-picking) | Files in `patches/` | Add-ons affected? |
|---|---|---|
| **Picsum.photos Random Web Wallpapers** | `PicsumWallpapers.java`, `Config.java`, `WallpaperPlayer.java`, `LauncherSettingsActivity.java`, `QrConfigServer.java`, `NewFeaturesTest.java`, `patches/locales/values*/strings_matcher.xml` | No |
| **Nested Menu Blur Toggle (Sharp Parent + Frosted Popup)** | `ExpressiveGlass.java`, `FeaturePrefs.java`, `LauncherFeatureSettings.java`, `MainActivity.java`, `OverlayActivity.java`, `NewFeaturesTest.java`, `patches/locales/values*/strings_matcher.xml` | Yes (`patches/addons/*/…/GlassKit.java`) |
| **Dock Ambient Glow Toggle** | `FeaturePrefs.java`, `LauncherFeatureSettings.java`, `MainActivity.java`, `NewFeaturesTest.java`, `patches/locales/values*/strings_matcher.xml` | No |
| **Global Liquid Glass Optics & Locale Forwarding** | `ExpressiveGlass.java`, `MainActivity.java`, `patches/locales/values*/strings_matcher.xml` | Yes (`patches/addons/*/…/GlassKit.java`) |
| **Full 31-Locale Add-on UI Extraction (`brightness`, `quiet-hours`, `bluetooth-connect`)** | — | Yes (`patches/addons/{brightness,quiet-hours,bluetooth-connect}/…/{MainActivity.java,res/values*/strings.xml}`) |
| **Rows-Below-Dock Layout & Dock Scroll Clip/Fade Fix** | `AppAdapter.java`, `DockDecoration.java`, `MainActivity.java`, `TileFitTest.java` | No |
| **Liquid Glass Dock Opacity (`30%–100%`)** | `ExpressiveGlass.java`, `DockDecoration.java`, `LauncherSettingsActivity.java`, `MainActivity.java`, `ExpressiveGlassTest.java` | No |
| **Module Cards Hide Across Home & App Library** | `AppAdapter.java`, `MainActivity.java`, `OverlayActivity.java` | No |
| **Scrollable OTA Updates Dialog** | `LauncherFeatureSettings.java`, `SelfUpdater.java` | No |
| **No-Wallpaper Stale Refraction Fix** | `WallpaperPlayer.java`, `DockDecoration.java`, `FrostedPillDrawable.java`, `MainActivity.java` | No |
| **Smooth 60 FPS Dock Color Glides** | `DockDecoration.java`, `MainActivity.java` | No |
| **Mirror Control Center Settings Collapse** | `QuickSettingsActivity.java` | No |
| **3-Tier Seamless Reload & Post-OTA Auto-Recovery** | `MainActivity.java`, `Config.java`, `ReloadReceiver.java`, `ServiceRepair.java`, `SelfUpdater.java`, `FeaturePrefs.java`, `LauncherFeatureSettings.java`, `AndroidManifest.xml`, `update.ps1`, `update.sh` | No |

---

## `v1.2.0` — Universal Release APKs, 31 Locales, In-App Remote Remapper, 6 Glass Styles & 60 FPS Dock

### Highlights
- **6-Preset Glass Material Design System (`GlassStyle`):** Switch live between *Frosted Tonal*, *Pure Black (OLED)*, *Frost White* (full light-glass inversion with dark graphite text/icons & dark Fresnel focus ring), *Clear Crystal*, *Chromatic Tint (Material You)*, and *Auto (Day / Night)* across Home, Dock, top pills, all modals/popups, and all 8 add-ons (`GlassKit`).
- **Locked 60 FPS Home & Dock Performance Fix:** Eliminated a 30 ms/frame CPU bitmap rebuild in `DockDecoration.invalidateBackdrop()`, fixed the `DockBackdropView` `View.GONE` layout deadlock so the Dock stays 100% GPU-cached in `LAYER_TYPE_HARDWARE` VRAM, removed per-frame `ambientAnimator` / `triggerRipple` FBO thrashing, and moved `HeroArt` blur off the UI thread with an `O(W·H)` running-sum box blur (`39.87%` jank → `0.00%` jank on Xiaomi TV Box S 3rd Gen 4K60).
- **In-App "Learn Button" Remote Remapper (No PC / No ADB Needed):** Map any physical button on any Android TV remote right from *Launcher Settings → Remote buttons* with independent **Tap**, **Double-tap**, and **Hold** actions across installed apps and built-in overlays (Control Center, App Library, Recents, Screensaver, Brightness, Sleep Timer, Inputs, etc.).
- **Expanded Phone QR Config Editor (`QrConfigServer`):** Configure remote buttons (with live dropdown of the TV's installed apps), custom app labels (`app_labels`), hidden apps (`hidden_apps`), weather city/coordinates, upload a custom wallpaper directly from your phone gallery, and export/import `config.json`.
- **All 31 Locales Across BOTH Launcher & All 8 Add-ons:** Full translations for all 30 upstream CleanYourTV locales + Slovak (`sk`) — including Polish (`pl`), Czech (`cs`), German (`de`), Spanish (`es`, `es-419`), French (`fr`), Italian (`it`), Portuguese (`pt`, `pt-PT`), Dutch (`nl`), Russian (`ru`), Ukrainian (`uk`), Turkish (`tr`), Arabic (`ar`), Hebrew (`iw`), Korean (`ko`), Chinese (`zh-CN`, `zh-TW`), and more — stored in clean `strings_matcher.xml` overlays beside upstream `strings.xml` in the launcher (`LocaleIntegrityTest`) and across all 8 GlassKit add-ons (`tools/validate-addon-locales.py`, `248/248` checks in CI).
- **Universal Signed Release APKs, Synchronized Add-on Versioning, OTA `SelfUpdater` & No-SDK Update Scripts:**
  - GitHub Actions release pipeline (`.github/workflows/release.yml`) validating all 31 launcher + 8×31 add-on locales, automatically syncing release `versionCode`/`versionName` across all 8 add-on APKs (so OTA & scripts reliably detect GlassKit/translation updates), signing everything with a stable release key, and publishing `manifest.json` + `SHA256SUMS.txt`.
  - Re-enabled in-app OTA **Updates** in *Launcher Settings* with `BuildConfig.MATCHER_VERSION` comparison, `manifest.json` support (launcher + individual changed add-ons), and automatic `MY_PACKAGE_REPLACED` `ServiceRepair` to keep `HomeKeyService` bound after OTA updates.
  - Lightweight `update.ps1` (Windows) & `update.sh` (macOS/Linux) for 1-command binary updates via ADB without JDK/SDK.
  - Added [`UPDATE.md`](UPDATE.md) for safe AI-agent incremental updates & cherry-picking.
- **UI Polish:** Control Center *Settings → Reorder tiles* now uses opposed swap arrows (`ic_swap_vert`) instead of duplicating the Apps grid icon.

### Feature → Files Map (`v1.2.0`)
| Feature (for Path D cherry-picking) | Files in `patches/` | Add-ons affected? |
|---|---|---|
| **60 FPS Dock & HeroArt Performance Fix** | `DockDecoration.java`, `MainActivity.java`, `HeroArt.java`, `GlassView.java` | No |
| **6-Preset Glass Material System (`GlassStyle`)** | `ExpressiveGlass.java`, `FeaturePrefs.java`, `LauncherFeatureSettings.java`, `LauncherSettingsActivity.java`, `MainActivity.java`, `DockDecoration.java`, `FrostedPillDrawable.java`, `GlassView.java`, `FocusRingController.java`, `AppAdapter.java`, `AppLibraryDialog.java`, `FolderDialog.java`, `QuickSettingsActivity.java`, `RecentsDialog.java`, `MediaMiniPlayerDialog.java`, `DiscoverDialog.java`, `QrSetupDialog.java`, `ClockScene.java`, `ExpressiveGlassTest.java` | Yes (`patches/addons/*/…/GlassKit.java` + add-on activities) |
| **In-App "Learn Button" Remote Remapper** | `RemoteKeys.java`, `FeaturePrefs.java`, `HomeKeyService.java`, `InputKeyService.java`, `Config.java`, `RemoteMapperDialog.java`, `LauncherFeatureSettings.java`, `RemoteKeysTest.java` | No |
| **Expanded Phone QR Web Editor** | `QrConfigServer.java`, `FeaturePrefs.java`, `Config.java`, `AmbientWeather.java`, `MainActivity.java`, `ClockScene.java`, `NewFeaturesTest.java` | No |
| **31-Locale System (Launcher + 8 Add-ons)** | `patches/locales/values*/*.xml`, `patches/locales_config.xml`, `LocaleIntegrityTest.java`, `tools/validate-addon-locales.py`, `apply-setup.ps1` | Yes (`patches/addons/*/app/src/main/res/values-*/`) |
| **OTA `SelfUpdater` + `MY_PACKAGE_REPLACED` Repair** | `SelfUpdater.java`, `TvHomeApp.java`, `AndroidManifest.xml`, `LauncherFeatureSettings.java`, `FeaturePrefs.java`, `NewFeaturesTest.java`, `.github/workflows/release.yml`, `update.ps1`, `update.sh` | Yes (CI syncs add-on `versionCode`/`versionName` & signs all 8 APKs) |
| **Control Center Reorder Tiles Icon (`ic_swap_vert`)** | `QuickSettingsActivity.java` (line ~973) | No |

---

## `v1.1.2` — Sharp Home Mode, GPU `RenderNode` Panel Cache & Crisp `960×540` Rims

### Highlights
- Added live **Home backdrop blur** toggle in *Launcher Settings* (`FeaturePrefs.KEY_HOME_BACKDROP_BLUR`) so users can disable full-screen Home dimming/blur behind modals.
- Added GPU `RenderNode`-cached per-panel frosted interior blur (`uInteriorFill = 1.0f`) paired with untouched `960×540` `uSharp` optical rim refraction across modals, context menus, Dock, top circular pills, beveled clock, and all 8 add-ons (`EXTRA_OVER_SHARP_BACKDROP`).
- Added 4-screenshot `v1.1.2` visual showcase in [`docs/GALLERY.md`](docs/GALLERY.md).

### Feature → Files Map (`v1.1.2`)
| Feature | Files in `patches/` | Add-ons affected? |
|---|---|---|
| **Sharp Home Mode & `960×540` Crisp Rims** | `ExpressiveGlass.java`, `FeaturePrefs.java`, `LauncherFeatureSettings.java`, `MainActivity.java`, `DockDecoration.java`, `FrostedPillDrawable.java`, `LiquidClockView.java`, `QuickSettingsActivity.java`, `OverlayActivity.java`, `LauncherSettingsActivity.java`, `AppLibraryDialog.java`, `FolderDialog.java`, `RecentsDialog.java`, `MediaMiniPlayerDialog.java`, `DiscoverDialog.java`, `QrSetupDialog.java` | Yes (`patches/addons/*/…/GlassKit.java`) |

---

## `v1.1.1` — Full 43-Shot Gallery, Add-on Modularity Docs & Pinned Upstream CleanYourTV 3.6+

### Highlights
- Pinned upstream `Gathin23/cleanyourtv` to commit `be6087056a1c7d4f08f3f1cc778d92374d86ef27` (`-UpstreamRef` flag in `apply-setup.ps1`).
- Documented adding/removing any of 40+ upstream add-ons and visually matching them with `GlassKit.java`.
- Added 43-screenshot full-UI visual gallery (`docs/gallery/v1.1.1/`).

---

## `v1.1.0` — Liquid Glass 2.0, Material 3 Expressive Nested Blur, 4K Aerials, Double-Tap Keys & HA Camera PiP

### Highlights
- 4-layer AGSL Liquid Glass 2.0 optical refraction with 2-`RenderNode` Material 3 Expressive GPU nested blur.
- 3D tactile tile tilt physics + `TileSheenDrawable`.
- 4K HEVC Apple TV Aerial streams + favorite loop pinning (`★`).
- Three-level remote key mapping (`tap` / `double:` / `hold:`).
- Home Assistant live `camera.*` PiP overlay (`HaCameraOverlay`) + Discover & Phone QR setup.

---

## `v1.0.0` — Initial Public Release

- Initial Liquid Glass Android TV / Google TV launcher overlay on CleanYourTV + 8 GlassKit-styled modular add-ons + automated ADB setup and safe rollback scripts.
