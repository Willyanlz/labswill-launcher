#!/usr/bin/env python3
"""Matcher Fast Cross-Platform Binary Installer & Updater (Linux / macOS / Windows).

Pure Python 3 standard library — no JDK, no Android SDK, no Gradle, no curl required!
Downloads manifest.json & only changed signed APKs from GitHub Releases, verifies SHA-256,
installs in-place via `adb install -r`, preserves theme/debloat/folders/keys, grants
runtime permissions, re-binds Accessibility services, and reloads Home gracefully.

Examples:
  python3 update.py 192.168.1.50
  python3 update.py 192.168.1.50:37891 --launcher-only
  python3 update.py 192.168.1.50 --install-addons
  python3 update.py --tv-host 192.168.1.50 --force
"""

from __future__ import annotations

import argparse
import hashlib
import json
import platform
import re
import shutil
import subprocess
import sys
import tempfile
import time
import urllib.request
from pathlib import Path

DEFAULT_REPO = "Willyanlz/labswill-launcher"
SLEEP_TIMER_PKG = "io.github.luyzfernando08.sleeptimer"
SLEEP_TIMER_SVC = f"{SLEEP_TIMER_PKG}/.SleepService"


def is_windows() -> bool:
    return platform.system().lower() == "windows"


def format_adb_target(tv_host: str) -> str:
    host = tv_host.strip()
    return host if ":" in host else f"{host}:5555"


def find_adb(root: Path) -> str:
    exe = "adb.exe" if is_windows() else "adb"
    for cand in (
        root / "toolchain" / "android-sdk" / "platform-tools" / exe,
        root / "platform-tools" / exe,
    ):
        if cand.is_file():
            return str(cand)
    on_path = shutil.which("adb")
    if on_path:
        return on_path
    hint = (
        "Install Android Platform-Tools (`sudo apt install adb` / `sudo pacman -S android-tools` / "
        "`brew install android-platform-tools`) or place adb in ./platform-tools/."
    )
    raise RuntimeError(f"adb not found. {hint}")


def run_adb(adb: str, args: list[str], *, check: bool = False) -> subprocess.CompletedProcess[str]:
    return subprocess.run(
        [adb] + args,
        check=check,
        capture_output=True,
        text=True,
        encoding="utf-8",
        errors="replace",
    )


def get_installed_version_code(adb: str, target: str, pkg: str) -> int:
    proc = run_adb(adb, ["-s", target, "shell", f"dumpsys package {pkg} 2>/dev/null | grep -m1 'versionCode='"])
    m = re.search(r"versionCode=(\d+)", proc.stdout or "")
    return int(m.group(1)) if m else -1


def fetch_json(url: str, accept: str | None = None) -> dict:
    headers = {"User-Agent": "Matcher-Updater"}
    if accept:
        headers["Accept"] = accept
    req = urllib.request.Request(url, headers=headers)
    with urllib.request.urlopen(req, timeout=60) as resp:
        data=resp.read(2*1024*1024+1)
        if len(data)>2*1024*1024:raise ValueError("Update metadata exceeds limit")
        return json.loads(data.decode("utf-8"))


def download_and_verify(url: str, dest: Path, expected_sha256: str) -> None:
    req = urllib.request.Request(url, headers={"User-Agent": "Matcher-Updater"})
    hasher = hashlib.sha256()
    total=0
    with urllib.request.urlopen(req, timeout=180) as resp, dest.open("wb") as out:
        while True:
            chunk = resp.read(65536)
            if not chunk:
                break
            total+=len(chunk)
            if total>50*1024*1024:raise ValueError("APK exceeds the update size limit")
            out.write(chunk)
            hasher.update(chunk)
    if expected_sha256:
        actual = hasher.hexdigest().lower()
        if actual != expected_sha256.lower():
            dest.unlink(missing_ok=True)
            raise RuntimeError(
                f"SHA-256 mismatch for {dest.name}! Expected {expected_sha256}, got {actual}."
            )


def validate_manifest(manifest: dict, repository: str) -> None:
    if not re.fullmatch(r'[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+',repository):raise ValueError('Invalid repository')
    launcher=manifest.get('launcher',{})
    if launcher.get('packageName')!='com.willyanlz.matcher':raise ValueError('Unexpected launcher package')
    items=[launcher,*manifest.get('addons',[])]
    companion=manifest.get('homeOnFire')
    if companion is not None:
        if companion.get('packageName')!='io.github.toolicious.homeonfire':raise ValueError('Unexpected Home on Fire package')
        if not re.fullmatch(r'[a-fA-F0-9]{64}',companion.get('signerSha256','')):raise ValueError('Invalid Home on Fire signer')
        items.append(companion)
    for item in items:
        if not re.fullmatch(r'[a-z][a-z0-9_]*(?:\.[a-z][a-z0-9_]*)+',item.get('packageName','')):raise ValueError('Invalid package')
        filename=item.get('apk','')
        if not re.fullmatch(r'[A-Za-z0-9_.-]+\.apk',filename):raise ValueError('Invalid APK filename')
        prefix=f'https://github.com/{repository}/releases/download/'
        url=item.get('url','')
        if not url.startswith(prefix) or not re.fullmatch(r'[^/]+/'+re.escape(filename),url[len(prefix):]):raise ValueError('APK must belong to this repository release')
        if not re.fullmatch(r'[a-fA-F0-9]{64}',item.get('sha256','')):raise ValueError('Missing APK checksum')
        if type(item.get('size')) is not int or not 0<item['size']<=50*1024*1024:raise ValueError('Invalid APK size')
        if type(item.get('versionCode')) is not int or item['versionCode']<=0:raise ValueError('Invalid version code')

def grant_addon_permissions(adb: str, target: str, installed_pkgs: set[str]) -> None:
    cmds: list[str] = []
    if "io.github.maxhayim.headphones" in installed_pkgs:
        cmds.extend([
            "pm grant io.github.maxhayim.headphones android.permission.BLUETOOTH_CONNECT 2>/dev/null; true",
            "cmd appops set io.github.maxhayim.headphones APP_AUTO_START allow 2>/dev/null; true",
        ])
    if "com.gathin.btconnect" in installed_pkgs:
        cmds.append("pm grant com.gathin.btconnect android.permission.BLUETOOTH_CONNECT 2>/dev/null; true")
    if "io.github.maxhayim.quiethours" in installed_pkgs:
        cmds.append("cmd appops set io.github.maxhayim.quiethours APP_AUTO_START allow 2>/dev/null; true")
    if "io.github.maxhayim.brightness" in installed_pkgs:
        cmds.extend([
            "appops set io.github.maxhayim.brightness SYSTEM_ALERT_WINDOW allow 2>/dev/null; true",
            "cmd appops set io.github.maxhayim.brightness APP_AUTO_START allow 2>/dev/null; true",
        ])
    if SLEEP_TIMER_PKG in installed_pkgs:
        cmds.extend([
            f"appops set {SLEEP_TIMER_PKG} SYSTEM_ALERT_WINDOW allow 2>/dev/null; true",
            f"appops set {SLEEP_TIMER_PKG} SCHEDULE_EXACT_ALARM allow 2>/dev/null; true",
            f"appops set {SLEEP_TIMER_PKG} AUTO_START allow 2>/dev/null; true",
            f"appops set {SLEEP_TIMER_PKG} APP_AUTO_START allow 2>/dev/null; true",
        ])
    for cmd in cmds:
        run_adb(adb, ["-s", target, "shell", cmd])


def merge_accessibility_services(prev: str, add_sleep_timer: bool) -> str:
    raw = (prev or "").strip()
    services = [] if raw in ("", "null") else [s for s in raw.split(":") if s]
    if add_sleep_timer and not any("SleepService" in s for s in services):
        services.append(SLEEP_TIMER_SVC)
    return ":".join(services)


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        description="Fast cross-platform binary installer/updater for LabsWill Launcher via GitHub Releases (no JDK/SDK).",
        formatter_class=argparse.RawDescriptionHelpFormatter,
        epilog=(
            "Examples:\n"
            "  python3 update.py 192.168.1.50\n"
            "  python3 update.py 192.168.1.50:37891 --launcher-only\n"
            "  python3 update.py 192.168.1.50 --install-addons\n"
            "  python3 update.py 192.168.1.50 --force\n"
        ),
    )
    parser.add_argument(
        "tv_host_pos",
        nargs="?",
        metavar="TV_HOST",
        help="TV IP address or IP:PORT (e.g. 192.168.1.50 or 192.168.1.50:37891)",
    )
    parser.add_argument(
        "--tv-host",
        dest="tv_host_opt",
        help="TV IP address or IP:PORT (alternative to positional TV_HOST)",
    )
    parser.add_argument(
        "--repo",
        default=DEFAULT_REPO,
        help=f"GitHub repository in owner/repo format (default: {DEFAULT_REPO})",
    )
    parser.add_argument(
        "--launcher-only",
        action="store_true",
        help="Update only the Matcher launcher APK and skip add-ons",
    )
    parser.add_argument(
        "--install-addons",
        action="store_true",
        help="Also install any of the 8 Liquid Glass add-ons that are not yet installed (plus their permissions)",
    )
    parser.add_argument(
        "--force",
        action="store_true",
        help="Reinstall APKs even when versionCode matches the installed build",
    )
    return parser


def main(argv: list[str] | None = None) -> int:
    parser = build_parser()
    args = parser.parse_args(argv)
    tv_host = args.tv_host_opt or args.tv_host_pos
    if not tv_host:
        parser.error("TV_HOST is required (e.g. python3 update.py 192.168.1.50)")

    root = Path(__file__).resolve().parent
    adb = find_adb(root)
    target = format_adb_target(tv_host)
    print(f"Using ADB: {adb}")

    run_adb(adb, ["connect", target])
    state_proc = run_adb(adb, ["-s", target, "get-state"])
    state = (state_proc.stdout or state_proc.stderr or "").strip()
    if "device" not in state:
        raise RuntimeError(
            f"Cannot connect to {target} via ADB (state: {state}). "
            "Check IP/port and USB/Wireless Debugging."
        )

    print(f"Fetching latest release info from github.com/{args.repo} ...")
    rel = fetch_json(
        f"https://api.github.com/repos/{args.repo}/releases/latest",
        accept="application/vnd.github+json",
    )
    manifest_asset = next(
        (a for a in rel.get("assets", []) if a.get("name") == "manifest.json"),
        None,
    )
    if not manifest_asset:
        raise RuntimeError(f"Latest release {rel.get('tag_name')} has no manifest.json asset yet.")

    manifest_url=manifest_asset['browser_download_url']
    if not manifest_url.startswith(f'https://github.com/{args.repo}/releases/download/') or not manifest_url.endswith('/manifest.json'):raise ValueError('Unexpected manifest origin')
    manifest = fetch_json(manifest_url)
    validate_manifest(manifest,args.repo)
    launcher = manifest["launcher"]
    print(f"Latest release: {manifest.get('tag')} (Launcher versionCode {launcher['versionCode']})")

    prev_a11y = (
        run_adb(adb, ["-s", target, "shell", "settings get secure enabled_accessibility_services"]).stdout or ""
    ).strip()

    updated_count = 0
    installed_addons: set[str] = set()
    newly_installed_sleep_timer = False

    with tempfile.TemporaryDirectory(prefix="labswill-update-") as tmp:
        tmp_dir = Path(tmp)

        # 1. Launcher
        l_pkg = launcher["packageName"]
        cur_code = get_installed_version_code(adb, target, l_pkg)
        rem_code = int(launcher["versionCode"])
        if args.force or cur_code < rem_code:
            print(f"Updating Launcher ({cur_code} -> {rem_code}): {launcher['apk']} ...")
            apk_path = tmp_dir / launcher["apk"]
            download_and_verify(launcher["url"], apk_path, launcher.get("sha256", ""))
            res = run_adb(adb, ["-s", target, "install", "-r", str(apk_path)])
            output = ((res.stdout or "") + "\n" + (res.stderr or "")).strip()
            print(output)
            if res.returncode != 0 or "Success" not in output:
                raise RuntimeError(
                    "Launcher install failed. If INSTALL_FAILED_UPDATE_INCOMPATIBLE, "
                    "the installed build uses a different signing key."
                )
            updated_count += 1
        else:
            print(f"Launcher is already up to date (versionCode {cur_code}).")

        # 2. Add-ons (update installed ones, or install all with --install-addons)
        if not args.launcher_only and manifest.get("addons"):
            for addon in manifest["addons"]:
                pkg = addon["packageName"]
                a_cur = get_installed_version_code(adb, target, pkg)
                if a_cur < 0 and not args.install_addons:
                    continue
                a_rem = int(addon["versionCode"])
                if args.force or a_cur < a_rem:
                    action = "Installing" if a_cur < 0 else "Updating"
                    print(f"{action} add-on {addon['name']} ({a_cur} -> {a_rem}): {addon['apk']} ...")
                    apk_path = tmp_dir / addon["apk"]
                    download_and_verify(addon["url"], apk_path, addon.get("sha256", ""))
                    res = run_adb(adb, ["-s", target, "install", "-r", str(apk_path)])
                    output = ((res.stdout or "") + "\n" + (res.stderr or "")).strip()
                    print(output)
                    if res.returncode != 0 or "Success" not in output:
                        print(
                            f"WARNING: Skipping add-on {addon['name']} due to install error "
                            "(different signing key?).",
                            file=sys.stderr,
                        )
                    else:
                        updated_count += 1
                        installed_addons.add(pkg)
                        if pkg == SLEEP_TIMER_PKG and a_cur < 0:
                            newly_installed_sleep_timer = True
                else:
                    print(f"Add-on {addon['name']} is already up to date (versionCode {a_cur}).")

    if updated_count > 0:
        # Do not redirect Home or restart unrelated accessibility services on an update.
        run_adb(adb,["-s",target,"shell",f"pm grant {l_pkg} android.permission.READ_TV_LISTINGS 2>/dev/null; cmd appops set {l_pkg} GET_USAGE_STATS allow 2>/dev/null; true"])
        if installed_addons:
            grant_addon_permissions(adb, target, installed_addons)

        if newly_installed_sleep_timer:
            # Merge with the CURRENT settings, not an old snapshot; never clear other services.
            current=(run_adb(adb,["-s",target,"shell","settings get secure enabled_accessibility_services"]).stdout or "").strip()
            merged=merge_accessibility_services(current,True)
            if merged!=current:run_adb(adb,["-s",target,"shell",f"settings put secure enabled_accessibility_services '{merged}'"])
        run_adb(adb,["-s",target,"shell","sync"])

        time.sleep(2)
        run_adb(
            adb,
            [
                "-s", target, "shell",
                f"am broadcast -a com.gathin.tvhome.ACTION_RELOAD -p {l_pkg} --ez tiles true 2>/dev/null; "
                f"am start -n {l_pkg}/com.gathin.tvhome.MainActivity",
            ],
        )
        print("\n=== Accessibility Check ===")
        check_proc = run_adb(
            adb,
            ["-s", target, "shell", "dumpsys accessibility | grep -E 'Bound services|Service\\[label=|Crashed services'"],
        )
        print((check_proc.stdout or "").strip())
        print(f"\nDone! Updated {updated_count} package(s). Wait 15 seconds before rebooting your TV.")
    else:
        print(f"\nEverything installed on {target} is already up to date!")
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except RuntimeError as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        raise SystemExit(1)
