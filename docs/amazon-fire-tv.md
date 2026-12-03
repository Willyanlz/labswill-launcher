# Amazon Fire TV (Experimental)

Matcher is designed for Android TV and Google TV. Fire OS is Android-based, but Amazon protects its launcher as the system HOME activity. Matcher can be installed and used as a normal app, but it cannot reliably become Fire OS's actual default HOME app.

This guide documents a reversible alternative: use the separate [Home on Fire](https://github.com/toolicious/home-on-fire) app to redirect the remote's Home button to Matcher and optionally launch Matcher after boot. Amazon's launcher remains installed, enabled, and the system HOME activity. Home on Fire is a third-party app, is not bundled with Matcher, and must be obtained from its [official releases](https://github.com/toolicious/home-on-fire/releases).

## Official downloads

- [Matcher source and releases](https://github.com/ryslavy/matcher/releases) — use the launcher-only updater below or install the signed APK from an official release.
- [Home on Fire source](https://github.com/toolicious/home-on-fire) and [latest release](https://github.com/toolicious/home-on-fire/releases/latest) — download the APK only from this project.
- [Google Android Platform-Tools](https://developer.android.com/tools/releases/platform-tools) — includes ADB for Windows, macOS, and Linux.

## Safety and scope

- Do **not** run `apply-setup.py` / `apply-setup.ps1`, `my-debloat.txt`, or another device's debloat list on Fire TV.
- Install or update Matcher with `update.py <FIRE_TV_IP> --launcher-only`. This updates the launcher only and skips add-ons; it does not run the full deployment or debloat the device.
- Do **not** disable or uninstall `com.amazon.tv.launcher` (Fire OS protects it and Matcher also uses it to open Fire TV system Settings). Do not use `pm set-home-activity`, Matcher's **Set as default launcher (ADB)** setting, or system-user workarounds to try to replace it.
- The steps below do not uninstall existing apps. They add or update Matcher and install the optional Home on Fire helper.
- Home on Fire uses an Accessibility service for the Home-button redirect and an optional boot launch. Its ADB workaround grants `WRITE_SECURE_SETTINGS` to that helper; grant it only to the official app if its instructions require it.
- Do not overwrite the device's entire `enabled_accessibility_services` setting to enable the helper; that can turn off unrelated accessibility services. If Matcher's **Home button redirect (Accessibility)** is already enabled in Launcher Settings, turn off that redirect before enabling Home on Fire so the two services do not compete. Keep unrelated Accessibility services enabled.

## Compatibility

The method was exercised on one device:

| Device | Software | Result |
|---|---|---|
| Amazon Fire TV, model `AFTKM` / device `karat` | Fire OS 8.1.8.6 (`RS8186/3977`), Android 11 / API 30; Matcher 1.2.3; Home on Fire 1.5.2 | The physical Home button opened Matcher while Amazon's launcher remained installed and enabled. Launch-on-boot was enabled; the user reported that it appeared to work after a restart, but boot behavior was not independently verified over ADB. |

This is a single-device result, not a compatibility guarantee. Other Fire TV models and firmware versions are unverified. Check Home on Fire's [compatibility notes](https://github.com/toolicious/home-on-fire#compatibility) before installing it. Vega OS devices are not Android/Fire OS and are outside this guide.

Home on Fire's upstream README lists Fire OS 7 and 8 as supported; Fire OS 7 may delay the redirected launch by up to five seconds and show a loading animation. The upstream project lists Fire OS 6 and older as unsupported. These are upstream compatibility claims, not Matcher device tests.

Because Fire OS 8 is based on Android 11 (API 30) and Fire OS 7 on Android 9 (API 28), Matcher automatically uses its clean Android 8–12 frosted/translucent fallback rather than Android 13+ AGSL 3D Liquid Glass refraction.

## Setup

### 1. Enable ADB and identify the device

On Fire TV, enable **ADB Debugging** under **Settings → My Fire TV → Developer Options**. If Developer Options is hidden, open **About** and select the device name seven times. Connect the TV and computer to the same network, then accept the ADB authorization prompt on the TV.

Record the device and Fire OS version before proceeding:

```sh
adb connect <FIRE_TV_IP>:5555
adb shell getprop ro.product.model
adb shell getprop ro.product.device
adb shell getprop ro.build.display.id
adb shell getprop ro.build.version.release
adb shell getprop ro.build.version.sdk
```

### 2. Install Matcher without add-ons or debloating

From the Matcher repository:

```sh
python3 update.py <FIRE_TV_IP> --launcher-only
```

On Windows, `py -3 update.py <FIRE_TV_IP> --launcher-only` can be used if `python3` is not on `PATH`. If you do not want to clone the repository or use Python, you can instead download the signed `matcher-launcher-*.apk` directly from [Matcher releases](https://github.com/ryslavy/matcher/releases) and install it with `adb install matcher-launcher-*.apk` (or `adb install -r` when updating). Do not use the full setup script.

### 3. Install and configure Home on Fire

1. Download `home-on-fire.apk` from the [official Home on Fire releases](https://github.com/toolicious/home-on-fire/releases/latest). Do not use a third-party APK mirror.
2. Install it from the computer:

   ```sh
   adb install home-on-fire.apk
   ```

   If it is already installed and you are updating it, use `adb install -r home-on-fire.apk`.
3. Open **Home on Fire** on the Fire TV. Enable its Accessibility service, choose **Matcher** as the target app, and enable **Replace Home button** and **Launch on boot**.
4. If the Fire OS Accessibility page is blank or the in-app switch cannot enable the service, follow Home on Fire's current ADB instructions. The documented permission grant is:

   ```sh
   adb shell pm grant io.github.toolicious.homeonfire android.permission.WRITE_SECURE_SETTINGS
   ```

   Then return to Home on Fire and enable its Accessibility service in the app. Do not copy or replace the full list of enabled Accessibility services.

### 4. Verify behavior and understand the limitations

- Press the remote's Home button while another app is open. Home on Fire should bring Matcher to the foreground.
- Long-press Home to switch back to Amazon's home screen. Home on Fire also documents a double-press escape, but long-press is more reliable. *(Because Home on Fire handles long-press Home, open Matcher's Control Center from the top-right gear button on the Home screen instead.)*
- Restart the device and allow Fire OS time to finish booting before deciding whether launch-on-boot worked.
- The real system HOME activity remains Amazon's launcher. A package resolver or system setting may still report Amazon; that is expected and does not mean the redirect failed.
- On Fire OS 8, Amazon's home screen may briefly flash before the redirect. This is an inherent limitation of the accessibility-based method, not a true HOME replacement.

## Prompt for an AI assistant

Copy this prompt into an AI assistant that can inspect your computer and run commands. Review its proposed actions, especially permission grants, before allowing changes:

```text
Help me set up Matcher on my Amazon Fire TV using the documented Home on Fire redirect.

Safety requirements:
- Do not uninstall, disable, clear data for, or replace any existing app. In particular, keep com.amazon.tv.launcher installed and enabled.
- Do not run apply-setup.py, apply-setup.ps1, any debloat list, pm set-home-activity, root tools, or system-user workarounds.
- First inspect the connected device with ADB (manufacturer, model, device, Fire OS build, Android release and SDK). Explain what you found and stop if the device is Vega OS or the proposed steps are not compatible.
- Install/update Matcher only with update.py <TV_IP> --launcher-only, or use the signed APK from https://github.com/ryslavy/matcher/releases. Do not install add-ons as part of this setup.
- Download Home on Fire only from https://github.com/toolicious/home-on-fire/releases/latest. Follow its official instructions; request my confirmation before granting WRITE_SECURE_SETTINGS or changing Accessibility settings.
- Preserve every unrelated Accessibility service. Never overwrite the entire enabled_accessibility_services setting. If Matcher's own Home button redirect (Accessibility) is active, explain the conflict and ask before changing it.
- Configure Matcher as the Home on Fire target, then enable its Home-button redirect and launch-on-boot options only after I approve.
- Test the physical Home button and recovery to Amazon Home. If I approve a reboot test, wait for Fire OS to finish starting and report whether Matcher appears.
- Clearly state that this redirects Home; it does not make Matcher the system HOME activity, and Fire OS may briefly show Amazon Home.
- Give me the rollback steps. Do not publish my IP address, device identifiers, logs, tokens, or other private data.
```

## Rollback

To return to normal Amazon Home behavior:

1. Open Home on Fire and turn off **Replace Home button** and **Launch on boot**.
2. Turn off Home on Fire's Accessibility service in the app or Fire OS Accessibility settings.
3. If you only need to recover the Amazon home screen immediately, long-press the remote's Home button.

The Amazon launcher was never disabled by this method, so it remains available. You can leave both Matcher and Home on Fire installed; uninstalling either is not required for rollback.

## References

- [Home on Fire README and installation details](https://github.com/toolicious/home-on-fire)
- [Home on Fire releases](https://github.com/toolicious/home-on-fire/releases)
- [Matcher incremental update guide](../UPDATE.md)
