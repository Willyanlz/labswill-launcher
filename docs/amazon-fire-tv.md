# Amazon Fire TV (Experimental)

LabsWill Launcher is designed for Android TV and Google TV. Fire OS is Android-based, but Amazon protects its launcher as the system HOME activity. LabsWill Launcher can be installed and used as a normal app, but it cannot reliably become Fire OS's actual default HOME app.

This guide uses LabsWill Launcher's built-in **Home button redirect (Accessibility)** feature. It can bring the launcher forward when Fire OS displays Amazon Home, including after boot, while Amazon's launcher remains installed, enabled, and the system HOME activity. No separate Home on Fire app is required.

## Official downloads

- [LabsWill Launcher source and releases](https://github.com/Willyanlz/labswill-launcher/releases) — use the launcher-only updater below or install the signed APK from an official release.
- [Google Android Platform-Tools](https://developer.android.com/tools/releases/platform-tools) — includes ADB for Windows, macOS, and Linux.

## Safety and scope

- Do **not** run `apply-setup.py` / `apply-setup.ps1`, `my-debloat.txt`, or another device's debloat list on Fire TV.
- Install or update LabsWill Launcher with `update.py <FIRE_TV_IP> --launcher-only`. This updates the launcher only and skips add-ons; it does not run the full deployment or debloat the device.
- Do **not** disable or uninstall `com.amazon.tv.launcher`. Do not use `pm set-home-activity` or system-user workarounds to try to replace it.
- The steps below do not uninstall or disable existing apps. Keep `com.amazon.tv.launcher` enabled.
- The internal redirect uses LabsWill Launcher's `HomeKeyService`. If Fire OS hides it from its Accessibility screen, LabsWill can enable it through on-device loopback ADB. This requires **ADB Debugging** to be enabled and the ADB authorization prompt to be approved on the TV; no computer is used for this in-app step.
- LabsWill grants only `WRITE_SECURE_SETTINGS` and adds its own service while preserving the existing Accessibility-service list. It does not disable another service or change the Amazon HOME activity.
- If the Home on Fire Accessibility service is already enabled, LabsWill refuses to activate its own redirect to avoid competing Home-button handlers. Turn off Home on Fire's redirect first; LabsWill will not disable it automatically.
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

1. Open **LabsWill Launcher → Settings → Safety & Recovery → Home button redirect (Accessibility)**.
2. Select the setting. LabsWill connects to the TV's local ADB service and may show an authorization prompt; approve it on the TV. The launcher grants itself `WRITE_SECURE_SETTINGS`, adds only its own `HomeKeyService`, and verifies that Fire OS saved the setting.
3. Keep all existing Accessibility services enabled. If Home on Fire is active, turn off its Home redirect in that app and retry; LabsWill reports the conflict rather than disabling another service.
4. The internal service recognizes Amazon's HOME activity and opens LabsWill Launcher without disabling or replacing Amazon's launcher.

If ADB Debugging is off or Fire OS does not expose a compatible local ADB service, LabsWill reports an error and does not change the service list. Do not run launcher-replacement commands or overwrite the full Accessibility-service list. Local ADB activation has not been validated on every Fire TV model/firmware.

## Prompt for an AI assistant

Copy this prompt into an AI assistant that can inspect your computer and run commands. Review its proposed actions, especially permission grants, before allowing changes:

```text
Help me set up LabsWill Launcher's built-in Home button redirect on my Amazon Fire TV.

Safety requirements:
- Do not uninstall, disable, clear data for, or replace any existing app. In particular, keep com.amazon.tv.launcher installed and enabled.
- Do not run apply-setup.py, apply-setup.ps1, any debloat list, pm set-home-activity, root tools, or system-user workarounds.
- First inspect the connected device with ADB (manufacturer, model, device, Fire OS build, Android release and SDK). Explain what you found and stop if the device is Vega OS or the proposed steps are not compatible.
- Install/update LabsWill Launcher only with update.py <TV_IP> --launcher-only, or use the signed APK from https://github.com/Willyanlz/labswill-launcher/releases. Do not install add-ons as part of this setup.
- Use only LabsWill Launcher's built-in Home button redirect (Accessibility); do not install Home on Fire or another redirect helper.
- Preserve every unrelated Accessibility service. Never overwrite the entire enabled_accessibility_services setting. If an external Home redirect is active, explain the conflict and ask before changing it.
- The in-app Fire TV activation uses local ADB, requires ADB Debugging, and prompts for authorization on the TV. Ask before enabling it. Preserve every unrelated service; do not disable Home on Fire automatically.
- Test the physical Home button and recovery to Amazon Home. If I approve a reboot test, wait for Fire OS to finish starting and report whether LabsWill Launcher appears.
- Clearly state that this redirects Home; it does not make Matcher the system HOME activity, and Fire OS may briefly show Amazon Home.
- Give me the rollback steps. Do not publish my IP address, device identifiers, logs, tokens, or other private data.
```

### 4. Verify behavior and understand the limitation

- Press the remote's Home button while another app is open. The built-in Accessibility redirect should bring LabsWill Launcher to the foreground.
- Confirm Amazon Home remains installed, enabled, and the system HOME activity.
- Restart the device and allow Fire OS time to finish booting before deciding whether launch-on-boot worked.
- The real system HOME activity remains Amazon's launcher. A package resolver or system setting may still report Amazon; that is expected and does not mean the redirect failed.
- On Fire OS 8, Amazon's home screen may briefly flash before the redirect. This is an inherent limitation of the accessibility-based method, not a true HOME replacement.

## Rollback

To return to normal Amazon Home behavior:

1. Open LabsWill Launcher settings and turn off **Home button redirect (Accessibility)**.
2. The service may remain enabled because LabsWill also uses `HomeKeyService` for other launcher functions. The redirect itself is disabled by the launcher setting; do not remove the service or change other Accessibility entries.

The Amazon launcher is never disabled by this method, so it remains available. No external helper is installed.

## References

- [LabsWill Launcher releases](https://github.com/Willyanlz/labswill-launcher/releases)
- [LabsWill Launcher incremental update guide](../UPDATE.md)
