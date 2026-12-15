#!/usr/bin/env python3
# Puzzle — Copyright (C) 2026 OMS Work! — AGPL-3.0-or-later + commercial license (see COMMERCIAL.md). WIP / incomplete.
"""Developer kit: run a scripted Puzzle client session and assert the outcome.

Usage:
  tools/devkit/run.py tools/devkit/scripts/creative-tabs.txt --save "新的世界"
"""
import argparse
import os
import shutil
import subprocess
import sys
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
GAME = Path("/tmp/puzzle-devkit/game")
INSTANCE = Path("/Users/e4mc/Library/Application Support/ModrinthApp/meta/versions/1.21.1-puzzle")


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
        lines = [l for l in options.read_text().splitlines() if l.split(":")[0] not in keys]
    lines += [f"{k}:{v}" for k, v in keys.items()]
    options.write_text("\n".join(lines) + "\n")


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("script")
    parser.add_argument("--save", default="新的世界")
    parser.add_argument("--timeout", type=int, default=420)
    parser.add_argument("--no-world", action="store_true")
    args = parser.parse_args()
    prepare(args.save)
    log = Path("/tmp/puzzle-devkit/session.log")
    log.parent.mkdir(parents=True, exist_ok=True)
    env = dict(os.environ)
    extra = env.get("JAVA_TOOL_OPTIONS", "")
    env["JAVA_TOOL_OPTIONS"] = f"-Dpuzzle.debug.devkit={Path(args.script).resolve()}" + (f" {extra}" if extra else "")
    command = [
        str(ROOT / "puzzle"), "--target", "client",
        "--game-dir", str(GAME), "--mods", str(INSTANCE / "mods"), "--accept-eula",
    ]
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
    lines = [l for l in text.splitlines() if "devkit:" in l or "Game crashed" in l or "crash-reports" in l]
    for line in lines[-40:]:
        print(line.replace("[Puzzle] ", ""))
    failures = [l for l in lines if "devkit: FAIL" in l or "Game crashed" in l]
    print("[devkit]", "FAIL" if failures or process.returncode not in (0, 2) else "PASS",
          f"(exit={process.returncode}, {len(text.splitlines())} log lines)")
    return 1 if failures or process.returncode not in (0, 2) else 0


if __name__ == "__main__":
    sys.exit(main())
