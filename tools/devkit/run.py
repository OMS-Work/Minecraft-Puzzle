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
"""Developer kit: run a scripted Puzzle client session and assert the outcome.

Usage:
  tools/devkit/run.py tools/devkit/scripts/creative-tabs.txt --save "新的世界"

Environment:
  PUZZLE_META           Launcher meta directory (defaults to the platform Modrinth meta path).
  PUZZLE_INSTANCE       Pack instance directory (defaults to <meta>/versions/1.21.1-puzzle).
  PUZZLE_DEVKIT_HOME    Devkit working directory (defaults to %TEMP%/puzzle-devkit on Windows,
                        /tmp/puzzle-devkit elsewhere).
  PUZZLE_BASH           Bash executable used to launch the `puzzle` wrapper on Windows.
"""
import argparse
import os
import platform
import shutil
import subprocess
import sys
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
IS_WINDOWS = os.name == "nt"


def _normalize_path(value: str) -> str:
    """Convert Git Bash paths (/d/foo) passed through env to native Windows paths."""
    if IS_WINDOWS and len(value) >= 3 and value[0] == "/" and value[2] == "/" and value[1].isalpha():
        return value[1].upper() + ":/" + value[3:]
    return value


def _find_bash() -> str:
    candidates = []
    if os.environ.get("PUZZLE_BASH"):
        candidates.append(os.environ["PUZZLE_BASH"])
    git = shutil.which("git")
    if git:
        candidates.append(str(Path(git).resolve().parent.parent / "bin" / "bash.exe"))
    candidates.extend([
        "D:/dev/Runtime/CLI/Git/bin/bash.exe",
        "C:/Program Files/Git/bin/bash.exe",
        shutil.which("bash") or "",
    ])
    for candidate in candidates:
        if candidate and Path(_normalize_path(candidate)).is_file():
            return _normalize_path(candidate)
    return "bash"


def _devkit_home() -> Path:
    override = os.environ.get("PUZZLE_DEVKIT_HOME")
    if override:
        return Path(_normalize_path(override))
    if IS_WINDOWS:
        temp = os.environ.get("TEMP") or os.environ.get("TMP")
        base = Path(temp) if temp else Path.home()
        return base / "puzzle-devkit"
    return Path("/tmp/puzzle-devkit")


def _meta_dir() -> Path:
    override = os.environ.get("PUZZLE_META")
    if override:
        return Path(_normalize_path(override))
    home = Path.home()
    system = platform.system()
    if system == "Darwin":
        return home / "Library/Application Support/ModrinthApp/meta"
    if system == "Windows":
        appdata = os.environ.get("APPDATA") or str(home / "AppData/Roaming")
        return Path(appdata) / "ModrinthApp/meta"
    return home / ".local/share/ModrinthApp/meta"


def _instance_dir(meta: Path) -> Path:
    override = os.environ.get("PUZZLE_INSTANCE")
    if override:
        return Path(_normalize_path(override))
    return meta / "versions" / "1.21.1-puzzle"


GAME = _devkit_home() / "game"
INSTANCE = _instance_dir(_meta_dir())


def prepare(save: str) -> None:
    GAME.mkdir(parents=True, exist_ok=True)
    src = INSTANCE / "saves" / save
    dst = GAME / "saves" / save
    if src.is_dir() and not dst.exists():
        shutil.copytree(src, dst)
    options = GAME / "options.txt"
    keys = {
        "soundCategory_master": "0.0",
        "soundCategory_music": "0.0",
        "soundCategory_records": "0.0",
        "onboardAccessibility": "false",
        "fov": "0.0",
        "renderDistance": "6",
        "graphicsMode": "0",
    }
    lines = []
    if options.exists():
        lines = [line for line in options.read_text().splitlines()
                 if line.split(":")[0] not in keys]
    lines += [f"{key}:{value}" for key, value in keys.items()]
    options.write_text("\n".join(lines) + "\n")


def _launcher() -> list:
    script = str(ROOT / "puzzle")
    if IS_WINDOWS:
        return [_find_bash(), Path(script).as_posix()]
    return [script]


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("script")
    parser.add_argument("--save", default="新的世界")
    parser.add_argument("--timeout", type=int, default=420)
    parser.add_argument("--no-world", action="store_true")
    parser.add_argument("--mods")
    parser.add_argument("--version-json")
    parser.add_argument("--client-jar")
    parser.add_argument("--libraries-dir")
    parser.add_argument("--assets-dir")
    args = parser.parse_args()
    prepare(args.save)
    log = _devkit_home() / "session.log"
    log.parent.mkdir(parents=True, exist_ok=True)
    env = dict(os.environ)
    env.setdefault("PUZZLE_META", str(_meta_dir()))
    extra = env.get("JAVA_TOOL_OPTIONS", "")
    env["JAVA_TOOL_OPTIONS"] = f"-Dpuzzle.debug.devkit={Path(args.script).resolve()}" + (
        f" {extra}" if extra else "")
    command = _launcher() + ["--target", "client",
        "--game-dir", str(GAME), "--mods", str(Path(args.mods) if args.mods else INSTANCE / "mods"),
        "--accept-eula"]
    if args.version_json:
        command += ["--version-json", args.version_json]
    if args.client_jar:
        command += ["--client-jar", args.client_jar]
    if args.libraries_dir:
        command += ["--libraries-dir", args.libraries_dir]
    if args.assets_dir:
        command += ["--assets-dir", args.assets_dir]
    if not args.no_world:
        command += ["--", "--quickPlaySingleplayer", args.save]
    print("[devkit]", " ".join(command))
    with log.open("wb") as out:
        with subprocess.Popen(command, cwd=ROOT, env=env, stdout=out, stderr=subprocess.STDOUT) as process:
            started = time.time()
            while process.poll() is None and time.time() - started < args.timeout:
                time.sleep(1)
            if process.poll() is None:
                process.kill()
                print("[devkit] TIMEOUT", args.timeout)
                return 124
    text = log.read_text(errors="replace")
    lines = [line for line in text.splitlines()
             if "devkit:" in line or "Game crashed" in line or "crash-reports" in line]
    for line in lines[-40:]:
        print(line.replace("[Puzzle] ", ""))
    failures = [line for line in lines if "devkit: FAIL" in line or "Game crashed" in line]
    print("[devkit]", "FAIL" if failures or process.returncode not in (0, 2) else "PASS",
          f"(exit={process.returncode}, {len(text.splitlines())} log lines)")
    return 1 if failures or process.returncode not in (0, 2) else 0


if __name__ == "__main__":
    sys.exit(main())
