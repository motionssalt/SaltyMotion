#!/usr/bin/env python3
"""Release APK audit. Usage: apk_audit.py --aapt2 PATH app.apk [...]

Fails if an APK carries sources, mapping or debug files, readable app class names,
source file names, debug symbols, a debuggable manifest or anything secret-looking.
Env vars named in AUDIT_SECRET_ENVS (space separated) are also searched for literally.
"""
import argparse
import io
import os
import re
import struct
import subprocess
import sys
import zipfile

APP_PREFIX = "Lcom/motionsalt/saltymotion/"
# Classes the Android system instantiates by name, so R8 has to keep their names.
READABLE_OK = {APP_PREFIX + "MainActivity;"}
BAD_ENTRY = re.compile(
    r"(\.(kt|java|class|pdb|map|kotlin_module|kotlin_metadata|kotlin_builtins)$)|(^|/)mapping(\.txt)?$|DebugProbesKt",
    re.I,
)
SECRET = re.compile(rb"github_pat_[A-Za-z0-9_]{20,}|gh[pousr]_[A-Za-z0-9]{30,}|-----BEGIN [A-Z ]*PRIVATE KEY-----")


def uleb(data, offset):
    result = shift = 0
    while True:
        byte = data[offset]
        offset += 1
        result |= (byte & 0x7F) << shift
        if byte < 0x80:
            return result, offset
        shift += 7


def dex_info(dex):
    """Return (all strings, descriptors of classes defined in this dex)."""
    string_count, string_off = struct.unpack_from("<II", dex, 0x38)
    type_count, type_off = struct.unpack_from("<II", dex, 0x40)
    class_count, class_off = struct.unpack_from("<II", dex, 0x60)
    strings = []
    for i in range(string_count):
        offset = struct.unpack_from("<I", dex, string_off + 4 * i)[0]
        _, start = uleb(dex, offset)
        strings.append(dex[start:dex.index(b"\0", start)].decode("utf-8", "replace"))
    types = [strings[struct.unpack_from("<I", dex, type_off + 4 * i)[0]] for i in range(type_count)]
    defined = [types[struct.unpack_from("<I", dex, class_off + 32 * i)[0]] for i in range(class_count)]
    return strings, defined


def audit(path, aapt2):
    problems = []
    secrets = [os.environ[n].encode() for n in os.environ.get("AUDIT_SECRET_ENVS", "").split() if os.environ.get(n)]
    with open(path, "rb") as handle:
        raw = handle.read()
    archive = zipfile.ZipFile(io.BytesIO(raw))
    dex_count = 0
    for name in archive.namelist():
        if BAD_ENTRY.search(name):
            problems.append(f"forbidden entry {name}")
        data = archive.read(name)
        if SECRET.search(data) or any(s in data for s in secrets):
            problems.append(f"secret-like content in {name}")
        if name.endswith(".dex"):
            dex_count += 1
            strings, defined = dex_info(data)
            readable = [c for c in defined if c.startswith(APP_PREFIX) and c not in READABLE_OK]
            if readable:
                problems.append(f"{len(readable)} app classes keep readable names, e.g. {readable[:3]}")
            sources = [s for s in strings if re.fullmatch(r"[\w$-]+\.(kt|java)", s)]
            if sources:
                problems.append(f"source file names in {name}: {sources[:3]}")
        if name.startswith("lib/") and name.split("/")[1] not in ("arm64-v8a", "armeabi-v7a"):
            problems.append(f"library for an ABI that is not shipped: {name}")
        if name.endswith(".so") and (b".debug_info" in data or b".symtab\0" in data):
            problems.append(f"native library not stripped: {name}")
    if dex_count == 0:
        problems.append("no dex file found")
    manifest = subprocess.run(
        [aapt2, "dump", "xmltree", "--file", "AndroidManifest.xml", path],
        check=True, capture_output=True, text=True,
    ).stdout
    for attribute in ("debuggable", "testOnly"):
        if re.search(rf":{attribute}\(0x[0-9a-f]+\)=(true|\(type 0x12\)0xffffffff)", manifest):
            problems.append(f"manifest has {attribute}=true")
    if not re.search(r":allowBackup\(0x[0-9a-f]+\)=(false|\(type 0x12\)0x0)", manifest):
        problems.append("manifest does not set allowBackup=false")
    return problems


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--aapt2", required=True)
    parser.add_argument("apks", nargs="+")
    args = parser.parse_args()
    failed = False
    for apk in args.apks:
        problems = audit(apk, args.aapt2)
        print(f"{os.path.basename(apk)}: {'FAIL' if problems else 'OK'} ({os.path.getsize(apk)} bytes)")
        for problem in problems:
            print("  " + problem)
        failed |= bool(problems)
    sys.exit(1 if failed else 0)


if __name__ == "__main__":
    main()
