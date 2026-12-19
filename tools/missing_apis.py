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
"""Scan matrix mods for referenced NeoForge/Fabric API classes that Puzzle does not provide."""
from __future__ import annotations

import argparse
import collections
import json
import struct
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MATRIX = ROOT / "matrix" / "mods"
OUT = ROOT / "matrix" / "missing-apis.md"
JSON = ROOT / "matrix" / "missing-apis.json"
PREFIXES = ("net/neoforged/", "net/minecraftforge/", "dev/architectury/", "dan200/")


def parse_class_refs(data: bytes) -> set[str]:
    if data[:4] != b"\xca\xfe\xba\xbe":
        return set()
    pos = 8
    count = struct.unpack(">H", data[pos:pos + 2])[0]
    pos += 2
    pool: list = [None] * count
    tags = [0] * count
    i = 1
    while i < count:
        tag = data[pos]
        pos += 1
        tags[i] = tag
        try:
            if tag == 1:
                ln = struct.unpack(">H", data[pos:pos + 2])[0]
                pos += 2
                pool[i] = data[pos:pos + ln].decode("utf-8", "replace")
                pos += ln
            elif tag in (3, 4):
                pos += 4
            elif tag in (5, 6):
                pos += 8
                i += 1
            elif tag in (7, 8, 16, 19, 20):
                pool[i] = struct.unpack(">H", data[pos:pos + 2])
                pos += 2
            elif tag in (9, 10, 11, 12, 17, 18):
                pool[i] = struct.unpack(">HH", data[pos:pos + 4])
                pos += 4
            elif tag == 15:
                pos += 3
            else:
                return set()
        except Exception:
            return set()
        i += 1

    def utf(idx):
        v = pool[idx] if 0 < idx < count else None
        return v if isinstance(v, str) else None

    refs = set()
    for idx in range(1, count):
        if tags[idx] == 7 and isinstance(pool[idx], tuple):
            name = utf(pool[idx][0])
            if name and name.startswith(PREFIXES):
                refs.add(name)
    return refs


def provided(game_jar: Path | None = None) -> set[str]:
    result = set()
    jars = [ROOT / "build" / "puzzle.jar",
            ROOT / "matrix" / "packs" / "mixed" / "game" / ".puzzle" / "game"
            / "minecraft-1.21.1-mojmap.jar",
            ROOT / "run-mixed" / ".puzzle" / "game" / "minecraft-1.21.1-mojmap.jar",
            ROOT / "run-test" / ".puzzle" / "game" / "minecraft-1.21.1-mojmap.jar"]
    if game_jar is not None:
        jars.append(game_jar)
    for jar in jars:
        if jar.is_file():
            with zipfile.ZipFile(jar) as z:
                result.update(n[:-6] for n in z.namelist() if n.endswith(".class"))
    return result


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--limit", type=int, default=60)
    parser.add_argument("--mods", type=Path, default=MATRIX, help="directory of mod jars to scan")
    parser.add_argument("--game-jar", type=Path, default=None, help="extra game jar to treat as provided")
    args = parser.parse_args()

    OUT.parent.mkdir(parents=True, exist_ok=True)
    have = provided(args.game_jar)
    missing: dict[str, set[str]] = collections.defaultdict(set)
    mods_dir = args.mods if args.mods.is_absolute() else ROOT / args.mods
    for jar in mods_dir.rglob("*.jar"):
        try:
            with zipfile.ZipFile(jar) as z:
                for name in z.namelist():
                    if not name.endswith(".class"):
                        continue
                    for ref in parse_class_refs(z.read(name)):
                        if ref not in have:
                            missing[ref].add(jar.name)
        except Exception:
            continue

    ranked = sorted(missing.items(), key=lambda item: (-len(item[1]), item[0]))
    lines = ["# Missing API classes (referenced by matrix mods)", "",
             f"total: {len(ranked)}", ""]
    for ref, jars in ranked[:args.limit]:
        lines.append(f"- `{ref.replace('/', '.')}` (used by {len(jars)}): "
                     + ", ".join(sorted(jars)[:3]))
    OUT.write_text("\n".join(lines) + "\n")
    JSON.write_text(json.dumps({k: sorted(v) for k, v in ranked}, indent=1) + "\n")
    print(f"{len(ranked)} missing classes -> {OUT.relative_to(ROOT)}")
    for ref, jars in ranked[:args.limit]:
        print(f"{len(jars):3d}  {ref}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
