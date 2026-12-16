#!/usr/bin/env python3
# Puzzle — Copyright (C) 2026 OMS Work! — AGPL-3.0-or-later + commercial license (see COMMERCIAL.md). WIP / incomplete.
"""PDT — Puzzle Development Tool.

One entry point for the development workflow:
  pick    sample 1.21.1 mods from external pools (optionally copy into the matrix)
  matrix  run the mixed-loader mod matrix (server or client)
  issues  collect failures from the latest matrix run into matrix/issues.{json,md}
  package build dist/Puzzle-<version>.zip
  missing scan matrix mods for API classes Puzzle does not provide
  audit   lightweight code-health audit (dead compat classes, duplicate patches, syntax)
  status  summary of matrix results, issue count and package state
"""
from __future__ import annotations

import argparse
import json
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
TOOLS = ROOT / "tools"
MATRIX = ROOT / "matrix"


def run(cmd: list[str]) -> int:
    print("+", " ".join(cmd), flush=True)
    return subprocess.call(cmd, cwd=ROOT)


def cmd_pick(args: argparse.Namespace) -> int:
    cmd = [sys.executable, str(TOOLS / "pick_mods.py"), "--limit", str(args.limit)]
    for pool in args.pool or []:
        cmd += ["--pool", pool]
    if args.copy:
        cmd.append("--copy")
    if args.json:
        cmd.append("--json")
    return run(cmd)


def cmd_matrix(args: argparse.Namespace) -> int:
    cmd = [sys.executable, str(TOOLS / "mod_matrix.py"), "pack", "--loader", "mixed",
           "--timeout", str(args.timeout)]
    if args.client:
        cmd.append("--client")
    if args.no_quarantine:
        cmd.append("--no-quarantine")
    code = run(cmd)
    if code == 0:
        print("hint: run `./pdt issues` to refresh the issue ledger", flush=True)
    return code


def cmd_issues(_: argparse.Namespace) -> int:
    return run([sys.executable, str(TOOLS / "report_issues.py")])


def cmd_missing(args: argparse.Namespace) -> int:
    cmd = [sys.executable, str(TOOLS / "missing_apis.py"), "--limit", str(args.limit)]
    if args.mods:
        cmd += ["--mods", args.mods]
    if args.game_jar:
        cmd += ["--game-jar", args.game_jar]
    return run(cmd)


def cmd_package(_: argparse.Namespace) -> int:
    return run([sys.executable, str(TOOLS / "package.py")])


def _python_syntax(failures: list[str]) -> int:
    count = 0
    for script in sorted(TOOLS.glob("*.py")):
        code = subprocess.call([sys.executable, "-m", "py_compile", str(script)],
                               cwd=ROOT, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        if code != 0:
            failures.append(f"python syntax: {script.name}")
        count += 1
    return count


def _compat_audit(failures: list[str]) -> tuple[int, list[str]]:
    compat = ROOT / "src/main/java/dev/puzzle/compat"
    sources = list(compat.glob("*.java"))
    pipeline = (compat / "CompatPatches.java").read_text()

    duplicates = [name for name, count in
                  ((n, pipeline.count(n + ".patch(")) for n in
                   {p.stem for p in sources}) if count > 1]
    for name in duplicates:
        failures.append(f"duplicate patch registration: {name}")

    referenced = pipeline
    for extra in (ROOT / "src/main/java", ROOT / "fabric-api-shim/src", ROOT / "neoforge-shim/src"):
        for java in extra.rglob("*.java"):
            if java.parent == compat and java.name == "CompatPatches.java":
                continue
            referenced += java.read_text(errors="ignore")
    dead = [p.stem for p in sources
            if p.stem not in {"CompatPatches", "GeneratedClasses"}
            and p.stem not in referenced and f"{p.stem}." not in referenced]
    for name in dead:
        failures.append(f"unreferenced compat class: {name}")

    unused_imports = 0
    for java in sources:
        text = java.read_text(errors="ignore")
        for match in re.finditer(r"^import ([\\w.]+);$", text, re.M):
            simple = match.group(1).rsplit(".", 1)[-1]
            if text.count(simple) <= 1:
                unused_imports += 1
    return unused_imports, [p.stem for p in sources]


def cmd_audit(_: argparse.Namespace) -> int:
    failures: list[str] = []
    scripts = _python_syntax(failures)
    unused_imports, compat_classes = _compat_audit(failures)
    report = [
        "# PDT audit",
        "",
        f"- tools checked: {scripts}",
        f"- compat classes: {len(compat_classes)}",
        f"- unused imports (heuristic): {unused_imports}",
        f"- problems: {len(failures)}",
        "",
    ]
    report += [f"- {failure}" for failure in failures] or ["- none"]
    (MATRIX / "audit.md").write_text("\n".join(report) + "\n")
    print("\n".join(report))
    return 1 if failures else 0


def cmd_status(_: argparse.Namespace) -> int:
    rows = []
    for side in ("server", "client"):
        path = MATRIX / f"pack-{side}.json"
        if not path.is_file():
            rows.append(f"{side}: no matrix result")
            continue
        data = json.loads(path.read_text())
        data = data.get("mixed", data)
        rows.append(f'{side}: booted={data.get("booted")} loaded={data.get("loaded")} '
                    f'failed={data.get("failed")}')
    issues = json.loads((MATRIX / "issues.json").read_text()) if (MATRIX / "issues.json").is_file() else []
    archive = ROOT / "dist" / "Puzzle-0.1.0.zip"
    rows.append(f"issues: {len(issues)}")
    rows.append(f"package: {'yes' if archive.is_file() else 'no'} ({archive.name})")
    print("\n".join(rows))
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(prog="pdt", description="Puzzle Development Tool")
    sub = parser.add_subparsers(dest="command", required=True)

    pick = sub.add_parser("pick", help="sample 1.21.1 mods from external pools")
    pick.add_argument("--limit", type=int, default=15)
    pick.add_argument("--pool", action="append")
    pick.add_argument("--copy", action="store_true")
    pick.add_argument("--json", action="store_true")
    pick.set_defaults(func=cmd_pick)

    matrix = sub.add_parser("matrix", help="run the mixed-loader mod matrix")
    matrix.add_argument("--client", action="store_true")
    matrix.add_argument("--timeout", type=int, default=300)
    matrix.add_argument("--no-quarantine", action="store_true")
    matrix.set_defaults(func=cmd_matrix)

    issues = sub.add_parser("issues", help="collect failures into the issue ledger")
    issues.set_defaults(func=cmd_issues)

    missing = sub.add_parser("missing", help="scan mods for missing API classes")
    missing.add_argument("--limit", type=int, default=60)
    missing.add_argument("--mods", default=None, help="mod jar directory (default: matrix/mods)")
    missing.add_argument("--game-jar", default=None, help="extra game jar to treat as provided")
    missing.set_defaults(func=cmd_missing)

    package = sub.add_parser("package", help="build the distributable zip")
    package.set_defaults(func=cmd_package)

    audit = sub.add_parser("audit", help="code-health audit")
    audit.set_defaults(func=cmd_audit)

    status = sub.add_parser("status", help="summarize matrix/issues/package")
    status.set_defaults(func=cmd_status)

    args = parser.parse_args()
    return args.func(args)


if __name__ == "__main__":
    raise SystemExit(main())
