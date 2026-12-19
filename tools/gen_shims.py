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
"""
Shape-stub generator for the long-tail API surface (LONGTAIL_PLAN §2.2).

Reads the official Forge 52.1.21 / NeoForge 21.1.268 / Fabric API 0.116.7 jars,
takes signatures with an ASM helper (tools/GenShims.java), and writes generated
shape stubs to the three shim trees' ``src-gen/`` roots:

  * ``forge-shim/src-gen/``
  * ``neoforge-shim/src-gen/``
  * ``fabric-api-shim/src-gen/``

Hand-written semantic classes live in ``src/`` and are never overwritten: the
generator skips any class for which a hand-written source already exists.
Generated stubs carry ``@PuzzleStub`` and call ``StubTracker.hit(...)`` on first
use; the registered stub set is written to ``src/main/resources/META-INF/
puzzle-stubs.json`` so the runtime diagnostics can enumerate them.

Usage:
    python tools/gen_shims.py [--eco forge,neoforge,fabric] [--packages PKG,...]
                              [--only-missing] [--dry-run] [--report] [--json]

Deterministic: a re-run over the same inputs rewrites byte-identical sources and
manifest.
"""
from __future__ import annotations

import argparse
import json
import os
import subprocess
import zipfile
from dataclasses import dataclass, field
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
TOOLS = ROOT / "tools"
CACHE = ROOT / ".puzzle-cache" / "gen-shims"
LIBS = ROOT / "libs"
BUILD_REPORTS = ROOT / "build" / "reports"

# ---------------------------------------------------------------------------
# Ecosystem configuration.
# ---------------------------------------------------------------------------

FORGE_JAR_DEFAULT = r"E:\Minecraft-Puzzle\.puzzle-cache\forge-ref\forge-1.21.1-52.1.21-universal.jar"
NEO_UNIVERSAL_DEFAULT = (
    r"E:\我的世界整合包\最新版电脑端 大爱仙尊 1.21.1(服务器+懒人包+解压既玩)"
    r"\.minecraft\libraries\net\neoforged\neoforge\21.1.268\neoforge-21.1.268-universal.jar"
)
NEO_CLIENT_DEFAULT = (
    r"E:\我的世界整合包\最新版电脑端 大爱仙尊 1.21.1(服务器+懒人包+解压既玩)"
    r"\.minecraft\libraries\net\neoforged\neoforge\21.1.268\neoforge-21.1.268-client.jar"
)
FABRIC_JAR_DEFAULT = r"E:\mods\fabric-api-0.116.7+1.21.1.jar"

ECOSYSTEMS: dict[str, dict] = {
    "forge": {
        "sources": [os.environ.get("PUZZLE_FORGE_JAR", FORGE_JAR_DEFAULT)],
        "shim": "forge-shim",
        "prefixes": ["net/minecraftforge/"],
        # First-batch package whitelist (non-render API gaps; event / registry / common util).
        "packages": [
            "net/minecraftforge/common/",
            "net/minecraftforge/event/",
            "net/minecraftforge/registries/",
            "net/minecraftforge/utility/",
            "net/minecraftforge/forgespi/",
        ],
    },
    "neoforge": {
        "sources": [
            os.environ.get("PUZZLE_NEO_UNIVERSAL_JAR", NEO_UNIVERSAL_DEFAULT),
            os.environ.get("PUZZLE_NEO_CLIENT_JAR", NEO_CLIENT_DEFAULT),
        ],
        "shim": "neoforge-shim",
        "prefixes": ["net/neoforged/"],
        "packages": [
            "net/neoforged/neoforge/common/",
            "net/neoforged/neoforge/event/",
            "net/neoforged/neoforge/registries/",
        ],
    },
    "fabric": {
        "sources": [os.environ.get("PUZZLE_FABRIC_JAR", FABRIC_JAR_DEFAULT)],
        "shim": "fabric-api-shim",
        "prefixes": ["net/fabricmc/fabric/api/"],
        "packages": [
            "net/fabricmc/fabric/api/event/",
            "net/fabricmc/fabric/api/resource/",
            "net/fabricmc/fabric/api/object/",
            "net/fabricmc/fabric/api/entity/",
            "net/fabricmc/fabric/api/command/",
            "net/fabricmc/fabric/api/util/",
            "net/fabricmc/fabric/api/client/event/lifecycle/",
        ],
    },
}

SHIM_ROOTS = ["forge-shim", "neoforge-shim", "fabric-api-shim", "plus-shim"]

STUB_ANNOTATION = "dev.puzzle.stub.PuzzleStub"
STUB_TRACKER = "dev.puzzle.stub.StubTracker"

HEADER = """\
/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
 * WIP / experimental: this project is incomplete; do not use for daily play.
 *
 * AUTO-GENERATED by tools/gen_shims.py — DO NOT EDIT BY HAND.
 * Shape stub: the class/shape exists, behavior is not wired; see LONGTAIL_PLAN §2.2.
 */
"""

PRIM_DESC = {
    "B": "byte", "C": "char", "D": "double", "F": "float", "I": "int",
    "J": "long", "S": "short", "Z": "boolean", "V": "void",
}

# JDK built-ins are always resolvable on the compile/run classpath; do not
# require them to appear in the puzzle baseline provided set.
BUILTIN_PREFIXES = ("java/", "javax/")

# Ecosystem API namespaces are generation targets: handwritten ones are caught by the
# src/ handwritten scan, generated ones by the src-gen existing scan. Their compiled classfiles
# in puzzle.jar/build/classes must not count as baseline provided surface (otherwise a rerun
# self-skips the stubs it produced on the previous build).
ECOSYSTEM_PREFIXES = ("net/minecraftforge/", "net/neoforged/", "net/fabricmc/")


def _is_builtin(internal: str) -> bool:
    return internal.startswith(BUILTIN_PREFIXES)


# ---------------------------------------------------------------------------
# Descriptor parsing.
# ---------------------------------------------------------------------------

def _read_type(desc: str, i: int) -> tuple[str, int]:
    """Return (java type, next index) for one JVMC descriptor token."""
    if desc[i] == "[":
        inner, j = _read_type(desc, i + 1)
        return inner + "[]", j
    if desc[i] == "L":
        end = desc.index(";", i)
        internal = desc[i + 1:end]
        # Java source spells nested types with '.' (Inner.Inner), not JVMC '$'.
        return internal.replace("/", ".").replace("$", "."), end + 1
    prim = PRIM_DESC[desc[i]]
    return prim, i + 1


def parse_method_desc(desc: str) -> tuple[list[str], str]:
    assert desc.startswith("(")
    i = 1
    params: list[str] = []
    while desc[i] != ")":
        t, i = _read_type(desc, i)
        params.append(t)
    ret, _ = _read_type(desc, i + 1)
    return params, ret


def field_type(desc: str) -> str:
    t, _ = _read_type(desc, 0)
    return t


def internal_from_java(java: str) -> str:
    return java.replace(".", "/")


def internal_path(internal: str) -> Path:
    return Path(internal + ".java")


# ---------------------------------------------------------------------------
# Baseline collection: classes/symbols already provided by the build.
# ---------------------------------------------------------------------------

def _classfile_access(data: bytes) -> int | None:
    """Read the access_flags word (offset 8) from a classfile; None when malformed."""
    if len(data) < 10 or data[:4] != b"\xca\xfe\xba\xbe":
        return None
    return int.from_bytes(data[8:10], "big")


def _jar_class_access(jar: Path) -> dict[str, int]:
    out: dict[str, int] = {}
    if not jar.is_file():
        return out
    try:
        with zipfile.ZipFile(jar) as zf:
            for n in zf.namelist():
                if n.endswith(".class"):
                    acc = _classfile_access(zf.read(n))
                    if acc is not None:
                        out[n[:-6]] = acc
                elif n.lower().endswith(".jar") and n.lower().startswith("meta-inf/jars/"):
                    try:
                        inner = zipfile.ZipFile(zipfile.ZipFile(jar).open(n))
                        for x in inner.namelist():
                            if x.endswith(".class"):
                                acc = _classfile_access(inner.read(x))
                                if acc is not None:
                                    out[x[:-6]] = acc
                    except Exception:
                        pass
    except Exception:
        pass
    return out


def collect_existing_generated() -> set[str]:
    """Internal names already emitted under any shim's ``src-gen/`` root."""
    existing: set[str] = set()
    for root in SHIM_ROOTS:
        src_gen = ROOT / root / "src-gen"
        if src_gen.is_dir():
            for java in src_gen.rglob("*.java"):
                existing.add(java.relative_to(src_gen).as_posix()[:-5])
    return existing


def collect_provided() -> tuple[set[str], dict[str, int], dict[str, set[str]]]:
    """Return (provided_classes, provided_access, handwritten_shim_sources by root)."""
    provided: set[str] = set()
    access: dict[str, int] = {}
    for jar in [ROOT / "build" / "puzzle.jar", ROOT / "plus-shim.jar",
                ROOT / "build" / "plus-shim.jar"]:
        amap = _jar_class_access(jar)
        access |= amap
        provided |= set(amap)
    mojmap = ROOT / "run-test" / ".puzzle" / "game" / "minecraft-1.21.1-mojmap.jar"
    amap = _jar_class_access(mojmap)
    access |= amap
    provided |= set(amap)
    for lib in LIBS.glob("*.jar"):
        amap = _jar_class_access(lib)
        access |= amap
        provided |= set(amap)
    classes_dir = ROOT / "build" / "classes"
    if classes_dir.is_dir():
        for cf in classes_dir.rglob("*.class"):
            internal = cf.relative_to(classes_dir).as_posix()[:-6]
            provided.add(internal)
            acc = _classfile_access(cf.read_bytes())
            if acc is not None:
                access[internal] = acc
    handwritten: dict[str, set[str]] = {}
    for root in SHIM_ROOTS:
        src = ROOT / root / "src"
        names: set[str] = set()
        if src.is_dir():
            for java in src.rglob("*.java"):
                names.add(java.relative_to(src).as_posix()[:-5])
        handwritten[root] = names
    # Drop ecosystem-prefixed compiled outputs from the baseline (see ECOSYSTEM_PREFIXES).
    provided = {n for n in provided if not n.startswith(ECOSYSTEM_PREFIXES)}
    for n in [k for k in access if k.startswith(ECOSYSTEM_PREFIXES)]:
        access.pop(n, None)
    return provided, access, handwritten


def _accessible(internal: str, access: dict[str, int]) -> bool:
    """A public stub in another package may only reference clearly public types."""
    if _is_builtin(internal):
        return True
    acc = access.get(internal)
    if acc is None:
        return False  # conservative: unverifiable visibility -> skip the member
    # Public, and not also flagged private/protected (remapped jars can carry odd flag sets).
    return bool(acc & 0x0001) and not (acc & 0x0002) and not (acc & 0x0004)


# ---------------------------------------------------------------------------
# ASM descriptor extraction.
# ---------------------------------------------------------------------------

def _jdk_home() -> Path:
    env = os.environ.get("PUZZLE_JAVA_HOME") or os.environ.get("JAVA_HOME")
    if env and Path(env, "bin", "javac.exe").is_file():
        return Path(env)
    pinned = Path(r"D:\forge\runtime\jdk-21.0.9+10")
    if pinned.is_dir():
        return pinned
    raise SystemExit("JDK 21 not found; set PUZZLE_JAVA_HOME")


def _asm_classpath() -> str:
    jars = ["asm-9.8.jar", "asm-tree-9.8.jar"]
    return os.pathsep.join(str(LIBS / j) for j in jars)


def ensure_helper_compiled() -> None:
    CACHE.mkdir(parents=True, exist_ok=True)
    marker = CACHE / "GenShims.class"
    if marker.is_file():
        return
    jdk = _jdk_home()
    javac = jdk / "bin" / "javac.exe"
    cmd = [str(javac), "-cp", _asm_classpath(), "-d", str(CACHE), str(TOOLS / "GenShims.java")]
    subprocess.run(cmd, check=True)


def extract_descriptors(jar: str, prefixes: list[str], out_json: Path) -> dict:
    ensure_helper_compiled()
    jdk = _jdk_home()
    java = jdk / "bin" / "java.exe"
    cp = os.pathsep.join([str(CACHE), _asm_classpath()])
    cmd = [str(java), "-cp", cp, "GenShims", jar, ",".join(prefixes), str(out_json)]
    subprocess.run(cmd, check=True)
    return json.loads(out_json.read_text(encoding="utf-8"))


# ---------------------------------------------------------------------------
# Generation model.
# ---------------------------------------------------------------------------

@dataclass
class Report:
    ecosystems: dict[str, dict] = field(default_factory=dict)


def _is_private(access: int) -> bool:
    return bool(access & 0x0002)


def _is_protected(access: int) -> bool:
    return bool(access & 0x0004)


def _is_static(access: int) -> bool:
    return bool(access & 0x0008)


def _is_abstract(access: int) -> bool:
    return bool(access & 0x0400)


def _is_enum(access: int) -> bool:
    return bool(access & 0x4000)


def _access_modifiers(access: int, is_interface: bool) -> str:
    if _is_private(access):
        mods = "private"
    elif _is_protected(access):
        mods = "protected"
    else:
        mods = "public"
    if _is_static(access):
        mods += " static"
    return mods


def _escape(s: str) -> str:
    return s.replace("\\", "\\\\").replace('"', '\\"')


def _constant_literal(value) -> str | None:
    if value is None or value == "null":
        return None
    if isinstance(value, str):
        return '"' + _escape(value) + '"'
    if isinstance(value, bool):
        return "true" if value else "false"
    if isinstance(value, int):
        if -(2 ** 31) <= value < 2 ** 31:
            return str(value)
        return str(value) + "L"
    if isinstance(value, float):
        return repr(value) + "f"
    return None


def _default_return(ret: str) -> str:
    if ret == "void":
        return ""
    if ret in ("byte", "char", "short", "int", "long"):
        return "0"
    if ret == "float":
        return "0.0f"
    if ret == "double":
        return "0.0"
    if ret == "boolean":
        return "false"
    return "null"


def _bad_types(desc: str, provided: set[str], generated: set[str],
               access: dict[str, int]) -> tuple[list[str], list[str]]:
    """Return (unresolved, inaccessible) internal names referenced by the descriptor."""
    unresolved: list[str] = []
    inaccessible: list[str] = []
    i = 0
    while i < len(desc):
        c = desc[i]
        if c == "L":
            end = desc.index(";", i)
            internal = desc[i + 1:end]
            if not _is_builtin(internal):
                if internal not in provided and internal not in generated:
                    unresolved.append(internal)
                elif not _accessible(internal, access):
                    inaccessible.append(internal)
            i = end + 1
        elif c == "[":
            i += 1
        else:
            i += 1
    return unresolved, inaccessible


def generate_class(cls: dict, provided: set[str], generated: set[str],
                   access: dict[str, int], eco: str,
                   source_label: str) -> tuple[str | None, list[str], list[str], list[str]]:
    """Return (java source or None, generated files, skipped class reasons, skipped member reasons)."""
    name = cls["name"]
    reasons: list[str] = []
    skip_members: list[str] = []

    if cls.get("outer") or "$" in name:
        return None, reasons, [f"nested class {name}"], skip_members
    if name.rsplit("/", 1)[-1] in ("package-info", "module-info"):
        return None, reasons, [f"special file class {name}"], skip_members
    if cls.get("annotation"):
        return None, reasons, [f"annotation type {name}"], skip_members

    supers = [cls.get("super", "")] + list(cls.get("interfaces", []))
    for sup in supers:
        if not sup:
            continue
        if sup == "java/lang/Record":
            return None, reasons, [f"record superclass {name} cannot be stubbed"], skip_members
        if _is_builtin(sup):
            continue
        if sup not in provided and sup not in generated:
            return None, reasons, [f"unresolved super/interface {sup} for {name}"], skip_members
        if not _accessible(sup, access):
            return None, reasons, [f"inaccessible super/interface {sup} for {name}"], skip_members

    # Contract-bearing supertypes carry inherited abstract methods / final methods /
    # protected visibility that a shape stub cannot reproduce safely; defer these to
    # hand-written semantic bridges rather than emit code that fails javac.
    super_name = cls.get("super", "")
    has_contract_super = super_name and super_name != "java/lang/Object" and not _is_builtin(super_name)
    if has_contract_super or cls.get("interfaces"):
        return None, reasons, [f"contract-bearing supertype deferred: {name}"], skip_members

    is_interface = bool(cls.get("interface"))
    is_enum = bool(cls.get("enum")) and not is_interface
    is_abstract = bool(cls.get("abstract")) and not is_interface

    # Methods / fields after resolution.
    methods: list[dict] = []
    for m in cls.get("methods", []):
        mname = m["name"]
        if mname in ("<init>", "<clinit>"):
            skip_members.append(f"{name}#{mname}{m['desc']}: constructor skipped")
            continue
        if m["access"] & 0x0100:  # native
            skip_members.append(f"{name}#{mname}{m['desc']}: native skipped")
            continue
        if m["access"] & 0x1000 or m["access"] & 0x0040 or mname.startswith("lambda$"):
            skip_members.append(f"{name}#{mname}{m['desc']}: synthetic/bridge/lambda skipped")
            continue
        if is_interface and (m["access"] & 0x0002 or m["access"] & 0x0004):
            skip_members.append(f"{name}#{mname}{m['desc']}: interface private/protected skipped")
            continue
        unresolved, inaccessible = _bad_types(m["desc"], provided, generated, access)
        if unresolved:
            skip_members.append(f"{name}#{mname}{m['desc']}: unresolved {unresolved}")
            continue
        if inaccessible:
            skip_members.append(f"{name}#{mname}{m['desc']}: inaccessible {inaccessible}")
            continue
        methods.append(m)

    fields: list[dict] = []
    enum_constants: list[str] = []
    for f in cls.get("fields", []):
        fname = f["name"]
        if f["access"] & 0x1000:  # synthetic
            continue
        unresolved, inaccessible = _bad_types(f["desc"], provided, generated, access)
        if unresolved:
            skip_members.append(f"{name}#{fname}{f['desc']}: unresolved {unresolved}")
            continue
        if inaccessible:
            skip_members.append(f"{name}#{fname}{f['desc']}: inaccessible {inaccessible}")
            continue
        if is_enum and f["desc"] == "L" + name + ";":
            enum_constants.append(fname)
            continue
        const = _constant_literal(f.get("constant"))
        if const is not None and f["access"] & 0x0008 and f["access"] & 0x0010:
            fields.append({"name": fname, "desc": f["desc"], "literal": const})
        else:
            skip_members.append(f"{name}#{fname}{f['desc']}: non-constant field skipped")

    pkg_parts = name.rsplit("/", 1)
    if len(pkg_parts) == 2:
        package = pkg_parts[0].replace("/", ".")
        simple = pkg_parts[1]
    else:
        package = ""
        simple = name

    lines: list[str] = [HEADER]
    if package:
        lines.append(f"package {package};")
        lines.append("")

    def annotate(member: str, desc: str, note: str) -> list[str]:
        return [
            f'@{STUB_ANNOTATION}(source = "{_escape(source_label)}", '
            f'owner = "{_escape(name)}", member = "{_escape(member)}", '
            f'desc = "{_escape(desc)}", note = "{_escape(note)}")',
        ]

    note = "generated shape stub; behavior not wired"
    lines += annotate("", "", note)

    if is_interface:
        lines.append(f"public interface {simple} {{")
        for m in methods:
            params, ret = parse_method_desc(m["desc"])
            pnames = [f"p{i}" for i in range(len(params))]
            pstr = ", ".join(f"{t} {p}" for t, p in zip(params, pnames))
            lines.append(f"    public abstract {ret} {m['name']}({pstr});")
        lines.append("}")
    elif is_enum:
        body = ", ".join(enum_constants) if enum_constants else ""
        lines.append(f"public enum {simple} {{")
        lines.append(f"    {body};")
        lines.append("}")
    else:
        extends = ""
        if cls.get("super") and cls["super"] != "java/lang/Object":
            extends = " extends " + cls["super"].replace("/", ".").replace("$", ".")
        impl = ""
        if cls.get("interfaces"):
            impl = " implements " + ", ".join(
                i.replace("/", ".").replace("$", ".") for i in cls["interfaces"])
        class_mods = "public"
        if is_abstract:
            class_mods += " abstract"
        lines.append(f"{class_mods} class {simple}{extends}{impl} {{")
        for f in fields:
            lines.append(f"    public static final {field_type(f['desc'])} {f['name']} = {f['literal']};")
        for m in methods:
            params, ret = parse_method_desc(m["desc"])
            pnames = [f"p{i}" for i in range(len(params))]
            pstr = ", ".join(f"{t} {p}" for t, p in zip(params, pnames))
            mods = _access_modifiers(m["access"], False)
            lines.append("")
            lines += annotate(m["name"], m["desc"], note)
            body: list[str] = []
            body.append(f'{STUB_TRACKER}.hit("{_escape(name)}", "{_escape(m["name"])}", '
                        f'"{_escape(m["desc"])}", "{_escape(note)}");')
            ret_expr = _default_return(ret)
            if ret != "void":
                body.append(f"return {ret_expr};")
            lines.append(f"    {mods} {ret} {m['name']}({pstr}) {{")
            for b in body:
                lines.append("        " + b)
            lines.append("    }")
        lines.append("}")

    return "\n".join(lines) + "\n", reasons, [], skip_members


def main() -> int:
    ap = argparse.ArgumentParser(description="Generate Forge/NeoForge/Fabric shape stubs")
    ap.add_argument("--eco", default=",".join(ECOSYSTEMS.keys()),
                    help="comma-separated ecosystem selection")
    ap.add_argument("--packages", default="", help="comma-separated internal package prefixes")
    ap.add_argument("--only-missing", action="store_true",
                    help="skip classes already present in the baseline (default behaviour)")
    ap.add_argument("--dry-run", action="store_true", help="report only; write no sources")
    ap.add_argument("--report", action="store_true", help="write build/reports/gen-shims-report.json")
    ap.add_argument("--json", action="store_true", help="print report JSON to stdout")
    args = ap.parse_args()

    selected = [e.strip() for e in args.eco.split(",") if e.strip() in ECOSYSTEMS]
    provided, access, handwritten = collect_provided()
    # Already-emitted stubs are generation output, not baseline provided surface: a rerun rewrites
    # them deterministically instead of self-skipping them because they now compile into puzzle.jar.
    existing_generated = collect_existing_generated()
    provided -= existing_generated

    report: dict = {"ecosystems": {}}
    all_stubs: list[dict] = []
    generated_files: list[Path] = []

    for eco in selected:
        cfg = ECOSYSTEMS[eco]
        shim = cfg["shim"]
        pkg_filter = [p.strip() for p in args.packages.split(",") if p.strip()] or cfg["packages"]
        # Match a class when its name starts with any configured package prefix.
        def in_pkg(name: str) -> bool:
            return any(name.startswith(p) for p in pkg_filter)

        eco_report = {
            "sources": [s for s in cfg["sources"] if s],
            "packages": pkg_filter,
            "generated_classes": 0,
            "generated_methods": 0,
            "skipped_handwritten": 0,
            "skipped_provided": 0,
            "skipped": [],
            "skipped_members": [],
        }
        generated: set[str] = set(existing_generated)

        descriptors: list[dict] = []
        for jar in cfg["sources"]:
            if not Path(jar).is_file():
                eco_report["skipped"].append(f"missing jar: {jar}")
                continue
            out = CACHE / f"{eco}-{Path(jar).stem}.json"
            descriptors.append(extract_descriptors(jar, cfg["prefixes"], out))

        # Merge classes across sources (universal + client), first wins.
        merged: dict[str, dict] = {}
        for desc in descriptors:
            for cls in desc.get("classes", []):
                merged.setdefault(cls["name"], cls)

        src_gen = ROOT / shim / "src-gen"
        existing_src_gen = set()
        if src_gen.is_dir():
            for java in src_gen.rglob("*.java"):
                existing_src_gen.add(java.relative_to(src_gen).as_posix()[:-5])

        # Stale generated files from a previous run are removed before rewrite.
        if not args.dry_run and src_gen.is_dir():
            for old in src_gen.rglob("*.java"):
                old.unlink()

        for name in sorted(merged):
            cls = merged[name]
            if not in_pkg(name):
                continue
            if name in provided:
                eco_report["skipped_provided"] += 1
                continue
            # Hand-written in this shim or any other shim root.
            hw = any(name in names for names in handwritten.values())
            if hw:
                eco_report["skipped_handwritten"] += 1
                continue
            source_label = cls.get("source", "")
            source_label_short = Path(source_label).name if source_label else eco
            java, _, class_reasons, member_reasons = generate_class(
                cls, provided, generated, access, eco, source_label_short)
            if java is None:
                eco_report["skipped"].extend(class_reasons)
                eco_report["skipped_members"].extend(member_reasons)
                continue

            generated.add(name)
            rel = internal_path(name)
            target = src_gen / rel
            if not args.dry_run:
                target.parent.mkdir(parents=True, exist_ok=True)
                target.write_text(java, encoding="utf-8")
            generated_files.append(target)
            eco_report["generated_classes"] += 1
            eco_report["generated_methods"] += sum(
                1 for m in cls.get("methods", []) if m["name"] not in ("<init>", "<clinit>"))
            all_stubs.append({
                "owner": name,
                "member": "",
                "desc": "",
                "source": source_label_short,
                "note": "generated shape stub; behavior not wired",
            })
            for m in cls.get("methods", []):
                if m["name"] in ("<init>", "<clinit>"):
                    continue
                all_stubs.append({
                    "owner": name,
                    "member": m["name"],
                    "desc": m["desc"],
                    "source": source_label_short,
                    "note": "generated shape stub; behavior not wired",
                })

        report["ecosystems"][eco] = eco_report

    # Combined stub manifest (committed generated resource, copied into puzzle.jar by build.sh).
    manifest = {
        "_meta": {
            "generator": "tools/gen_shims.py",
            "note": "AUTO-GENERATED; do not edit. Shape stubs registered for runtime StubTracker enumeration.",
        },
        "stubs": all_stubs,
    }
    manifest_path = ROOT / "src" / "main" / "resources" / "META-INF" / "puzzle-stubs.json"
    if not args.dry_run:
        manifest_path.parent.mkdir(parents=True, exist_ok=True)
        manifest_path.write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n",
                                 encoding="utf-8")

    if args.report:
        BUILD_REPORTS.mkdir(parents=True, exist_ok=True)
        (BUILD_REPORTS / "gen-shims-report.json").write_text(
            json.dumps(report, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

    if args.json:
        print(json.dumps(report, ensure_ascii=False, indent=2))
    else:
        for eco, r in report["ecosystems"].items():
            print(f"[gen-shims] {eco}: classes={r['generated_classes']} "
                  f"methods={r['generated_methods']} handwritten-skip={r['skipped_handwritten']} "
                  f"provided-skip={r['skipped_provided']} skipped={len(r['skipped'])} "
                  f"members-skipped={len(r['skipped_members'])}")
            for s in r["skipped"][:10]:
                print("    skip: " + s)
        print(f"[gen-shims] manifest stubs={len(all_stubs)} -> {manifest_path.relative_to(ROOT)}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
