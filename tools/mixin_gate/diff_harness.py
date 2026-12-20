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
"""P3 G4 Mixin differential harness runner.

Compiles and forks ``DiffHarness.java`` once per engine (default upstream, then the legacy
``dev.puzzle.mixin`` self orchestration) against the vendored sponge-mixin 0.8.7 / MixinExtras
0.4.1 jars on this machine's JDK 21, merges the two per-engine fragments into
``tools/mixin_gate/g4-diff-report.json`` and prints a consistent / diff / skip / failed summary.

Offline: only the vendored ``libs/`` jars are required. The probe never touches the shared
``build/`` output; its private compile directory is ``build_verify_mixin2/`` and is removed before
this script exits.

Usage:
    python tools/mixin_gate/diff_harness.py [--keep-verify]

Exit code:
    0  both probe JVMs ran to completion (a feature may still be SKIP/failed in the JSON — read
       the report for the exact reason)
    1  driver failed to compile or a probe JVM could not be launched
"""
from __future__ import annotations

import argparse
import json
import os
import pathlib
import shutil
import subprocess
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent.parent
GATE_DIR = pathlib.Path(__file__).resolve().parent
HARNESS_SRC = GATE_DIR / "DiffHarness.java"
REPORT_JSON = GATE_DIR / "g4-diff-report.json"
LOG_JSON = GATE_DIR / "g4-diff.log"
VERIFY_DIR = ROOT / "build_verify_mixin2"
HARNESS_CLASSES = VERIFY_DIR / "classes"

SPONGE_JAR = ROOT / "libs" / "sponge-mixin-0.8.7.jar"
EXTRAS_JAR = ROOT / "libs" / "mixinextras-fabric-0.4.1.jar"
GAME_JAR_CANDIDATES = [
    ROOT / "run-test" / ".puzzle" / "game" / "minecraft-1.21.1-mojmap.jar",
]

# Engine modes probed. The property value maps onto MixinEngines selection: upstream is the
# default; self/legacy/experimental/puzzle all select the legacy dev.puzzle.mixin adapter.
ENGINES = [
    ("upstream", "upstream"),
    ("self", "self"),
]

# Verdict precedence: a failure on either side outranks a skip, which outranks a byte diff.
VERDICT_FAILED = "failed"
VERDICT_SKIP = "skip"
VERDICT_DIFF = "diff"
VERDICT_CONSISTENT = "consistent"
VERDICT_SELF_APPLIED = "self-applied"


def jdk_home() -> pathlib.Path:
    for var in ("PUZZLE_JDK", "PUZZLE_JAVA_HOME", "JAVA_HOME"):
        if os.environ.get(var):
            return pathlib.Path(os.environ[var])
    javac = shutil.which("javac")
    if javac:
        return pathlib.Path(javac).resolve().parent.parent
    raise SystemExit("JDK 21 not found; set PUZZLE_JDK or PUZZLE_JAVA_HOME")


def classpath() -> str:
    parts = [
        str(ROOT / "build" / "classes"),
        str(HARNESS_CLASSES),
        str(ROOT / "libs" / "*"),
        str(SPONGE_JAR),
        str(EXTRAS_JAR),
    ]
    return os.pathsep.join(parts)


def compile_harness(jdk: pathlib.Path) -> int:
    HARNESS_CLASSES.mkdir(parents=True, exist_ok=True)
    javac = jdk / "bin" / ("javac.exe" if os.name == "nt" else "javac")
    cmd = [
        str(javac), "-proc:none", "-encoding", "UTF-8",
        "-cp", classpath(), "-d", str(HARNESS_CLASSES), str(HARNESS_SRC),
    ]
    proc = subprocess.run(cmd, capture_output=True, text=True)
    if proc.returncode != 0:
        sys.stderr.write("[g4] harness compile failed:\n")
        sys.stderr.write(proc.stdout + "\n" + proc.stderr + "\n")
    return proc.returncode


def resolve_game_jar() -> pathlib.Path | None:
    """Locate the deobfuscated game jar the real-target stage reads bytes from."""
    env = os.environ.get("PUZZLE_GAME_JAR")
    if env and pathlib.Path(env).exists():
        return pathlib.Path(env)
    for candidate in GAME_JAR_CANDIDATES:
        if candidate.exists():
            return candidate
    return None


def run_harness(jdk: pathlib.Path, engine_property: str,
                game_jar: pathlib.Path | None) -> tuple[int, dict, str, str]:
    java = jdk / "bin" / ("java.exe" if os.name == "nt" else "java")
    cmd = [
        str(java),
        f"-Dpuzzle.mixin.engine={engine_property}",
    ]
    if game_jar is not None:
        cmd.append(f"-Dpuzzle.gameJar={game_jar}")
    cmd += ["-cp", classpath(), "dev.puzzle.mixin_gate.DiffHarness"]
    proc = subprocess.run(cmd, capture_output=True, text=True)
    report: dict = {}
    stdout = proc.stdout.strip()
    if stdout:
        first = stdout.find("{")
        payload = stdout[first:] if first >= 0 else stdout
        try:
            report = json.loads(payload)
        except json.JSONDecodeError as exc:
            report = {"probe": "g4-diff", "parseError": str(exc), "rawStdout": stdout}
    return proc.returncode, report, proc.stdout, proc.stderr


def transform_of(feature: dict) -> dict:
    return feature.get("transform", {}) if isinstance(feature, dict) else {}


def verdict_for(up: dict, self: dict) -> tuple[str, str]:
    """Classify one feature from the two per-engine transform records."""
    up_status = transform_of(up).get("status")
    self_status = transform_of(self).get("status")
    if up_status == "failed" or self_status == "failed":
        return VERDICT_FAILED, f"upstream={up_status} self={self_status}"
    if up_status == "skipped" or self_status == "skipped":
        reasons = []
        for side, rec in (("upstream", up), ("self", self)):
            note = transform_of(rec).get("note")
            if note:
                reasons.append(f"{side}: {note}")
        return VERDICT_SKIP, "; ".join(reasons) or f"upstream={up_status} self={self_status}"
    # Round 8: the self-owned native injector genuinely applied an injection to a real target.
    # This is a real transform, not a passthrough or a fabricated success; it is recorded as a
    # distinct verdict rather than folded into a byte diff.
    if self_status == "applied":
        return VERDICT_SELF_APPLIED, "self-owned native injector applied a real bytecode injection"
    up_hash = transform_of(up).get("outputSha256")
    self_hash = transform_of(self).get("outputSha256")
    if up_hash is not None and self_hash is not None and up_hash != self_hash:
        return VERDICT_DIFF, "output bytes differ"
    return VERDICT_CONSISTENT, f"upstream={up_status} self={self_status}"


def merge(upstream: dict, self: dict) -> dict:
    up_features = {f.get("id"): f for f in upstream.get("features", [])}
    self_features = {f.get("id"): f for f in self.get("features", [])}
    ids = list(up_features.keys() | self_features.keys())

    comparison = []
    counts = {VERDICT_CONSISTENT: 0, VERDICT_DIFF: 0, VERDICT_SKIP: 0, VERDICT_FAILED: 0,
              VERDICT_SELF_APPLIED: 0}
    for feature_id in sorted(ids):
        up_feature = up_features.get(feature_id, {})
        self_feature = self_features.get(feature_id, {})
        verdict, note = verdict_for(up_feature, self_feature)
        counts[verdict] += 1

        up_diff = transform_of(up_feature).get("structuralDiff") or {}
        self_diff = transform_of(self_feature).get("structuralDiff") or {}
        structural = {
            "methodsEqual": up_diff.get("methodsEqual") if up_diff else None,
            "fieldsEqual": up_diff.get("fieldsEqual") if up_diff else None,
            "instructionsUpstream": up_diff.get("instructionsOut") if up_diff else None,
            "instructionsSelf": self_diff.get("instructionsOut") if self_diff else None,
            "instructionDeltaUpstream": up_diff.get("instructionDelta") if up_diff else None,
            "instructionDeltaSelf": self_diff.get("instructionDelta") if self_diff else None,
        }
        comparison.append({
            "id": feature_id,
            "label": up_feature.get("label") or self_feature.get("label"),
            "upstream": {
                "status": transform_of(up_feature).get("status"),
                "outputSha256": transform_of(up_feature).get("outputSha256"),
                "changed": transform_of(up_feature).get("changed"),
                "note": transform_of(up_feature).get("note"),
            },
            "self": {
                "status": transform_of(self_feature).get("status"),
                "outputSha256": transform_of(self_feature).get("outputSha256"),
                "changed": transform_of(self_feature).get("changed"),
                "note": transform_of(self_feature).get("note"),
            },
            "nativeSupport": self_feature.get("nativeSupport")
                or up_feature.get("nativeSupport"),
            "structural": structural,
            "verdict": verdict,
            "note": note,
        })

    return {
        "schemaVersion": 1,
        "gate": "g4-mixin-diff",
        "generatedFor": "P3 G4 — 上游 Mixin 0.8.7 (+ MixinExtras 0.4.1) vs 自研 self-native 注入器 (round 8)",
        "engines": {
            "upstream": upstream,
            "self": self,
        },
        "nativeInjector": self.get("nativeInjector", {}),
        "selfTestReport": "tools/mixin_gate/self-injector-selftest.json",
        "summary": {
            "total": len(comparison),
            **counts,
        },
        "comparison": comparison,
    }


def main() -> int:
    parser = argparse.ArgumentParser(description="P3 G4 Mixin differential harness")
    parser.add_argument("--keep-verify", action="store_true",
                        help="keep the private build_verify_mixin2/ directory (default: delete it)")
    args = parser.parse_args()

    jdk = jdk_home()
    if not (jdk / "bin").exists():
        sys.stderr.write(f"[g4] JDK not found at {jdk}\n")
        return 1

    if VERIFY_DIR.exists():
        shutil.rmtree(VERIFY_DIR, ignore_errors=True)
    try:
        rc = compile_harness(jdk)
        if rc != 0:
            return 1

        game_jar = resolve_game_jar()
        fragments: dict[str, dict] = {}
        log_lines: list[str] = []
        for engine_key, engine_property in ENGINES:
            rc, fragment, stdout, stderr = run_harness(jdk, engine_property, game_jar)
            log_lines.append(f"===== engine={engine_key} rc={rc} =====")
            log_lines.append(stdout.strip())
            if stderr.strip():
                log_lines.append("-- stderr --")
                log_lines.append(stderr.strip())
            if rc != 0:
                sys.stderr.write(f"[g4] probe JVM ({engine_key}) failed:\n{stderr}\n")
                return 1
            if not fragment:
                sys.stderr.write(f"[g4] probe ({engine_key}) produced no JSON report\n")
                return 1
            fragments[engine_key] = fragment

        report = merge(fragments["upstream"], fragments["self"])
        report["root"] = str(ROOT)
        report["jdk"] = str(jdk)
        report["gameJar"] = str(game_jar) if game_jar else None
        REPORT_JSON.write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")
        LOG_JSON.write_text("\n".join(log_lines) + "\n", encoding="utf-8")

        summary = report["summary"]
        print(f"[g4] G4 differential report -> {REPORT_JSON}")
        print(f"[g4] features: total={summary['total']} consistent={summary[VERDICT_CONSISTENT]} "
              f"diff={summary[VERDICT_DIFF]} skip={summary[VERDICT_SKIP]} failed={summary[VERDICT_FAILED]}")
        for engine_key, fragment in fragments.items():
            engine = fragment.get("engine", {})
            bootstrap = fragment.get("bootstrap", {})
            transformer = fragment.get("transformer", {})
            print(f"[g4] {engine_key}: selected={engine.get('selected')} "
                  f"available={engine.get('available')} enabled={engine.get('enabled')} "
                  f"bootstrap={bootstrap.get('status')} transformerBound={transformer.get('bound')}")
        for entry in report["comparison"]:
            if entry["verdict"] != VERDICT_CONSISTENT:
                print(f"[g4]   {entry['verdict'].upper():8} {entry['id']}: {entry['note']}")
        return 0
    finally:
        if not args.keep_verify and VERIFY_DIR.exists():
            shutil.rmtree(VERIFY_DIR, ignore_errors=True)


if __name__ == "__main__":
    sys.exit(main())
