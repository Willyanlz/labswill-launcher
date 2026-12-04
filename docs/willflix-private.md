# Private Willflix edition

The generic Continue Watching feature is on `feat/home-continue-watching`: an optional Home row, up to 20 total entries, no per-app cap. It is independent of Willflix. This separate edition adds **Willflix highlights** and uses package `com.willyanlz.matcher`, so an upstream Matcher update cannot overwrite it.

The private build enables Home Continue Watching and highlights by default. Both remain switches under launcher feature settings. On Home, the Willflix featured carousel appears below the fixed clock/header, followed by Continue Watching and the app dock/grid inside one vertical scrolling content area. The rails scroll away with the app list instead of remaining pinned above a shrinking grid. Highlights reuse a read-only local snapshot from the installed Willflix TV app: backdrop, title, synopsis and a direct title intent. They rotate every 12 seconds while unfocused; focus the banner and use Left/Right to browse, OK to open. Up/Down connect the header, featured carousel, Continue Watching and app grid in that order.

There is no account login in Matcher, no token transfer, no new remote API and no polling. The Willflix provider authorizes the exact private package and public signing-certificate fingerprint, and only returns the active profile's cached highlights. Open Willflix, sign in and choose a profile at least once to populate it. Changing profile or logging out prevents the old snapshot from being read. Missing/older Willflix, an unavailable feed or a disabled switch leave the normal launcher usable.

Artwork uses a bounded 8 MiB memory cache, one artwork worker, at most two queued jobs and prefetch for only the next banner. Stale artwork cannot replace the current selection. The feed observer is active only while Home is visible. The release has been tested on Fire OS 8; other devices need their own validation.

## Local build

Keep the stable private signing key and its JSON outside Git. The JSON fields are `keystore`, `storePassword`, `keyPassword`, `alias`, `applicationId` and the public `sha256`. Never publish that file. The private package and certificate must match the allowlist in Willflix's `FeaturedProvider`.

After preparing the pinned upstream clone and local toolchain, run:

```powershell
python tools/build-willflix.py --signing backup/private-signing/signing.json --sdk PATH_TO_ANDROID_SDK --java PATH_TO_JDK_17
```

Optional `--city`, `--latitude`, `--longitude` are local build inputs. No hometown coordinates are stored in this repository. Output APK and SHA-256 are in ignored `dist/`. Keep this key for future updates; distributing the APK does not require distributing the private key. Source for this MIT edition is the LabsWill Launcher repository. Updates are currently installed using this separately signed APK, not the public Matcher release.

For Continue Watching, grant the platform's TV-listings permission where supported:

```sh
adb shell pm grant com.willyanlz.matcher android.permission.READ_TV_LISTINGS
```

## Fire TV setup and recovery

Follow [the Fire TV guide](amazon-fire-tv.md) to enable LabsWill Launcher's built-in Home button redirect. Do not enable a second Home-button redirect at the same time. Preserve unrelated accessibility services and keep Amazon's launcher installed and enabled. This is accessibility redirection, not replacement of the protected system HOME activity.

Disabling the built-in redirect returns to normal Amazon Home. Package resolver results may still name Amazon, which is expected. An injected ADB Home test does not prove the physical remote or cold boot works on every firmware.

Upstream publication remains separate: pushing these branches to the owner's fork does not open a pull request to the original project.
