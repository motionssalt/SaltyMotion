#!/usr/bin/env python3
"""Counts raw Material3 use in screen code (everything outside the :design library). Fails above zero.

Allow-list: tools/ci/ui_allow.txt, one "path: reason" per line. A line without a reason is an error.
"""
import pathlib, re, sys

PATTERN = re.compile(r"androidx\.compose\.material3\b|androidx\.compose\.material\.(?!icons)")

def count(root):
    root = pathlib.Path(root)
    allow, bad = {}, []
    f = root / "tools/ci/ui_allow.txt"
    for line in (f.read_text().splitlines() if f.exists() else []):
        if not line.strip() or line.startswith("#"):
            continue
        path, _, reason = line.partition(":")
        if not reason.strip():
            bad.append(f"ui_allow.txt: no reason given for {path}")
        else:
            allow[path.strip()] = reason.strip()
    for src in sorted(root.glob("app/src/main/**/*.kt")):
        rel = src.relative_to(root).as_posix()
        if rel in allow:
            continue
        for i, line in enumerate(src.read_text().splitlines(), 1):
            if PATTERN.search(line):
                bad.append(f"{rel}:{i}: {line.strip()}")
    return bad

if __name__ == "__main__":
    found = count(sys.argv[1] if len(sys.argv) > 1 else ".")
    for f in found:
        print(f)
    print(f"raw Material3 uses in screen code: {len(found)}")
    sys.exit(1 if found else 0)
