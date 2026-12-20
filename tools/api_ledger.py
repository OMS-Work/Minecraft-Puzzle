#!/usr/bin/env python3
# Minecraft Puzzle
# Copyright (C) 2026 OMS Work!
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
#     http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.
#
# WIP / experimental: this project is incomplete; do not use for daily play.
"""L0 API long-tail gap ledger.

Offline constant-pool scan over the long-tail sample matrix (conformance/tier-b/
manifest-longtail.json by default). For every referenced class / method / field
that the Puzzle baseline does not provide, record:

  * symbol  (kind: class / method / field, owner, name, descriptor)
  * sample_count  (distinct samples that reference the symbol)
  * call_sites    (constant-pool reference occurrences across those samples)
  * score         (sample_count * call_sites)
  * category      (1 pure shape | 2 light semantics | 3 behavior bridge | 4 render)
  * status        (missing | handwritten-shim | shape-stub)
  * probe         (matching conformance/tier-a/probe-* id, empty when none)

The tool can also absorb `pdt missing --json` output when the PDT Go binary can
be built; if that fails it degrades to offline-only and records the reason.

Usage:
  python tools/api_ledger.py --refresh [--top N] [--out DIR] [--json]
  python tools/api_ledger.py --samples <manifest.json> [--top N] [--out DIR]

No third-party dependencies; Python 3 standard library only.
"""
from __future__ import annotations

import argparse
import collections
import hashlib
import json
import os
import platform
import re
import shutil
import struct
import subprocess
import sys
import zipfile
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent

# ---------------------------------------------------------------------------
# Provided-class / provided-symbol baselines (offline, no game launch).
# ---------------------------------------------------------------------------
PROVIDED_JARS = [
    ROOT / "build" / "puzzle.jar",
    ROOT / "plus-shim.jar",
    ROOT / "build" / "plus-shim.jar",
    ROOT / "run-test" / ".puzzle" / "game" / "minecraft-1.21.1-mojmap.jar",
]
PROVIDED_CLASS_DIRS = [ROOT / "build" / "classes"]
SHIM_SOURCE_ROOTS = [
    ROOT / "forge-shim" / "src",
    ROOT / "neoforge-shim" / "src",
    ROOT / "fabric-api-shim" / "src",
    ROOT / "plus-shim" / "src",
]

API_PREFIXES = (
    "net/neoforged/",
    "net/minecraftforge/",
    "net/fabricmc/",
    "dev/architectury/",
    "cpw/mods/",
    "dan200/",
    "org/spongepowered/",
    "dev/emi/",
)

NESTED_PREFIXES = ("META-INF/jars/", "META-INF/jarjar/")

# ---------------------------------------------------------------------------
# Classification rules. Order matters: render -> behavior bridge -> semantics
# -> pure shape. Each rule is a substring match against lower-cased
# owner / name / descriptor.
# ---------------------------------------------------------------------------
CATEGORY_RULES: dict[str, list[str]] = {
    "render": [
        "client/", "/client", "render", "gui", "screen", "overlay", "hud",
        "texture", "sprite", "model", "particle", "shader", "font",
        "colorhandler", "keybind", "keymapping", "mouse", "input",
    ],
    "bridge": [
        "capabilit", "datacomponent", "componenttype", "fluid", "channel",
        "payload", "packet", "distributor", "itemhandler", "itemstackhandler",
        "itemhandlerhelper", "attachment", "energy", "storage", "transfer",
        "network",
    ],
    "semantics": [
        "registry", "deferredregister", "registryobject", "event", "eventbus",
        "subscribe", "config", "tag", "modcontainer", "fml", "modlist",
        "loadingmodlist", "recipe", "loot", "reloadlistener", "resource",
    ],
}
CATEGORY_LABEL = {
    "shape": "①纯形状",
    "semantics": "②要一点语义",
    "bridge": "③要行为桥",
    "render": "④要渲染",
}

# Probe mapping: ordered keyword -> conformance/tier-a/probe-* id.
PROBE_RULES: list[tuple[str, str]] = [
    ("probe-capability", ["capabilit", "attachment", "token"]),
    ("probe-network", ["channel", "payload", "packet", "network", "distributor"]),
    ("probe-registry", ["registry", "deferred", "registryobject", "tagkey"]),
    ("probe-lifecycle", ["fml", "modcontainer", "modlist", "loadingmodlist",
                         "config", "configspec", "modconfig"]),
    ("probe-resource", ["resource", "resourcepack", "recipe", "loot",
                        "reloadlistener", "pack"]),
    ("probe-mixin", ["mixin", "accessor", "invoker", "/aw/", "/at"]),
    ("", ["render", "client", "gui", "screen", "overlay", "hud", "particle",
          "model", "texture", "keybind", "mouse"]),
]

STANDARD_DEPS = {
    "minecraft", "forge", "neoforge", "fabricloader", "fabric-api",
    "minecraftforge", "neoform",
}

DEFAULT_MANIFEST = ROOT / "conformance" / "tier-b" / "manifest-longtail.json"
DEFAULT_OUT = ROOT / "build" / "reports"


# ---------------------------------------------------------------------------
# Classfile constant-pool parsing.
# ---------------------------------------------------------------------------
class Pool:
    """Minimal constant-pool reader exposing class / member references."""

    def __init__(self, data: bytes) -> None:
        self.data = data
        self.classes: list[str] = []
        self.members: list[tuple[str, str, str, str]] = []
        self._parse()

    def _u2(self, pos: int) -> int:
        return struct.unpack(">H", self.data[pos:pos + 2])[0]

    def _parse(self) -> None:
        data = self.data
        if len(data) < 10 or data[:4] != b"\xca\xfe\xba\xbe":
            return
        pos = 8
        count = self._u2(pos)
        pos += 2
        pool: list = [None] * count
        tags = [0] * count
        i = 1
        while i < count:
            tag = data[pos]
            pos += 1
            tags[i] = tag
            try:
                if tag == 1:  # Utf8
                    ln = self._u2(pos)
                    pos += 2
                    pool[i] = data[pos:pos + ln].decode("utf-8", "replace")
                    pos += ln
                elif tag in (3, 4):
                    pos += 4
                elif tag in (5, 6):
                    pos += 8
                    i += 1
                elif tag in (7, 8, 16, 19, 20):
                    pool[i] = self._u2(pos)
                    pos += 2
                elif tag in (9, 10, 11, 12, 17, 18):
                    pool[i] = (self._u2(pos), self._u2(pos + 2))
                    pos += 4
                elif tag == 15:
                    pos += 3
                else:
                    return
            except Exception:
                return
            i += 1

        def utf(idx: int) -> str | None:
            v = pool[idx] if 0 < idx < count else None
            return v if isinstance(v, str) else None

        def class_name(idx: int) -> str | None:
            v = pool[idx] if 0 < idx < count else None
            if isinstance(v, int):
                return utf(v)
            return v if isinstance(v, str) else None

        for idx in range(1, count):
            if tags[idx] == 7:
                name = class_name(idx)
                if name:
                    self.classes.append(name)
            elif tags[idx] in (9, 10, 11):
                class_idx, nt_idx = pool[idx]
                owner = class_name(class_idx)
                nt = pool[nt_idx] if isinstance(pool[nt_idx], tuple) else None
                if owner and nt:
                    name = utf(nt[0])
                    desc = utf(nt[1])
                    if name and desc:
                        kind = {9: "field", 10: "method", 11: "method"}[tags[idx]]
                        self.members.append((kind, owner, name, desc))

    def provided_members(self, this_class: str) -> set[tuple[str, str, str, str]]:
        """Extract declared fields/methods of this class from its classfile."""
        data = self.data
        if len(data) < 10 or data[:4] != b"\xca\xfe\xba\xbe":
            return set()
        pos = 8
        count = self._u2(pos)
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
                    ln = self._u2(pos)
                    pos += 2
                    pool[i] = data[pos:pos + ln].decode("utf-8", "replace")
                    pos += ln
                elif tag in (3, 4):
                    pos += 4
                elif tag in (5, 6):
                    pos += 8
                    i += 1
                elif tag in (7, 8, 16, 19, 20):
                    pool[i] = self._u2(pos)
                    pos += 2
                elif tag in (9, 10, 11, 12, 17, 18):
                    pool[i] = (self._u2(pos), self._u2(pos + 2))
                    pos += 4
                elif tag == 15:
                    pos += 3
                else:
                    return set()
            except Exception:
                return set()
            i += 1

        def utf(idx: int) -> str | None:
            v = pool[idx] if 0 < idx < count else None
            return v if isinstance(v, str) else None

        pos += 2  # access_flags
        pos += 2  # this_class
        pos += 2  # super_class
        interfaces = self._u2(pos)
        pos += 2 + 2 * interfaces
        out: set[tuple[str, str, str, str]] = set()

        def skip_attrs(pos: int) -> int:
            attrs = self._u2(pos)
            pos += 2
            for _ in range(attrs):
                pos += 2
                ln = struct.unpack(">I", data[pos:pos + 4])[0]
                pos += 4 + ln
            return pos

        fields = self._u2(pos)
        pos += 2
        for _ in range(fields):
            pos += 2  # access
            name = utf(self._u2(pos))
            desc = utf(self._u2(pos + 2))
            pos += 4
            pos = skip_attrs(pos)
            if name and desc:
                out.add(("field", this_class, name, desc))
        methods = self._u2(pos)
        pos += 2
        for _ in range(methods):
            pos += 2
            name = utf(self._u2(pos))
            desc = utf(self._u2(pos + 2))
            pos += 4
            pos = skip_attrs(pos)
            if name and desc:
                out.add(("method", this_class, name, desc))
        return out


# ---------------------------------------------------------------------------
# Provided baseline construction.
# ---------------------------------------------------------------------------
def _iter_jar_classfiles(zf: zipfile.ZipFile):
    for name in zf.namelist():
        if name.endswith(".class"):
            yield name, zf.read(name)


def build_provided() -> tuple[set[str], set[tuple[str, str, str, str]], set[str]]:
    """Return (provided_classes, provided_symbols, shim_source_classes)."""
    provided: set[str] = set()
    symbols: set[tuple[str, str, str, str]] = set()
    source_classes: set[str] = set()

    for jar in PROVIDED_JARS:
        if not jar.is_file():
            continue
        try:
            with zipfile.ZipFile(jar) as zf:
                for name, data in _iter_jar_classfiles(zf):
                    internal = name[:-6]
                    provided.add(internal)
                    try:
                        symbols |= Pool(data).provided_members(internal)
                    except Exception:
                        continue
        except Exception:
            continue

    for directory in PROVIDED_CLASS_DIRS:
        if not directory.is_dir():
            continue
        for cf in directory.rglob("*.class"):
            internal = cf.relative_to(directory).as_posix()[:-6]
            provided.add(internal)
            try:
                symbols |= Pool(cf.read_bytes()).provided_members(internal)
            except Exception:
                continue

    for root in SHIM_SOURCE_ROOTS:
        if not root.is_dir():
            continue
        for java in root.rglob("*.java"):
            internal = java.relative_to(root).as_posix()[:-5]
            source_classes.add(internal)
            provided.add(internal)

    lib_dir = ROOT / "libs"
    if lib_dir.is_dir():
        for jar in lib_dir.glob("*.jar"):
            try:
                with zipfile.ZipFile(jar) as zf:
                    for name, data in _iter_jar_classfiles(zf):
                        internal = name[:-6]
                        provided.add(internal)
                        try:
                            symbols |= Pool(data).provided_members(internal)
                        except Exception:
                            continue
            except Exception:
                continue

    return provided, symbols, source_classes


# ---------------------------------------------------------------------------
# Sample manifest loading.
# ---------------------------------------------------------------------------
def load_manifest(path: Path) -> list[dict]:
    if not path.is_file():
        return []
    raw = json.loads(path.read_text(encoding="utf-8"))
    if isinstance(raw, list):
        entries = raw
    elif isinstance(raw, dict):
        entries = raw.get("samples") or raw.get("entries") or []
    else:
        entries = []
    return entries


def resolve_sample_path(entry: dict) -> Path | None:
    raw = entry.get("path") or entry.get("file")
    if not raw:
        return None
    p = Path(raw)
    if not p.is_absolute():
        p = ROOT / p
    return p if p.is_file() else None


# ---------------------------------------------------------------------------
# Per-jar scanning.
# ---------------------------------------------------------------------------
def scan_class_bytes(data: bytes) -> tuple[list[str], list[tuple[str, str, str, str]]]:
    pool = Pool(data)
    return pool.classes, pool.members


def scan_jar(path: Path, depth: int = 0) -> tuple[collections.Counter, list[tuple[str, str, str, str]]]:
    """Return class reference counter and member reference list for a jar."""
    classes: collections.Counter = collections.Counter()
    members: list[tuple[str, str, str, str]] = []
    try:
        with zipfile.ZipFile(path) as zf:
            for name in zf.namelist():
                if name.endswith(".class"):
                    c, m = scan_class_bytes(zf.read(name))
                    classes.update(c)
                    members.extend(m)
                elif depth < 3 and name.lower().endswith(".jar") and name.startswith(NESTED_PREFIXES):
                    try:
                        inner = zipfile.ZipFile(zipfile.ZipFile(path).open(name))
                        for sub_name in inner.namelist():
                            if sub_name.endswith(".class"):
                                c, m = scan_class_bytes(inner.read(sub_name))
                                classes.update(c)
                                members.extend(m)
                    except Exception:
                        continue
    except Exception:
        pass
    return classes, members


def matches_prefix(name: str) -> bool:
    return name.startswith(API_PREFIXES)


# ---------------------------------------------------------------------------
# Classification helpers.
# ---------------------------------------------------------------------------
def categorize(owner: str, name: str, desc: str) -> str:
    hay = f"{owner} {name} {desc}".lower()
    for category in ("render", "bridge", "semantics"):
        if any(kw in hay for kw in CATEGORY_RULES[category]):
            return category
    return "shape"


def map_probe(owner: str, name: str) -> str:
    hay = f"{owner} {name}".lower()
    for probe, keywords in PROBE_RULES:
        if any(kw in hay for kw in keywords):
            return probe
    return "probe-linkage"


# ---------------------------------------------------------------------------
# PDT absorption (best effort).
# ---------------------------------------------------------------------------
def _pdt_binary_name() -> str:
    system = platform.system().lower()
    os_name = {"windows": "windows", "darwin": "darwin", "linux": "linux"}.get(system, system)
    arch = platform.machine().lower()
    arch = {"x86_64": "amd64", "amd64": "amd64", "aarch64": "arm64", "arm64": "arm64"}.get(arch, arch)
    return f"pdt-{os_name}-{arch}" + (".exe" if os_name == "windows" else "")


def find_pdt() -> Path | None:
    name = _pdt_binary_name()
    candidates = [
        ROOT / "build" / "pdt" / name,
        ROOT / "tools" / "bin" / name,
        ROOT / "pdt",
    ]
    for c in candidates:
        if c.is_file():
            return c
    return None


def _find_git_bash() -> Path | None:
    override = os.environ.get("PUZZLE_GIT_BASH")
    if override and Path(override).is_file():
        return Path(override)
    if os.name != "nt":
        return Path("/bin/bash") if Path("/bin/bash").is_file() else None
    found = shutil.which("bash")
    if found and "system32" not in found.lower():
        return Path(found)
    git = shutil.which("git")
    if git:
        bash = Path(git).resolve().parent.parent / "bin" / "bash.exe"
        if bash.is_file():
            return bash
    for env in ("ProgramFiles", "ProgramFiles(x86)", "LOCALAPPDATA"):
        base = os.environ.get(env)
        if not base:
            continue
        for rel in ("Git/bin/bash.exe", "Git/usr/bin/bash.exe", "Programs/Git/bin/bash.exe"):
            candidate = Path(base) / rel
            if candidate.is_file():
                return candidate
    return None


def try_absorb_pdt(sample_dirs: list[Path]) -> tuple[dict[str, list[str]], dict]:
    """Run `pdt missing --json` over sample dirs; merge missing class labels.

    Returns ({missing_class: [jar labels]}, {pdt meta}).
    """
    meta: dict = {"attempted": False, "available": False, "note": ""}
    merged: dict[str, list[str]] = {}
    pdt = find_pdt()
    bash = _find_git_bash()
    if pdt is None:
        meta["note"] = "pdt wrapper/binary not found; offline-only scan."
        return merged, meta
    use_shell = pdt.name == "pdt"
    if use_shell and bash is None:
        meta["note"] = "git bash not found; offline-only scan."
        return merged, meta

    env = os.environ.copy()
    go = shutil.which("go")
    if go:
        go_path = Path(go)
        env["PATH"] = str(go_path.parent) + os.pathsep + env.get("PATH", "")
        goroot = go_path.parent.parent
        if not env.get("GOROOT") and (goroot / "src").is_dir():
            env["GOROOT"] = str(goroot)

    for directory in sample_dirs:
        if not directory.is_dir():
            continue
        meta["attempted"] = True
        prefix = [str(bash), pdt.as_posix()] if use_shell else [str(pdt)]
        cmd = prefix + ["missing", "--json", "--mods", directory.as_posix()]
        try:
            proc = subprocess.run(cmd, cwd=str(ROOT), env=env, capture_output=True, text=True, timeout=180)
        except Exception as exc:
            meta["note"] = f"pdt run failed: {exc}"
            continue
        if proc.returncode != 0:
            meta["note"] = (proc.stderr or proc.stdout).strip()[-300:]
            continue
        try:
            report = json.loads(proc.stdout)
        except Exception as exc:
            meta["note"] = f"pdt json parse failed: {exc}"
            continue
        meta["available"] = True
        for ref, jars in (report.get("missing") or {}).items():
            merged.setdefault(ref, []).extend(jars)
    if not meta["note"] and meta["available"]:
        meta["note"] = "absorbed pdt missing --json"
    return merged, meta


# ---------------------------------------------------------------------------
# Ledger assembly.
# ---------------------------------------------------------------------------
def build_ledger(entries: list[dict], top: int, use_pdt: bool) -> dict:
    provided, symbols, source_classes = build_provided()

    # symbol key -> aggregate record
    ledger: dict[str, dict] = {}
    sample_rows: list[dict] = []
    scanned = 0
    unreadable: list[str] = []

    for entry in entries:
        path = resolve_sample_path(entry)
        label = entry.get("file") or (path.name if path else "?")
        if path is None:
            unreadable.append(label)
            sample_rows.append({"file": label, "status": "missing-file", "predicted": "版本/未判定"})
            continue
        classes, members = scan_jar(path)
        scanned += 1

        sample_missing_classes: list[str] = []
        sample_missing_members: list[str] = []
        sample_stubs = 0
        for owner, count in classes.items():
            if not matches_prefix(owner):
                continue
            if owner not in provided:
                sample_missing_classes.append(owner)
                key = f"class:{owner}"
                rec = ledger.setdefault(key, {
                    "kind": "class", "owner": owner, "name": "", "desc": "",
                    "samples": set(), "call_sites": 0,
                })
                rec["samples"].add(label)
                rec["call_sites"] += count
        for kind, owner, name, desc in members:
            if not matches_prefix(owner):
                continue
            symbol = (kind, owner, name, desc)
            if owner in provided and symbol in symbols:
                continue
            sample_missing_members.append(f"{kind}:{owner}#{name}")
            key = f"member:{kind}:{owner}:{name}:{desc}"
            rec = ledger.setdefault(key, {
                "kind": kind, "owner": owner, "name": name, "desc": desc,
                "samples": set(), "call_sites": 0,
            })
            rec["samples"].add(label)
            rec["call_sites"] += 1
            if owner in provided and owner not in source_classes:
                sample_stubs += 1

        # Predicted construction-stage failure reason for this sample.
        if sample_missing_classes:
            predicted = "缺类"
        elif sample_missing_members:
            predicted = "缺方法/字段"
        elif sample_stubs:
            predicted = "语义不符"
        elif any(categorize(owner, name, "") == "render"
                 for owner in sample_missing_classes):
            predicted = "客户端"
        else:
            predicted = "版本/未判定"
        sample_rows.append({
            "file": label,
            "loader": entry.get("loader", "unknown"),
            "side": entry.get("side", "unknown"),
            "source": entry.get("source", "unknown"),
            "missing_classes": len(sample_missing_classes),
            "missing_members": len(sample_missing_members),
            "predicted": predicted,
        })

    # Absorb pdt missing --json (class-level cross-check).
    pdt_meta: dict = {"attempted": False, "available": False, "note": "disabled"}
    if use_pdt:
        sample_dirs = sorted({resolve_sample_path(e).parent for e in entries if resolve_sample_path(e)})
        pdt_missing, pdt_meta = try_absorb_pdt(sample_dirs)
        for ref, jars in pdt_missing.items():
            if not matches_prefix(ref):
                continue
            key = f"class:{ref}"
            rec = ledger.setdefault(key, {
                "kind": "class", "owner": ref, "name": "", "desc": "",
                "samples": set(), "call_sites": 0,
            })
            for jar in jars:
                rec["samples"].add(jar)
            rec.setdefault("pdt_sourced", True)

    rows: list[dict] = []
    for rec in ledger.values():
        sample_count = len(rec["samples"])
        call_sites = rec["call_sites"]
        owner = rec["owner"]
        category = categorize(owner, rec["name"], rec["desc"])
        if owner in source_classes:
            status = "已有手写 shim"
        elif owner in provided:
            status = "形状桩"
        else:
            status = "缺失"
        rows.append({
            "kind": rec["kind"],
            "owner": owner,
            "name": rec["name"],
            "desc": rec["desc"],
            "sample_count": sample_count,
            "call_sites": call_sites,
            "score": sample_count * call_sites,
            "category": category,
            "category_label": CATEGORY_LABEL[category],
            "status": status,
            "probe": map_probe(owner, rec["name"]),
            "samples": sorted(rec["samples"]),
        })

    rows.sort(key=lambda r: (-r["score"], -r["sample_count"], r["owner"], r["name"]))

    stats = summarize(sample_rows, rows, scanned, unreadable)
    return {
        "meta": {
            "generated_at": datetime.now(timezone.utc).isoformat(timespec="seconds"),
            "tool": "tools/api_ledger.py",
            "baseline": "build/puzzle.jar + build/classes + shim sources + mojmap jar + libs",
            "pdt": pdt_meta,
            "scanned_samples": scanned,
            "unreadable": unreadable,
        },
        "stats": stats,
        "top": rows[:top],
        "entries": rows,
        "samples": sample_rows,
    }


def summarize(sample_rows: list[dict], rows: list[dict], scanned: int, unreadable: list[str]) -> dict:
    by_loader: dict[str, int] = collections.Counter()
    by_side: dict[str, int] = collections.Counter()
    by_tier: dict[str, int] = collections.Counter()
    by_source: dict[str, int] = collections.Counter()
    prereq = 0
    for row in sample_rows:
        by_loader[row.get("loader", "unknown")] += 1
        by_side[row.get("side", "unknown")] += 1
        by_source[row.get("source", "unknown")] += 1
        if row.get("is_prereq"):
            prereq += 1
    by_category: dict[str, int] = collections.Counter(r["category"] for r in rows)
    by_status: dict[str, int] = collections.Counter(r["status"] for r in rows)
    return {
        "total_samples": len(sample_rows),
        "scanned_samples": scanned,
        "unreadable_samples": len(unreadable),
        "by_loader": dict(by_loader),
        "by_side": dict(by_side),
        "by_source": dict(by_source),
        "prereq_samples": prereq,
        "missing_symbols": len(rows),
        "by_category": dict(by_category),
        "by_status": dict(by_status),
    }


# ---------------------------------------------------------------------------
# Markdown rendering.
# ---------------------------------------------------------------------------
def render_markdown(ledger: dict, top: int) -> str:
    meta, stats = ledger["meta"], ledger["stats"]
    lines: list[str] = []
    lines.append("# API 长尾缺口账本（L0）")
    lines.append("")
    lines.append(f"- 生成时间（UTC）：`{meta['generated_at']}`")
    lines.append(f"- 基线：{meta['baseline']}")
    lines.append(f"- 扫描样本：{stats['scanned_samples']} / {stats['total_samples']}"
                 f"（不可读 {stats['unreadable_samples']}）")
    pdt = meta["pdt"]
    lines.append(f"- PDT 吸收：attempted={pdt['attempted']} available={pdt['available']}"
                 f" — {pdt['note']}")
    lines.append("")
    lines.append("## 样本矩阵统计")
    lines.append("")
    lines.append(f"- 按加载器：{json.dumps(stats['by_loader'], ensure_ascii=False)}")
    lines.append(f"- 按侧：{json.dumps(stats['by_side'], ensure_ascii=False)}")
    lines.append(f"- 按来源：{json.dumps(stats['by_source'], ensure_ascii=False)}")
    lines.append(f"- 前置库样本：{stats['prereq_samples']}")
    lines.append(f"- 缺口符号总数：{stats['missing_symbols']}")
    lines.append(f"- 按分类：{json.dumps(stats['by_category'], ensure_ascii=False)}")
    lines.append(f"- 按状态：{json.dumps(stats['by_status'], ensure_ascii=False)}")
    lines.append("")

    lines.append(f"## Top {top} 缺口（score = 命中样本数 × 调用点数）")
    lines.append("")
    lines.append("| # | score | 样本 | 调用点 | 分类 | 状态 | 符号 | probe |")
    lines.append("|---|------:|-----:|-------:|------|------|------|-------|")
    for i, row in enumerate(ledger["top"], 1):
        symbol = f"{row['kind']} {row['owner']}"
        if row["name"]:
            symbol += f"#{row['name']}"
        if row["desc"]:
            symbol += f" {row['desc']}"
        sample_preview = ", ".join(row["samples"][:3])
        if len(row["samples"]) > 3:
            sample_preview += f" (+{len(row['samples']) - 3})"
        lines.append(
            f"| {i} | {row['score']} | {row['sample_count']} | {row['call_sites']} "
            f"| {row['category_label']} | {row['status']} | `{symbol}` | {row['probe']} |"
        )
    lines.append("")

    lines.append("## 分类判定规则")
    lines.append("")
    lines.append("- **①纯形状**：数据类 / 枚举 / 常量 / 空接口，未命中下列任何关键词。")
    lines.append("- **②要一点语义**：注册表、事件总线、配置、标签、模组容器、配方/战利品/资源重载。")
    lines.append("- **③要行为桥**：能力/capability、数据组件、流体、网络通道/payload/packet、"
                 "物品处理、附件、能量、存储/传输（对照 docs/FORGE_COMPAT.md §7.4）。")
    lines.append("- **④要渲染**：client / render / GUI / Screen / HUD / 贴图 / 模型 / 粒子 / 按键鼠标输入。")
    lines.append("- 判定顺序：④ → ③ → ② → ①；关键词对 owner/name/descriptor 做小写子串匹配。")
    lines.append("")
    lines.append("## 状态口径")
    lines.append("")
    lines.append("- **缺失**：owner 类不在 Puzzle 基线提供集合内。")
    lines.append("- **已有手写 shim**：owner 类来自四个 shim 源码树之一。")
    lines.append("- **形状桩**：owner 类由基线产物（jar/classes）提供，但引用的成员在提供符号索引中缺失，"
                 "即“形状在、行为未接”。")
    lines.append("")
    lines.append("## 失败归因规则（构造阶段预计失败原因）")
    lines.append("")
    lines.append("- **缺类**：样本引用的 owner 类整体缺失。")
    lines.append("- **缺方法/字段**：类已提供，但引用的成员缺失。")
    lines.append("- **语义不符**：命中形状桩（类在但行为未接）。")
    lines.append("- **客户端**：缺口落在渲染/客户端面。")
    lines.append("- **版本/未判定**：无法从离线常量池归因（版本面不在本里程碑范围）。")
    lines.append("")
    lines.append("> 本账本为离线扫描结果；除显式记录的运行期验证外，未在真实服务端/客户端构造中复核。")
    lines.append("")
    return "\n".join(lines)


def main() -> int:
    parser = argparse.ArgumentParser(description="L0 API long-tail gap ledger")
    parser.add_argument("--refresh", action="store_true",
                        help="scan the default long-tail sample manifest")
    parser.add_argument("--samples", type=Path, default=None,
                        help="explicit sample manifest JSON")
    parser.add_argument("--out", type=Path, default=DEFAULT_OUT,
                        help="output directory (default build/reports)")
    parser.add_argument("--json", action="store_true", help="print ledger JSON to stdout")
    parser.add_argument("--top", type=int, default=20, help="Top N entries (default 20)")
    parser.add_argument("--no-pdt", action="store_true", help="do not attempt pdt absorption")
    args = parser.parse_args()

    manifest = args.samples or (DEFAULT_MANIFEST if args.refresh else None)
    if manifest is None:
        parser.error("pass --refresh or --samples <manifest.json>")
    entries = load_manifest(manifest)

    ledger = build_ledger(entries, args.top, use_pdt=not args.no_pdt)

    out_dir = args.out
    out_dir.mkdir(parents=True, exist_ok=True)
    md_path = out_dir / "api-ledger.md"
    json_path = out_dir / "api-ledger.json"
    md_path.write_text(render_markdown(ledger, args.top), encoding="utf-8")
    json_path.write_text(json.dumps(ledger, ensure_ascii=False, indent=2), encoding="utf-8")

    if args.json:
        print(json.dumps(ledger, ensure_ascii=False, indent=2))
    else:
        print(f"samples={ledger['stats']['total_samples']} "
              f"missing_symbols={ledger['stats']['missing_symbols']}")
        print(f"report: {md_path.relative_to(ROOT)}")
        print(f"json:   {json_path.relative_to(ROOT)}")
        for row in ledger["top"][:args.top]:
            print(f"  {row['score']:5d}  {row['sample_count']:3d} samples  "
                  f"{row['category_label']}  {row['status']}  {row['owner']}#{row['name']}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
