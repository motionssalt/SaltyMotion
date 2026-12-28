#!/usr/bin/env python3
"""Run after smoke_upgrade.py. The new build has imported and saved "SmokeImport". Carry the app data over a
reinstall of the old build (emulator root) and open that project there. usage: smoke_downgrade.py OLD_APK"""
import sys, time
from smoke_upgrade import PKG, adb, crashes, drive, editor, launch

def main(old):
    adb('shell', 'am', 'force-stop', PKG)
    adb('root', t=30); time.sleep(5); adb('wait-for-device', t=60)
    tar = '/data/local/tmp/salty-data.tar'
    adb('shell', f'cd /data/data/{PKG} && tar cf {tar} --exclude=./lib --exclude=./cache --exclude=./code_cache .', t=180)
    assert 'Success' in adb('uninstall', PKG, t=120), 'uninstall failed'
    assert 'Success' in adb('install', old, t=240), 'install old failed'
    owner = adb('shell', 'stat', '-c', '%u:%g', f'/data/data/{PKG}').strip()
    adb('shell', f'cd /data/data/{PKG} && tar xf {tar} && chown -R {owner} . && restorecon -R .', t=180)
    adb('logcat', '-c'); launch()
    opened = lambda low: editor(low) and any('smokeimport' in k.replace(' ', '') for k in low)
    drive(lambda low: None if editor(low) else low.get('smokeimport'), opened, 'downgrade_open_project', 180)
    crashes()
    print('SMOKE DOWNGRADE OK: project saved by the new build opens in the old build')

if __name__ == '__main__':
    main(sys.argv[1])
