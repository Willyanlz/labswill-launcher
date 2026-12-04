"""Fetch the pinned official Home on Fire APK, source archive, and GPL license."""
import argparse
import hashlib
import json
from pathlib import Path
import re
import urllib.request
import zipfile

ROOT = Path(__file__).resolve().parents[1]
MAX_ARTIFACT_BYTES = 50 * 1024 * 1024


def download(url, destination, max_bytes, expected_sha256=None):
    request = urllib.request.Request(url, headers={"User-Agent": "LabsWill-Release"})
    temporary = destination.with_name(destination.name + ".tmp")
    digest = hashlib.sha256()
    total = 0
    try:
        with urllib.request.urlopen(request, timeout=120) as response, temporary.open("wb") as out:
            while True:
                chunk = response.read(65536)
                if not chunk:
                    break
                total += len(chunk)
                if total > max_bytes:
                    raise ValueError(f"{destination.name} exceeds the size limit")
                digest.update(chunk)
                out.write(chunk)
        actual = digest.hexdigest()
        if expected_sha256 and actual.lower() != expected_sha256.lower():
            raise ValueError(f"SHA-256 mismatch for {destination.name}")
        temporary.replace(destination)
        return actual
    finally:
        if temporary.exists():
            temporary.unlink()


def fetch(output):
    config = json.loads((ROOT / "release-config.json").read_text(encoding="utf-8"))
    companion = config["homeOnFire"]
    repo = companion["repository"]
    tag = companion["tag"]
    if not re.fullmatch(r"[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+", repo):
        raise ValueError("Invalid Home on Fire repository")
    if not re.fullmatch(r"v(?:0|[1-9]\d*)\.(?:0|[1-9]\d*)\.(?:0|[1-9]\d*)", tag):
        raise ValueError("Invalid Home on Fire release tag")
    if companion["version"] != tag[1:] or companion["packageName"] != "io.github.toolicious.homeonfire":
        raise ValueError("Unexpected Home on Fire release identity")
    if companion["apk"] != "home-on-fire.apk":
        raise ValueError("Unexpected Home on Fire APK filename")
    if not re.fullmatch(r"[A-Za-z0-9._-]+\.zip", companion["sourceArchive"]):
        raise ValueError("Invalid Home on Fire source archive filename")
    if not re.fullmatch(r"[A-Za-z0-9._-]+\.txt", companion["licenseFile"]):
        raise ValueError("Invalid Home on Fire license filename")
    if not re.fullmatch(r"[a-fA-F0-9]{64}", companion["sha256"]):
        raise ValueError("Missing pinned Home on Fire APK checksum")
    if not re.fullmatch(r"[a-fA-F0-9]{64}", companion["signerSha256"]):
        raise ValueError("Missing pinned Home on Fire signing certificate")
    if companion["license"] != "GPL-3.0-or-later":
        raise ValueError("Invalid Home on Fire license")
    if type(companion["versionCode"]) is not int or companion["versionCode"] <= 0:
        raise ValueError("Invalid Home on Fire versionCode")

    apk_url = f"https://github.com/{repo}/releases/download/{tag}/{companion['apk']}"
    source_url = f"https://github.com/{repo}/archive/refs/tags/{tag}.zip"
    license_url = f"https://raw.githubusercontent.com/{repo}/{tag}/LICENSE"
    if companion["sourceUrl"] != source_url or companion["licenseUrl"] != license_url:
        raise ValueError("Home on Fire source URLs do not match the pinned release")

    output.mkdir(parents=True, exist_ok=True)
    apk = output / companion["apk"]
    source = output / companion["sourceArchive"]
    license_file = output / companion["licenseFile"]
    download(apk_url, apk, MAX_ARTIFACT_BYTES, companion["sha256"])
    download(source_url, source, MAX_ARTIFACT_BYTES)
    download(license_url, license_file, 256 * 1024)

    if not zipfile.is_zipfile(source):
        raise ValueError("Home on Fire source archive is not a ZIP file")
    with zipfile.ZipFile(source) as archive:
        if not any(name.endswith("/LICENSE") for name in archive.namelist()):
            raise ValueError("Home on Fire source archive is missing its LICENSE")
    license_text = license_file.read_text(encoding="utf-8")
    if "GNU GENERAL PUBLIC LICENSE" not in license_text or "Version 3" not in license_text:
        raise ValueError("Unexpected Home on Fire license text")

    notice = output / "home-on-fire-NOTICE.txt"
    notice.write_text(
        "Home on Fire is distributed as a separate, unmodified application.\n"
        f"Version: {companion['version']} ({tag})\n"
        f"Package: {companion['packageName']}\n"
        f"License: {companion['license']}\n"
        f"Source archive: {companion['sourceArchive']}\n"
        f"Official project: https://github.com/{repo}/tree/{tag}\n"
        "The Home on Fire project is independent and is not affiliated with LabsWill.\n",
        encoding="utf-8",
    )
    return apk, source, license_file, notice


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output", type=Path, default=ROOT / "dist")
    args = parser.parse_args()
    files = fetch(args.output)
    print("Home on Fire release assets ready:", *(str(path) for path in files))
