#!/usr/bin/env python3
"""Exercise the published application through Android's real accessibility and touch paths."""
import argparse
import re
import subprocess
import time
import xml.etree.ElementTree as ET

PACKAGE = 'com.motionsalt.saltymotion'
BOUNDS = re.compile(r'\[(\d+),(\d+)\]\[(\d+),(\d+)\]')


def adb(*args, timeout=25):
    return subprocess.run(['adb', *args], check=True, capture_output=True, text=True, timeout=timeout).stdout


def center(bounds):
    match = BOUNDS.fullmatch(bounds)
    if match is None:
        return None
    x1, y1, x2, y2 = map(int, match.groups())
    if x2 <= x1 or y2 <= y1:
        return None
    return (x1 + x2) // 2, (y1 + y2) // 2


def locate(label, *, desc=False):
    deadline = time.monotonic() + 45
    while time.monotonic() < deadline:
        try:
            adb('shell', 'uiautomator', 'dump', '/data/local/tmp/sm-smoke.xml', timeout=10)
            xml = adb('exec-out', 'cat', '/data/local/tmp/sm-smoke.xml')
            tree = ET.fromstring(xml)
        except (subprocess.SubprocessError, ET.ParseError):
            time.sleep(.5)
            continue
        for node in tree.iter('node'):
            if node.get('package') != PACKAGE:
                continue
            if node.get('content-desc' if desc else 'text') == label:
                point = center(node.get('bounds', ''))
                if point is not None:
                    return point
        time.sleep(.5)
    seen = []
    try:
        xml = adb('exec-out', 'cat', '/data/local/tmp/sm-smoke.xml')
        for node in ET.fromstring(xml).iter('node'):
            if node.get('package') == PACKAGE:
                t = node.get('text') or ''
                cd = node.get('content-desc') or ''
                if t or cd:
                    seen.append(f'{t!r}/{cd!r}@{node.get("bounds")}')
    except Exception:
        pass
    raise RuntimeError(f'Did not find expected UI control: {label} (seen={seen[:20]})')


def tap(label, *, desc=False):
    x, y = locate(label, desc=desc)
    adb('shell', 'input', 'tap', str(x), str(y))


def run(apk):
    print('Device ABIs:', adb('shell', 'getprop', 'ro.product.cpu.abilist').strip(), flush=True)
    result = adb('install', apk, timeout=90)
    if 'Success' not in result:
        raise RuntimeError('APK installation did not report success')
    print('Signed APK installed', flush=True)
    adb('shell', 'am', 'start', '-W', '-n', f'{PACKAGE}/.MainActivity')
    tap('New project', desc=True)
    print('Tapped New project', flush=True)
    tap('CREATE PROJECT')
    locate('New Project 1')
    tap('Export', desc=True)
    print('Opened Export', flush=True)
    locate('Resolution')
    locate('Codec (Hardware Only)')
    print('Verified Export controls', flush=True)
    tap('Back', desc=True)
    print('Tapped Back from Export', flush=True)
    locate('Export', desc=True)
    tap('Exit to project list', desc=True)
    locate('New Project 1')
    tap('Settings', desc=True)
    locate('Advanced settings')
    locate('Playback and preview')
    tap('Back', desc=True)
    adb('shell', 'am', 'force-stop', PACKAGE)
    adb('shell', 'am', 'start', '-W', '-n', f'{PACKAGE}/.MainActivity')
    locate('New Project 1')
    print('Home → New → Editor → Export → Home → Settings; project survives process restart', flush=True)


if __name__ == '__main__':
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument('apk')
    try:
        run(cli.parse_args().apk)
    except subprocess.CalledProcessError as exc:
        if exc.cmd[:2] == ['adb', 'install']:
            # Package Manager status (e.g. INSTALL_FAILED_NO_MATCHING_ABIS), not a crash log.
            match = re.search(r'INSTALL_FAILED_[A-Z0-9_]+', (exc.stdout or '') + (exc.stderr or ''))
            raise SystemExit(match.group() if match else 'adb install failed') from None
        raise SystemExit(f'Android command failed (exit {exc.returncode})') from None
    except (subprocess.TimeoutExpired, RuntimeError) as exc:
        raise SystemExit(str(exc)) from None
