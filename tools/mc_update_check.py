#!/usr/bin/env python3
"""
Checks what Fade needs to change to run a newer Minecraft Bedrock (Android).

Fade loads the native libraries of the Minecraft installed on the phone, but the Java half of the
game (com.mojang.minecraftpe.MainActivity, FMOD, Xbox/HTTP glue...) is a copy that lives in the
:minecraft module. When Mojang ships a new version, libminecraftpe.so may call Java classes or
methods that this copy does not have yet, and the game crashes on start. This script compares the
new APK with the copy and lists exactly what is missing.

Usage:
    python3 tools/mc_update_check.py --apk path/to/base.apk [--apk split.apk ...] [--out report.md]
    python3 tools/mc_update_check.py --apk-dir folder_with_the_apks/

Get the APKs from a phone with the new version installed:
    adb shell pm path com.mojang.minecraftpe        # lists base.apk and the split APKs
    adb pull <each path> apks/

Needs: Python 3.8+, a JDK (javap), the Android SDK build-tools (dexdump; aapt2 optional), found through
ANDROID_HOME, ANDROID_SDK_ROOT or sdk.dir in local.properties. Compile the :minecraft module first:
    gradle :minecraft:compileReleaseJavaWithJavac
"""
import argparse
import os
import re
import shutil
import subprocess
import sys
import tempfile
import zipfile
from collections import defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MC_MODULE = ROOT / "minecraft"
CLASSES_DIRS = [
    MC_MODULE / "build/intermediates/javac/release/compileReleaseJavaWithJavac/classes",
    MC_MODULE / "build/intermediates/javac/debug/compileDebugJavaWithJavac/classes",
]
HOOKS_CPP = ROOT / "app/src/main/cpp/pairipcore/src/HookManager.cpp"
GAME_LIB = "libminecraftpe.so"


# ---------------------------------------------------------------- SDK tools

def find_sdk():
    for var in ("ANDROID_HOME", "ANDROID_SDK_ROOT"):
        if os.environ.get(var):
            return Path(os.environ[var])
    props = ROOT / "local.properties"
    if props.exists():
        for line in props.read_text().splitlines():
            if line.startswith("sdk.dir="):
                return Path(line.split("=", 1)[1].replace("\\:", ":").replace("\\\\", "\\"))
    return None


def find_tool(sdk, name):
    if sdk:
        bt = sdk / "build-tools"
        if bt.is_dir():
            def ver_key(p):
                return [int(x) if x.isdigit() else 0 for x in re.split(r"[.\-]", p.name)]
            for d in sorted(bt.iterdir(), key=ver_key, reverse=True):
                for cand in (d / name, d / (name + ".bat"), d / (name + ".exe")):
                    if cand.exists():
                        return str(cand)
    return shutil.which(name)


# ---------------------------------------------------------------- dex parsing

def new_api():
    """class -> {"methods": {(name, type)}, "fields": {(name, type)}, "natives": {name}}"""
    return defaultdict(lambda: {"methods": set(), "fields": set(), "natives": set()})


def parse_dexdump(text, api, keep):
    cls = None
    section = None
    member = None      # (name, type) of the member being read
    for raw in text.splitlines():
        line = raw.strip()
        m = re.match(r"Class descriptor\s*:\s*'L(.+);'", line)
        if m:
            cls = m.group(1) if keep(m.group(1)) else None
            section = member = None
            continue
        if cls is None:
            continue
        if line.startswith(("Static fields", "Instance fields")):
            section = "fields"; continue
        if line.startswith(("Direct methods", "Virtual methods")):
            section = "methods"; continue
        if line.startswith("source_file_idx"):
            section = None; continue
        if section is None:
            continue
        m = re.match(r"name\s*:\s*'(.+)'", line)
        if m:
            member = [m.group(1), None]; continue
        m = re.match(r"type\s*:\s*'(.+)'", line)
        if m and member is not None:
            member[1] = m.group(1)
            api[cls][section].add(tuple(member))
            continue
        m = re.match(r"access\s*:\s*0x[0-9a-fA-F]+\s*\((.*)\)", line)
        if m and member is not None and section == "methods" and "NATIVE" in m.group(1):
            api[cls]["natives"].add(member[0])
    return api


def dexdump_files(dexdump, dex_files, keep):
    api = new_api()
    for dex in dex_files:
        out = subprocess.run([dexdump, str(dex)], capture_output=True, text=True, errors="replace")
        if out.returncode != 0:
            sys.exit(f"dexdump failed on {dex}:\n{out.stderr}")
        parse_dexdump(out.stdout, api, keep)
    return api


# ---------------------------------------------------------------- the two sides

def our_classes_dir():
    for d in CLASSES_DIRS:
        if d.is_dir() and any(d.rglob("*.class")):
            return d
    return None


def parse_javap(text, api):
    """Reads `javap -p -s` output into the same shape as parse_dexdump."""
    cls = None
    decl = None
    for raw in text.splitlines():
        m = re.match(r"^(?:[\w ]*? )?(?:class|interface|enum|@interface) ([\w.$]+)", raw)
        if m and raw.rstrip().endswith("{"):
            cls = m.group(1).replace(".", "/")
            api[cls]          # register classes without members too
            decl = None
            continue
        if cls is None:
            continue
        line = raw.strip()
        if line.startswith("descriptor:") and decl is not None:
            desc = line.split(":", 1)[1].strip()
            if "(" in decl:
                head = decl.split("(", 1)[0].split()
                name = head[-1] if head else ""
                if name.replace("/", ".") == cls.replace("/", "."):
                    name = "<init>"
                api[cls]["methods"].add((name, desc))
                if "native" in head[:-1]:
                    api[cls]["natives"].add(name)
            elif decl == "static {}":
                api[cls]["methods"].add(("<clinit>", desc))
            else:
                api[cls]["fields"].add((decl.split()[-1], desc))
            decl = None
            continue
        if raw.startswith("  ") and not raw.startswith("    ") and line.endswith(";"):
            decl = line[:-1].strip()
    return api


def our_api(javap):
    classes = our_classes_dir()
    if classes is None:
        sys.exit("The :minecraft module is not compiled yet. Run:\n"
                 "  gradle :minecraft:compileReleaseJavaWithJavac\nand try again.")
    files = sorted(str(p) for p in classes.rglob("*.class"))
    api = new_api()
    for i in range(0, len(files), 150):
        res = subprocess.run([javap, "-p", "-s"] + files[i:i + 150], capture_output=True, text=True, errors="replace")
        if res.returncode != 0:
            sys.exit(f"javap failed:\n{res.stderr}")
        parse_javap(res.stdout, api)
    packages = {Path(p).parent.relative_to(classes).as_posix() for p in files}
    # Compare everything under the top-level packages the module covers (e.g. com/mojang/minecraftpe).
    prefixes = sorted({"/".join(p.split("/")[:3]) for p in packages if p})

    def keep(name):
        return any(name == p or name.startswith(p + "/") for p in prefixes)

    return api, keep, prefixes


# Compiler-generated names differ between javac (Fade) and D8/R8 (the APK): ignore them.
SYNTHETIC_CLASS = re.compile(r"\$\$ExternalSynthetic|\$\$Lambda|-\$\$|\$\d+$")
SYNTHETIC_MEMBER = re.compile(r"^(lambda\$|access\$|-\$\$|\$r8\$|\$values$|\$jacoco)")


def strip_synthetic(api):
    for c in [c for c in api if SYNTHETIC_CLASS.search(c)]:
        del api[c]
    for v in api.values():
        # "-IA" parameters are D8's synthetic access constructors.
        v["methods"] = {m for m in v["methods"] if not SYNTHETIC_MEMBER.match(m[0]) and "-IA;" not in m[1]}
        v["fields"] = {f for f in v["fields"] if not SYNTHETIC_MEMBER.match(f[0]) and not f[0].startswith("this$")}
    return api


def apk_api(apks, dexdump, tmp, keep):
    dexes = []
    for i, apk in enumerate(apks):
        with zipfile.ZipFile(apk) as z:
            for n in z.namelist():
                if re.fullmatch(r"classes\d*\.dex", n):
                    target = tmp / f"apk{i}_{n}"
                    target.write_bytes(z.read(n))
                    dexes.append(target)
    if not dexes:
        sys.exit("No classes.dex found in the given APKs (pass base.apk).")
    return dexdump_files(dexdump, dexes, keep)


def apk_info(apks, aapt2):
    info = {"version": None, "games_activity": None, "game_lib": None}
    for apk in apks:
        with zipfile.ZipFile(apk) as z:
            names = z.namelist()
            for n in names:
                if n.endswith("androidx.games_games-activity.version"):
                    info["games_activity"] = z.read(n).decode(errors="replace").strip()
            if info["game_lib"] is None:
                for abi in ("arm64-v8a", "armeabi-v7a"):
                    n = f"lib/{abi}/{GAME_LIB}"
                    if n in names:
                        info["game_lib"] = (apk, n)
                        break
        if aapt2 and info["version"] is None:
            res = subprocess.run([aapt2, "dump", "badging", str(apk)], capture_output=True, text=True, errors="replace")
            name = re.search(r"versionName='([^']+)'", res.stdout)
            code = re.search(r"versionCode='(\d+)'", res.stdout)
            if name:
                info["version"] = name.group(1) + (f" ({code.group(1)})" if code else "")
    return info


def our_games_activity():
    gradle = (MC_MODULE / "build.gradle.kts").read_text()
    m = re.search(r'androidx\.games:games-activity:([^"]+)"', gradle)
    return m.group(1) if m else None


# ---------------------------------------------------------------- native signatures

def scan_signatures(apk_and_entry):
    if not HOOKS_CPP.exists() or apk_and_entry is None:
        return []
    src = HOOKS_CPP.read_text()
    patterns = re.findall(r'"((?:[0-9A-Fa-f]{2}|\?{1,2})(?: (?:[0-9A-Fa-f]{2}|\?{1,2}))+)"', src)
    symbols = sorted(set(re.findall(r'"(_Z[0-9A-Za-z_]+)"', src)))
    apk, entry = apk_and_entry
    with zipfile.ZipFile(apk) as z:
        data = z.read(entry)
    results = []
    for p in patterns:
        rx = b"".join(b"." if t.startswith("?") else re.escape(bytes([int(t, 16)])) for t in p.split())
        results.append(("pattern", p, len(re.findall(rx, data, re.DOTALL))))
    for s in symbols:
        results.append(("symbol", s, data.count(s.encode() + b"\x00")))
    return results


# ---------------------------------------------------------------- report

def dotted(c):
    return c.replace("/", ".")


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--apk", action="append", default=[], help="Minecraft APK (base.apk; repeat for splits)")
    ap.add_argument("--apk-dir", help="folder with base.apk and the split APKs")
    ap.add_argument("--out", help="also write the report to this file")
    args = ap.parse_args()

    apks = [Path(a) for a in args.apk]
    if args.apk_dir:
        apks += sorted(Path(args.apk_dir).glob("*.apk"))
    apks = [a for a in apks if a.exists()]
    if not apks:
        ap.error("pass at least one existing APK with --apk or --apk-dir")

    sdk = find_sdk()
    dexdump, aapt2 = find_tool(sdk, "dexdump"), find_tool(sdk, "aapt2")
    javap = shutil.which("javap") or (os.environ.get("JAVA_HOME") and str(Path(os.environ["JAVA_HOME"]) / "bin" / "javap"))
    if not dexdump:
        sys.exit("dexdump not found. Install the Android SDK build-tools and set ANDROID_HOME.")
    if not javap or not Path(javap).exists():
        sys.exit("javap not found. Install a JDK (17 or newer).")

    lines = []
    say = lines.append
    with tempfile.TemporaryDirectory() as t:
        tmp = Path(t)
        ours, keep, prefixes = our_api(javap)
        theirs = apk_api(apks, dexdump, tmp, keep)
        strip_synthetic(ours)
        strip_synthetic(theirs)
        info = apk_info(apks, aapt2)

        say("# Minecraft update check\n")
        say(f"- Minecraft APK version: **{info['version'] or 'unknown'}**")
        ga_new, ga_ours = info["games_activity"], our_games_activity()
        if not ga_new:
            ga_note, ga_ok = "not found in the APK (check by hand)", True
        elif ga_ours and ga_new.startswith(ga_ours):
            ga_note, ga_ok = "OK", True
        else:
            ga_note, ga_ok = "**UPDATE** minecraft/build.gradle.kts", False
        say(f"- games-activity: APK `{ga_new}` · Fade `{ga_ours}` → {ga_note}")
        say(f"- Packages compared: {', '.join(dotted(p) for p in prefixes)}\n")

        missing_classes = sorted(set(theirs) - set(ours))
        shared = sorted(set(theirs) & set(ours))
        # Empty container interfaces (only nested types inside) are dropped by D8: not a real removal.
        gone_classes = sorted(c for c in set(ours) - set(theirs) if ours[c]["methods"] or ours[c]["fields"])

        say(f"## Classes the new version has and Fade does not ({len(missing_classes)})")
        say("Add them to minecraft/src/main/java (decompile the APK with jadx and copy them).\n")
        for c in missing_classes:
            say(f"- `{dotted(c)}`")
        say("")

        say("## Methods and fields missing in classes Fade already has")
        say("Most important: native methods and anything in MainActivity (the game calls them through JNI).\n")
        total = 0
        for c in sorted(shared, key=lambda c: (not c.endswith("minecraftpe/MainActivity"), c)):
            mm = sorted(theirs[c]["methods"] - ours[c]["methods"])
            ff = sorted(theirs[c]["fields"] - ours[c]["fields"])
            if not mm and not ff:
                continue
            say(f"### `{dotted(c)}`")
            for name, typ in mm:
                say(f"- method `{name}{typ}`" + (" **(native)**" if name in theirs[c]["natives"] else ""))
            for name, typ in ff:
                say(f"- field `{name}: {typ}`")
            total += len(mm) + len(ff)
            say("")
        if total == 0:
            say("None.\n")

        say(f"## Classes Fade has that the new version removed ({len(gone_classes)})")
        say("Usually harmless; delete them if they no longer compile or are unused.\n")
        for c in gone_classes:
            say(f"- `{dotted(c)}`")
        say("")

        say("## Native signatures (app/src/main/cpp/pairipcore/src/HookManager.cpp)")
        say("These hooks are currently inactive (pl_hook is a stub and ExecuteProgram never runs them), so")
        say("they do not block the update. A byte pattern must match exactly once to be usable.\n")
        sigs = scan_signatures(info["game_lib"])
        if not sigs:
            say(f"{GAME_LIB} not found in the APKs (pass the split APK that contains lib/arm64-v8a).")
        for kind, s, hits in sigs:
            state = "OK" if hits == 1 else ("not found" if hits == 0 else f"{hits} matches (ambiguous)")
            say(f"- {kind} `{s}` → {state}")
        say("")

        issues = len(missing_classes) + total + (0 if ga_ok else 1)
        say("## Verdict")
        say("Nothing to change on the Java side: try launching the new version." if issues == 0
            else f"{issues} item(s) to update before the new version can start inside Fade.")

    report = "\n".join(lines)
    print(report)
    if args.out:
        Path(args.out).write_text(report + "\n")


if __name__ == "__main__":
    main()
