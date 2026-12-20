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
"""P3 Mixin decision gate runner.

Compiles and runs ``ProbeUpstreamInit.java`` against the vendored sponge-mixin 0.8.7 /
MixinExtras 0.4.1 jars on this machine's JDK 21, then merges the feature matrix from
``feature_matrix.json`` into a single ``gate-report.json`` next to this script.

Usage:
    python tools/mixin_gate/run_gate.py [--keep-probe]

Exit code:
    0  probe JVM ran to completion (gate evidence captured, upstream stage may still be "error"
       — read the JSON report for the exact exception)
    1  probe failed to compile or the JVM could not be launched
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
PROBE_SRC = GATE_DIR / "ProbeUpstreamInit.java"
REPORT_JSON = GATE_DIR / "gate-report.json"
VERIFY_DIR = ROOT / "build_verify_mixin"
PROBE_CLASSES = VERIFY_DIR / "probe_classes"

SPONGE_JAR = ROOT / "libs" / "sponge-mixin-0.8.7.jar"
EXTRAS_JAR = ROOT / "libs" / "mixinextras-fabric-0.4.1.jar"
ASM_DIR = ROOT / "libs"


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
        str(VERIFY_DIR / "classes"),
        str(ROOT / "libs" / "*"),
        str(SPONGE_JAR),
        str(EXTRAS_JAR),
        str(PROBE_CLASSES),
    ]
    return os.pathsep.join(parts)


def compile_probe(jdk: pathlib.Path) -> int:
    PROBE_CLASSES.mkdir(parents=True, exist_ok=True)
    javac = jdk / "bin" / ("javac.exe" if os.name == "nt" else "javac")
    cmd = [
        str(javac), "-proc:none", "-encoding", "UTF-8",
        "-cp", classpath(), "-d", str(PROBE_CLASSES), str(PROBE_SRC),
    ]
    proc = subprocess.run(cmd, capture_output=True, text=True)
    if proc.returncode != 0:
        sys.stderr.write("[gate] probe compile failed:\n")
        sys.stderr.write(proc.stdout + "\n" + proc.stderr + "\n")
    return proc.returncode


def run_probe(jdk: pathlib.Path) -> tuple[int, dict, str]:
    java = jdk / "bin" / ("java.exe" if os.name == "nt" else "java")
    cmd = [str(java), "-cp", classpath(), "dev.puzzle.mixin_gate.ProbeUpstreamInit"]
    proc = subprocess.run(cmd, capture_output=True, text=True)
    report: dict = {}
    stdout = proc.stdout.strip()
    if stdout:
        first = stdout.find("{")
        payload = stdout[first:] if first >= 0 else stdout
        try:
            report = json.loads(payload)
        except json.JSONDecodeError as exc:
            report = {"probe": "mixin-upstream-init", "parseError": str(exc),
                      "rawStdout": stdout}
    return proc.returncode, report, proc.stderr


def main() -> int:
    parser = argparse.ArgumentParser(description="P3 Mixin decision gate runner")
    parser.parse_args()

    jdk = jdk_home()
    if not (jdk / "bin").exists():
        sys.stderr.write(f"[gate] JDK not found at {jdk}\n")
        return 1

    rc = compile_probe(jdk)
    if rc != 0:
        return 1

    rc, probe_report, stderr = run_probe(jdk)
    if rc != 0:
        sys.stderr.write("[gate] probe JVM failed:\n" + stderr + "\n")
        return 1
    # Mixin's console logger can print an INFO banner line before our JSON; parse from the
    # first opening brace so that banner never breaks the report.
    if not probe_report and stderr:
        return 1

    matrix = json.loads((GATE_DIR / "feature_matrix.json").read_text(encoding="utf-8"))
    report = {
        "gate": "mixin-engine-decision",
        "root": str(ROOT),
        "jdk": str(jdk),
        "probe": probe_report,
        "featureMatrix": matrix,
    }
    REPORT_JSON.write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")

    init = probe_report.get("initProbe", {})
    bare = init.get("bareBootstrap", {})
    puzzle_boot = init.get("puzzleServiceBootstrap", {})
    extras = probe_report.get("extrasProbe", {})
    selection = probe_report.get("kernelEngineSelection", {})
    upstream_classes = probe_report.get("upstreamClasses", {})
    extras_classes = probe_report.get("extrasClasses", {})
    missing_upstream = [k for k, ok in upstream_classes.items() if not ok]
    missing_extras = [k for k, ok in extras_classes.items() if not ok]

    print("[gate] Mixin decision gate report ->", REPORT_JSON)
    print(f"[gate] JVM: {probe_report.get('jvm', {})}")
    print(f"[gate] upstream bare bootstrap: {bare.get('status')} stage={bare.get('stage')} "
          f"version={bare.get('environmentVersion', '-')}")
    if bare.get("status") == "error":
        print(f"[gate] bare exception: {bare.get('exception')}: {bare.get('message')}")
    print(f"[gate] upstream puzzle-service bootstrap: {puzzle_boot.get('status')} "
          f"stage={puzzle_boot.get('stage')} version={puzzle_boot.get('environmentVersion', '-')}")
    if puzzle_boot.get("status") == "error":
        print(f"[gate] puzzle-service exception: {puzzle_boot.get('exception')}: "
              f"{puzzle_boot.get('message')}")
    print(f"[gate] mixinextras init: {extras.get('status')} version={extras.get('version', '-')}")
    print(f"[gate] kernel selection: {selection.get('selectedEngine', '-')} "
          f"available={selection.get('available')} enabled={selection.get('enabled')}")
    print(f"[gate] missing upstream classes: {missing_upstream or 'none'}")
    print(f"[gate] missing mixinextras classes: {missing_extras or 'none'}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
