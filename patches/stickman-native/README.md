# stickman-native — remapd sources (Stickman port, LabsWill Stage 3)

Native sources of **remapd**, the remote-button remapping daemon, ported from
[MohamedNofal/stickman](https://github.com/MohamedNofal/stickman) (MIT — see `LICENSE`
in this directory, Copyright (c) 2026 Mohamed Nofal). The Java side of the port lives in
`patches/stickman/`; these C sources are the only part that is not Java.

| File | Role |
|---|---|
| `remapd.c` | The daemon: EVIOCGRABs the remote, creates a uinput clone, forwards every event except remapped keys (tap/double/hold layers + per-app profiles), writes actions to the `act/` spool. |
| `layers.c`, `layers.h` | The tap/double/hold layer state machine remapd drives. |
| `remote_pick.h` | Which `/dev/input` device is the remote (tiers: Amazon Bluetooth, other Bluetooth, other hardware). |
| `amcheck.h` | Small helper remapd uses to sanity-check the Amazon remote. |
| `toybox/toybox` | Prebuilt static toybox (0BSD, Rob Landley — see `toybox/LICENSE`), shipped by the upstream author for Fire OS 5, whose toolbox lacks base64/setsid/etc. Not built from sources here. |

Not ported: `fakeremote.c` and the `test_*.c` host tests (development-only tools of the
upstream repo).

## How the binary reaches the APK

The daemon's state dir is compile-time (`DIR_PATH` in remapd.c); the port builds it as
`/data/local/tmp/labswill/` to match the Java side (`core/cmd/JournalCmds.DIR`).

Production builds compile remapd in CI (a step Will pastes into
`.github/workflows/release.yml` — see `staging/release-yml-remapd-snippet.md` in the
working copy): the static armv7 binary is written as
`app/src/main/jniLibs/armeabi-v7a/libremapd.so` (and the toybox as `libtoybox.so` next to
it) after the overlays are applied and before the Gradle build, so Android extracts both
into the app's `nativeLibraryDir` at install. The ensure script
(`core/cmd/SetupCmds.installRemapd`) copies `libremapd.so` to
`/data/local/tmp/labswill/remapd`, chmods it and starts it as shell.

Builds without that CI step simply have no `libremapd.so`: the ensure script's copy is a
no-op, remapd never starts, and the Remote page reports that button remapping is not
running — the launcher and every other manager function keep working.
