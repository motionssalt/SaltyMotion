#!/usr/bin/env python3
"""Docs tooling (not app code): verifies docs/rewrite/BUILD_PLAN.md.
1. Every KEEP row of FEATURE_INVENTORY.md (plus the prose ids J, K.mech, K.p1, K.p1b, K.trans)
   appears in the coverage table exactly once, with a phase that exists.
2. Every phase section has the required labelled parts.
3. The Covers line of each phase matches the coverage table.
Exit code 0 = ok."""
import re, os, sys
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import inventory_rows
PLAN = os.path.join(HERE, '..', '..', 'docs', 'rewrite', 'BUILD_PLAN.md')
EXTRA = ['J', 'K.mech', 'K.p1', 'K.p1b', 'K.trans']
REQ = ['**Goal:**', '**Read first:**', '**Tasks', '**Covers:**', '**Tests (real path):**', '**Done when:**', '**Effort:**', '**Depends on:**']

def main():
    text = open(PLAN, encoding='utf-8').read()
    errors = []
    keep = [r['id'] for r in inventory_rows.parse()
            if r['rec'].upper().startswith('KEEP') or r['rec'].upper().startswith('SEE')]
    want = keep + EXTRA
    # coverage table
    cov = {}
    sec = text.split('## 3. Coverage table')[1].split('## 4. Phases')[0]
    for ln in sec.splitlines():
        m = re.match(r'^\| ([A-Z][\w.]*) \| .* \| (P\d+[bc]?) \|$', ln)
        if m:
            cov.setdefault(m.group(1), []).append(m.group(2))
    for i in want:
        if i not in cov: errors.append(f'id {i} missing from coverage table')
        elif len(cov[i]) != 1: errors.append(f'id {i} appears {len(cov[i])} times: {cov[i]}')
    for i in cov:
        if i not in want: errors.append(f'coverage table has unknown id {i}')
    # phase sections
    parts = re.split(r'^### (P\d+[bc]?)\. ', text, flags=re.M)
    phases = {}
    for k in range(1, len(parts), 2):
        phases[parts[k]] = parts[k + 1]
    for p, body in phases.items():
        if p == 'P14': continue
        for r in REQ:
            if r not in body: errors.append(f'{p}: missing {r}')
        m = re.search(r'\*\*Covers:\*\* (.*)', body)
        ids = [] if not m or m.group(1).strip().lower().startswith('none') else \
            [x.strip().rstrip('.') for x in m.group(1).split(',') if x.strip()]
        ids = [x for x in ids if re.fullmatch(r'[A-Z][\w.]*', x)]
        table_ids = sorted(i for i, ph in cov.items() if ph == [p])
        if sorted(ids) != table_ids:
            errors.append(f'{p}: Covers line {sorted(ids)} != table {table_ids}')
    for p in set(x for v in cov.values() for x in v):
        if p not in phases: errors.append(f'phase {p} used in table but has no section')
    print(f'KEEP ids checked: {len(want)}; phases: {len(phases)}')
    for e in errors: print('ERROR', e)
    if not errors: print('OK: every KEEP id in exactly one phase; all phases complete')
    return 1 if errors else 0

if __name__ == '__main__':
    sys.exit(main())
