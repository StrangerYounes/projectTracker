"""Tiny emulator driver: ui.py shot NAME | tap TEXT [n] | text STRING | key CODE | back | swipe x1 y1 x2 y2 | dump"""
# Env: SERIAL (default emulator-5580), SHOTS (screenshot folder, default current dir).
import os, re, subprocess, sys, time, xml.etree.ElementTree as ET

ADB = [os.path.expanduser("~/Android/Sdk/platform-tools/adb"), "-s", os.environ.get("SERIAL", "emulator-5580")]
S = os.environ.get("SHOTS", ".")

def adb(*args, **kw):
    return subprocess.run(ADB + list(args), capture_output=True, **kw)

def nodes():
    adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
    xml = adb("exec-out", "cat", "/sdcard/ui.xml").stdout.decode()
    root = ET.fromstring(xml)
    for n in root.iter("node"):
        yield n

def center(n):
    x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds")))
    return (x1 + x2) // 2, (y1 + y2) // 2

def focused_package():
    out = adb("shell", "dumpsys", "window").stdout.decode()
    m = re.search(r"mCurrentFocus=Window\{\S+ \S+ ([\w.]+)", out)
    return m.group(1) if m else ""

def main():
    cmd, *rest = sys.argv[1:]
    # Safety: never send input to any app other than the tracker (or system pickers it opened).
    if cmd in ("tap", "xy", "text", "key", "back", "swipe"):
        pkg = focused_package()
        if pkg not in ("com.unes.projecttracker", "com.google.android.documentsui", "com.android.documentsui"):
            print("REFUSED: focused app is", pkg or "unknown"); sys.exit(2)
    if cmd == "shot":
        time.sleep(0.8)
        with open(f"{S}/{rest[0]}.png", "wb") as f:
            f.write(adb("exec-out", "screencap", "-p").stdout)
    elif cmd == "tap":
        target, idx = rest[0], int(rest[1]) if len(rest) > 1 else 0
        matches = [n for n in nodes() if target in (n.get("text") or "") or target in (n.get("content-desc") or "")]
        if len(matches) <= idx:
            print("NOT FOUND:", target); sys.exit(1)
        x, y = center(matches[idx])
        adb("shell", "input", "tap", str(x), str(y))
        time.sleep(0.6)
    elif cmd == "xy":  # coordinates as seen in the 900x2000 screenshots
        adb("shell", "input", "tap", str(int(int(rest[0]) * 1.2)), str(int(int(rest[1]) * 1.2)))
        time.sleep(0.7)
    elif cmd == "text":
        adb("shell", "input", "text", rest[0].replace(" ", "%s"))
    elif cmd == "key":
        adb("shell", "input", "keyevent", rest[0])
    elif cmd == "back":
        adb("shell", "input", "keyevent", "4")
        time.sleep(0.5)
    elif cmd == "swipe":
        adb("shell", "input", "swipe", *rest, "300")
        time.sleep(0.6)
    elif cmd == "dump":
        for n in nodes():
            t = n.get("text") or n.get("content-desc")
            if t:
                print(repr(t), n.get("bounds"))

main()
