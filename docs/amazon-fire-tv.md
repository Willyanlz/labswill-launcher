# Amazon Fire TV (Experimental)

LabsWill Launcher is designed for Android TV and Google TV. Fire OS is Android-based, but Amazon protects its launcher as the system HOME activity. LabsWill Launcher can be installed and used as a normal app, but it cannot reliably become Fire OS's actual default HOME app.

LabsWill Launcher includes its own **HomeKeyService** and can also offer the official **Home on Fire** app as a separate companion. The companion is not merged into the MIT-licensed launcher; releases include its unchanged APK, GPL-3.0-or-later license, and source archive. Installing it requires confirmation in the Android installer. Keep only one Home-button redirect enabled at a time.

## Official downloads

- [LabsWill Launcher source and releases](https://github.com/Willyanlz/labswill-launcher/releases) — use the launcher-only updater below or install the signed APK from an official release.
- The release also includes `home-on-fire.apk`, `home-on-fire-GPL-3.0.txt`, and the matching source archive.
- [Home on Fire official project and source](https://github.com/toolicious/home-on-fire).
- [Google Android Platform-Tools](https://developer.android.com/tools/releases/platform-tools) — includes ADB for Windows, macOS, and Linux.

## Safety and scope

- Do **not** run `apply-setup.py` / `apply-setup.ps1`, `my-debloat.txt`, or another device's debloat list on Fire TV.
- Install or update LabsWill Launcher with `update.py <FIRE_TV_IP> --launcher-only`. This updates the launcher only and skips add-ons; it does not run the full deployment or debloat the device.
- Do **not** disable or uninstall `com.amazon.tv.launcher`. Do not use `pm set-home-activity` or system-user workarounds to try to replace it.
- The steps below do not uninstall or disable existing apps. Keep `com.amazon.tv.launcher` enabled.
- The internal redirect uses LabsWill Launcher's `HomeKeyService`. If Fire OS hides it from its Accessibility screen, LabsWill attempts to enable it through on-device loopback ADB. This requires **ADB Debugging** and on-TV authorization, and only works on firmware that answers ADB connections initiated by the TV itself; enabling ADB Debugging alone does not guarantee local ADB support.
- The optional Home on Fire companion is offered on first launch or from **Settings → Fire TV**. The system asks the user to confirm installation. On Fire OS builds without a third-party Accessibility-service toggle, Home on Fire may still require an external ADB connection once to grant `WRITE_SECURE_SETTINGS`; installing the APK cannot grant this protected permission.
- LabsWill grants only `WRITE_SECURE_SETTINGS` and adds its own service while preserving the existing Accessibility-service list. It does not disable another service or change the Amazon HOME activity.
- If the Home on Fire Accessibility service is already enabled, LabsWill refuses to activate its own redirect to avoid competing Home-button handlers. Turn off Home on Fire's redirect first; LabsWill will not disable it automatically.
- Installing Home on Fire does not enable its redirect automatically. Do not enable both Home on Fire and LabsWill's redirect at once.
- Do not overwrite the full `enabled_accessibility_services` setting or use `pm set-home-activity`.

## Compatibility

The internal redirect must be validated on each Fire TV model and firmware; earlier tests with the separate Home on Fire app do not establish that the built-in path works on a given device. Vega OS devices are not Android/Fire OS and are outside this guide.

Amazon may briefly show its own home screen before the accessibility redirect runs. This behavior depends on Fire OS and is not a true HOME replacement.

## Setup

### 1. Enable ADB and identify the device

On Fire TV, enable **ADB Debugging** under **Settings → My Fire TV → Developer Options**. If Developer Options is hidden, open **About** and select the device name seven times. The in-app activation below uses ADB locally on the TV, so it does not require a computer. The optional commands below are only for PC-based installation or diagnostics.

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

On Windows, `py -3 update.py <FIRE_TV_IP> --launcher-only` can be used if `python3` is not on `PATH`. Do not use the full setup script.

### 3. Enable the built-in redirect

1. To try the built-in option, open **LabsWill Launcher → Settings → Fire TV → Fire TV: open LabsWill with the Home button**. Activation uses local ADB and only works when that firmware responds to ADB requests initiated by the TV.
2. To install the separate companion, accept the first-launch offer or open **Settings → Fire TV → Home on Fire companion**. Confirm in the system installer, then open Home on Fire to finish its own setup.
3. If the Home on Fire setup reports that `WRITE_SECURE_SETTINGS` is missing and the TV's Accessibility page has no Home on Fire service toggle, an external ADB host is required once for that Fire OS build. The companion installation itself cannot grant the permission. Do not describe this firmware path as fully PC-free.
4. Choose one redirect handler. If Home on Fire is enabled, LabsWill refuses to activate its own redirect; it will not silently disable Home on Fire or overwrite the Accessibility-service list.
5. Amazon Home remains installed, enabled, and the system HOME activity.

If ADB Debugging is off or Fire OS does not answer the local ADB handshake, LabsWill reports an error before sending any command and does not change the service list. A successful ADB connection from a computer does not prove that on-device loopback ADB works. Do not repeatedly retry, run launcher-replacement commands, or overwrite the full Accessibility-service list. Neither installation flow guarantees that every Fire TV can be configured without an external ADB host.

## Prompt for an AI assistant

Copy this prompt into an AI assistant that can access the computer connected to the TV. It selects Home on Fire as the only Home-button redirector and keeps Amazon Home intact:

```text
Configure my own Amazon Fire TV so the remote's Home button opens LabsWill Launcher, using the official Home on Fire companion and ADB where required.

Safety and authorization:
- I authorize configuration only on the Fire TV I identify. First show me the ADB target, manufacturer, model, Fire OS build, Android version and SDK. Stop if it is Vega OS, a different device, or the target is ambiguous.
- Ask me to approve the ADB connection and any on-TV host authorization before changing anything.
- Never uninstall, disable, clear data for, or replace com.amazon.tv.launcher. It must remain installed, enabled and the system HOME activity.
- Never run apply-setup.py, apply-setup.ps1, a debloat list, pm set-home-activity, root tools, or system-user workarounds.
- Do not publish the TV IP, serial number, MAC address, logs, tokens, or other private data.
- Connect only to the target I identify, then run and report these read-only checks before acting:
  adb connect <TV_IP>:5555
  adb -s <TV_IP>:5555 get-state
  adb -s <TV_IP>:5555 shell getprop ro.product.model
  adb -s <TV_IP>:5555 shell getprop ro.build.display.id
  adb -s <TV_IP>:5555 shell getprop ro.build.version.release
  adb -s <TV_IP>:5555 shell getprop ro.build.version.sdk

Inspect and preserve state before changes:
- Run `adb -s <TV_IP>:5555 shell settings get secure enabled_accessibility_services`, `adb -s <TV_IP>:5555 shell settings get secure accessibility_enabled`, `adb -s <TV_IP>:5555 shell pm path io.github.toolicious.homeonfire`, `adb -s <TV_IP>:5555 shell pm check-permission android.permission.WRITE_SECURE_SETTINGS io.github.toolicious.homeonfire`, and `adb -s <TV_IP>:5555 shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME`.
- Also inspect `adb -s <TV_IP>:5555 shell dumpsys package io.github.toolicious.homeonfire` and `adb -s <TV_IP>:5555 shell dumpsys accessibility` to confirm version, enabled state, and bound services. Keep a private local backup of the read-only output.
- If Home on Fire is already installed, do not downgrade or reinstall it. If its service is already active and the Home button already opens LabsWill, verify the result and stop without changing settings.
- Preserve all existing Accessibility services. Never replace or clear the whole enabled_accessibility_services list.

Install or update LabsWill Launcher only if it is missing or older than the latest stable release:
- Read `manifest.json` from https://github.com/Willyanlz/labswill-launcher/releases/latest and use its `launcher` asset. Verify the release URL, package `com.willyanlz.matcher`, SHA-256, version, and signing-certificate SHA-256 fingerprint eecb1ae550093d06da24d4424bff88656650f3953e5b2e284bb6628add2a8594.
- Install only the verified launcher APK with `adb -s <TV_IP>:5555 install -r <verified-launcher.apk>`. Do not downgrade a newer installation or install add-ons.

Install the official companion only if it is missing:
- Download home-on-fire.apk from the latest LabsWill Launcher release at https://github.com/Willyanlz/labswill-launcher/releases/latest.
- Verify its SHA-256 against the home-on-fire.apk line in that release's SHA256SUMS.txt. Verify package io.github.toolicious.homeonfire and the signing-certificate SHA-256 fingerprint ed50072a63376ba7c7f6ffc6dc566c569044d9982d5b3fa97fe534cd96610d4f using Android SDK tools. Stop if any check fails; do not use APK mirror sites.
- Install only that verified package with `adb -s <TV_IP>:5555 install -r <verified-home-on-fire.apk>`. Do not install other add-ons.
- The Home on Fire APK is a separate GPL-3.0-or-later app; its matching source archive and license are included with the release.

Configure Home on Fire:
- If android.permission.WRITE_SECURE_SETTINGS is not already granted to io.github.toolicious.homeonfire, grant only that permission to that package:
  adb -s <TV_IP>:5555 shell pm grant io.github.toolicious.homeonfire android.permission.WRITE_SECURE_SETTINGS
- If the grant fails, stop and report the exact error. Do not use root or try to grant the permission to another package.
- Open the app with:
  adb -s <TV_IP>:5555 shell monkey -p io.github.toolicious.homeonfire 1
- Follow the app's own setup screen to select LabsWill Launcher as the target and enable its redirect. Do not guess UI labels or write Accessibility settings directly.
- In **Loading screen**, select **Off/None** if the installed version offers it. Reopen the setup screen to confirm. Home on Fire 1.5.2 offers **Animation** and **Black screen**, which both show a loading screen while Fire OS 7 delays the redirect. Keep the current choice in that version, report the limitation, and check what appears when the physical Home button is pressed.
- If the app says the permission is missing, verify the grant and reopen it. Some Fire OS builds hide third-party Accessibility toggles; on those builds, one external ADB grant is required. ADB Debugging or the launcher installer cannot grant this protected permission by itself.
- Do not enable LabsWill Launcher's built-in Home redirect at the same time. If it is active, ask me to turn it off in LabsWill settings before enabling Home on Fire. Do not switch or disable redirectors silently.

Verify and report:
- Re-read the permission grant, accessibility_enabled and enabled_accessibility_services. Confirm the Home on Fire service is present and that every service from the original list remains present.
- Confirm com.amazon.tv.launcher is still enabled and resolves as the system HOME app.
- Test with `adb -s <TV_IP>:5555 shell input keyevent KEYCODE_HOME`, then ask me to test the physical remote button. Confirm LabsWill opens.
- If the test fails, stop before changing another service or writing a secure setting; report the device/build and the exact failure.
- Explain that Home on Fire redirects Home but does not replace Amazon's system HOME app; Fire OS may briefly display Amazon Home.
- Give rollback instructions: turn the redirect off inside Home on Fire. If that UI is unavailable, show me the saved and proposed Accessibility-service lists and ask before removing only Home on Fire's component. Never overwrite unrelated entries.
```

### 4. Verify behavior and understand the limitation

- Press the remote's Home button while another app is open. The built-in Accessibility redirect should bring LabsWill Launcher to the foreground.
- Confirm Amazon Home remains installed, enabled, and the system HOME activity.
- Restart the device and allow Fire OS time to finish booting before deciding whether launch-on-boot worked.
- The real system HOME activity remains Amazon's launcher. A package resolver or system setting may still report Amazon; that is expected and does not mean the redirect failed.
- On Fire OS 8, Amazon's home screen may briefly flash before the redirect. This is an inherent limitation of the accessibility-based method, not a true HOME replacement.

## Rollback

To return to normal Amazon Home behavior:

1. Turn off the Home redirect in whichever app currently handles it: LabsWill Launcher settings or Home on Fire.
2. The LabsWill service may remain enabled because it also handles other launcher functions. Do not remove it or change other Accessibility entries just to disable the redirect.
3. Home on Fire can be uninstalled separately from TV Settings → Applications. The Amazon launcher remains enabled throughout.

The Amazon launcher is never disabled by this method, so it remains available. No external helper is installed.

## References

- [LabsWill Launcher releases](https://github.com/Willyanlz/labswill-launcher/releases)
- [Home on Fire source and GPL license](https://github.com/toolicious/home-on-fire)
- [LabsWill Launcher incremental update guide](../UPDATE.md)
