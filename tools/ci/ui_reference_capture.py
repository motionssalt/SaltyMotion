#!/usr/bin/env python3
"""Drive the reference AbsentMotion APK on an emulator and screenshot every screen/state we can reach.
Never raises: a step that cannot find its target is logged and skipped so partial results still ship."""
import os, re, subprocess, sys, time, xml.etree.ElementTree as ET
OUT = sys.argv[1]; PKG = sys.argv[2]
os.makedirs(OUT, exist_ok=True)
LOG = open(os.path.join(OUT, "capture.log"), "w")
def log(*a):
    s = " ".join(str(x) for x in a); print(s, flush=True); LOG.write(s + "\n"); LOG.flush()
def adb(*a, out=False):
    r = subprocess.run(["adb", *a], capture_output=True, timeout=120)
    return r.stdout if out else r.returncode
def dump():
    for _ in range(3):
        adb("shell", "uiautomator", "dump", "--compressed", "/sdcard/u.xml")
        x = adb("exec-out", "cat", "/sdcard/u.xml", out=True)
        try: return ET.fromstring(x)
        except Exception: time.sleep(1)
    return None
def nodes(root):
    for n in root.iter("node"):
        b = re.findall(r"\d+", n.get("bounds", ""))
        if len(b) == 4:
            x1, y1, x2, y2 = map(int, b)
            yield (n.get("text") or "", n.get("content-desc") or "", (x1+x2)//2, (y1+y2)//2, x2-x1, y2-y1)
def find(label, exact=False):
    r = dump()
    if r is None: return None
    best = None
    for t, d, cx, cy, w, h in nodes(r):
        for s in (t, d):
            if not s: continue
            ok = s.lower() == label.lower() if exact else label.lower() in s.lower()
            if ok and w > 0 and h > 0: best = best or (cx, cy)
    return best
def tap(label, exact=False, wait=1.2):
    p = find(label, exact)
    if not p: log("MISS tap:", label); return False
    adb("shell", "input", "tap", str(p[0]), str(p[1])); time.sleep(wait); log("tap:", label); return True
def tapxy(x, y, wait=1.0): adb("shell", "input", "tap", str(x), str(y)); time.sleep(wait)
def swipe(x1, y1, x2, y2, ms=300): adb("shell", "input", "swipe", *map(str, (x1, y1, x2, y2, ms))); time.sleep(0.8)
def longpress(label):
    p = find(label)
    if not p: log("MISS long:", label); return False
    swipe(p[0], p[1], p[0], p[1], 900); log("long:", label); return True
def back(): adb("shell", "input", "keyevent", "4"); time.sleep(1)
n = [0]
def shot(name):
    n[0] += 1; f = f"{n[0]:02d}_{name}.png"
    with open(os.path.join(OUT, f), "wb") as fh: fh.write(adb("exec-out", "screencap", "-p", out=True))
    r = dump()
    if r is not None:
        with open(os.path.join(OUT, f[:-4] + ".txt"), "w") as fh:
            for t, d, cx, cy, w, h in nodes(r): fh.write(f"{cx},{cy} {w}x{h} text={t!r} desc={d!r}\n")
    log("shot:", f)
def step(name, fn):
    try: fn()
    except Exception as e: log("ERROR in", name, repr(e))

adb("shell", "settings", "put", "global", "window_animation_scale", "0")
adb("shell", "settings", "put", "global", "transition_animation_scale", "0")
adb("shell", "settings", "put", "global", "animator_duration_scale", "0")
adb("shell", "pm", "grant", PKG, "android.permission.POST_NOTIFICATIONS")
adb("shell", "monkey", "-p", PKG, "-c", "android.intent.category.LAUNCHER", "1"); time.sleep(8)
shot("first_launch")
for i in range(14):   # get through onboarding / permission prompts
    if find("Your projects") or find("No projects yet"): break
    if not any(tap(l) for l in ("Skip", "Continue", "Next", "Get started", "Done", "Allow", "While using", "OK", "Start")): time.sleep(2)
    shot(f"onboarding_{i}")
def leave_tutorial():
    for _ in range(4):
        if find("Step ") or find("Leave the tutorial"):
            if not tap("Leave", exact=True): back(); tap("Leave", exact=True)
        else: return
leave_tutorial()
if not (find("Your projects") or find("No projects yet")): back(); leave_tutorial()
shot("home_empty")
def home():
    tap("Settings", exact=True); shot("settings_drawer"); back()
    tap("Advanced settings"); shot("settings_advanced")
    for g in ("Customization", "Editor", "Playback and preview", "Projects and media", "Backup", "Advanced"):
        if tap(g): shot("settings_" + g.lower().replace(" ", "_")); back()
    back()
    tap("Templates"); shot("home_templates"); tap("Projects"); 
    tap("Search"); shot("home_search"); back()
step("home", home)
def newproject():
    tap("New project"); shot("new_project_sheet")
    tap("Custom aspect ratio"); shot("new_project_custom_aspect")
    tap("CREATE PROJECT"); time.sleep(4); leave_tutorial()
step("newproject", newproject)
shot("editor_empty")
def editor_chrome():
    tap("Project settings"); shot("project_settings"); back()
    tap("Copy and paste"); shot("menu_copy_paste"); back()
    longpress("Play"); shot("menu_play_longpress"); back()
    tap("Preview mode"); shot("preview_mode_panel"); tap("Preview mode"); 
step("chrome", editor_chrome)
def add_layers():
    tapxy(1000, 2000)  # Add button region fallback
    tap("Add layer"); shot("add_popup_default")
    for tab in ("Shape", "Media", "Audio", "Template"):
        if tap(tab): shot("add_popup_" + tab.lower())
    tap("Shape"); time.sleep(1)
    r = dump()
    if r is not None:
        cands = [(cy, cx) for t, d, cx, cy, w, h in nodes(r) if cy > 1500 and 80 < w < 400 and not t and not d]
        if cands: cy, cx = sorted(cands)[0]; tapxy(cx, cy, 2)
    shot("editor_shape_layer_selected")
step("add", add_layers)
def tools():
    shot("layer_tools_page")
    tap("Layer menu"); shot("menu_layer"); back()
    for tool in ("Transform", "Fill & Color", "Frame & Shadow", "Opacity", "Effects", "Shape Options"):
        if tap(tool, wait=1.5):
            shot("panel_" + re.sub(r"\W+", "_", tool.lower()))
            if tool == "Transform":
                for tb in ("Rotate", "Size", "Skew", "Pivot"):
                    if tap(tb): shot("panel_transform_" + tb.lower())
            if tool == "Effects":
                if tap("Add Effect"): shot("effect_browser"); back()
            back()
step("tools", tools)
def export():
    back(); tap("Export"); shot("export_screen"); 
    tap("Video"); shot("export_video")
step("export", export)
log("done", n[0], "screenshots")
