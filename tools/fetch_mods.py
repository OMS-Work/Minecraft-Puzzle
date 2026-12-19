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
"""Download 1.21.1 mods from Modrinth that are not already in the matrix."""
from __future__ import annotations

import argparse
import json
import pathlib
import re
import urllib.parse
import urllib.request
import zipfile

ROOT = pathlib.Path(__file__).resolve().parent.parent
MODS = ROOT / "matrix" / "mods"
API = "https://api.modrinth.com/v2"
LOADERS = ("neoforge", "forge", "fabric")


def existing_ids() -> set[str]:
    ids: set[str] = set()
    for jar in MODS.rglob("*.jar"):
        try:
            with zipfile.ZipFile(jar) as z:
                if "fabric.mod.json" in z.namelist():
                    data = json.loads(z.read("fabric.mod.json"))
                    if data.get("id"):
                        ids.add(str(data["id"]).lower())
                for meta in ("META-INF/neoforge.mods.toml", "META-INF/mods.toml"):
                    if meta in z.namelist():
                        text = z.read(meta).decode("utf-8", "replace")
                        ids.update(m.lower() for m in
                                   re.findall(r'(?m)^\s*modId\s*=\s*"([^"]+)"', text))
        except Exception:
            continue
    return ids


def get(url: str):
    with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "Puzzle/0.1"}),
                                timeout=40) as r:
        return json.load(r)


def download(loader: str, limit: int, skip: set[str], offset: int = 0) -> int:
    query = urllib.parse.urlencode({
        "query": "",
        "limit": 60,
        "offset": offset,
        "index": "downloads",
        "facets": json.dumps([["versions:1.21.1"], [f"categories:{loader}"]]),
    })
    hits = get(f"{API}/search?{query}").get("hits", [])
    have = existing_ids()
    copied = 0
    target_dir = MODS / loader
    target_dir.mkdir(parents=True, exist_ok=True)
    for hit in hits:
        slug = hit.get("slug", "")
        if not slug or slug.lower() in have or slug.lower() in skip:
            continue
        params = urllib.parse.urlencode({
            "loaders": json.dumps([loader]),
            "game_versions": json.dumps(["1.21.1"]),
        })
        try:
            versions = get(API + "/project/" + slug + "/version?" + params)
        except Exception:
            continue
        if not versions:
            continue
        files = versions[0].get("files") or []
        primary = next((f for f in files if f.get("primary")), files[0] if files else None)
        if not primary:
            continue
        dest = target_dir / primary["filename"]
        if dest.exists():
            continue
        try:
            urllib.request.urlretrieve(primary["url"], dest)
        except Exception:
            continue
        print(f"{loader:8s} {slug:32s} {versions[0].get('version_number','')} -> {dest.name}")
        have.add(slug.lower())
        copied += 1
        if copied >= limit:
            break
    return copied


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--loader", choices=LOADERS, default="neoforge")
    parser.add_argument("--limit", type=int, default=10)
    parser.add_argument("--skip", default="aether,connector,forgified-fabric-api")
    parser.add_argument("--offset", type=int, default=0)
    parser.add_argument("--skip-file", default=None)
    args = parser.parse_args()
    skip = {s.strip().lower() for s in args.skip.split(",") if s.strip()}
    if args.skip_file:
        skip |= {line.strip().lower() for line in pathlib.Path(args.skip_file).read_text().splitlines()
                 if line.strip()}
    print(f"downloaded {download(args.loader, args.limit, skip, args.offset)} mod(s)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
