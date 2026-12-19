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
"""Mod matrix: fetch mods from Modrinth, scan them, and boot-test a sample.

Subcommands:
  fetch [--fabric N] [--neoforge N] [--forge N]
  scan
  boot [--loader fabric|neoforge|forge|all] [--limit N] [--timeout S]
"""
import argparse
import json
import re
import os
import shutil
import signal
import subprocess
import sys
import time
import urllib.parse
import urllib.request
import zipfile
from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


def dev_env():
    env = os.environ.copy()
    env["PUZZLE_DEV"] = "1"
    return env
MATRIX = ROOT / "matrix"
API = "https://api.modrinth.com/v2"
UA = {"User-Agent": "Puzzle-ModMatrix/1.0 (local compatibility testing)"}
JAVA_HOME = os.environ.get("JAVA_HOME", "/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home")
MAX_MOD_BYTES = 12 * 1024 * 1024  # keep the matrix fast on slow links


def http_get(url, timeout=120):
    command = ["curl", "-sS", "--retry", "5", "--retry-delay", "2", "--retry-all-errors",
               "--max-time", str(timeout), "-H", "User-Agent: " + UA["User-Agent"], url]
    result = subprocess.run(command, capture_output=True)
    if result.returncode != 0:
        raise RuntimeError(result.stderr.decode(errors="ignore")[:200])
    return result.stdout


def http_download(url, destination, timeout=300):
    command = ["curl", "-sSL", "--retry", "5", "--retry-all-errors", "--max-time", str(timeout),
               "-H", "User-Agent: " + UA["User-Agent"], "-o", str(destination), url]
    subprocess.run(command, check=True)


def api(path, params=None):
    url = API + path
    if params:
        url += "?" + urllib.parse.urlencode(params)
    return json.loads(http_get(url))


def mods_dir(loader):
    path = MATRIX / "mods" / loader
    path.mkdir(parents=True, exist_ok=True)
    return path


def resolve_version(loader, project_id=None, version_id=None):
    if version_id:
        return api(f"/version/{version_id}")
    versions = api(f"/project/{project_id}/version",
                   {"game_versions": '["1.21.1"]', "loaders": json.dumps([loader])})
    return versions[0] if versions else None


def download_tree(loader, version, target, seen, manifests, depth=0):
    if not version or version.get("id") in seen or depth > 3:
        return
    seen.add(version["id"])
    files = version.get("files", [])
    primary = next((f for f in files if f.get("primary")), files[0] if files else None)
    if primary:
        if int(primary.get("size", 0)) > MAX_MOD_BYTES:
            manifests.setdefault("__skipped_large__", {}).setdefault(primary["filename"], {})
            return
        name = primary["filename"]
        destination = target / name
        if not destination.is_file():
            temporary = destination.with_suffix(".part")
            http_download(primary["url"], temporary)
            temporary.replace(destination)
        manifests.setdefault(name, {"version": version.get("version_number", "?")})
    for dependency in version.get("dependencies", []):
        if dependency.get("dependency_type") != "required":
            continue
        try:
            resolved = resolve_version(loader, dependency.get("project_id"), dependency.get("version_id"))
        except Exception:
            continue
        download_tree(loader, resolved, target, seen, manifests, depth + 1)


def download_project(loader, hit, target, seen, manifests):
    version = resolve_version(loader, project_id=hit["project_id"])
    if not version:
        return 0
    before = len(manifests)
    download_tree(loader, version, target, seen, manifests)
    return len(manifests) - before


def fetch_loader(loader, count):
    facets = json.dumps([["categories:" + loader], ["versions:1.21.1"]])
    hits = None
    for attempt in range(5):
        try:
            hits = api("/search", {"facets": facets, "limit": min(count * 2, 100), "index": "downloads"})["hits"]
            break
        except Exception as exc:
            print(f"  [{loader}] search failed (attempt {attempt + 1}): {exc}", flush=True)
            time.sleep(5 * (attempt + 1))
    if not hits:
        return 0
    target = mods_dir(loader)
    manifest_path = MATRIX / "manifest.json"
    manifest = json.loads(manifest_path.read_text()) if manifest_path.exists() else {}
    downloaded = 0
    seen = set()
    manifests = manifest.setdefault(loader, {})
    with ThreadPoolExecutor(max_workers=8) as pool:
        futures = {pool.submit(download_project, loader, hit, target, seen, manifests): hit for hit in hits}
        for future in as_completed(futures):
            if downloaded >= count:
                break
            hit = futures[future]
            try:
                added = future.result()
            except Exception as exc:
                print(f"  [{loader}] {hit['slug']} failed: {exc}", flush=True)
                continue
            downloaded += 1
            print(f"  [{loader}] {downloaded}/{count} {hit['slug']} (+{added} deps)", flush=True)
    manifest_path.write_text(json.dumps(manifest, indent=2) + "\n")
    return downloaded


def fetch(args):
    total = 0
    for loader, count in (("fabric", args.fabric), ("neoforge", args.neoforge), ("forge", args.forge)):
        if count:
            print(f"fetching {count} {loader} mods ...", flush=True)
            total += fetch_loader(loader, count)
    print(f"fetched {total} mods into {MATRIX / 'mods'}")


def scan(args):
    results = {}
    for loader in ("fabric", "neoforge", "forge"):
        directory = mods_dir(loader)
        jars = sorted(directory.glob("*.jar"))
        if not jars:
            continue
        out = subprocess.run([sys.executable, str(ROOT / "tools" / "compat_scan.py"), str(directory)],
                             cwd=str(ROOT), capture_output=True, text=True)
        summary = [line for line in out.stdout.splitlines()
                   if line.startswith(("total missing", "linkage coverage", "no missing", "summary:"))]
        results[loader] = summary
        print(f"=== {loader} ({len(jars)} jars) ===")
        print("\n".join(summary))
    (MATRIX / "scan.json").write_text(json.dumps(results, indent=2) + "\n")


def server_properties(directory):
    props = directory / "server.properties"
    existing = props.read_text() if props.exists() else ""
    for line in ("online-mode=false", "level-type=minecraft:flat", "generate-structures=false",
                 "spawn-protection=0", "difficulty=peaceful", "enforce-secure-profile=false"):
        key = line.split("=")[0]
        if any(l.startswith(key + "=") for l in existing.splitlines()):
            existing = "\n".join(line if l.startswith(key + "=") else l for l in existing.splitlines())
        else:
            existing += "\n" + line
    props.write_text(existing + "\n")


def boot_one(loader, jar, timeout):
    directory = MATRIX / "boot" / loader
    directory.mkdir(parents=True, exist_ok=True)
    server_properties(directory)
    mods = directory / "mods"
    if mods.exists():
        shutil.rmtree(mods)
    mods.mkdir()
    shutil.copy2(jar, mods / jar.name)
    log = MATRIX / "boot" / f"{loader}-{jar.stem[:60]}.log"
    port = {"fabric": 25701, "neoforge": 25702, "forge": 25703}[loader]
    cmd = [str(ROOT / "puzzle"), "--game-dir", str(directory), "--mods", str(mods),
           "--accept-eula", "--", "--nogui", "--port", str(port)]
    start = time.time()
    with open(log, "w") as out:
        process = subprocess.Popen(cmd, cwd=str(ROOT), stdout=out, stderr=subprocess.STDOUT,
                                   env=dev_env(), preexec_fn=os.setsid)
    try:
        deadline = time.time() + timeout
        ok = False
        while time.time() < deadline:
            if log.exists() and "Done (" in log.read_text(errors="ignore"):
                ok = True
                break
            if process.poll() is not None:
                break
            time.sleep(0.5)
    finally:
        if process.poll() is None:
            try:
                os.killpg(os.getpgid(process.pid), signal.SIGTERM)
            except Exception:
                pass
        try:
            process.wait(timeout=15)
        except Exception:
            try:
                os.killpg(os.getpgid(process.pid), signal.SIGKILL)
            except Exception:
                pass
    text = log.read_text(errors="ignore") if log.exists() else ""
    reason = "ok" if ok else ("crashed" if process.returncode not in (0, None) else "timeout")
    if not ok:
        for line in text.splitlines():
            if "Exception" in line or "Error" in line or "failed" in line:
                reason = line.strip()[:160]
                break
    return {"jar": jar.name, "ok": ok, "seconds": round(time.time() - start, 1), "reason": reason}


def build_class_index(jars):
    index = {}
    for source, jar in jars:
        try:
            with zipfile.ZipFile(jar) as z:
                for n in z.namelist():
                    if n.endswith(".class"):
                        index.setdefault(n[:-6].replace("/", "."), set()).add(jar.name)
        except Exception:
            pass
    return index


def stack_classes(text):
    classes = set()
    for line in text.splitlines():
        marker = "at "
        pos = line.find(marker)
        if pos < 0:
            continue
        frame = line[pos + len(marker):].strip()
        if frame.startswith("puzzle-game//"):
            frame = frame[len("puzzle-game//"):]
        elif frame.startswith("puzzle-game/"):
            frame = frame[len("puzzle-game/"):]
        elif "/" in frame and not frame.startswith("java."):
            pass
        name = frame.split("(")[0]
        if "/" in name or ":" in name:
            continue
        if name.startswith(("java.", "jdk.", "sun.", "com.mojang.", "net.minecraft.", "org.spongepowered.", "it.unimi.", "com.google.")):
            continue
        classes.add(name)
    return classes


def build_config_index(jars):
    index = {}
    for source, jar in jars:
        try:
            with zipfile.ZipFile(jar) as z:
                for n in z.namelist():
                    if n.endswith(".mixins.json"):
                        index.setdefault(n, set()).add(jar.name)
        except Exception:
            pass
    return index


def failing_configs(text):
    names = set()
    for line in text.splitlines():
        if "mixin/FATAL" not in line and "Mixin apply for mod" not in line:
            continue
        marker = "failed "
        start = line.find(marker)
        if start < 0:
            continue
        rest = line[start + len(marker):]
        if ".mixins.json" not in rest:
            continue
        name = rest.split(":")[0].strip()
        if name.endswith(".mixins.json"):
            names.add(name)
    return names


def auto_pack(args):
    import re as _re
    loaders = ["mixed"] if args.loader == "mixed" else (["fabric", "neoforge", "forge"] if args.loader == "all" else [args.loader])
    results = {}
    for loader in loaders:
        base_jars = []
        for source in ("fabric", "neoforge", "forge"):
            for jar in sorted(mods_dir(source).glob("*.jar")):
                base_jars.append((source, jar))
        excludes = [e.strip().lower() for e in getattr(args, "exclude", "").split(",") if e.strip()]
        if not getattr(args, "no_quarantine", False):
            quarantine_files = [MATRIX / "quarantine.txt"]
            quarantine_files.append(MATRIX / ("quarantine-client.txt" if getattr(args, "client", False)
                                              else "quarantine-server.txt"))
            quarantine_files.append(MATRIX / "disabled.txt")
            for quarantine_file in quarantine_files:
                if quarantine_file.is_file():
                    excludes += [line.strip().lower() for line in quarantine_file.read_text().splitlines()
                                 if line.strip() and not line.startswith("#")]
        if excludes:
            base_jars = [(s, j) for s, j in base_jars if not any(e in j.name.lower() for e in excludes)]
        config_index = build_config_index(base_jars)
        class_index = build_class_index(base_jars)
        quarantine = set()
        max_attempts = args.auto_quarantine
        pack_name = "mixed"
        for attempt in range(1, max_attempts + 1):
            jars = [(s, j) for s, j in base_jars if j.name not in quarantine]
            print(f"[auto] attempt {attempt}: {len(jars)} mods, quarantined={len(quarantine)}", flush=True)
            ok, text, seconds = run_pack_trial(jars, pack_name, args.timeout, 25804)
            discovered, initialized, failed_count = parse_mod_summary(text)
            results = {"attempts": attempt, "quarantined": sorted(quarantine), "booted": ok,
                       "seconds": seconds, "discovered": discovered,
                       "loaded": initialized, "failed": failed_count}
            if ok:
                print(f"[auto] booted after {attempt} attempt(s), loaded={results['loaded']}", flush=True)
                break
            configs = failing_configs(text)
            suspects = set()
            skip_prefixes = ("org.slf4j", "org.apache", "com.google", "io.netty", "com.mojang",
                             "net.fabricmc.fabric", "net.neoforged", "org.spongepowered",
                             "com.llamalad7", "it.unimi", "jdk.", "java.")
            for cls in stack_classes(text):
                if cls.startswith(skip_prefixes):
                    continue
                parts = cls.split(".")
                for i in range(len(parts), 0, -1):
                    candidate = ".".join(parts[:i])
                    jars = class_index.get(candidate)
                    if jars:
                        if len(jars) <= 3:
                            suspects |= jars
                        break
            if not suspects:
                for config in configs:
                    jars = config_index.get(config)
                    if jars and len(jars) <= 3:
                        suspects |= jars
            new = {s for s in suspects if s not in quarantine}
            print(f"[auto] failed; mixin configs={len(configs)} mapped={len(suspects)} new={len(new)}", flush=True)
            if not new:
                print("[auto] no further suspects; stopping", flush=True)
                break
            quarantine |= new
        (MATRIX / "pack-auto.json").write_text(json.dumps(results, indent=2) + "\n")


def parse_mod_summary(text):
    summary = re.search(r"\[Puzzle\] mod-summary discovered=(\d+) initialized=(\d+) failed=(\d+)", text)
    if summary:
        return int(summary.group(1)), int(summary.group(2)), int(summary.group(3))
    discovered_match = re.search(r"\| (\d+) mod\(s\)", text)
    discovered = int(discovered_match.group(1)) if discovered_match else 0
    failed_mods = set(m.group(1) for m in re.finditer(r"\[Puzzle\] mod (.+?) failed(?: in [^:]+)?:", text))
    failed_mods |= set(re.findall(r"\[Puzzle\] subscriber registration failed for (\S+?):", text))
    failed_mods |= set(re.findall(r"\[Puzzle\] entrypoint .+? of (\S+?) failed:", text))
    return discovered, max(0, discovered - len(failed_mods)), len(failed_mods)


def count_loaded(text):
    return parse_mod_summary(text)[1]


def run_pack_trial(jars, pack_name, timeout, port):
    import time as _time
    pack_dir = MATRIX / "packs" / pack_name
    game_dir = pack_dir / "game"
    pack_mods = pack_dir / "mods"
    game_dir.mkdir(parents=True, exist_ok=True)
    if pack_mods.exists():
        shutil.rmtree(pack_mods)
    pack_mods.mkdir(parents=True)
    for source, jar in jars:
        os.symlink(jar, pack_mods / f"{source}-{jar.name}")
    server_properties(game_dir)
    shutil.rmtree(game_dir / "world", ignore_errors=True)
    log = pack_dir / "server.log"
    try:
        stale = subprocess.run(["lsof", "-ti", f"tcp:{port}"], capture_output=True, text=True)
        for pid in stale.stdout.split():
            try:
                os.kill(int(pid), signal.SIGKILL)
            except Exception:
                pass
    except Exception:
        pass
    start = _time.time()
    with open(log, "w") as out:
        process = subprocess.Popen([str(ROOT / "puzzle"), "--game-dir", str(game_dir), "--mods", str(pack_mods),
                                    "--accept-eula", "--jvm-args", "-Xmx3G", "--", "--nogui", "--port", str(port)],
                                   cwd=str(ROOT), stdout=out, stderr=subprocess.STDOUT, env=dev_env(),
                                   preexec_fn=os.setsid)
    ok = False
    deadline = _time.time() + timeout
    while _time.time() < deadline:
        text = log.read_text(errors="ignore") if log.exists() else ""
        if "target=CLIENT" in text:
            if "[Puzzle] client-ready" in text and "Puzzle 0.1.0 |" in text:
                _time.sleep(4)
                if process.poll() is None and "[Puzzle] client-ready" in log.read_text(errors="ignore"):
                    ok = True
                break
        elif "Done (" in text:
            ok = True
            break
        if process.poll() is not None:
            break
        _time.sleep(1)
    if process.poll() is None:
        try:
            os.killpg(os.getpgid(process.pid), signal.SIGTERM)
        except Exception:
            pass
    try:
        process.wait(timeout=20)
    except Exception:
        try:
            os.killpg(os.getpgid(process.pid), signal.SIGKILL)
        except Exception:
            pass
    text = log.read_text(errors="ignore") if log.exists() else ""
    return ok, text, round(_time.time() - start, 1)


def pack(args):
    import re as _re
    if args.loader == "mixed":
        loaders = ["mixed"]
    elif args.loader == "all":
        loaders = ["fabric", "neoforge", "forge"]
    else:
        loaders = [args.loader]
    results = {}
    for loader in loaders:
        if args.loader == "mixed":
            jars = []
            for source in ("fabric", "neoforge", "forge"):
                selected = sorted(mods_dir(source).glob("*.jar"))
                if args.limit:
                    selected = selected[:args.limit]
                for jar in selected:
                    jars.append((source, jar))
        else:
            jars = [(loader, jar) for jar in sorted(mods_dir(loader).glob("*.jar"))]
        if not jars:
            continue
        excludes = [e.strip().lower() for e in getattr(args, "exclude", "").split(",") if e.strip()]
        if not getattr(args, "no_quarantine", False):
            quarantine_files = [MATRIX / "quarantine.txt"]
            quarantine_files.append(MATRIX / ("quarantine-client.txt" if getattr(args, "client", False)
                                              else "quarantine-server.txt"))
            quarantine_files.append(MATRIX / "disabled.txt")
            for quarantine_file in quarantine_files:
                if quarantine_file.is_file():
                    excludes += [line.strip().lower() for line in quarantine_file.read_text().splitlines()
                                 if line.strip() and not line.startswith("#")]
        if excludes:
            jars = [(src, jar) for src, jar in jars
                    if not any(e in jar.name.lower() for e in excludes)]
        if not jars:
            continue
        pack_name = "mixed" if args.loader == "mixed" else loader
        pack_dir = MATRIX / "packs" / pack_name
        game_dir = pack_dir / "game"
        pack_mods = pack_dir / "mods"
        game_dir.mkdir(parents=True, exist_ok=True)
        if pack_mods.exists():
            shutil.rmtree(pack_mods)
        pack_mods.mkdir(parents=True)
        for source, jar in jars:
            name = jar.name if args.loader != "mixed" else f"{source}-{jar.name}"
            os.symlink(jar, pack_mods / name)
        server_properties(game_dir)
        # Fresh world per run: avoids stale session locks and makes results deterministic.
        shutil.rmtree(game_dir / "world", ignore_errors=True)
        log = pack_dir / ("client.log" if args.client else "server.log")
        port = {"fabric": 25801, "neoforge": 25802, "forge": 25803, "mixed": 25804}[pack_name]
        cmd = [str(ROOT / "puzzle"), "--game-dir", str(game_dir), "--mods", str(pack_mods),
               "--accept-eula", "--jvm-args", "-Xmx3G"]
        if args.client:
            cmd += ["--target", "client"]
        else:
            cmd += ["--", "--nogui", "--port", str(port)]
        try:
            stale = subprocess.run(["lsof", "-ti", f"tcp:{port}"], capture_output=True, text=True)
            for pid in stale.stdout.split():
                try:
                    os.kill(int(pid), signal.SIGKILL)
                except Exception:
                    pass
        except Exception:
            pass
        print(f"[pack:{pack_name}] starting {len(jars)} mods ...", flush=True)
        start = time.time()
        with open(log, "w") as out:
            process = subprocess.Popen(cmd, cwd=str(ROOT), stdout=out, stderr=subprocess.STDOUT,
                                       env=dev_env(), preexec_fn=os.setsid)
        marker = "[Puzzle] client-ready" if args.client else "Done ("
        ok = False
        try:
            deadline = time.time() + args.timeout
            while time.time() < deadline:
                text = log.read_text(errors="ignore") if log.exists() else ""
                if marker in text:
                    if args.client:
                        time.sleep(4)
                        ok = process.poll() is None and marker in log.read_text(errors="ignore")
                    else:
                        ok = True
                    break
                if process.poll() is not None:
                    break
                time.sleep(1)
        finally:
            if process.poll() is None:
                try:
                    os.killpg(os.getpgid(process.pid), signal.SIGTERM)
                except Exception:
                    pass
            try:
                process.wait(timeout=20)
            except Exception:
                try:
                    os.killpg(os.getpgid(process.pid), signal.SIGKILL)
                except Exception:
                    pass
        text = log.read_text(errors="ignore") if log.exists() else ""
        discovered, initialized, summary_failed = parse_mod_summary(text)
        failures = _re.findall(r"\[Puzzle\] mod (.+?) failed(?: in [^:]+)?: (.+)", text)
        for mod_id in _re.findall(r"\[Puzzle\] subscriber registration failed for (\S+?):", text):
            failures.append((mod_id, "subscriber registration failed"))
        if "without triggering mod initialisation" in text:
            failures.append(("(bootstrap)", "mod initialisation hook never fired"))
        results[pack_name] = {
            "mods": len(jars), "booted": ok, "seconds": round(time.time() - start, 1),
            "discovered": discovered, "loaded": initialized,
            "failed": max(summary_failed, len(failures)),
            "first_failures": [{"mod": m, "reason": r[:160]} for m, r in failures[:8]],
        }
        print(f"[pack:{pack_name}] booted={ok} discovered={discovered} loaded={initialized} "
              f"failed={results[pack_name]['failed']} ({results[pack_name]['seconds']}s)", flush=True)
        for m, r in failures[:5]:
            print(f"   - {m}: {r[:120]}", flush=True)
    (MATRIX / ("pack-client.json" if args.client else "pack-server.json")).write_text(
        json.dumps(results, indent=2) + "\n")


def boot(args):
    loaders = [args.loader] if args.loader != "all" else ["fabric", "neoforge", "forge"]
    results = {}
    for loader in loaders:
        jars = sorted(mods_dir(loader).glob("*.jar"))
        if args.limit:
            jars = jars[:args.limit]
        print(f"=== boot testing {len(jars)} {loader} mods ===", flush=True)
        rows = []
        for index, jar in enumerate(jars, 1):
            row = boot_one(loader, jar, args.timeout)
            rows.append(row)
            print(f"  [{loader}] {index}/{len(jars)} {jar.name[:50]} -> "
                  f"{'OK' if row['ok'] else 'FAIL'} ({row['seconds']}s) {row['reason'][:80]}", flush=True)
        results[loader] = rows
        passed = sum(1 for r in rows if r["ok"])
        print(f"  {loader}: {passed}/{len(rows)} booted", flush=True)
    (MATRIX / "boot.json").write_text(json.dumps(results, indent=2) + "\n")


def main():
    parser = argparse.ArgumentParser()
    sub = parser.add_subparsers(dest="command", required=True)

    fetch_parser = sub.add_parser("fetch")
    fetch_parser.add_argument("--fabric", type=int, default=80)
    fetch_parser.add_argument("--neoforge", type=int, default=70)
    fetch_parser.add_argument("--forge", type=int, default=50)
    fetch_parser.set_defaults(func=fetch)

    scan_parser = sub.add_parser("scan")
    scan_parser.set_defaults(func=scan)

    pack_parser = sub.add_parser("pack")
    pack_parser.add_argument("--loader", default="all")
    pack_parser.add_argument("--client", action="store_true")
    pack_parser.add_argument("--timeout", type=int, default=600)
    pack_parser.add_argument("--limit", type=int, default=0)
    pack_parser.add_argument("--exclude", default="")
    pack_parser.add_argument("--auto-quarantine", type=int, default=0)
    pack_parser.add_argument("--no-quarantine", action="store_true")
    pack_parser.set_defaults(func=pack)

    boot_parser = sub.add_parser("boot")
    boot_parser.add_argument("--loader", default="all")
    boot_parser.add_argument("--limit", type=int, default=0)
    boot_parser.add_argument("--timeout", type=int, default=90)
    boot_parser.set_defaults(func=boot)

    args = parser.parse_args()
    if getattr(args, "auto_quarantine", 0) and args.command == "pack":
        auto_pack(args)
    else:
        args.func(args)


if __name__ == "__main__":
    main()
