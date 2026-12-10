import importlib.util
import hashlib
import json
import tempfile
import unittest
import zipfile
from pathlib import Path
from verify_native_apk import validate as validate_native_apk
spec=importlib.util.spec_from_file_location('labswill_release',Path(__file__).with_name('release_manifest.py'))
module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)
update_spec=importlib.util.spec_from_file_location('labswill_update',Path(__file__).resolve().parents[1]/'update.py')
updater=importlib.util.module_from_spec(update_spec);update_spec.loader.exec_module(updater)

class ReleaseTests(unittest.TestCase):
    def test_release_requires_install_time_native_extraction(self):
        tree = 'A: android:extractNativeLibs(0x010104ea)=(type 0x12)0xffffffff'
        with tempfile.TemporaryDirectory() as directory:
            apk = Path(directory) / 'fixture.apk'
            for compression in [zipfile.ZIP_STORED, zipfile.ZIP_DEFLATED]:
                with zipfile.ZipFile(apk, 'w', compression=compression) as archive:
                    archive.writestr('lib/armeabi-v7a/libremapd.so', b'ELF fixture')
                if compression == zipfile.ZIP_STORED:
                    with self.assertRaises(ValueError): validate_native_apk(apk, tree)
                else:
                    validate_native_apk(apk, tree)
                    for bad_tree in ['', tree.replace('0xffffffff', '0x0')]:
                        with self.assertRaises(ValueError): validate_native_apk(apk, bad_tree)
            with zipfile.ZipFile(apk, 'w') as archive: archive.writestr('classes.dex', b'fixture')
            with self.assertRaises(ValueError): validate_native_apk(apk, tree)

    def test_versions_increase_from_the_previous_private_build(self):
        self.assertGreater(module.version_code('1.3.0'),10203)
        self.assertEqual(module.version_code('1.3.3'),10303)
        for value in ['1.3.0;echo x','1.3','1.300.0','-1.0.0','01.3.0']:
            with self.assertRaises(ValueError):module.version_code(value)
    def test_manifest_uses_the_exact_file_and_current_package(self):
        with tempfile.TemporaryDirectory() as directory:
            root=Path(directory)
            apk=root/'labswill-launcher-v1.3.0.apk';apk.write_bytes(b'fixture-launcher')
            old_root=module.ROOT
            config=json.loads((old_root/'release-config.json').read_text(encoding='utf-8'))
            (root/'release-config.json').write_text(json.dumps(config),encoding='utf-8')
            module.ROOT=root
            try:
                result=module.generate(apk,'1.3.0','Willyanlz/labswill-launcher',root)
                self.assertEqual(result['launcher']['packageName'],'com.willyanlz.matcher')
                self.assertEqual(result['launcher']['size'],apk.stat().st_size)
                self.assertTrue(result['launcher']['url'].startswith('https://github.com/Willyanlz/labswill-launcher/releases/download/v1.3.0/'))
                self.assertEqual(result['launcher']['sha256'], hashlib.sha256(apk.read_bytes()).hexdigest())
                updater.validate_manifest(result,'Willyanlz/labswill-launcher')
                for key,value in [('packageName','another.package'),('apk','../../outside.apk'),('sha256',''),('url','https://elsewhere.test/launcher.apk')]:
                    broken={**result,'launcher':{**result['launcher'],key:value}}
                    with self.assertRaises(ValueError):updater.validate_manifest(broken,'Willyanlz/labswill-launcher')
                with self.assertRaises(ValueError):module.generate(apk,'1.3.0','another/repository',root)
            finally:
                module.ROOT=old_root
if __name__=='__main__':unittest.main()
