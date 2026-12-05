# LabsWill Launcher on Amazon Fire TV

Use the signed LabsWill Launcher 1.3.16 or later. The built-in `HomeKeyService` opens LabsWill when Amazon Home comes forward and can open it after boot. Amazon's launcher remains the enabled system HOME activity. Use this procedure on Fire OS devices that run Android APKs.

## Install and enable

1. Turn on **ADB Debugging** under **Settings → My Fire TV → Developer Options**. If Developer Options is hidden, open **About** and select the device name seven times. Connect only to the TV's confirmed IP, approve the authorization on the device, identify the model and SDK, and take the recovery snapshot in the [installation guide](../INSTALAR_COM_IA.md).
2. Download the official LabsWill release, verify its manifest and signing certificate, and install with `adb -s <TARGET> install -r <VERIFIED_APK>`.
3. Open **Launcher settings → Fire TV → open LabsWill with the Home button**. If the in-app ADB connection fails, use the authenticated external ADB connection. Read `settings get secure enabled_accessibility_services` and preserve the existing list. Add `com.willyanlz.matcher/com.gathin.tvhome.HomeKeyService` if absent. Set `accessibility_enabled` to `1` if needed. Reopen launcher settings and turn on the Home switch.
4. Check that `HomeKeyService` is bound in `dumpsys accessibility`. Use one Home redirector and retain unrelated accessibility services. On a supported setup, the launcher defers access to its preferences until Android unlocks the user at boot.

## Verify Home and boot

- From a different app, press physical Home once. LabsWill should open without a separate loading screen. Amazon Home may appear briefly during the Fire OS transition.
- Run `adb -s <TARGET> shell sync`, wait at least 15 seconds, and reboot with authorization. Confirm LabsWill opens without a Home press or an ADB activity launch.
- Keep `com.amazon.tv.launcher` installed and enabled. Check the system HOME resolver and leave Amazon as the resolved activity.
- If either test fails, record the firmware build and the step that failed. To roll back, turn off the native Home switch and undo only the accessibility change made for LabsWill.

Fire TV support depends on the exact model and firmware. Do not run generic debloat, replace Amazon Home, or reset the full accessibility list.
