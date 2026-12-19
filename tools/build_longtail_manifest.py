#!/usr/bin/env python3
# Minecraft Puzzle
# Copyright (C) 2026 OMS Work!
#
# This program is free software: you can redistribute it and/or modify
# it under the terms of the GNU Affero General Public License as published
# by the Free Software Foundation, either version 3 of the License, or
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
# Commercial license: see COMMERCIAL.md.
# WIP / experimental: this project is incomplete; do not use for daily play.
"""Build the L0 long-tail sample matrix manifest.

Collects 1.21.1 mod jars from local pools (read-only references, jars are NOT
copied into git), balances the three loaders with a small Modrinth fetch when
reachable, dedupes by modId / normalized filename, and writes
conformance/tier-b/manifest-longtail.json.

Each entry records: file, path, sha256, loader, mc_version, side,
third_party_deps, embedded_deps, downloads_tier, source, demo, is_prereq.

Usage:
  python tools/build_longtail_manifest.py [--fetch-fabric N] [--fetch-forge N]
                                          [--out manifest.json] [--offline]
"""
from __future__ import annotations

import argparse
import hashlib
import json
import re
import urllib.parse
import urllib.request
import zipfile
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DEFAULT_OUT = ROOT / "conformance" / "tier-b" / "manifest-longtail.json"

API = "https://api.modrinth.com/v2"
UA = {"User-Agent": "Puzzle-Longtail/0.1 (local compatibility testing)"}
MAX_MOD_BYTES = 12 * 1024 * 1024

# Local pools in dedupe priority order.
LOCAL_POOLS = [
    (Path(r"E:\Minecraft-Puzzle-wt\r9-integration\conformance\build\tier-b-mods"), "tier-b-cache"),
    (Path(r"E:\Minecraft-Puzzle\matrix\forge\mods"), "local-pool"),
    (Path(r"E:\mods"), "local-pool"),
    (ROOT / "run-test" / "mods", "local-pool"),
    (ROOT / "matrix" / "mods", "modrinth"),
]

# Pure loader / API / library jars that are not independent samples.
PREREQ_DENY = [
    "fabric-api", "forgified-fabric-api", "architectury", "balm", "cloth-config",
    "geckolib", "kotlinforforge", "ftb-library", "ldlib2", "creativecore",
    "player-animation-lib", "aotesw", "berezka_api", "puzzleslib",
    "sophisticatedcore", "connector", "fzzy_config", "yungsapi", "kleiders",
    "smoothboot", "battery", "mixinextras", "sponge-mixin", "nightconfig",
    "tiny-remapper", "typetools", "asm-", "asm_", "gson", "mapping-io",
]

STANDARD_DEPS = {
    "minecraft", "forge", "neoforge", "fabricloader", "fabric-api",
    "minecraftforge", "neoform", "javafml",
}

NESTED_PREFIXES = ("META-INF/jars/", "META-INF/jarjar/")


def sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as fh:
        for chunk in iter(lambda: fh.read(65536), b""):
            digest.update(chunk)
    return digest.hexdigest()


def normalize_name(name: str) -> str:
    stem = name.lower()
    stem = re.sub(r"[\[\]（）()／/·•✅⭐️ ]", "", stem)
    stem = re.sub(r"-?(neoforge|forge|fabric|neoforged|mc)?-?1\.\d+(\.\d+)?", "", stem)
    stem = re.sub(r"[^a-z0-9]+", "", stem)
    return stem


def parse_toml_deps(text: str) -> tuple[str, str, list[str]]:
    mod_id = ""
    side = "unknown"
    deps: list[str] = []
    m = re.search(r'(?m)^\s*modId\s*=\s*"([^"]+)"', text)
    if m:
        mod_id = m.group(1)
    m = re.search(r'(?m)^\s*side\s*=\s*"([^"]+)"', text)
    if m:
        side = m.group(1).lower()
    for dep in re.findall(r'(?m)^\s*modId\s*=\s*"([^"]+)"', text):
        if dep.lower() not in STANDARD_DEPS:
            deps.append(dep)
    return mod_id, side, deps


def inspect_jar(path: Path) -> dict:
    entry: dict = {
        "mod_id": "", "loader": "unknown", "side": "unknown",
        "third_party_deps": [], "embedded_deps": [], "demo": False,
        "is_prereq": False,
    }
    try:
        with zipfile.ZipFile(path) as zf:
            names = set(zf.namelist())
            if "fabric.mod.json" in names:
                entry["loader"] = "fabric"
                data = json.loads(zf.read("fabric.mod.json").decode("utf-8", "replace"))
                entry["mod_id"] = str(data.get("id", ""))
                env = str(data.get("environment", "")).lower()
                if env in ("client", "server"):
                    entry["side"] = env
                elif env == "*":
                    entry["side"] = "both"
                depends = data.get("depends") or {}
                if isinstance(depends, dict):
                    for dep in depends:
                        if str(dep).lower() not in STANDARD_DEPS:
                            entry["third_party_deps"].append(str(dep))
                entrypoints = data.get("entrypoints") or {}
                if isinstance(entrypoints, dict) and ("client" in entrypoints or "clientinit" in entrypoints):
                    entry["side"] = "client"
            else:
                toml = None
                if "META-INF/neoforge.mods.toml" in names:
                    toml = zf.read("META-INF/neoforge.mods.toml").decode("utf-8", "replace")
                    entry["loader"] = "neoforge"
                elif "META-INF/mods.toml" in names:
                    toml = zf.read("META-INF/mods.toml").decode("utf-8", "replace")
                    entry["loader"] = "forge"
                if toml:
                    mod_id, side, deps = parse_toml_deps(toml)
                    entry["mod_id"] = mod_id
                    entry["side"] = side
                    entry["third_party_deps"] = [d for d in deps if d != mod_id]
            for name in names:
                if name.lower().endswith(".jar") and name.startswith(NESTED_PREFIXES):
                    entry["embedded_deps"].append(Path(name).name)
    except Exception as exc:
        entry["inspect_error"] = str(exc)[:160]
    if path.suffix.lower() == ".pulmod" or "demo" in path.name.lower():
        entry["demo"] = True
    return entry


def is_prereq(name: str) -> bool:
    low = name.lower()
    return any(deny in low for deny in PREREQ_DENY)


def http_get(url: str) -> dict:
    req = urllib.request.Request(url, headers=UA)
    with urllib.request.urlopen(req, timeout=40) as resp:
        return json.load(resp)


def fetch_loader(loader: str, limit: int, cache_dir: Path, seen: set[str],
                 seen_modids: set[str], records: list[dict], notes: list[str]) -> int:
    if limit <= 0:
        return 0
    facets = json.dumps([["versions:1.21.1"], [f"categories:{loader}"]])
    url = API + "/search?" + urllib.parse.urlencode({"facets": facets, "limit": min(limit * 3, 60),
                                                       "index": "downloads"})
    try:
        hits = http_get(url)["hits"]
    except Exception as exc:
        notes.append(f"Modrinth search {loader} failed: {exc}")
        return 0

    downloaded = 0
    for hit in hits:
        if downloaded >= limit:
            break
        slug = hit.get("slug", "")
        try:
            versions = http_get(API + "/project/" + slug + "/version?" + urllib.parse.urlencode(
                {"game_versions": '["1.21.1"]', "loaders": json.dumps([loader])}))
            if not versions:
                continue
            version = versions[0]
            files = version.get("files") or []
            primary = next((f for f in files if f.get("primary")), files[0] if files else None)
            if not primary:
                continue
            if int(primary.get("size", 0)) > MAX_MOD_BYTES:
                continue
            filename = primary["filename"]
            if is_prereq(filename):
                continue
            key = normalize_name(filename)
            if key in seen:
                continue
            destination = cache_dir / filename
            if not destination.is_file() or destination.stat().st_size == 0:
                urllib.request.urlretrieve(primary["url"], destination)
            if destination.stat().st_size == 0:
                continue
            meta = inspect_jar(destination)
            fetched_mod_id = (meta["mod_id"] or slug).lower()
            if fetched_mod_id in seen_modids:
                continue
            seen.add(key)
            seen_modids.add(fetched_mod_id)
            downloads = int(hit.get("downloads", 0))
            tier = "high" if downloads >= 1_000_000 else "mid" if downloads >= 100_000 else "low"
            records.append({
                "mod_id": meta["mod_id"] or slug,
                "file": filename,
                "path": str(destination),
                "sha256": sha256_file(destination),
                "loader": meta["loader"] if meta["loader"] != "unknown" else loader,
                "mc_version": "1.21.1",
                "side": meta["side"],
                "third_party_deps": meta["third_party_deps"],
                "embedded_deps": meta["embedded_deps"],
                "downloads_tier": tier,
                "source": "modrinth",
                "demo": meta["demo"],
                "is_prereq": is_prereq(filename),
            })
            downloaded += 1
        except Exception as exc:
            notes.append(f"Modrinth fetch {slug} skipped: {exc}")
            continue
    notes.append(f"Modrinth {loader}: {downloaded}/{limit} downloaded")
    return downloaded


def tier_from_downloads(downloads: int) -> str:
    return "high" if downloads >= 1_000_000 else "mid" if downloads >= 100_000 else "low"


def enrich_tiers(records: list[dict], notes: list[str], online: bool = True) -> None:
    """Fill downloads_tier for modrinth-sourced entries via Modrinth search.

    Results are cached under matrix/mods/.tier-cache.json so offline rebuilds
    keep previously looked-up tiers. Failures leave tier as 'unknown'.
    """
    cache_path = ROOT / "matrix" / "mods" / ".tier-cache.json"
    cache: dict[str, str] = {}
    if cache_path.is_file():
        try:
            cache = json.loads(cache_path.read_text(encoding="utf-8"))
        except Exception:
            cache = {}

    enriched = 0
    for rec in records:
        if rec["source"] != "modrinth" or rec["downloads_tier"] != "unknown":
            continue
        query = rec["mod_id"] or Path(rec["file"]).stem
        if query in cache:
            rec["downloads_tier"] = cache[query]
            enriched += 1
            continue
        if not online:
            continue
        try:
            url = API + "/search?" + urllib.parse.urlencode(
                {"query": query, "facets": json.dumps([["versions:1.21.1"]]), "limit": 5})
            hits = http_get(url)["hits"]
            tier = "unknown"
            for hit in hits:
                if hit.get("slug", "").lower() == query.lower() or \
                   hit.get("title", "").lower() == query.lower():
                    tier = tier_from_downloads(int(hit.get("downloads", 0)))
                    break
            cache[query] = tier
            rec["downloads_tier"] = tier
            enriched += 1
        except Exception as exc:
            notes.append(f"tier lookup {query} failed: {exc}")
    try:
        cache_path.parent.mkdir(parents=True, exist_ok=True)
        cache_path.write_text(json.dumps(cache, indent=2) + "\n", encoding="utf-8")
    except Exception:
        pass
    notes.append(f"tier enriched: {enriched} modrinth entries")


def main() -> int:
    parser = argparse.ArgumentParser(description="Build long-tail sample manifest")
    parser.add_argument("--out", type=Path, default=DEFAULT_OUT)
    parser.add_argument("--fetch-fabric", type=int, default=18)
    parser.add_argument("--fetch-forge", type=int, default=14)
    parser.add_argument("--offline", action="store_true", help="skip Modrinth fetch")
    args = parser.parse_args()

    records: list[dict] = []
    seen: set[str] = set()
    seen_modids: set[str] = set()
    notes: list[str] = []
    skipped_prereq = 0
    unreadable: list[str] = []

    for pool, source in LOCAL_POOLS:
        if not pool.is_dir():
            notes.append(f"pool missing: {pool}")
            continue
        for jar in sorted(pool.glob("*.jar")) + sorted(pool.glob("*.PulMod")):
            if is_prereq(jar.name):
                skipped_prereq += 1
                continue
            key = normalize_name(jar.name)
            if key in seen:
                continue
            meta = inspect_jar(jar)
            if meta.get("inspect_error"):
                unreadable.append(jar.name)
                continue
            mod_id = meta["mod_id"].lower()
            if mod_id and mod_id in seen_modids:
                continue
            seen.add(key)
            if mod_id:
                seen_modids.add(mod_id)
            records.append({
                "mod_id": meta["mod_id"],
                "file": jar.name,
                "path": str(jar),
                "sha256": sha256_file(jar),
                "loader": meta["loader"],
                "mc_version": "1.21.1",
                "side": meta["side"],
                "third_party_deps": meta["third_party_deps"],
                "embedded_deps": meta["embedded_deps"],
                "downloads_tier": "unknown",
                "source": source,
                "demo": meta["demo"],
                "is_prereq": False,
            })

    cache_dir = ROOT / "matrix" / "mods"
    if not args.offline:
        cache_dir.mkdir(parents=True, exist_ok=True)
        fetch_loader("fabric", args.fetch_fabric, cache_dir, seen, seen_modids, records, notes)
        fetch_loader("forge", args.fetch_forge, cache_dir, seen, seen_modids, records, notes)

    enrich_tiers(records, notes, online=not args.offline)

    by_loader: dict[str, int] = {}
    by_side: dict[str, int] = {}
    by_tier: dict[str, int] = {}
    by_source: dict[str, int] = {}
    for rec in records:
        by_loader[rec["loader"]] = by_loader.get(rec["loader"], 0) + 1
        by_side[rec["side"]] = by_side.get(rec["side"], 0) + 1
        by_tier[rec["downloads_tier"]] = by_tier.get(rec["downloads_tier"], 0) + 1
        by_source[rec["source"]] = by_source.get(rec["source"], 0) + 1

    manifest = {
        "schema": "longtail-samples-v1",
        "mc_version": "1.21.1",
        "generated_at": datetime.now(timezone.utc).isoformat(timespec="seconds"),
        "summary": {
            "total": len(records),
            "by_loader": by_loader,
            "by_side": by_side,
            "by_downloads_tier": by_tier,
            "by_source": by_source,
            "skipped_prereq_libraries": skipped_prereq,
            "unreadable": unreadable,
            "notes": notes,
        },
        "samples": records,
    }

    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(f"samples={len(records)} -> {args.out.relative_to(ROOT)}")
    print("by_loader:", json.dumps(by_loader, ensure_ascii=False))
    print("by_side:", json.dumps(by_side, ensure_ascii=False))
    print("by_tier:", json.dumps(by_tier, ensure_ascii=False))
    for note in notes:
        print("  -", note)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
