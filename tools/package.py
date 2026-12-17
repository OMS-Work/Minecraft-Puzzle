#!/usr/bin/env python3
# Puzzle — Copyright (C) 2026 OMS Work! — AGPL-3.0-or-later + commercial license (see COMMERCIAL.md). WIP / incomplete.
"""Builds the distributable dist/Puzzle-<version> directory and zip."""
from __future__ import annotations

import shutil
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
VERSION = "0.1.0"


def main() -> int:
    jar = ROOT / "build" / "puzzle.jar"
    if not jar.is_file():
        print("error: build/puzzle.jar missing; run ./build.sh first", file=sys.stderr)
        return 1
    target = ROOT / "dist" / f"Puzzle-{VERSION}"
    shutil.rmtree(target, ignore_errors=True)
    target.mkdir(parents=True)

    shutil.copy2(jar, target / "puzzle.jar")
    shutil.copy2(ROOT / "puzzle", target / "puzzle")
    (target / "puzzle").chmod(0o755)
    shutil.copy2(ROOT / "README.md", target / "README.md")
    for legal in ("LICENSE", "COMMERCIAL.md", "NOTICE.md"):
        shutil.copy2(ROOT / legal, target / legal)
    shutil.copytree(ROOT / "libs", target / "libs")
    shutil.copytree(ROOT / "docs", target / "docs", ignore=shutil.ignore_patterns("media"))
    (target / "tools").mkdir()
    for script in sorted((ROOT / "tools").glob("*.py")):
        shutil.copy2(script, target / "tools" / script.name)
    if (ROOT / "tools" / "pdt-go").is_dir():
        shutil.copytree(ROOT / "tools" / "pdt-go", target / "tools" / "pdt-go")
    shutil.copy2(ROOT / "pdt", target / "pdt")
    (target / "pdt").chmod(0o755)

    demos = target / "demo-mod"
    demos.mkdir()
    for source in sorted((ROOT / "run-test" / "mods").iterdir()):
        if source.suffix.lower() in (".jar", ".pulmod"):
            shutil.copy2(source, demos / source.name)

    for required in ("README.md", "docs/RELEASE.md", "docs/CHANGELOG.md", "docs/PDT.md",
                     "puzzle.jar", "puzzle", "pdt", "tools/pdt-go/main.go"):
        if not (target / required).exists():
            print(f"error: missing {required} in package", file=sys.stderr)
            return 1

    archive = ROOT / "dist" / f"Puzzle-{VERSION}.zip"
    archive.unlink(missing_ok=True)
    with zipfile.ZipFile(archive, "w", zipfile.ZIP_DEFLATED) as bundle:
        for path in sorted(target.rglob("*")):
            bundle.write(path, path.relative_to(target.parent))

    print(f"packaged {target}")
    print(f"packaged {archive} ({archive.stat().st_size // 1024} KiB)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
