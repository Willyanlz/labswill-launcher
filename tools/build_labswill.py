"""Build the signed LabsWill Launcher without changing a connected TV.

Signing JSON and optional hometown are local inputs, never repository defaults.
The upstream clone and toolchain must already exist (see SKILL.md).
"""
import argparse
import hashlib
import importlib.util
import json
import os
from pathlib import Path
import shutil
import subprocess

from fetch_home_on_fire import fetch as fetch_home_on_fire
from release_manifest import version_code, generate

ROOT = Path(__file__).resolve().parents[1]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--signing', type=Path, required=True)
    parser.add_argument('--sdk', type=Path, required=True)
    parser.add_argument('--java', type=Path, required=True)
    parser.add_argument('--version', default=json.loads((ROOT/'release-config.json').read_text(encoding='utf-8'))['version'])
    parser.add_argument('--city')
    parser.add_argument('--latitude', type=float)
    parser.add_argument('--longitude', type=float)
    args = parser.parse_args()
    signing = json.loads(args.signing.read_text(encoding='utf-8'))
    if signing['applicationId'] != 'com.willyanlz.matcher':
        raise ValueError('Use the dedicated private launcher signing identity')
    if args.latitude is not None and not -90 <= args.latitude <= 90:
        raise ValueError('Invalid latitude')
    if args.longitude is not None and not -180 <= args.longitude <= 180:
        raise ValueError('Invalid longitude')
    spec = importlib.util.spec_from_file_location('matcher_setup', ROOT / 'apply-setup.py')
    setup = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(setup)
    setup.apply_launcher_patches(ROOT, ROOT / 'cleanyourtv', args.sdk)
    env = os.environ.copy()
    env.update(JAVA_HOME=str(args.java), ANDROID_HOME=str(args.sdk),
               RELEASE_KEYSTORE_PATH=signing['keystore'],
               RELEASE_KEYSTORE_PASSWORD=signing['storePassword'],
               RELEASE_KEY_ALIAS=signing['alias'], RELEASE_KEY_PASSWORD=signing['keyPassword'])
    launcher = ROOT / 'cleanyourtv/launcher'
    command = [str(launcher / ('gradlew.bat' if os.name == 'nt' else 'gradlew')),
               'testReleaseUnitTest', 'lintRelease', 'assembleRelease', '-PwillflixPrivate=true',
               '-PmatcherVersion=' + args.version, '-PmatcherVersionCode=' + str(version_code(args.version)), '--max-workers=2', '--no-daemon', '--no-watch-fs', '--console=plain']
    for name, value in [('weather_city', args.city), ('latitude', args.latitude), ('longitude', args.longitude)]:
        if value is not None:
            command.append('-Pprivate_' + name + '=' + str(value))
    subprocess.run(command, cwd=launcher, env=env, check=True)
    output = ROOT / 'dist' / ('labswill-launcher-v' + args.version + '.apk')
    output.parent.mkdir(exist_ok=True)
    shutil.copy2(launcher / 'app/build/outputs/apk/release/app-release.apk', output)
    output.with_suffix('.apk.sha256').write_text(hashlib.sha256(output.read_bytes()).hexdigest() + '  ' + output.name + '\n', encoding='ascii')
    if args.city is None and args.latitude is None and args.longitude is None:
        fetch_home_on_fire(output.parent)
        generate(output,args.version,'Willyanlz/labswill-launcher',output.parent,
                 output.parent/'home-on-fire.apk')
    print('LabsWill APK ready:', output)


if __name__ == '__main__':
    main()
