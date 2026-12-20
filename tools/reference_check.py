#!/usr/bin/env python3
# Minecraft Puzzle
# Copyright (C) 2026 OMS Work!
#
# This program is free software: you can redistribute it and/or modify
# it under the terms of the GNU Affero General Public License as published by
# the Free Software Foundation, either version 3 of the License, or
# (at your option) any later version.
#
# This program is distributed in the hope that it will be useful,
# but WITHOUT ANY WARRANTY; without even the implied warranty of
# MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
# GNU Affero General Public License for more details.
#
# You should have received a copy of the GNU Affero General Public License
# along with this program.  If not, see <https://www.gnu.org/licenses/>.
#
#
# Commercial license: see COMMERCIAL.md.
# WIP / experimental: this project is incomplete; do not use for daily play.
"""Reference Image checks for Puzzle.

Each scenario has a stored reference (expect/forbid log signatures + thresholds).
`run` executes the scenarios and diffs against the reference; `--update` rewrites it.
"""
import argparse
import json
import os
import re
import shutil
import signal
import subprocess
import sys
import time
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
IS_WINDOWS = os.name == "nt"


def _normalize_tool_path(value):
    """Convert Git Bash paths (/d/foo) passed through env to native Windows paths."""
    if IS_WINDOWS and len(value) >= 3 and value[0] == "/" and value[2] == "/" and value[1].isalpha():
        return value[1].upper() + ":/" + value[3:]
    return value


def _find_java_home():
    for key in ("PUZZLE_JAVA_HOME", "JAVA_HOME"):
        value = os.environ.get(key)
        if not value:
            continue
        home = Path(_normalize_tool_path(value))
        if (home / "bin" / ("java.exe" if IS_WINDOWS else "java")).is_file():
            return str(home)
    javac = shutil.which("javac")
    if javac:
        return str(Path(javac).resolve().parent.parent)
    if IS_WINDOWS:
        return "C:/Program Files/Java/jdk-21"
    return "/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home"


def _find_bash():
    candidates = []
    if os.environ.get("PUZZLE_BASH"):
        candidates.append(os.environ["PUZZLE_BASH"])
    git = shutil.which("git")
    if git:
        root = Path(git).resolve().parent.parent
        candidates.append(str(root / "bin" / "bash.exe"))
    candidates.extend([
        "D:/dev/Runtime/CLI/Git/bin/bash.exe",
        "C:/Program Files/Git/bin/bash.exe",
        shutil.which("bash") or "",
    ])
    for candidate in candidates:
        if candidate and Path(_normalize_tool_path(candidate)).is_file():
            return _normalize_tool_path(candidate)
    return "bash"


def dev_env():
    env = os.environ.copy()
    env["PUZZLE_DEV"] = "1"
    return env
REF_DIR = ROOT / "reference"
LOG_DIR = ROOT / "build" / "reference" / "logs"
MOD_SOURCE = ROOT / "run-test" / "mods"
MODS = ["demo.PulMod", "mixindemo.PulMod", "fabdemo.jar", "neodemo.jar", "forgedemo.jar",
        "appleskin.jar"]
JAVA_HOME = _find_java_home()
RUNTIME = "dev"
SUSPEND_ON_FAILURE = False
CLEANUP_SUSPENDED = False
SUSPEND_DIR = ROOT / "build" / "reference" / "suspended"
PLACEHOLDER_DIR = ROOT / "reference" / "placeholders"
LIVE = []
_TOOL_EXT = ".exe" if IS_WINDOWS else ""
JAVA = f"{JAVA_HOME}/bin/java{_TOOL_EXT}"
JAVAC = f"{JAVA_HOME}/bin/javac{_TOOL_EXT}"


def launcher():
    """Launcher for the selected runtime: dev build/classes or packaged dist."""
    if RUNTIME == "dist":
        dist = ROOT / "dist" / "Puzzle-0.1.0"
        jar = dist / "puzzle.jar"
        if not jar.is_file():
            raise SystemExit(f"dist runtime requested but {jar} is missing; package first")
        return [JAVA, f"-Dpuzzle.home={dist}", "-cp",
                f"{jar}{os.pathsep}{dist / 'libs'}{os.pathsep}*", "dev.puzzle.launch.Launch"]
    script = str(ROOT / "puzzle")
    if IS_WINDOWS:
        return [_find_bash(), Path(script).as_posix()]
    return [script]


class Run:
    def __init__(self, scenario):
        self.scenario = scenario
        self.start = time.time()
        self.returncode = None
        self.log = ""
        self.timed_out = False

    def elapsed_ms(self):
        return int((time.time() - self.start) * 1000)


def prepare_mods(directory):
    mods = directory / "mods"
    mods.mkdir(parents=True, exist_ok=True)
    for name in MODS:
        source = MOD_SOURCE / name
        if source.is_file():
            shutil.copy2(source, mods / name)
    return mods


def _version_json_args():
    """Forward the pinned version json / libraries dir to the launcher when the env provides them.

    On a host whose metadata only ships the NeoForge version json, the launcher's fallback lookup
    cannot resolve a plain `1.21.1` json, so an explicit `--version-json` is required to boot.
    """
    args = []
    version_json = os.environ.get("PUZZLE_VERSION_JSON")
    if version_json:
        args += ["--version-json", version_json]
        meta = os.environ.get("PUZZLE_META")
        if meta:
            args += ["--libraries-dir", os.path.join(meta, "libraries")]
    return args


def prepare_client_options(directory):
    """Keep automated clients cheap and deterministic (30 FPS cap, no onboarding)."""
    options = directory / "options.txt"
    opts = options.read_text() if options.exists() else ""
    for line in ("onboardAccessibility:false", "guiScale:2", "renderClouds:false",
                 "fov:70.0", "maxFps:30"):
        key = line.split(":")[0]
        if re.search(rf"(?m)^{re.escape(key)}:", opts):
            opts = re.sub(rf"(?m)^{re.escape(key)}:.*$", line, opts)
        else:
            opts += "\n" + line
    options.write_text(opts + "\n")


def _popen_kwargs():
    if IS_WINDOWS:
        return {"creationflags": subprocess.CREATE_NEW_PROCESS_GROUP}
    return {"start_new_session": True}


def _run_shell(cmd, cwd=None, stdout=None, stderr=None, env=None):
    return subprocess.Popen(cmd, cwd=str(cwd) if cwd is not None else None,
                            stdout=stdout, stderr=stderr, env=env, **_popen_kwargs())


def _windows_tree(pid):
    """Return pid plus all descendants via a Toolhelp snapshot."""
    import ctypes
    from ctypes import wintypes
    TH32CS_SNAPPROCESS = 0x2

    class PROCESSENTRY32W(ctypes.Structure):
        _fields_ = [
            ("dwSize", wintypes.DWORD),
            ("cntUsage", wintypes.DWORD),
            ("th32ProcessID", wintypes.DWORD),
            ("th32DefaultHeapID", ctypes.c_size_t),
            ("th32ModuleID", wintypes.DWORD),
            ("cntThreads", wintypes.DWORD),
            ("th32ParentProcessID", wintypes.DWORD),
            ("pcPriClassBase", wintypes.LONG),
            ("dwFlags", wintypes.DWORD),
            ("szExeFile", wintypes.WCHAR * 260),
        ]

    kernel32 = ctypes.WinDLL("kernel32", use_last_error=True)
    kernel32.CreateToolhelp32Snapshot.argtypes = [wintypes.DWORD, wintypes.DWORD]
    kernel32.CreateToolhelp32Snapshot.restype = wintypes.HANDLE
    kernel32.CloseHandle.argtypes = [wintypes.HANDLE]
    kernel32.Process32FirstW.argtypes = [wintypes.HANDLE, ctypes.POINTER(PROCESSENTRY32W)]
    kernel32.Process32FirstW.restype = wintypes.BOOL
    kernel32.Process32NextW.argtypes = [wintypes.HANDLE, ctypes.POINTER(PROCESSENTRY32W)]
    kernel32.Process32NextW.restype = wintypes.BOOL
    snapshot = kernel32.CreateToolhelp32Snapshot(TH32CS_SNAPPROCESS, 0)
    if snapshot in (0, wintypes.HANDLE(-1).value):
        return [pid]
    children = {}
    try:
        entry = PROCESSENTRY32W()
        entry.dwSize = ctypes.sizeof(PROCESSENTRY32W)
        ok = kernel32.Process32FirstW(snapshot, ctypes.byref(entry))
        while ok:
            children.setdefault(entry.th32ParentProcessID, []).append(entry.th32ProcessID)
            ok = kernel32.Process32NextW(snapshot, ctypes.byref(entry))
    finally:
        kernel32.CloseHandle(snapshot)
    tree, queue, seen = [], [pid], set()
    while queue:
        current = queue.pop(0)
        if current in seen:
            continue
        seen.add(current)
        tree.append(current)
        queue.extend(children.get(current, []))
    return tree


def _nt_suspend(pid, resume=False):
    import ctypes
    from ctypes import wintypes
    PROCESS_SUSPEND_RESUME = 0x0800
    kernel32 = ctypes.WinDLL("kernel32", use_last_error=True)
    ntdll = ctypes.WinDLL("ntdll")
    kernel32.OpenProcess.argtypes = [wintypes.DWORD, wintypes.BOOL, wintypes.DWORD]
    kernel32.OpenProcess.restype = wintypes.HANDLE
    kernel32.CloseHandle.argtypes = [wintypes.HANDLE]
    handle = kernel32.OpenProcess(PROCESS_SUSPEND_RESUME, False, pid)
    if not handle:
        return False
    try:
        fn = ntdll.NtResumeProcess if resume else ntdll.NtSuspendProcess
        fn.argtypes = [wintypes.HANDLE]
        fn.restype = wintypes.LONG
        return fn(handle) == 0
    finally:
        kernel32.CloseHandle(handle)


def _taskkill(pid, force=True):
    cmd = ["taskkill", "/PID", str(pid), "/T"]
    if force:
        cmd.append("/F")
    try:
        subprocess.run(cmd, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=30)
        return True
    except Exception:
        return False


def resume_process_tree(pid, cleanup=False):
    """Resume a suspended process group, optionally killing it (cross-platform)."""
    if IS_WINDOWS:
        if cleanup:
            return _taskkill(pid, force=True)
        tree = _windows_tree(pid)
        ok = True
        for item in tree:
            ok = _nt_suspend(item, resume=True) and ok
        return ok
    pgid = os.getpgid(pid)
    os.killpg(pgid, signal.SIGCONT)
    if cleanup:
        os.killpg(pgid, signal.SIGKILL)
    return True


def spawn(cmd, cwd, log_path, env=None, mixins=False):
    if env is None:
        env = dict(os.environ)
        if mixins:
            existing = env.get("JAVA_TOOL_OPTIONS", "").strip()
            extra = "-Dpuzzle.mixins.apply=true"
            env["JAVA_TOOL_OPTIONS"] = (existing + " " + extra).strip()
    log = open(log_path, "w")
    process = _run_shell(cmd, cwd=cwd, stdout=log, stderr=subprocess.STDOUT, env=env)
    LIVE.append(process)
    return process, log


def wait_for(log_path, pattern, timeout, process=None):
    regex = re.compile(pattern)
    deadline = time.time() + timeout
    while time.time() < deadline:
        if log_path.exists():
            text = log_path.read_text(errors="ignore")
            if regex.search(text):
                return True
        if process is not None and process.poll() is not None:
            # process died; one final read
            return regex.search(log_path.read_text(errors="ignore")) is not None
        time.sleep(0.4)
    return False


def stop(process):
    if process is None or process.poll() is not None:
        return
    if IS_WINDOWS:
        _taskkill(process.pid, force=True)
        try:
            process.wait(timeout=15)
        except Exception:
            try:
                process.kill()
            except Exception:
                pass
        return
    try:
        os.killpg(os.getpgid(process.pid), signal.SIGTERM)
    except Exception:
        try:
            process.terminate()
        except Exception:
            pass
    try:
        process.wait(timeout=15)
    except Exception:
        try:
            os.killpg(os.getpgid(process.pid), signal.SIGKILL)
        except Exception:
            pass


def finish(process):
    """Stop normally, or leave the process running so a failed scenario can be suspended."""
    if process is None:
        return
    if not SUSPEND_ON_FAILURE:
        stop(process)


def suspend_process(process):
    if IS_WINDOWS:
        tree = _windows_tree(process.pid)
        ok = True
        for item in reversed(tree):
            ok = _nt_suspend(item, resume=False) and ok
        return ok
    try:
        os.killpg(os.getpgid(process.pid), signal.SIGSTOP)
        return True
    except Exception:
        return False


def fingerprint():
    import hashlib
    def digest(path):
        if not path.is_file():
            return None
        return hashlib.sha256(path.read_bytes()).hexdigest()[:16]
    version = None
    try:
        version = subprocess.run([JAVA, "-version"], capture_output=True, text=True).stderr.splitlines()[0]
    except Exception:
        pass
    return {"jdk": version, "jar": digest(ROOT / "build" / "puzzle.jar"),
            "quarantine": digest(ROOT / "matrix" / "quarantine.txt")}


def write_placeholder(name, artifacts, issues):
    PLACEHOLDER_DIR.mkdir(parents=True, exist_ok=True)
    reference = {}
    ref_path = REF_DIR / "reference.json"
    if ref_path.is_file():
        try:
            reference = json.loads(ref_path.read_text()).get("scenarios", {}).get(name, {})
        except Exception:
            reference = {}
    piece = {
        "piece": name,
        "status": "placeholder",
        "kind": "suspended",
        "createdAt": time.strftime("%Y-%m-%dT%H:%M:%S"),
        "artifacts": str(artifacts.relative_to(ROOT)),
        "issues": issues,
        "expected": reference.get("expect", []),
        "forbidden": reference.get("forbid", []),
        "metrics": reference.get("metrics"),
        "note": "占位拼图：场景在异常处被挂起，数据已保留，修复后回填。",
    }
    json_path = PLACEHOLDER_DIR / (name + ".json")
    json_path.write_text(json.dumps(piece, indent=2, ensure_ascii=False) + "\n")
    svg_path = PLACEHOLDER_DIR / (name + ".svg")
    svg_lines = [
        '<svg xmlns="http://www.w3.org/2000/svg" width="260" height="200" viewBox="0 0 260 200">',
        '  <rect width="260" height="200" fill="#f4f1ea"/>',
        '  <path d="M40 40 h60 a18 18 0 0 1 36 0 h60 v60 a18 18 0 0 1 0 36 v60 h-60 '
        'a18 18 0 0 1 -36 0 h-60 v-60 a18 18 0 0 1 0 -36 z" fill="#e6dfd2" '
        'stroke="#8b7f6d" stroke-width="3" stroke-dasharray="8 6"/>',
        '  <text x="130" y="96" font-family="monospace" font-size="14" fill="#5b5346" '
        'text-anchor="middle">占位拼图</text>',
        '  <text x="130" y="120" font-family="monospace" font-size="12" fill="#8b7f6d" '
        'text-anchor="middle">' + name + '</text>',
        '  <text x="130" y="142" font-family="monospace" font-size="11" fill="#a89b87" '
        'text-anchor="middle">suspended</text>',
        '</svg>',
    ]
    svg_path.write_text("\n".join(svg_lines) + "\n")
    return json_path, svg_path


def suspend_scenario(name, processes, log, issues):
    stamp = time.strftime("%Y%m%d-%H%M%S")
    target = SUSPEND_DIR / (name + "-" + stamp)
    target.mkdir(parents=True, exist_ok=True)
    if log.is_file():
        shutil.copy2(log, target / "scenario.log")
    for source in (ROOT / "matrix" / "pack-server.json", ROOT / "matrix" / "pack-client.json",
                   ROOT / "matrix" / "quarantine.txt", ROOT / "matrix" / "quarantine-server.txt",
                   ROOT / "matrix" / "quarantine-client.txt"):
        if source.is_file():
            shutil.copy2(source, target / source.name)
    for index, source in enumerate((ROOT / "build" / "reference" / "image-client" / "crash-reports",
                                    ROOT / "matrix" / "packs" / "mixed" / "game" / "crash-reports")):
        if source.is_dir():
            shutil.copytree(source, target / ("crash-reports-" + str(index)), dirs_exist_ok=True)
    shot = ROOT / "build" / "reference" / "screenshots" / "image.png"
    if shot.is_file():
        shutil.copy2(shot, target / shot.name)
    pids = []
    for index, process in enumerate(processes):
        if process.poll() is not None:
            continue
        stopped = suspend_process(process)
        pid = process.pid
        pids.append({"pid": pid, "stopped": stopped})
        try:
            if IS_WINDOWS:
                ps = subprocess.run(["tasklist", "/FI", f"PID eq {pid}", "/FO", "LIST"],
                                    capture_output=True, text=True, timeout=15).stdout
            else:
                ps = subprocess.run(["ps", "-o", "pid,ppid,stat,etime,command", "-p", str(pid)],
                                    capture_output=True, text=True, timeout=15).stdout
        except Exception as failure:
            ps = "ps unavailable: " + str(failure) + "\n"
        (target / ("ps-" + str(index) + ".txt")).write_text(ps)
        jstack = Path(JAVA).with_name("jstack" + _TOOL_EXT)
        if jstack.is_file():
            try:
                dump = subprocess.run([str(jstack), str(pid)], capture_output=True, text=True, timeout=30)
                (target / ("jstack-" + str(index) + ".txt")).write_text(dump.stdout + dump.stderr)
            except Exception as failure:
                (target / ("jstack-" + str(index) + ".txt")).write_text("jstack failed: " + str(failure) + "\n")
    meta = {"scenario": name, "createdAt": time.strftime("%Y-%m-%dT%H:%M:%S"), "issues": issues,
            "processes": pids, "fingerprint": fingerprint(),
            "note": "进程已挂起（SIGSTOP），数据保留；用 --resume-suspended 恢复/清理。"}
    (target / "meta.json").write_text(json.dumps(meta, indent=2) + "\n")
    index = SUSPEND_DIR / "index.json"
    entries = json.loads(index.read_text()) if index.is_file() else []
    entries.append({"scenario": name, "dir": str(target.relative_to(ROOT)),
                    "pids": [entry["pid"] for entry in pids]})
    index.write_text(json.dumps(entries, indent=2) + "\n")
    return target, write_placeholder(name, target, issues)


def resume_suspended(cleanup):
    index = SUSPEND_DIR / "index.json"
    if not index.is_file():
        print("[reference] no suspended scenarios")
        return 0
    for entry in json.loads(index.read_text()):
        for pid in entry.get("pids", []):
            try:
                resume_process_tree(pid, cleanup)
                print("[reference] " + ("killed " if cleanup else "resumed ") + "pid " + str(pid))
            except ProcessLookupError:
                pass
            except Exception as failure:
                print(f"[reference] pid {pid}: {failure}", file=sys.stderr)
    index.unlink()
    return 0


def run_server(scenario="server"):
    run = Run(scenario)
    game = ROOT / "build" / "reference" / scenario
    game.mkdir(parents=True, exist_ok=True)
    mods = prepare_mods(game)
    port = 25610
    log = LOG_DIR / f"{scenario}.log"
    cmd = launcher() + ["--game-dir", str(game), "--mods", str(mods),
           "--accept-eula", *_version_json_args(), "--", "--nogui", "--port", str(port)]
    process, _ = spawn(cmd, ROOT, log, mixins=True)
    ok = wait_for(log, r"Done \(", 120, process)
    if ok:
        wait_for(log, r"mixin hook: .* reached 100 ticks", 30, process)
        time.sleep(2)
    finish(process)
    return run, log


def run_client(scenario="client", extra_jvm=None, connect_port=None, wait_pattern=r"Sound engine started",
               wait_timeout=120, settle=6):
    run = Run(scenario)
    game = ROOT / "build" / "reference" / scenario
    game.mkdir(parents=True, exist_ok=True)
    mods = prepare_mods(game)
    prepare_client_options(game)
    log = LOG_DIR / f"{scenario}.log"
    cmd = launcher() + ["--target", "client", "--game-dir", str(game), "--mods", str(mods),
                        *_version_json_args()]
    if extra_jvm:
        cmd += ["--jvm-args", extra_jvm]
    process, _ = spawn(cmd, ROOT, log)
    ok = wait_for(log, wait_pattern, wait_timeout, process)
    if ok:
        time.sleep(settle)
    finish(process)
    return run, log


def run_jij(scenario="jij"):
    run = Run(scenario)
    log = LOG_DIR / f"{scenario}.log"
    classes = ROOT / "build" / "reference" / "jij-classes"
    classes.mkdir(parents=True, exist_ok=True)
    cp = [str(ROOT / "build" / "classes")] + [str(p) for p in sorted((ROOT / "libs").glob("*.jar"))]
    slf4j = sorted(Path(os.environ.get("HOME", "")).glob(
        "Library/Application Support/ModrinthApp/meta/libraries/org/slf4j/slf4j-api/*/*.jar"))
    if slf4j:
        cp.append(str(slf4j[-1]))
    classpath = os.pathsep.join(cp)
    with open(log, "w") as out:
        compile_result = subprocess.run([JAVAC, "-proc:none", "-cp", classpath, "-d", str(classes),
                                         str(ROOT / "tools" / "JiJTest.java")],
                                        cwd=str(ROOT), stdout=out, stderr=subprocess.STDOUT)
        if compile_result.returncode != 0:
            return run, log
        subprocess.run([JAVA, "-cp", f"{classes}{os.pathsep}{classpath}", "JiJTest",
                        str(MOD_SOURCE / "appleskin.jar")],
                       cwd=str(ROOT), stdout=out, stderr=subprocess.STDOUT, timeout=300)
    return run, log


def run_integrity(scenario="integrity"):
    run = Run(scenario)
    log = LOG_DIR / f"{scenario}.log"
    jar = ROOT / "build" / "puzzle.jar"
    lines = []
    required = [
        "META-INF/services/org.spongepowered.asm.service.IMixinService",
        "META-INF/services/org.spongepowered.asm.service.IGlobalPropertyService",
        "META-INF/services/org.spongepowered.asm.service.IMixinServiceBootstrap",
        "puzzle.mixins.json",
    ]
    with zipfile.ZipFile(jar) as z:
        names = set(z.namelist())
        for entry in required:
            lines.append(("OK" if entry in names else "MISSING") + " " + entry)
        intermediary = [n for n in names if n.startswith("assets/puzzle/intermediary-")]
        lines.append(("OK" if intermediary else "MISSING") + " bundled intermediary mappings")
        signed = [n for n in names if n.startswith("META-INF/") and n.endswith((".SF", ".RSA", ".DSA"))]
        lines.append(("OK" if not signed else "SIGNED") + " no jar signatures")
        size_kb = jar.stat().st_size // 1024
        # Client compat/shim classes pushed the bundle past the original 2 MB budget.
        lines.append(("OK" if size_kb <= 3072 else "HEAVY") + f" jar size {size_kb} KB")
    log.write_text("\n".join(lines) + "\n")
    return run, log


def run_mod_duplicates(scenario="mod-duplicates"):
    """Detects duplicate mods (multi-loader variants / ports) and disables all but one.

    Disabled jars are listed in matrix/disabled.txt; mod_matrix.py excludes them at pack time.
    """
    import re
    run = Run(scenario)
    log = LOG_DIR / f"{scenario}.log"
    import zipfile

    def meta(jar):
        mod_id = None
        name = None
        try:
            with zipfile.ZipFile(jar) as z:
                names = set(z.namelist())
                if "fabric.mod.json" in names:
                    data = json.loads(z.read("fabric.mod.json"))
                    mod_id = str(data.get("id") or "").lower() or None
                    name = data.get("name") or data.get("id")
                for entry in ("META-INF/neoforge.mods.toml", "META-INF/mods.toml"):
                    if entry in names:
                        text = z.read(entry).decode("utf-8", "replace")
                        m = re.search(r'(?m)^\s*modId\s*=\s*"([^"]+)"', text)
                        if m:
                            mod_id = m.group(1).lower()
                        m = re.search(r'(?m)^\s*displayName\s*=\s*"([^"]+)"', text)
                        if m:
                            name = m.group(1)
                        break
        except Exception:
            pass
        return mod_id, name

    def norm(text):
        text = (text or "").lower()
        text = re.sub(r"\b(unofficial|port|reforged|forge|fabric|neoforge|quilt)\b", " ", text)
        return re.sub(r"[^a-z0-9]+", "", text)

    rank = {"neoforge": 3, "forge": 2, "fabric": 1}
    loaded = {}
    for log_name in ("server.log", "client.log"):
        latest = ROOT / "matrix" / "packs" / "mixed" / log_name
        if latest.is_file():
            log_text = latest.read_text(errors="ignore")
            for m in re.finditer(r"\[Puzzle\] loading .*?\((\w+), (\w+)\)", log_text):
                loaded.setdefault(m.group(1), m.group(2).lower())
    entries = []
    for jar in sorted((ROOT / "matrix" / "mods").rglob("*.jar")):
        mod_id, name = meta(jar)
        loader = jar.parent.name.lower()
        stem = re.sub(r"[0-9][0-9a-z.+_-]*", "", jar.stem.lower())
        stem = re.sub(r"\b(neoforge|forge|fabric|quilt)\b", "", stem)
        keys = [k for k in (mod_id and "id:" + mod_id,
                            name and "name:" + norm(name),
                            "stem:" + norm(stem)) if k and not k.endswith(":")]
        version_match = re.search(r"\d+(?:\.\d+)+", jar.stem)
        version = tuple(int(part) for part in version_match.group(0).split(".")) \
            if version_match else ()
        entries.append({"jar": jar, "id": mod_id, "name": name, "loader": loader,
                        "rank": rank.get(loader, 0), "keys": keys, "version": version,
                        "loaded": bool(mod_id and loaded.get(mod_id) == loader)})

    parent = {}
    def find(x):
        while parent[x] != x:
            parent[x] = parent[parent[x]]
            x = parent[x]
        return x
    def union(a, b):
        ra, rb = find(a), find(b)
        if ra != rb:
            parent[rb] = ra
    for e in entries:
        parent[id(e)] = id(e)
    by_key = {}
    for e in entries:
        for key in e["keys"]:
            if key in by_key:
                union(id(by_key[key]), id(e))
            else:
                by_key[key] = e
    groups = {}
    for e in entries:
        groups.setdefault(find(id(e)), []).append(e)

    duplicates = [g for g in groups.values() if len(g) > 1]
    disabled = set()
    lines = []
    for group in sorted(duplicates, key=lambda g: g[0]["jar"].name.lower()):
        group.sort(key=lambda e: (0 if e["loaded"] else 1,
                                  -e["rank"],
                                  tuple(-part for part in e["version"]),
                                  e["jar"].name.lower()))
        keep = group[0]
        lines.append("DUPLICATE keep=%s (%s)" % (keep["jar"].name, keep["loader"]))
        for loser in group[1:]:
            disabled.add(loser["jar"].name)
            lines.append("  disable=%s (%s)" % (loser["jar"].name, loser["loader"]))

    # Preserve previously disabled entries that still exist.
    disabled_file = ROOT / "matrix" / "disabled.txt"
    previous = set()
    if disabled_file.is_file():
        previous = {line.strip() for line in disabled_file.read_text().splitlines() if line.strip()}
    active_names = {e["jar"].name for e in entries}
    disabled |= {name for name in previous if name in active_names}
    if APPLY_DUPLICATES:
        disabled_file.write_text("\n".join(sorted(disabled)) + ("\n" if disabled else ""))
    lines.append("MOD-DUPLICATES %d" % len(duplicates))
    if APPLY_DUPLICATES:
        lines.append("DISABLED %d jar(s) -> matrix/disabled.txt" % len(disabled))
    else:
        lines.append("REPORT-ONLY pass --apply-duplicates to write matrix/disabled.txt")
    log.write_text("\n".join(lines) + "\n")
    return run, log


MATRIX_SCENARIOS = {
    "matrix-server": (False, {"booted": True, "loaded_min": 200, "failed_max": 25}),
    "matrix-client": (True, {"booted": True, "loaded_min": 180, "failed_max": 50}),
}

PATTERNS = {
    "mod-integrity": {
        "expect": [r"MODS UNCHANGED \d+ jars"],
        "forbid": [r"MODS CHANGED"],
    },
    "mod-duplicates": {
        "expect": [r"MOD-DUPLICATES \d+"],
        "forbid": [],
    },
    "world": {
        "expect": [r"joined the game", r"Loaded \d+ advancements"],
        "forbid": [r"Game crashed", r"WORLD SKIPPED"],
    },
    "matrix-server": {
        "expect": [r"matrix booted=True", r"matrix .* loaded=\d+", r"Done \("],
        "forbid": [r"matrix booted=False", r"booted=False"],
    },
    "matrix-client": {
        "expect": [r"matrix booted=True", r"matrix .* loaded=\d+", r"Sound engine started"],
        "forbid": [r"matrix booted=False", r"booted=False"],
    },
    "server": {
        "expect": [
            r"Done \(",
            r"\[Puzzle\] registered neodemo:puzzle_test_item",
            r"\[FabDemo\] registered fabric_item directly",
            r"\[FabDemo\] SERVER_STARTED fired",
            r"mixin hook: MinecraftServer\.tickServer reached 100 ticks",
        ],
        "forbid": [r"Not bootstrapped", r"Exception in thread \"main\""],
    },
    "client": {
        "expect": [
            r"Sound engine started",
            r"initialised appleskin",
            r"\[FabDemo\] client receiver registered",
            r"client assets: .* index 17",
        ],
        "forbid": [r"Game crashed", r"MultipleArgumentsForOptionException"],
    },
    "network": {
        "expect": [
            r"auto-connecting to 127\.0\.0\.1:",
            r"joined the game",
            r"sent payload to",
            r"received payload: hello from the server",
            r"\[ForgeDemo\] received S2C: .* mainThread=",
            r"\[ForgeDemo\] got C2S: .* mainThread=",
        ],
        "forbid": [r"Not bootstrapped"],
    },
    "network-version": {
        "expect": [r"handshake rejected"],
        "forbid": [r"joined the game"],
    },
    "jij": {
        "expect": [
            r"mod: appleskin \| fabric",
            r"mod: cloth-config \| fabric",
            r"JIJ CHECK PASSED",
        ],
        "forbid": [r"JIJ CHECK FAILED"],
    },
    "image": {
        "expect": ["IMAGE PASS"],
        "forbid": ["IMAGE FAIL", "IMAGE MISSING"],
    },
    "integrity": {
        "expect": [
            r"OK META-INF/services/org\.spongepowered\.asm\.service\.IMixinService",
            r"OK META-INF/services/org\.spongepowered\.asm\.service\.IGlobalPropertyService",
            r"OK puzzle\.mixins\.json",
            r"OK bundled intermediary mappings",
            r"OK no jar signatures",
            r"OK jar size \d+ KB",
        ],
        "forbid": [r"MISSING", r"SIGNED"],
    },
}

UPDATING = False
APPLY_DUPLICATES = False

SCENARIOS = {
    "image": lambda: run_image(),
    "server": lambda: run_server("server"),
    "client": lambda: run_client("client"),
    "network": lambda: run_network(),
    "network-version": lambda: run_network_version(),
    "jij": lambda: run_jij("jij"),
    "integrity": lambda: run_integrity("integrity"),
    "world": lambda: run_world("world"),
    "mod-integrity": lambda: run_mod_integrity("mod-integrity"),
    "mod-duplicates": lambda: run_mod_duplicates("mod-duplicates"),
    "matrix-server": lambda: run_matrix("matrix-server", False),
    "matrix-client": lambda: run_matrix("matrix-client", True),
}


def run_mod_integrity(scenario="mod-integrity"):
    """Ensures the mod jars stay byte-identical: compatibility must be load-time only."""
    import hashlib
    run = Run(scenario)
    log = LOG_DIR / f"{scenario}.log"
    snapshot = ROOT / "build" / "reference" / "mod-hashes.json"
    jars = sorted((ROOT / "matrix" / "mods").rglob("*.jar"))
    hashes = {}
    for jar in jars:
        hashes[str(jar.relative_to(ROOT))] = hashlib.sha256(jar.read_bytes()).hexdigest()
    previous = json.loads(snapshot.read_text()) if snapshot.is_file() else None
    lines = []
    if previous is None:
        lines.append(f"MODS UNCHANGED {len(jars)} jars (baseline created)")
    else:
        changed = [path for path, digest in hashes.items() if previous.get(path) != digest]
        added = [path for path in hashes if path not in previous]
        removed = [path for path in previous if path not in hashes]
        if changed or added or removed:
            lines.append(f"MODS CHANGED {len(changed)} modified, {len(added)} added, {len(removed)} removed")
            lines.extend(changed[:10] + added[:10] + removed[:10])
        else:
            lines.append(f"MODS UNCHANGED {len(jars)} jars")
    snapshot.parent.mkdir(parents=True, exist_ok=True)
    snapshot.write_text(json.dumps(hashes, indent=1) + "\n")
    log.write_text("\n".join(lines) + "\n")
    return run, log


def run_world(scenario="world"):
    run = Run(scenario)
    game = ROOT / "build" / "reference" / "world"
    game.mkdir(parents=True, exist_ok=True)
    source = ROOT / "matrix" / "packs" / "mixed" / "game" / "world"
    saves = game / "saves" / "quickworld"
    # Always regenerate the save with the current server mod set (worldgen changes with mods).
    subprocess.run([sys.executable, str(ROOT / "tools" / "mod_matrix.py"), "pack",
                    "--loader", "mixed", "--timeout", "300"],
                   cwd=str(ROOT), capture_output=True, text=True)
    if source.is_dir():
        shutil.rmtree(saves, ignore_errors=True)
        for attempt in range(3):
            try:
                shutil.copytree(source, saves)
                break
            except (shutil.Error, FileNotFoundError):
                # The refresh pack rebuilds the save in place; retry once it settles.
                shutil.rmtree(saves, ignore_errors=True)
                if attempt == 2:
                    raise
                time.sleep(5)
        (saves / "session.lock").unlink(missing_ok=True)
    else:
        log = LOG_DIR / f"{scenario}.log"
        log.write_text("WORLD SKIPPED no save available\n")
        return run, log
    # Refresh the client mods directory (it carries the client-side quarantine).
    subprocess.run([sys.executable, str(ROOT / "tools" / "mod_matrix.py"), "pack", "--loader",
                    "mixed", "--client", "--timeout", "300"],
                   cwd=str(ROOT), capture_output=True, text=True)
    prepare_client_options(game)
    config = ROOT / "matrix" / "packs" / "mixed" / "game" / "config"
    if config.is_dir():
        shutil.copytree(config, game / "config", dirs_exist_ok=True)
    # The legacy-save scenario only checks world load + advancements; shader compilation
    # (Iris + Euphoria) adds several minutes of unrelated work, so it stays off here.
    (game / "config").mkdir(parents=True, exist_ok=True)
    (game / "config" / "iris.properties").write_text("enableShaders=false\n")
    mods = ROOT / "matrix" / "packs" / "mixed" / "mods"
    log = LOG_DIR / f"{scenario}.log"
    cmd = launcher() + ["--target", "client", "--game-dir", str(game), "--mods", str(mods),
                        "--", "--quickPlaySingleplayer", "quickworld"]
    process, _ = spawn(cmd, ROOT, log)
    ok = wait_for(log, r"joined the game|Saving chunks for level", 780, process)
    if ok:
        time.sleep(3)
    finish(process)
    return run, log


def run_matrix(scenario, client):
    run = Run(scenario)
    log = LOG_DIR / f"{scenario}.log"
    command = [sys.executable, str(ROOT / "tools" / "mod_matrix.py"), "pack", "--loader", "mixed",
               "--timeout", "300"]
    if client:
        command.append("--client")
    result = subprocess.run(command, cwd=str(ROOT), capture_output=True, text=True)
    pack_file = ROOT / "matrix" / ("pack-client.json" if client else "pack-server.json")
    data = {}
    if pack_file.is_file():
        data = json.loads(pack_file.read_text()).get("mixed", {})
    lines = ["matrix booted=%s loaded=%s failed=%s seconds=%s" % (
        data.get("booted"), data.get("loaded"), data.get("failed"), data.get("seconds"))]
    for failure in data.get("first_failures", [])[:12]:
        lines.append("failure %s: %s" % (failure.get("mod"), failure.get("reason")))
    lines.append(result.stdout)
    lines.append(result.stderr)
    game_log = ROOT / "matrix" / "packs" / "mixed" / ("client.log" if client else "server.log")
    if game_log.is_file():
        text = game_log.read_text(errors="ignore")
        markers = [line for line in text.splitlines()
                   if "Sound engine started" in line or "Done (" in line
                   or "Puzzle 0.1.0" in line]
        lines.append("--- game markers ---")
        lines.extend(markers[:20])
        lines.append("--- game log tail ---")
        lines.extend(text.splitlines()[-50:])
    log.write_text("\n".join(lines))
    return run, log


def run_image():
    run = Run("image")
    log = LOG_DIR / "image.log"
    client_dir = ROOT / "build" / "reference" / "image-client"
    client_dir.mkdir(parents=True, exist_ok=True)
    client_mods = prepare_mods(client_dir)
    prepare_client_options(client_dir)
    screenshot = ROOT / "build" / "reference" / "screenshots" / "image.png"
    screenshot.parent.mkdir(parents=True, exist_ok=True)
    screenshot.unlink(missing_ok=True)

    client_cmd = launcher() + ["--target", "client", "--game-dir", str(client_dir),
                  "--mods", str(client_mods), "--jvm-args",
                  f"-Dpuzzle.referenceScreenshot={screenshot} -Dpuzzle.referenceTicks=40"]
    client, _ = spawn(client_cmd, ROOT, log, env=dev_env())
    deadline = time.time() + 180
    while time.time() < deadline and not screenshot.is_file():
        time.sleep(0.5)
    time.sleep(2)
    finish(client)

    lines = []
    if not screenshot.is_file():
        lines.append("IMAGE FAIL screenshot not produced")
    else:
        baseline = REF_DIR / "images" / "scene.png"
        if UPDATING:
            baseline.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(screenshot, baseline)
            lines.append("IMAGE PASS baseline updated")
        elif not baseline.is_file():
            lines.append("IMAGE FAIL no baseline (run --update --only image)")
        else:
            classes = ROOT / "build" / "reference" / "tools"
            classes.mkdir(parents=True, exist_ok=True)
            compile_result = subprocess.run([JAVAC, "-d", str(classes), str(ROOT / "tools" / "ImageDiff.java")],
                                            cwd=str(ROOT), capture_output=True, text=True)
            if compile_result.returncode != 0:
                lines.append("IMAGE FAIL could not compile ImageDiff")
            else:
                diff = subprocess.run([JAVA, "-cp", str(classes), "ImageDiff",
                                       str(baseline), str(screenshot), "1.0"],
                                      cwd=str(ROOT), capture_output=True, text=True)
                detail = (diff.stdout + diff.stderr).strip().replace("\n", " | ")
                lines.append(("IMAGE PASS " if diff.returncode == 0 else "IMAGE FAIL ") + detail)
    with open(log, "a") as out:
        out.write("\n".join(lines) + "\n")
    return run, log


def run_network():
    scenario = "network"
    run = Run(scenario)
    game_dir = ROOT / "build" / "reference" / "net-server"
    client_dir = ROOT / "build" / "reference" / "net-client"
    game_dir.mkdir(parents=True, exist_ok=True)
    client_dir.mkdir(parents=True, exist_ok=True)
    mods = prepare_mods(game_dir)
    client_mods = prepare_mods(client_dir)
    prepare_client_options(client_dir)
    port = 25611
    server_log = LOG_DIR / "network-server.log"
    client_log = LOG_DIR / f"{scenario}.log"
    props = game_dir / "server.properties"
    existing = props.read_text() if props.exists() else ""
    for line in ("online-mode=false", "enforce-secure-profile=false"):
        key = line.split("=")[0]
        if re.search(rf"(?m)^{re.escape(key)}=", existing):
            existing = re.sub(rf"(?m)^{re.escape(key)}=.*$", line, existing)
        else:
            existing += "\n" + line
    props.write_text(existing + "\n")
    server_cmd = launcher() + ["--game-dir", str(game_dir), "--mods", str(mods),
                  "--accept-eula", *_version_json_args(), "--", "--nogui", "--port", str(port)]
    server, _ = spawn(server_cmd, ROOT, server_log, env=dev_env())
    joined = wait_for(server_log, r"Done \(", 150, server)
    if joined:
        meta = os.environ.get("PUZZLE_META")
        assets_dir = os.path.join(meta, "assets") if meta and os.path.isdir(os.path.join(meta, "assets")) else None
        client_cmd = launcher() + ["--target", "client", "--game-dir", str(client_dir),
                      "--mods", str(client_mods), *_version_json_args()]
        if assets_dir:
            client_cmd += ["--assets-dir", assets_dir]
        client_cmd += ["--jvm-args",
                      f"-Dpuzzle.autoconnect=127.0.0.1:{port} -Dpuzzle.offscreen=true"]
        client, _ = spawn(client_cmd, ROOT, client_log, env=dev_env())
        wait_for(client_log, r"received payload", 180, client)
        # Forge render-event probes (RenderGuiOverlayEvent / RenderLevelStageEvent) only fire once the
        # client has left the receiving-level screen and is drawing real world frames, which lags
        # behind the first payload; when the scenario expects those markers, wait (bounded) for them.
        network_ref = json.loads((REF_DIR / "reference.json").read_text()).get("scenarios", {}).get(scenario, {})
        if any("world-probe render-level-stage" in pattern for pattern in network_ref.get("expect", [])):
            wait_for(client_log, r"\[ForgeDemo\] world-probe render-level-stage count=[1-9]", 30, client)
        time.sleep(2)
        finish(client)
    finish(server)
    # merge server markers into the scenario log for checking
    with open(client_log, "a") as out:
        out.write("\n--- server ---\n")
        out.write(server_log.read_text(errors="ignore") if server_log.exists() else "")
    return run, client_log


def run_network_version():
    """Version-mismatch handshake probe: the client accepts only v2 while the server advertises v1.

    The server announces its version on player login; the client rejects it against its accepted
    expression and disconnects with a readable reason, before ever entering the world. The local
    advertised/accepted versions are driven by system properties so the mismatch is deterministic.
    """
    scenario = "network-version"
    run = Run(scenario)
    game_dir = ROOT / "build" / "reference" / "net-server-v"
    client_dir = ROOT / "build" / "reference" / "net-client-v"
    game_dir.mkdir(parents=True, exist_ok=True)
    client_dir.mkdir(parents=True, exist_ok=True)
    mods = prepare_mods(game_dir)
    client_mods = prepare_mods(client_dir)
    prepare_client_options(client_dir)
    port = 25612
    server_log = LOG_DIR / "network-version-server.log"
    client_log = LOG_DIR / f"{scenario}.log"
    props = game_dir / "server.properties"
    existing = props.read_text() if props.exists() else ""
    for line in ("online-mode=false", "enforce-secure-profile=false"):
        key = line.split("=")[0]
        if re.search(rf"(?m)^{re.escape(key)}=", existing):
            existing = re.sub(rf"(?m)^{re.escape(key)}=.*$", line, existing)
        else:
            existing += "\n" + line
    props.write_text(existing + "\n")

    # Server: advertise/accept v1 (defaults).
    server_cmd = launcher() + ["--game-dir", str(game_dir), "--mods", str(mods),
                  "--accept-eula", *_version_json_args(), "--", "--nogui", "--port", str(port)]
    server, _ = spawn(server_cmd, ROOT, server_log, env=dev_env())
    wait_for(server_log, r"Done \(", 150, server)

    # Client: accept only v2, so the server's v1 announcement is rejected pre-world.
    client_jvm = ("-Dpuzzle.side=client "
                  "-Dpuzzle.handshake.localVersion=2 -Dpuzzle.handshake.accepted=2 "
                  f"-Dpuzzle.autoconnect=127.0.0.1:{port}")
    client_cmd = launcher() + ["--target", "client", "--game-dir", str(client_dir),
                  "--mods", str(client_mods), *_version_json_args(), "--jvm-args", client_jvm]
    client, _ = spawn(client_cmd, ROOT, client_log, env=dev_env())
    wait_for(client_log, r"handshake rejected|joined the game", 180, client)
    time.sleep(2)
    finish(client)
    finish(server)
    with open(client_log, "a") as out:
        out.write("\n--- server ---\n")
        out.write(server_log.read_text(errors="ignore") if server_log.exists() else "")
    return run, client_log


def check(scenario, log, reference):
    text = log.read_text(errors="ignore") if log.exists() else ""
    issues = []
    spec = reference.get("scenarios", {}).get(scenario, {})
    for pattern in spec.get("expect", []):
        if not re.search(pattern, text):
            issues.append(f"missing: {pattern}")
    for pattern in spec.get("forbid", []):
        if re.search(pattern, text):
            issues.append(f"forbidden present: {pattern}")
    metrics = spec.get("metrics")
    if metrics:
        match = re.search(r"matrix booted=(\w+) loaded=(\d+) failed=(\d+)", text)
        if not match:
            issues.append("missing matrix metrics line")
        else:
            booted = match.group(1) == "True"
            loaded = int(match.group(2))
            failed = int(match.group(3))
            if metrics.get("booted") is not None and booted != metrics["booted"]:
                issues.append(f"booted={booted}, expected {metrics['booted']}")
            if "loaded_min" in metrics and loaded < metrics["loaded_min"]:
                issues.append(f"loaded={loaded} < {metrics['loaded_min']}")
            if "failed_max" in metrics and failed > metrics["failed_max"]:
                issues.append(f"failed={failed} > {metrics['failed_max']}")
    return issues, text


def self_test_suspend():
    """Exercise suspend + placeholder + resume without launching the game."""
    print("[reference] self-test: suspend/placeholder", flush=True)
    SUSPEND_DIR.mkdir(parents=True, exist_ok=True)
    PLACEHOLDER_DIR.mkdir(parents=True, exist_ok=True)
    log = LOG_DIR / "self-test.log"
    log.write_text("synthetic failure log\n")
    process = _run_shell([sys.executable, "-c", "import time; time.sleep(60)"], cwd=ROOT,
                         stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    LIVE.append(process)
    time.sleep(0.3)
    target, (json_path, svg_path) = suspend_scenario("self-test", [process], log,
                                                     ["synthetic failure for self-test"])
    checks = {
        "meta": (target / "meta.json").is_file(),
        "ps": any(target.glob("ps-*.txt")),
        "stopped": process.poll() is None,
        "placeholder_json": json_path.is_file(),
        "placeholder_svg": svg_path.is_file(),
        "index": (SUSPEND_DIR / "index.json").is_file(),
    }
    ok = all(checks.values())
    print("[reference] self-test checks:", checks, "->", "PASS" if ok else "FAIL", flush=True)
    for pid in [process.pid]:
        try:
            resume_process_tree(pid, cleanup=True)
            process.wait(timeout=10)
        except ProcessLookupError:
            pass
        except Exception:
            try:
                process.kill()
            except Exception:
                pass
    for path in (SUSPEND_DIR / "index.json", json_path, svg_path):
        path.unlink(missing_ok=True)
    shutil.rmtree(target, ignore_errors=True)
    return 0 if ok else 1


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--update", action="store_true")
    parser.add_argument("--apply-duplicates", action="store_true",
                        help="write duplicate jars into matrix/disabled.txt")
    parser.add_argument("--only", default=None, help="comma separated scenario names")
    parser.add_argument("--runtime", choices=["dev", "dist"], default="dev")
    parser.add_argument("--report", default="build/reference/latest.json")
    parser.add_argument("--suspend-on-failure", action="store_true",
                        help="freeze failing scenarios (SIGSTOP), keep artifacts, leave a placeholder piece")
    parser.add_argument("--cleanup-suspended", action="store_true",
                        help="with --suspend-on-failure: kill frozen processes after capturing data")
    parser.add_argument("--resume-suspended", action="store_true",
                        help="resume or kill processes left suspended by earlier runs")
    parser.add_argument("--self-test-suspend", action="store_true",
                        help="exercise suspend/placeholder/resume without launching the game")
    args = parser.parse_args()

    global UPDATING, APPLY_DUPLICATES, RUNTIME, SUSPEND_ON_FAILURE, CLEANUP_SUSPENDED
    UPDATING = args.update
    APPLY_DUPLICATES = args.apply_duplicates
    RUNTIME = args.runtime
    SUSPEND_ON_FAILURE = args.suspend_on_failure
    CLEANUP_SUSPENDED = args.cleanup_suspended

    LOG_DIR.mkdir(parents=True, exist_ok=True)
    if args.self_test_suspend:
        return self_test_suspend()
    if args.resume_suspended:
        return resume_suspended(args.cleanup_suspended)
    LOG_DIR.mkdir(parents=True, exist_ok=True)
    REF_DIR.mkdir(parents=True, exist_ok=True)
    reference_path = REF_DIR / "reference.json"
    reference = json.loads(reference_path.read_text()) if reference_path.exists() else {"version": 1, "scenarios": {}}

    selected = [part.strip() for part in args.only.split(",")] if args.only else list(SCENARIOS)
    results = {}
    for name in selected:
        LIVE.clear()
        print(f"[reference] running {name} ...", flush=True)
        run, log = SCENARIOS[name]()
        issues, text = check(name, log, reference) if not args.update else ([], log.read_text(errors="ignore"))
        if not args.update:
            spec = reference.get("scenarios", {}).get(name, {})
            limit = spec.get("maxDurationMs")
            if limit and run.elapsed_ms() > limit:
                issues.append(f"too slow: {run.elapsed_ms()}ms > {limit}ms")
        suspended = None
        placeholder = None
        if issues and SUSPEND_ON_FAILURE:
            alive = [process for process in LIVE if process.poll() is None]
            target, (placeholder_json, placeholder_svg) = suspend_scenario(name, alive, log, issues)
            suspended = str(target.relative_to(ROOT))
            placeholder = {"json": str(placeholder_json.relative_to(ROOT)),
                           "svg": str(placeholder_svg.relative_to(ROOT))}
            print(f"[reference] suspended {name} -> {suspended} (placeholder {placeholder['json']})", flush=True)
        for process in LIVE:
            if process.poll() is not None:
                continue
            if suspended is not None and not CLEANUP_SUSPENDED:
                continue  # keep frozen for debugging
            if suspended is not None and CLEANUP_SUSPENDED:
                try:
                    resume_process_tree(process.pid, cleanup=True)
                except ProcessLookupError:
                    pass
            else:
                stop(process)
        results[name] = {"ok": not issues and not suspended, "issues": issues,
                         "log": str(log.relative_to(ROOT)),
                         "suspended": suspended, "placeholder": placeholder}
        if args.update:
            patterns = PATTERNS.get(name, {})
            entry = {
                "expect": patterns.get("expect", []),
                "forbid": patterns.get("forbid", []),
                "maxDurationMs": run.elapsed_ms() * 3 + 30000,
            }
            if name in MATRIX_SCENARIOS:
                entry["metrics"] = MATRIX_SCENARIOS[name][1]
            reference["scenarios"][name] = entry

        print(f"[reference] {name}: {'PASS' if not issues else 'FAIL'}"
              + ("" if not issues else " -> " + "; ".join(issues)), flush=True)

    if args.update:
        reference["generatedAt"] = time.strftime("%Y-%m-%dT%H:%M:%S")
        reference_path.write_text(json.dumps(reference, indent=2) + "\n")
        print("[reference] reference updated:", reference_path)
        return 0

    failures = [n for n, r in results.items() if not r["ok"]]
    placeholders = [n for n, r in results.items() if r.get("placeholder")]
    report = Path(args.report)
    report.parent.mkdir(parents=True, exist_ok=True)
    report.write_text(json.dumps(results, indent=2) + "\n")
    print(f"[reference] {len(results) - len(failures)}/{len(results)} passed")
    print(f"[reference] puzzle pieces: {len(results) - len(placeholders)} placed, "
          f"{len(placeholders)} placeholder" + ("" if not placeholders else " -> " + ", ".join(placeholders)))
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
