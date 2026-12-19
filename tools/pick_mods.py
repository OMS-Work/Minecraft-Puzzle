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
"""Pick 1.21.1 mods from external pools that are not yet in the matrix.

Reads metadata only (no game launch). Use --copy to add candidates to matrix/mods/<platform>/.
"""
from __future__ import annotations

import argparse
import json
import re
import shutil
try:
    import tomllib
except ModuleNotFoundError:  # Python < 3.11
    tomllib = None
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MATRIX = ROOT / "matrix" / "mods"
DEFAULT_POOLS = [
    Path.home() / "Library/Application Support/ModrinthApp/profiles",
]
SUPPORTED = {"1.21.1"}
MC_RANGE = re.compile(r"1\.21(?:\.1)?")


def jar_meta(jar: Path) -> dict | None:
    try:
        with zipfile.ZipFile(jar) as z:
            names = set(z.namelist())
            if "fabric.mod.json" in names:
                meta = json.loads(z.read("fabric.mod.json"))
                depends = meta.get("depends") or {}
                minecraft = str(depends.get("minecraft", ""))
                return {
                    "id": meta.get("id"),
                    "version": meta.get("version"),
                    "platform": "fabric",
                    "minecraft": minecraft,
                    "name": (meta.get("name") or meta.get("id") or ""),
                }
            for toml_name, platform in (("META-INF/neoforge.mods.toml", "neoforge"),
                                        ("META-INF/mods.toml", "forge")):
                if toml_name not in names:
                    continue
                text = z.read(toml_name).decode("utf-8", "ignore")
                if tomllib is not None:
                    data = tomllib.loads(text)
                    mods = data.get("mods") or []
                    if not mods:
                        return None
                    mod = mods[0]
                    deps = mod.get("dependencies") or {}
                    ranges = [str(dep.get("versionRange", ""))
                              for dep in (deps.get("minecraft") or [])]
                    return {
                        "id": mod.get("modId"),
                        "version": mod.get("version"),
                        "platform": platform,
                        "minecraft": " ".join(ranges),
                        "name": mod.get("displayName") or mod.get("modId") or "",
                    }
                mod = _toml_lite(text)
                if not mod:
                    return None
                mod["platform"] = platform
                return mod
    except Exception:
        return None
    return None


def _toml_lite(text: str) -> dict | None:
    """Fallback for Python < 3.11: enough TOML to read mod id/version and the MC range."""
    mod_id = re.search(r'^\s*modId\s*=\s*"([^"]+)"', text, re.M)
    if not mod_id:
        return None
    version = re.search(r'^\s*version\s*=\s*"([^"]+)"', text, re.M)
    display = re.search(r'^\s*displayName\s*=\s*"([^"]*)"', text, re.M)
    ranges = []
    for block in re.findall(r"\[\[dependencies\.[^\]]+\]\](.*?)(?=\n\[\[|\Z)", text, re.S):
        if re.search(r'modId\s*=\s*"minecraft"', block):
            ranges.extend(re.findall(r'versionRange\s*=\s*"([^"]*)"', block))
    return {
        "id": mod_id.group(1),
        "version": version.group(1) if version else "?",
        "minecraft": " ".join(ranges),
        "name": display.group(1) if display else mod_id.group(1),
    }


def existing_ids() -> set[str]:
    ids = set()
    for jar in MATRIX.rglob("*.jar"):
        meta = jar_meta(jar)
        if meta and meta.get("id"):
            ids.add(str(meta["id"]).lower())
    return ids


def _ver(text: str) -> tuple:
    return tuple(int(part) for part in re.findall(r"\d+", text)[:3]) or (0,)


def _covers_1211(mc: str) -> bool:
    if "1.21.1" in mc:
        return True
    for match in re.finditer(r"([\[\]()])\s*([0-9][0-9.]*)\s*,\s*([0-9][0-9.]*)?\s*([\[\]()])", mc):
        lower, upper = _ver(match.group(2)), _ver(match.group(3) or "999")
        if lower <= _ver("1.21.1") < upper:
            return True
    return ">1.21.1" in mc or ">1.21" in mc


def is_1211(meta: dict, jar: Path) -> bool:
    mc = (meta.get("minecraft") or "").strip()
    if not mc:
        return "1.21.1" in jar.name
    return _covers_1211(mc)


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--pool", action="append", default=None)
    parser.add_argument("--limit", type=int, default=20)
    parser.add_argument("--copy", action="store_true")
    parser.add_argument("--json", action="store_true")
    parser.add_argument("--skip-file", default=None, help="ids already sampled before")
    args = parser.parse_args()

    pools = [Path(p) for p in (args.pool or DEFAULT_POOLS)]
    have = existing_ids()
    if args.skip_file:
        have |= {line.strip().lower() for line in Path(args.skip_file).read_text().splitlines()
                 if line.strip()}
    seen: dict[str, dict] = {}
    for pool in pools:
        if not pool.is_dir():
            continue
        for jar in pool.rglob("mods/*.jar"):
            meta = jar_meta(jar)
            if not meta or not meta.get("id") or not is_1211(meta, jar):
                continue
            mod_id = str(meta["id"]).lower()
            if mod_id in have or mod_id in seen:
                continue
            meta["jar"] = str(jar)
            seen[mod_id] = meta
            if len(seen) >= args.limit:
                break
        if len(seen) >= args.limit:
            break

    candidates = list(seen.values())
    if args.json:
        print(json.dumps(candidates, indent=2, ensure_ascii=False))
    else:
        for meta in candidates:
            print(f'{meta["platform"]:9s} {meta["id"]:32s} {meta.get("version", "?"):16s} '
                  f'{(meta.get("minecraft") or "?")[:24]:24s} {Path(meta["jar"]).name}')

    if args.copy and candidates:
        for meta in candidates:
            target = MATRIX / meta["platform"]
            target.mkdir(parents=True, exist_ok=True)
            shutil.copy2(meta["jar"], target / Path(meta["jar"]).name)
        print(f"copied {len(candidates)} jars into {MATRIX}", flush=True)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
