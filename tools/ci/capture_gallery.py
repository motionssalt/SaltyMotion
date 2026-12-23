#!/usr/bin/env python3
"""Emulator capture of the reachable screens at two sizes, light and dark -> out/<screen>/<size-theme>/ + out/index.html."""
import html, json, re, subprocess, sys, time, pathlib, xml.etree.ElementTree as ET
PKG = 'com.motionsalt.saltymotion'
def adb(*a, t=120): return subprocess.run(['adb', *a], capture_output=True, text=True, timeout=t).stdout
def dump():
    try: adb('shell', 'uiautomator', 'dump', '/data/local/tmp/c.xml', t=60)
    except subprocess.TimeoutExpired: return []
    try: root = ET.fromstring(adb('exec-out', 'cat', '/data/local/tmp/c.xml'))
    except ET.ParseError: return []
    return [{'order': i, 'type': n.get('class'), 'text': n.get('text'), 'desc': n.get('content-desc'), 'clickable': n.get('clickable') == 'true',
             'scrollable': n.get('scrollable') == 'true', 'enabled': n.get('enabled') == 'true',
             'bounds_px': list(map(int, re.findall(r'\d+', n.get('bounds', ''))))} for i, n in enumerate(root.iter('node'))]
def tap(*labels):
    for _ in range(8):
        ns = dump()
        for want in ('wait', 'later') + tuple(x.lower() for x in labels):
            for n in ns:
                if (n['text'] or n['desc'] or '').strip().lower() == want:
                    b = n['bounds_px']; adb('shell', 'input', 'tap', str((b[0]+b[2])//2), str((b[1]+b[3])//2)); time.sleep(3)
                    if want not in ('wait', 'later') or want in [x.lower() for x in labels]: return True
        time.sleep(2)
    return False
out = pathlib.Path('out'); shots = []; missed = []
def capture(screen, variant):
    d = out/screen/variant; d.mkdir(parents=True, exist_ok=True)
    (d/'screen.png').write_bytes(subprocess.run(['adb', 'exec-out', 'screencap', '-p'], capture_output=True, timeout=40).stdout)
    nodes = dump(); (d/'tree.json').write_text(json.dumps(nodes, indent=1)); shots.append((screen, variant, nodes))
def start():
    adb('shell', 'am', 'start', '-W', '-n', f'{PKG}/app.absentmotion.MainActivity'); time.sleep(8)
assert 'Success' in adb('install', sys.argv[1], t=300)
for size, wm, w, h in [('360x800', '1080x2400', 1080, 2400), ('411x891', '1233x2673', 1233, 2673)]:
    for theme in ('light', 'dark'):
        v = f'{size}-{theme}'
        adb('shell', 'wm', 'size', wm); adb('shell', 'wm', 'density', '480'); adb('shell', 'cmd', 'uimode', 'night', 'yes' if theme == 'dark' else 'no')
        adb('shell', 'pm', 'clear', PKG); start(); capture('first_run', v)
        for _ in range(8):
            if any((n['desc'] or n['text'] or '').lower() == 'new project' for n in dump()): break
            labels = {(n['text'] or n['desc'] or '').strip().lower() for n in dump()}
            if 'system default' in labels and 'continue' in labels:
                tap('system default')  # Explicitly follow emulator night mode, including on dark-by-default builds.
                tap('continue')
            else:
                tap('later', 'skip', 'not now', 'english', 'continue', 'next', 'get started', 'done', 'maybe later', 'close', 'ok', 'got it', 'no thanks')
        capture('home', v)
        if tap('Settings'): capture('settings', v); adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
        else: missed.append(f'settings/{v}')
        if tap('New project', 'Create a project'):
            capture('new_project', v)
            if tap('Create project'):
                time.sleep(6); capture('editor', v)
                if tap('Add layer'): capture('add_popup', v); adb('shell', 'input', 'keyevent', '4'); time.sleep(2)
                else: missed.append(f'add_popup/{v}')
                if tap('Export & Share'): capture('export', v)
                else: missed.append(f'export/{v}')
            else: missed.append(f'editor/{v}')
        else: missed.append(f'new_project/{v}')
page = ['<!doctype html><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Salty Motion baseline gallery</title>',
        '<style>body{font-family:sans-serif;margin:12px}figure{position:relative;margin:0 0 24px;max-width:360px}img{width:100%}i{position:absolute;border:1px solid red;display:none}body.b i{display:block}</style>',
        '<button onclick="document.body.classList.toggle(\'b\')">Show or hide boxes</button>']
for screen, v, nodes in shots:
    size = v.split('-')[0]; W, H = (1080, 2400) if size == '360x800' else (1233, 2673)
    page.append(f'<h3>{html.escape(screen)} {v}</h3><figure><img loading="lazy" src="{screen}/{v}/screen.png">')
    for n in nodes:
        b = n['bounds_px']
        if len(b) == 4 and (n['text'] or n['desc'] or n['clickable']):
            page.append(f'<i style="left:{b[0]/W:.2%};top:{b[1]/H:.2%};width:{(b[2]-b[0])/W:.2%};height:{(b[3]-b[1])/H:.2%}"></i>')
    page.append('</figure>')
(out/'index.html').write_text('\n'.join(page))
(out/'summary.txt').write_text(f'captured {len(shots)} states; screens {len({s for s,_,_ in shots})}; missed: {", ".join(missed) or "none"}\n')
