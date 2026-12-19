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
"""Offline compatibility ledger: what would Puzzle do with a given mods folder?

Classifies each jar by metadata and counts API references that Puzzle does not provide yet.
No game launch, read-only.
"""
import json
import re
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PUZZLE_JAR = ROOT / "build" / "puzzle.jar"
GAME_JAR = ROOT / "run-test" / ".puzzle" / "game" / "minecraft-1.21.1-mojmap.jar"
PREFIXES = ("net/neoforged/", "net/minecraftforge/", "net/fabricmc/")
NAME_CHARS = re.compile(rb"[A-Za-z0-9_/$]+")


def provided_classes():
    provided = set()
    for jar in (PUZZLE_JAR, GAME_JAR):
        if not jar.is_file():
            continue
        with zipfile.ZipFile(jar) as z:
            for name in z.namelist():
                if name.endswith(".class"):
                    provided.add(name[:-6].encode())
    return provided


def classify(z):
    names = set(z.namelist())
    if "fabric.mod.json" in names:
        return "fabric"
    if "META-INF/neoforge.mods.toml" in names:
        return "neoforge"
    if "META-INF/mods.toml" in names:
        return "forge"
    if "META-INF/puzzle.mod.json" in names:
        return "puzzle"
    return "unknown"


def scan_refs(z, provided):
    missing = {}
    stats = {"total": 0, "provided": 0}
    for name in z.namelist():
        if not name.endswith(".class"):
            continue
        data = z.read(name)
        for prefix in PREFIXES:
            start = 0
            token = prefix.encode()
            while True:
                index = data.find(token, start)
                if index < 0:
                    break
                match = NAME_CHARS.match(data, index)
                start = index + len(token)
                if not match:
                    continue
                ref = match.group(0)
                stats["total"] += 1
                if ref in provided:
                    stats["provided"] += 1
                else:
                    missing[ref.decode(errors="ignore")] = missing.get(ref.decode(errors="ignore"), 0) + 1
    return missing, stats


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    budget = None
    for a in sys.argv[1:]:
        if a.startswith("--max-missing="):
            budget = int(a.split("=", 1)[1])
    mods = Path(args[0]) if args else None
    if not mods or not mods.is_dir():
        print("usage: compat_scan.py <mods-dir>")
        return 2
    provided = provided_classes()
    rows = []
    totals = {}
    aggregate = {}
    total_refs = 0
    provided_refs = 0
    for jar in sorted(mods.glob("*.jar")):
        try:
            with zipfile.ZipFile(jar) as z:
                platform = classify(z)
                missing, stats = scan_refs(z, provided)
        except Exception as exc:
            rows.append((jar.name, "error", -1, str(exc)[:60]))
            continue
        totals[platform] = totals.get(platform, 0) + 1
        for ref, count in missing.items():
            aggregate[ref] = aggregate.get(ref, 0) + count
        total_refs += stats["total"]
        provided_refs += stats["provided"]
        sample = ", ".join(sorted(missing, key=lambda k: -missing[k])[:2])
        rows.append((jar.name, platform, len(missing), sample))

    print(f"{'mod':50} {'platform':10} {'missing':>7}  sample")
    for name, platform, count, sample in rows:
        print(f"{name[:50]:50} {platform:10} {count:7}  {sample}")
    total_missing = sum(aggregate.values())
    coverage = (provided_refs / total_refs * 100.0) if total_refs else 0.0
    print("\nsummary:", json.dumps(totals, ensure_ascii=False))
    print("total missing API references:", total_missing)
    print(f"linkage coverage: {provided_refs}/{total_refs} = {coverage:.1f}%")
    print("\ntop missing API classes (by reference count):")
    for ref, count in sorted(aggregate.items(), key=lambda item: -item[1])[:15]:
        print(f"  {count:5}  {ref}")
    clean = [r for r in rows if r[2] == 0]
    print(f"no missing API refs: {len(clean)}/{len(rows)}")
    if budget is not None:
        status = "WITHIN" if total_missing <= budget else "EXCEEDS"
        print(f"budget: {total_missing} vs {budget} -> {status}")
        return 0 if total_missing <= budget else 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
