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
"""Launch Puzzle from SCL (Sky Craft Launcher) or any external launcher.

SCL owns: root dir (versions/libraries/assets), instance dir (mods/saves), account.
Puzzle owns: this repo (puzzle.jar + libs) and the game/JVM wiring.

Usage:
  python3 tools/scl_launch.py --root DIR --instance DIR --version-id 1.21.1-fabric \
      --username Steve [--uuid ...] [--token ...] [--java ...] [--dry-run]
"""
from __future__ import annotations

import argparse
import json
import os
import pathlib
import shlex
import signal
import subprocess
import sys
import zipfile

ROOT = pathlib.Path(__file__).resolve().parent.parent


def find_java(explicit: str | None) -> str:
    if explicit:
        return explicit
    for key in ("PUZZLE_JAVA_HOME", "JAVA_HOME"):
        value = os.environ.get(key)
        if value and (pathlib.Path(value) / "bin" / "java").exists():
            return str(pathlib.Path(value) / "bin" / "java")
    best, best_major = None, 0
    for base in ("/Library/Java/JavaVirtualMachines/*/Contents/Home", "/usr/lib/jvm/*", "/opt/java/*"):
        for home in pathlib.Path("/").glob(base.lstrip("/")):
            java = home / "bin" / "java"
            if not java.exists():
                continue
            try:
                out = subprocess.run([str(java), "-version"], capture_output=True, text=True).stderr
            except OSError:
                continue
            import re
            match = re.search(r'version "(\d+)', out)
            if match and int(match.group(1)) >= 21 and int(match.group(1)) > best_major:
                best, best_major = str(java), int(match.group(1))
    return best or "java"


def build(args) -> list[str]:
    root = pathlib.Path(args.root).expanduser().resolve()
    instance = pathlib.Path(args.instance).expanduser().resolve()
    version_dir = root / "versions" / args.version_id
    version_json = version_dir / f"{args.version_id}.json"
    client_jar = version_dir / f"{args.version_id}.jar"
    home = pathlib.Path(args.puzzle_home).expanduser().resolve() if args.puzzle_home else ROOT
    def usable(path: pathlib.Path) -> bool:
        try:
            with zipfile.ZipFile(path) as archive:
                return archive.testzip() is None
        except Exception:
            return False

    candidates = [home / "build" / "puzzle.jar", home / "puzzle.jar"]
    jar = next((path for path in candidates if path.is_file() and usable(path)), None)
    if jar is None:
        jar = next((path for path in candidates if path.is_file()), None)
    if jar is None:
        raise SystemExit(f"puzzle jar not found under {home}")
    if not usable(jar):
        raise SystemExit(f"puzzle jar is not a readable archive (still building?): {jar}")
    if not version_json.is_file():
        raise SystemExit(f"version json not found: {version_json}")

    java = find_java(args.java)
    command = [java]
    command += args.jvm_arg
    command += [
        f"-Dpuzzle.home={home}",
        f"-Dpuzzle.gameDir={instance}",
        "-cp", f"{jar}{os.pathsep}{home / 'libs' / '*'}",
        "dev.puzzle.launch.Launch",
        "--game-dir", str(instance),
        "--mods", str(instance / "mods"),
        "--target", "client",
        "--mc", args.mc,
        "--version-json", str(version_json),
        "--client-jar", str(client_jar),
        "--libraries-dir", str(root / "libraries"),
        "--assets-dir", str(root / "assets"),
        "--username", args.username,
        "--uuid", args.uuid or "00000000000000000000000000000000",
        "--access-token", args.token or "0",
        "--user-type", args.user_type,
    ]
    # JVM args (memory, -D properties) must also reach the stage-2 game JVM.
    for jvm_arg in args.jvm_arg:
        command += ["--jvm-args", jvm_arg]
    command += ["--"]
    command += args.game_arg
    return command


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--root", required=True, help="SCL root (versions/libraries/assets)")
    parser.add_argument("--instance", required=True, help="instance dir (mods/saves/logs)")
    parser.add_argument("--version-id", required=True)
    parser.add_argument("--username", default="Player")
    parser.add_argument("--uuid", default=None)
    parser.add_argument("--token", default=None)
    parser.add_argument("--user-type", default="msa")
    parser.add_argument("--mc", default="1.21.1")
    parser.add_argument("--java", default=None)
    parser.add_argument("--puzzle-home", default=None)
    parser.add_argument("--jvm-arg", action="append", default=[])
    parser.add_argument("--game-arg", action="append", default=[])
    parser.add_argument("--dry-run", action="store_true")
    parser.add_argument("--prepare-only", action="store_true",
                        help="resolve/download/deobfuscate only, do not start the game")
    # SCL passes values separately (e.g. `--jvm-arg -Xmx2G`); argparse would treat `-Xmx2G`
    # as an option. Normalize those pairs to `--opt=value`.
    raw = sys.argv[1:]
    normalized: list[str] = []
    i = 0
    while i < len(raw):
        if raw[i] in ("--jvm-arg", "--game-arg") and i + 1 < len(raw) and raw[i + 1].startswith("-"):
            normalized.append(raw[i] + "=" + raw[i + 1])
            i += 2
        else:
            normalized.append(raw[i])
            i += 1
    args = parser.parse_args(normalized)

    command = build(args)
    if args.prepare_only:
        command.insert(command.index("--game-dir"), "--prepare-only")
    if args.dry_run:
        print(json.dumps(command, ensure_ascii=False, indent=1))
        return 0
    instance = pathlib.Path(args.instance).expanduser().resolve()
    instance.mkdir(parents=True, exist_ok=True)
    print("[SCL] " + " ".join(shlex.quote(part) for part in command), flush=True)
    process = subprocess.Popen(command, cwd=str(instance))

    def forward(signum, _frame):
        # SCL stops the wrapper (SIGTERM); forward to the game JVM so it does not leak.
        try:
            process.terminate()
        except Exception:
            pass

    for sig in (signal.SIGTERM, signal.SIGINT, getattr(signal, "SIGHUP", signal.SIGTERM)):
        try:
            signal.signal(sig, forward)
        except (ValueError, OSError):
            pass
    try:
        return process.wait()
    except KeyboardInterrupt:
        forward(signal.SIGINT, None)
        return process.wait()


if __name__ == "__main__":
    sys.exit(main())
