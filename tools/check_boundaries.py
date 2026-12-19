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
"""Kernel boundary gate (forge-block refactor plan §1 / §2, invariant I1 and I2).

I1  kernel modules must not depend on platform / vanilla types:
      net.minecraft.*, net.minecraftforge.*, net.neoforged.*, net.fabricmc.*, dev.architectury.*
I2  defineClass() may only be called from dev.puzzle.boot.GameClassLoader.

The kernel roots scanned by default are the packages under `src/main/java/dev/puzzle/kernel`
plus any sibling `kernel-*` source roots that may be split out later. Comments and string
literals are stripped before scanning so documentation and string keys never trigger I1.

Exit code 0 = gate passed, 1 = violation.
"""
from __future__ import annotations

import argparse
import json
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
DEFAULT_KERNEL_ROOTS = ["src/main/java/dev/puzzle/kernel"]
PLATFORM_PREFIXES = [
    "net.minecraft.",
    "net.minecraftforge.",
    "net.neoforged.",
    "net.fabricmc.",
    "dev.architectury.",
]
# Advisory: these are Puzzle-internal layers a kernel package should ideally not need either.
ADVISORY_PREFIXES = [
    "dev.puzzle.compat.",
    "dev.puzzle.boot.",
    "dev.puzzle.mixin.",
    "dev.puzzle.aw.",
    "dev.puzzle.adapter.",
]
DEFINE_CLASS_ALLOWED = {"src/main/java/dev/puzzle/boot/GameClassLoader.java"}

BLOCK_COMMENT = re.compile(r"/\*.*?\*/", re.S)
LINE_COMMENT = re.compile(r"//[^\n]*")
STRING_LITERAL = re.compile(r'"(?:\\.|[^"\\])*"')
CHAR_LITERAL = re.compile(r"'(?:\\.|[^'\\])*'")


def strip_code(text: str) -> str:
    text = BLOCK_COMMENT.sub(lambda m: "\n" * m.group(0).count("\n"), text)
    text = STRING_LITERAL.sub('""', text)
    text = CHAR_LITERAL.sub("''", text)
    text = LINE_COMMENT.sub("", text)
    return text


def rel(path: pathlib.Path) -> str:
    try:
        return path.resolve().relative_to(ROOT).as_posix()
    except ValueError:
        return path.as_posix()


def scan_kernel_file(path: pathlib.Path):
    raw = path.read_text(encoding="utf-8", errors="replace")
    code = strip_code(raw)
    package = ""
    m = re.search(r"^\s*package\s+([\w.]+)\s*;", code, re.M)
    if m:
        package = m.group(1)
    violations = []
    advisories = []
    seen_advisory = set()
    # import statements (incl. static and wildcard) + fully qualified usages in code
    tokens = set()
    for m in re.finditer(r"^\s*import\s+(?:static\s+)?([\w.*]+)\s*;", code, re.M):
        tokens.add(m.group(1))
    for prefix in PLATFORM_PREFIXES + ADVISORY_PREFIXES:
        base = prefix.rstrip(".")
        for m in re.finditer(r"(?<![\w.])" + re.escape(base) + r"\b", code):
            line_no = code.count("\n", 0, m.start()) + 1
            tokens.add(f"{base}@L{line_no}")
    for token in sorted(tokens):
        name, _, location = token.partition("@")
        where = f"{rel(path)}:{location.lstrip('@')}" if location else rel(path)
        if any(name == p.rstrip(".") or name.startswith(p) for p in PLATFORM_PREFIXES):
            violations.append(f"{where}: forbidden platform/vanilla dependency '{name}'")
        elif any(name == p.rstrip(".") or name.startswith(p) for p in ADVISORY_PREFIXES):
            key = (rel(path), name)
            if key not in seen_advisory:
                seen_advisory.add(key)
                advisories.append(f"{where}: kernel module reaches into '{name}'")
    return package, violations, advisories


def check_define_class():
    violations = []
    for path in sorted((ROOT / "src/main/java").rglob("*.java")):
        code = strip_code(path.read_text(encoding="utf-8", errors="replace"))
        if re.search(r"(?<![\w.])defineClass\s*\(", code):
            if rel(path) not in DEFINE_CLASS_ALLOWED:
                violations.append(f"{rel(path)}: defineClass() outside GameClassLoader (invariant I2)")
    return violations


def main() -> int:
    parser = argparse.ArgumentParser(description="Puzzle kernel boundary gate (I1/I2)")
    parser.add_argument("--json", action="store_true", help="machine-readable output")
    parser.add_argument("--kernel-root", action="append", default=None,
                        help="kernel source root (default: src/main/java/dev/puzzle/kernel)")
    args = parser.parse_args()

    roots = args.kernel_root or DEFAULT_KERNEL_ROOTS
    files = []
    for root in roots:
        base = ROOT / root
        if base.is_dir():
            files.extend(sorted(base.rglob("*.java")))
        elif base.is_file():
            files.append(base)
    # extra kernel-* source roots if a future module split introduces them
    for extra in sorted((ROOT).glob("kernel-*/src/main/java")):
        files.extend(sorted(extra.rglob("*.java")))

    violations = []
    advisories = []
    packages = set()
    for path in files:
        package, v, a = scan_kernel_file(path)
        if package:
            packages.add(package)
        violations.extend(v)
        advisories.extend(a)
    violations.extend(check_define_class())

    report = {
        "gate": "kernel-boundaries",
        "invariants": ["I1 kernel zero platform/vanilla types", "I2 defineClass only in GameClassLoader"],
        "kernelRoots": roots,
        "kernelFiles": len(files),
        "kernelPackages": sorted(packages),
        "violations": violations,
        "advisories": advisories,
        "passed": not violations,
    }
    if args.json:
        print(json.dumps(report, ensure_ascii=False, indent=2))
    else:
        print(f"[boundaries] kernel files={len(files)} packages={len(packages)} "
              f"violations={len(violations)} advisories={len(advisories)}")
        for v in violations:
            print(f"[boundaries] VIOLATION: {v}")
        for a in advisories:
            print(f"[boundaries] advisory: {a}")
        print("[boundaries] " + ("PASS (I1/I2)" if report["passed"] else "FAIL (I1/I2)"))
    return 0 if report["passed"] else 1


if __name__ == "__main__":
    sys.exit(main())
