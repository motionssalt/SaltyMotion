#!/usr/bin/env python3
"""Same-runner timing: baseline and head debug APKs alternate on one emulator.
usage: chunk3_ab.py BASE.apk HEAD.apk HEAD_SOURCE_DIR ROUNDS"""
import pathlib, re, statistics, subprocess, sys, time

base, head, src, rounds = sys.argv[1], sys.argv[2], pathlib.Path(sys.argv[3]), int(sys.argv[4])
PKG = "com.motionsalt.saltymotion"
STAGE = "/data/local/tmp/chunk3"
DEV = f"/data/data/{PKG}/files/chunk3"

def adb(*a, check=True):
    return subprocess.run(["adb", *a], check=check, capture_output=True, text=True).stdout

def run(apk):
    adb("uninstall", PKG, check=False)
    adb("install", "-g", apk)
    adb("shell", f"rm -rf {STAGE}; mkdir -p {STAGE}")
    xml = (src / "testdata/scenes/render/export_case.xml").read_text().replace("__DIR__", DEV)
    pathlib.Path("case.xml").write_text(xml)
    pathlib.Path("jobs.txt").write_text("export export_case.xml export\nbench export_case.xml export_case\n")
    adb("push", "case.xml", f"{STAGE}/export_case.xml")
    adb("push", "jobs.txt", f"{STAGE}/jobs.txt")
    for m in ("test-image.jpg", "test-audio.m4a"):
        adb("push", str(src / "testdata/media" / m), f"{STAGE}/{m}")
    adb("shell", "chmod", "-R", "a+rX", STAGE)
    adb("shell", f"run-as {PKG} mkdir -p files/chunk3")
    adb("shell", f"run-as {PKG} sh -c 'cp {STAGE}/* files/chunk3/'")
    adb("shell", "am", "start", "-W", "-n", f"{PKG}/app.absentmotion.MainActivity", "--es", "onboarding", "done", "--es", "chunk3", DEV)
    end = time.time() + 600
    text = ""
    while time.time() < end:
        text = adb("exec-out", "run-as", PKG, "cat", f"{DEV}/out/result.txt", check=False)
        if text.strip().endswith("done"):
            break
        time.sleep(5)
    e, b = re.search(r"export export ms=(\d+)", text), re.search(r"median_ms=([\d.]+) p90_ms=([\d.]+)", text)
    return (float(e[1]), float(b[1]), float(b[2])) if e and b and "FAILED" not in text else None

got = {"base": [], "head": []}
for n in range(rounds):
    order = [("base", base), ("head", head)]
    for name, apk in (order if n % 2 == 0 else order[::-1]):
        r = run(apk)
        print(f"AB round {n} {name}: {r}", flush=True)
        if r:
            got[name].append(r)
for name, rows in got.items():
    assert len(rows) >= rounds - 2, f"too few good runs for {name}"
    med = [statistics.median(c) for c in zip(*rows)]
    print(f"AB {name} n={len(rows)} export_ms={med[0]:.0f} frame_median_ms={med[1]:.2f} frame_p90_ms={med[2]:.2f}", flush=True)
