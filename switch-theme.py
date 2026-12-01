#!/usr/bin/env python3
"""Switch the Matcher visual theme to any built-in theme in cleanyourtv/themes/ (or back to my-theme)
while preserving your custom dock apps, app labels, App Library settings, Gamepad Passthrough,
and remote keymap.

Works natively on Linux, macOS, and Windows (pure Python 3 stdlib).

Examples:
  python3 switch-theme.py --list
  python3 switch-theme.py aurora 192.168.1.50
  python3 switch-theme.py aurora --tv-host 192.168.1.50
  python3 switch-theme.py my-theme 192.168.1.50
"""

from __future__ import annotations

import argparse
import json
import os
import platform
import shutil
import stat
import subprocess
import sys
from pathlib import Path

KEEP_KEYS = (
    "dock_apps",
    "hidden_apps",
    "app_labels",
    "app_keys",
    "app_library",
    "library_button",
    "show_library_pill",
    "library_ok_opens",
    "gamepad_passthrough",
)


def is_windows() -> bool:
    return platform.system().lower() == "windows"


def merge_theme_config(base_cfg: dict, theme_cfg: dict) -> dict:
    merged = dict(theme_cfg)
    for key in KEEP_KEYS:
        if key in base_cfg and base_cfg[key] is not None:
            merged[key] = base_cfg[key]
    return merged


def list_themes(themes_dir: Path) -> list[str]:
    if not themes_dir.is_dir():
        return []
    return sorted(
        p.name for p in themes_dir.iterdir()
        if p.is_dir() and (p / "config.json").is_file()
    )


def push_theme(root: Path, theme_dir: Path, tv_host: str) -> int:
    cyt_tools = root / "cleanyourtv" / "tools"
    if is_windows():
        script = cyt_tools / "theme.ps1"
        if not script.is_file():
            raise RuntimeError(
                f"{script} not found. Run `python3 apply-setup.py` first to clone cleanyourtv."
            )
        cmd = [
            "powershell",
            "-ExecutionPolicy",
            "Bypass",
            "-File",
            str(script),
            "-TvHost",
            tv_host,
            str(theme_dir.resolve()),
        ]
        proc = subprocess.run(cmd, check=False)
        return proc.returncode

    script = cyt_tools / "theme.sh"
    if not script.is_file():
        raise RuntimeError(
            f"{script} not found. Run `python3 apply-setup.py` first to clone cleanyourtv."
        )
    os.chmod(script, script.stat().st_mode | stat.S_IXUSR | stat.S_IXGRP | stat.S_IXOTH)
    env = os.environ.copy()
    env["TV_HOST"] = tv_host
    proc = subprocess.run(["bash", str(script), str(theme_dir.resolve())], env=env, check=False)
    return proc.returncode


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        description="Switch Matcher visual themes while preserving your personal dock & remote keys.",
        formatter_class=argparse.RawDescriptionHelpFormatter,
        epilog=(
            "Examples:\n"
            "  python3 switch-theme.py --list\n"
            "  python3 switch-theme.py aurora 192.168.1.50\n"
            "  python3 switch-theme.py aurora --tv-host 192.168.1.50\n"
            "  python3 switch-theme.py my-theme 192.168.1.50\n"
        ),
    )
    parser.add_argument(
        "theme_name",
        nargs="?",
        metavar="THEME_NAME",
        help="Theme folder name from cleanyourtv/themes/ or 'my-theme'",
    )
    parser.add_argument(
        "tv_host_pos",
        nargs="?",
        metavar="TV_HOST",
        help="TV IP address or IP:PORT (e.g. 192.168.1.50)",
    )
    parser.add_argument(
        "--tv-host",
        dest="tv_host_opt",
        help="TV IP address or IP:PORT (alternative to positional TV_HOST)",
    )
    parser.add_argument(
        "--list",
        action="store_true",
        help="List all available built-in themes",
    )
    return parser


def main(argv: list[str] | None = None) -> int:
    parser = build_parser()
    args = parser.parse_args(argv)

    root = Path(__file__).resolve().parent
    themes_dir = root / "cleanyourtv" / "themes"

    if args.list or not args.theme_name:
        print("Available themes (custom: my-theme):")
        names = list_themes(themes_dir)
        if names:
            for name in names:
                print(f"  {name}")
        else:
            print("  (Run `python3 apply-setup.py` first to clone cleanyourtv/themes/)")
        if not args.theme_name:
            return 0

    tv_host = args.tv_host_opt or args.tv_host_pos
    if not tv_host:
        raise RuntimeError(
            f"Please provide TV_HOST (e.g. python3 switch-theme.py {args.theme_name} 192.168.1.50)."
        )

    if args.theme_name == "my-theme":
        return push_theme(root, root / "my-theme", tv_host)

    source_dir = themes_dir / args.theme_name
    if not (source_dir / "config.json").is_file():
        raise RuntimeError(
            f"Theme '{args.theme_name}' does not exist in {themes_dir}. "
            "Run `python3 switch-theme.py --list` to see available themes."
        )

    staging_dir = root / ".active-theme"
    if staging_dir.exists():
        shutil.rmtree(staging_dir)
    shutil.copytree(source_dir, staging_dir)

    base_cfg = json.loads((root / "my-theme" / "config.json").read_text(encoding="utf-8-sig"))
    theme_cfg = json.loads((staging_dir / "config.json").read_text(encoding="utf-8-sig"))
    merged = merge_theme_config(base_cfg, theme_cfg)
    (staging_dir / "config.json").write_text(
        json.dumps(merged, indent=2, ensure_ascii=False) + "\n",
        encoding="utf-8",
    )

    return push_theme(root, staging_dir, tv_host)


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except RuntimeError as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        raise SystemExit(1)
