"""Create the OTA manifest from the exact signed APK being published."""
import argparse
import hashlib
import json
from pathlib import Path
import re

ROOT=Path(__file__).resolve().parents[1]

def version_code(version):
    if not re.fullmatch(r'(?:0|[1-9]\d?)\.(?:0|[1-9]\d?)\.(?:0|[1-9]\d?)',version):
        raise ValueError('Use MAJOR.MINOR.PATCH, each part between 0 and 99')
    major,minor,patch=map(int,version.split('.'))
    return major*10000+minor*100+patch

def generate(apk,version,repository,output,home_on_fire_apk):
    config=json.loads((ROOT/'release-config.json').read_text(encoding='utf-8'))
    if repository!=config['repository']:raise ValueError('Release repository differs from release-config.json')
    if not apk.is_file() or apk.stat().st_size>50*1024*1024:raise ValueError('Missing or oversized signed APK')
    expected=f'labswill-launcher-v{version}.apk'
    if apk.name!=expected:raise ValueError('APK filename does not match version')
    companion=config['homeOnFire']
    if not home_on_fire_apk.is_file() or home_on_fire_apk.stat().st_size>50*1024*1024:
        raise ValueError('Missing or oversized Home on Fire APK')
    if home_on_fire_apk.name!=companion['apk']:raise ValueError('Home on Fire APK filename does not match release config')
    digest=hashlib.sha256(apk.read_bytes()).hexdigest();tag='v'+version
    companion_digest=hashlib.sha256(home_on_fire_apk.read_bytes()).hexdigest()
    if companion_digest!=companion['sha256']:raise ValueError('Home on Fire APK differs from the pinned official release')
    value={'schema':1,'repo':repository,'tag':tag,'version':version,
           'notes':f'LabsWill Launcher {tag}: temas, Continuar assistindo e destaques do Willflix.',
           'launcher':{'packageName':config['applicationId'],'version':version,'versionCode':version_code(version),
                       'apk':expected,'url':f'https://github.com/{repository}/releases/download/{tag}/{expected}',
                       'sha256':digest,'size':apk.stat().st_size},
           'homeOnFire':{'packageName':companion['packageName'],'version':companion['version'],
                         'versionCode':companion['versionCode'],'apk':companion['apk'],
                         'url':f'https://github.com/{repository}/releases/download/{tag}/{companion["apk"]}',
                         'sha256':companion_digest,'size':home_on_fire_apk.stat().st_size,
                         'signerSha256':companion['signerSha256'],'license':companion['license'],
                         'sourceUrl':companion['sourceUrl'],'sourceArchive':companion['sourceArchive'],
                         'licenseFile':companion['licenseFile']},
           'addons':[]}
    output.mkdir(exist_ok=True,parents=True)
    (output/'manifest.json').write_text(json.dumps(value,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    sums=[f'{digest}  {expected}',f'{companion_digest}  {companion["apk"]}']
    for name in (companion['sourceArchive'],companion['licenseFile'],'home-on-fire-NOTICE.txt'):
        path=output/name
        if path.is_file():sums.append(f'{hashlib.sha256(path.read_bytes()).hexdigest()}  {name}')
    (output/'SHA256SUMS.txt').write_text('\n'.join(sums)+'\n',encoding='ascii')
    return value

if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('apk',type=Path);parser.add_argument('--version',required=True)
    parser.add_argument('--repository',default='Willyanlz/labswill-launcher')
    parser.add_argument('--home-on-fire-apk',type=Path,default=ROOT/'dist'/'home-on-fire.apk')
    parser.add_argument('--output',type=Path,default=ROOT/'dist');args=parser.parse_args()
    generate(args.apk,args.version,args.repository,args.output,args.home_on_fire_apk)
    print('OTA manifest and SHA256SUMS generated from the signed APK.')
