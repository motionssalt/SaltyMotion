#!/usr/bin/env python3
"""Docs tooling for the Salty Motion rewrite mapping (not app code).
Parses docs/rewrite/FEATURE_INVENTORY.md and yields every table row with a stable id:
  - rows whose first cell is like A1, C3 keep that id,
  - other rows get "<SECTION>.<n>" where n is the 1-based row number inside that section.
Rec is taken from the column headed 'Rec'. Section O (Salty additions) has no Rec column and is all KEEP.
Usage: inventory_rows.py [--keep] [--json]
"""
import re, sys, json, os
HERE = os.path.dirname(os.path.abspath(__file__))
PATH = os.path.join(HERE, '..', '..', 'docs', 'rewrite', 'FEATURE_INVENTORY.md')

def parse(path=PATH):
    rows, sec, hdr, n = [], None, None, 0
    for ln in open(path, encoding='utf-8'):
        m = re.match(r'^## ([A-Z])\. ', ln)
        if m:
            sec, hdr, n = m.group(1), None, 0
            continue
        if sec is None or not ln.startswith('|'):
            continue
        cells = [c.strip() for c in ln.strip().strip('|').split('|')]
        if all(re.fullmatch(r':?-{2,}:?', c) for c in cells):
            continue
        if hdr is None:
            hdr = cells
            continue
        n += 1
        rid = cells[0] if re.fullmatch(r'[A-Z]\d+', cells[0]) else f'{sec}.{n}'
        name = cells[1] if re.fullmatch(r'[A-Z]\d+', cells[0]) and len(cells) > 1 else cells[0]
        rec = None
        for i, h in enumerate(hdr):
            if h.lower().startswith('rec') and i < len(cells):
                rec = cells[i]
        if sec == 'O':
            rec = 'KEEP'
        rows.append({'id': rid, 'section': sec, 'name': name, 'rec': rec or ''})
    return rows

if __name__ == '__main__':
    rows = parse()
    if '--keep' in sys.argv:
        rows = [r for r in rows if r['rec'].upper().startswith('KEEP') or 'KEEP' in r['rec'].upper().split('/')[0]]
    if '--json' in sys.argv:
        print(json.dumps(rows, indent=1))
    else:
        for r in rows:
            print(r['id'], '|', r['name'][:100], '|', r['rec'][:60])
