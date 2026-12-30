#!/usr/bin/env python3
"""Upgrade smoke: old release -> new project; install the new APK over it; open that project; import an XML."""
import re, subprocess, sys, time, xml.etree.ElementTree as ET
PKG = 'com.motionsalt.saltymotion'
ACT = f'{PKG}/app.absentmotion.MainActivity'
DISMISS = ('skip', 'not now', 'continue', 'next', 'get started', 'done', 'maybe later', 'close', 'ok', 'got it', 'no thanks')
XML = ('<scene title="SmokeImport" width="1080" height="1920" fps="30" totalTime="1000">'
       '<shape id="1" startTime="0" endTime="1000" s=".rect" fillType="color">'
       '<transform><location value="540,960,0"/></transform><property name="size" type="vec2" value="300,300"/>'
       '<fillColor value="#FFFF0000"/></shape></scene>')
def adb(*a, t=90):
    return subprocess.run(['adb', *a], capture_output=True, text=True, timeout=t).stdout
def videos():
    q = adb('shell', 'content', 'query', '--uri', 'content://media/external/video/media', '--projection', '_id:_size')
    return set(re.findall(r'_id=(\d+), _size=[1-9]\d*', q))
def nodes():
    path = '/data/local/tmp/salty-upgrade-smoke.xml'
    try:
        adb('shell', 'rm', '-f', path, t=15)
        adb('shell', 'uiautomator', 'dump', path, t=60)
        root = ET.fromstring(adb('exec-out', 'cat', path, t=15))
    except subprocess.TimeoutExpired: return []
    except ET.ParseError: return []
    out = []
    for n in root.iter('node'):
        label = (n.get('text') or n.get('content-desc') or '').strip()
        b = list(map(int, re.findall(r'\d+', n.get('bounds', ''))))
        if label and len(b) == 4: out.append((label, (b[0] + b[2]) // 2, (b[1] + b[3]) // 2))
    return out
def shot(name):
    open(name, 'wb').write(subprocess.run(['adb', 'exec-out', 'screencap', '-p'], capture_output=True, timeout=30).stdout)
def tap(p): adb('shell', 'input', 'tap', str(p[0]), str(p[1]))
def drive(step, done, name, limit=600):
    end = time.time() + limit; seen = []
    while time.time() < end:
        time.sleep(3); ns = nodes(); seen = [l for l, _, _ in ns]
        low = {l.lower(): (x, y) for l, x, y in ns}
        print(name, seen[:14], flush=True)
        if done(low): shot(name + '.png'); print('OK:', name); return
        hit = low.get('wait') or low.get('later') or step(low) or next((low[k] for k in DISMISS if k in low), None)
        if hit: tap(hit)
    shot(name + '.png'); raise AssertionError(f'{name} failed; last screen: {seen[:30]}')
editor = lambda low: 'export & share' in low
def launch(): adb('shell', 'am', 'start', '-W', '-n', ACT)
def crashes():
    log = adb('logcat', '-d', '-b', 'crash'); open('crash.txt', 'w').write(log)
    assert PKG not in log, 'app crashed (crash.txt)'
def create_project(low):
    return low.get('create project') or low.get('create a project') or low.get('new project')

def imported_project(low):
    return any(re.sub(r'[^a-z0-9]', '', label) in ('smokeimport', 'smokeimportxml') for label in low)

def main(old, new):
    assert 'Success' in adb('install', old, t=240), 'install old failed'
    adb('logcat', '-c'); launch()
    drive(create_project, editor, 'old_new_project')
    time.sleep(5); adb('shell', 'input', 'keyevent', 'BACK'); time.sleep(4); adb('shell', 'am', 'force-stop', PKG)
    out = adb('install', '-r', new, t=240); assert 'Success' in out, 'upgrade install failed: ' + out
    launch()
    drive(lambda l: l.get('new project 1'), editor, 'upgraded_open_project')
    adb('shell', 'am', 'force-stop', PKG)
    launch()
    drive(lambda l: l.get('create a project') or l.get('new project') if 'new project 1' not in l else None,
          lambda l: 'new project 1' in l, 'home_after_upgrade', 120)
    adb('shell', f"echo '{XML}' > /sdcard/Download/SmokeImport.xml")
    adb('shell', 'am', 'broadcast', '-a', 'android.intent.action.MEDIA_SCANNER_SCAN_FILE', '-d', 'file:///sdcard/Download/SmokeImport.xml')
    time.sleep(8)
    q = adb('shell', 'content', 'query', '--uri', 'content://media/external/file', '--projection', '_id:_display_name')
    ids = re.findall(r'_id=(\d+), _display_name=SmokeImport\.xml', q); assert ids, 'xml not indexed'
    print(adb('shell', 'am', 'start', '-a', 'android.intent.action.VIEW', '-d', f'content://media/external/file/{ids[0]}',
              '-t', 'text/xml', '--grant-read-uri-permission', '-n', f'{PKG}/app.absentmotion.ImportActivity'))
    drive(lambda l: l.get('import') or l.get('add') or (None if editor(l) else l.get('smokeimport')),
          lambda l: editor(l) and imported_project(l), 'xml_import', 180)
    before = videos()
    began = time.time()
    drive(lambda l: l.get('allow') or l.get('export & share') or next((p for k, p in l.items() if k in ('export', 'export video', 'save video', 'start export') or k.startswith('export mp4')), None),
          lambda l: bool(videos() - before), 'export', 420)
    print(f'export finished within {time.time() - began:.0f} s')
    crashes()
    print('SMOKE UPGRADE OK: old new project -> upgrade -> open existing -> XML import -> export')
if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2])
