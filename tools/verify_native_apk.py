"""Check the *built APK*, so a release cannot silently disable shell daemons again."""
from pathlib import Path
import re
import subprocess
import zipfile


def validate(apk, manifest_tree):
    if not re.search(r'android:extractNativeLibs\([^)]*\)=\(type 0x12\)0xffffffff', manifest_tree):
        raise ValueError('APK must extract native executables at install time (extractNativeLibs=true)')
    with zipfile.ZipFile(apk) as archive:
        natives = [entry for entry in archive.infolist()
                   if entry.filename.startswith('lib/') and entry.filename.endswith('/libremapd.so')]
        if not natives:
            raise ValueError('Release APK is missing the remapd executable')
        for entry in natives:
            if entry.file_size == 0 or entry.compress_type != zipfile.ZIP_DEFLATED:
                raise ValueError('remapd must use legacy native packaging: ' + entry.filename)


def verify(apk, aapt):
    tree = subprocess.check_output([str(aapt), 'dump', 'xmltree', str(apk), 'AndroidManifest.xml'], text=True)
    validate(Path(apk), tree)
