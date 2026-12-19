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
"""AUTO Puzzle: hand a task file to the in-game local automation agent and assert its log."""
import argparse, os, shutil, subprocess, sys, time
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
GAME = Path("/tmp/puzzle-autopuzzle/game")
INSTANCE = Path("/Users/e4mc/Library/Application Support/ModrinthApp/meta/versions/1.21.1-puzzle")

def prepare(save: str) -> None:
    GAME.mkdir(parents=True, exist_ok=True)
    src, dst = INSTANCE / "saves" / save, GAME / "saves" / save
    if src.is_dir() and not dst.exists():
        shutil.copytree(src, dst)
    options = GAME / "options.txt"
    keep = {}
    if options.exists():
        keep = dict(l.split(":", 1) for l in options.read_text().splitlines() if ":" in l)
    keep.update({"soundCategory_master": "0.0", "soundCategory_music": "0.0",
                 "soundCategory_records": "0.0", "onboardAccessibility": "false"})
    options.write_text("\n".join(f"{k}:{v}" for k, v in keep.items()) + "\n")

def main() -> int:
    p = argparse.ArgumentParser()
    p.add_argument("task")
    p.add_argument("--save", default="新的世界")
    p.add_argument("--timeout", type=int, default=420)
    a = p.parse_args()
    prepare(a.save)
    log = Path("/tmp/puzzle-autopuzzle/session.log"); log.parent.mkdir(parents=True, exist_ok=True)
    env = dict(os.environ); env["JAVA_TOOL_OPTIONS"] = f"-Dpuzzle.autopuzzle={Path(a.task).resolve()}"
    cmd = [str(ROOT / "puzzle"), "--target", "client", "--game-dir", str(GAME),
           "--mods", str(INSTANCE / "mods"), "--accept-eula", "--",
           "--quickPlaySingleplayer", a.save]
    with log.open("wb") as out, subprocess.Popen(cmd, cwd=ROOT, env=env, stdout=out, stderr=subprocess.STDOUT) as proc:
        started = time.time()
        while proc.poll() is None and time.time() - started < a.timeout:
            time.sleep(1)
        if proc.poll() is None:
            proc.kill(); print("[AUTO Puzzle] TIMEOUT"); return 124
    text = log.read_text(errors="replace")
    lines = [l for l in text.splitlines() if "AUTO Puzzle" in l or "Game crashed" in l]
    for l in lines[-50:]: print(l.split("[AUTO Puzzle] ", 1)[-1])
    bad = [l for l in lines if "AUTO Puzzle] FAIL" in l or "Game crashed" in l]
    print("[AUTO Puzzle]", "FAIL" if bad or proc.returncode not in (0,) else "PASS", f"(exit={proc.returncode})")
    return 1 if bad or proc.returncode not in (0,) else 0

if __name__ == "__main__":
    sys.exit(main())
