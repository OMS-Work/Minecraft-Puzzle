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
"""Modrinth reachability probe and 1.21.1 Forge version resolution/download."""
from __future__ import annotations

import json
import subprocess
import urllib.parse
import urllib.request
from pathlib import Path

DOWNLOAD_TIMEOUT = 20

API = "https://api.modrinth.com/v2"
UA = "Puzzle-Conformance/1.0 (local compatibility testing)"


def _curl_head(url: str, timeout: int = 6) -> dict:
    try:
        out = subprocess.run(
            ["curl", "-m", str(timeout), "-sI", "-H", f"User-Agent: {UA}", url],
            capture_output=True, text=True, timeout=timeout + 2,
        )
        line = out.stdout.splitlines()[0] if out.stdout else ""
        status = line.split(" ")[1] if " " in line else ""
        return {"reachable": out.returncode == 0 and bool(status), "status": status, "error": None}
    except Exception as exc:  # noqa: BLE001 - probe must never raise
        return {"reachable": False, "status": "", "error": str(exc)}


def probe_network() -> dict:
    """HEAD-probe Modrinth API/site; record reachability per endpoint."""
    targets = {u: _curl_head(u) for u in ("https://api.modrinth.com", "https://modrinth.com")}
    reachable = any(t["reachable"] for t in targets.values())
    return {"reachable": reachable, "targets": targets}


def _get(url: str):
    req = urllib.request.Request(url, headers={"User-Agent": UA})
    with urllib.request.urlopen(req, timeout=30) as resp:
        return json.load(resp)


def resolve_version(slug: str) -> dict | None:
    """Latest 1.21.1 Forge version for a Modrinth slug, or None."""
    query = urllib.parse.urlencode({
        "game_versions": json.dumps(["1.21.1"]),
        "loaders": json.dumps(["forge"]),
    })
    data = _get(f"{API}/project/{slug}/version?{query}")
    return data[0] if data else None


def download_version(version: dict, dest_dir: Path) -> dict:
    files = version.get("files") or []
    primary = next((f for f in files if f.get("primary")), files[0] if files else None)
    if not primary:
        return {"ok": False, "reason": "no primary file"}
    dest = dest_dir / primary["filename"]
    if dest.exists() and dest.stat().st_size > 0:
        return {"ok": True, "file": primary["filename"],
                "version": version.get("version_number", "?")}
    cmd = [
        "curl", "-m", str(DOWNLOAD_TIMEOUT), "-sSL",
        "-H", f"User-Agent: {UA}", "-o", str(dest), primary["url"],
    ]
    try:
        proc = subprocess.run(cmd, capture_output=True, text=True, timeout=DOWNLOAD_TIMEOUT + 5)
    except Exception as exc:  # noqa: BLE001
        return {"ok": False, "reason": str(exc), "file": primary["filename"]}
    if proc.returncode != 0 or not dest.exists() or dest.stat().st_size == 0:
        reason = proc.stderr.strip()[:160] or f"curl exit {proc.returncode}"
        if dest.exists():
            dest.unlink()
        return {"ok": False, "reason": reason, "file": primary["filename"]}
    return {"ok": True, "file": primary["filename"],
            "version": version.get("version_number", "?")}
