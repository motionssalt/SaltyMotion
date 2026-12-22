#!/usr/bin/env python3
"""Launch the signed APK, create a project, reach the editor, fail on any crash."""
import re, subprocess, sys, time, xml.etree.ElementTree as ET
PKG = 'com.motionsalt.saltymotion'
DISMISS = ('skip', 'not now', 'continue', 'next', 'get started', 'done', 'maybe later', 'close', 'ok', 'got it', 'no thanks')
def adb(*a, t=90):
    return subprocess.run(['adb', *a], capture_output=True, text=True, timeout=t).stdout
def nodes():
    try:
        adb('shell', 'uiautomator', 'dump', '/data/local/tmp/s.xml', t=60)   # slow emulators time out; retry next round
    except subprocess.TimeoutExpired: return []
    try: root = ET.fromstring(adb('exec-out', 'cat', '/data/local/tmp/s.xml'))
    except ET.ParseError: return []
    out = []
    for n in root.iter('node'):
        label = (n.get('text') or n.get('content-desc') or '').strip()
        b = list(map(int, re.findall(r'\d+', n.get('bounds', ''))))
        if label and len(b) == 4: out.append((label, (b[0] + b[2]) // 2, (b[1] + b[3]) // 2))
    return out
def shot(name):
    open(name, 'wb').write(subprocess.run(['adb', 'exec-out', 'screencap', '-p'], capture_output=True, timeout=30).stdout)
def main(apk):
    assert 'Success' in adb('install', apk, t=240), 'install failed'
    adb('logcat', '-c')
    adb('shell', 'am', 'start', '-W', '-n', f'{PKG}/app.absentmotion.MainActivity')
    seen, stage, end = [], 0, time.time() + 600
    while time.time() < end and stage < 2:
        time.sleep(3); ns = nodes(); seen = [l for l, _, _ in ns]
        low = {l.lower(): (x, y) for l, x, y in ns}
        hit = None
        if 'wait' in low: hit = low['wait']                       # system "not responding" dialog
        elif 'later' in low: hit = low['later']                   # tour offer
        elif stage == 1 and 'export & share' in low: stage = 2; break
        elif stage == 0 and 'create project' in low: hit = low['create project']; stage = 1
        elif stage == 0 and 'new project' in low: hit = low['new project']
        elif stage == 0: hit = next((low[k] for k in DISMISS if k in low), None)
        print('screen:', seen[:12], flush=True)
        if hit: adb('shell', 'input', 'tap', str(hit[0]), str(hit[1]))
    shot('smoke.png')
    log = adb('logcat', '-d', '-b', 'crash')
    open('crash.txt', 'w').write(log)
    assert PKG not in log, 'app crashed (crash.txt)'
    assert stage == 2, f'editor not reached; last screen: {seen[:30]}'
    print('SMOKE OK: launch -> new project -> editor')
main(sys.argv[1])
