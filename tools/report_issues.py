#!/usr/bin/env python3
# Puzzle — Copyright (C) 2026 OMS Work! — AGPL-3.0-or-later + commercial license (see COMMERCIAL.md). WIP / incomplete.
"""Collect pack failures into a batchable issue ledger (no fixes applied)."""
from __future__ import annotations

import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LOGS = ROOT / "matrix" / "packs" / "mixed"
OUT = ROOT / "matrix" / "issues.json"
MD = ROOT / "matrix" / "issues.md"

PATTERNS = (
    re.compile(r"mod (\S+) failed in [^:]+: ([\w.$]+)(?:: (.*))?$"),
    re.compile(r"\[Puzzle\] mod (\S+) failed in [^:]+: ([\w.$]+)(?:: (.*))?$"),
)


def root_cause(lines: list[str], index: int) -> str:
    for line in lines[index:index + 40]:
        if "Caused by:" in line:
            return line.split("Caused by:", 1)[1].strip()[:300]
    return ""


def collect(side: str) -> list[dict]:
    log = LOGS / f"{side}.log"
    if not log.is_file():
        return []
    lines = log.read_text(errors="ignore").splitlines()
    issues = []
    seen = set()
    for index, line in enumerate(lines):
        for pattern in PATTERNS:
            match = pattern.search(line)
            if not match:
                continue
            mod, kind, message = match.group(1), match.group(2), (match.group(3) or "").strip()
            if not message:
                message = root_cause(lines, index)
            key = (side, mod, kind, message)
            if key in seen:
                break
            seen.add(key)
            issues.append({"side": side, "mod": mod, "type": kind, "message": message[:300]})
            break
    return issues


def main() -> int:
    issues = collect("server") + collect("client")
    OUT.write_text(json.dumps(issues, indent=2, ensure_ascii=False) + "\n")
    lines = ["# Matrix issue ledger", "", f"total: {len(issues)}", "",
             "| side | mod | type | message |", "|---|---|---|---|"]
    for issue in issues:
        message = issue["message"].replace("|", "\\|")
        lines.append(f'| {issue["side"]} | {issue["mod"]} | {issue["type"]} | {message} |')
    MD.write_text("\n".join(lines) + "\n")
    print(f"recorded {len(issues)} issues -> {MD.relative_to(ROOT)}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
