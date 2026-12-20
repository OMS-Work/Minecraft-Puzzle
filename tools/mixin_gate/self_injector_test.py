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
"""Self-owned native injector self-test runner.

Compiles the synthetic ``demo.Target`` / ``demo.TargetMixin`` sources and the
``SelfInjectorSelfTest`` probe against the shared build output, then forks a JVM that:

  1. parses the compiled mixin through ``SelfMixinScanner``;
  2. applies the ``SelfNativeInjector`` to the target class bytes;
  3. defines the transformed class in a child loader, invokes the injected method and asserts
     the callback fired;
  4. exercises the generated accessor / invoker via reflection.

Exit code:
    0  all self-test assertions passed
    1  compile / JVM launch failure or a failed assertion (details in the JSON report)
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
SELFTEST_SRC = GATE_DIR / "selftest-src"
PROBE_SRC = GATE_DIR / "SelfInjectorSelfTest.java"
REPORT_JSON = GATE_DIR / "self-injector-selftest.json"
VERIFY_DIR = ROOT / "build_verify_mixin2"
CLASSES_DIR = VERIFY_DIR / "selftest-classes"

SPONGE_JAR = ROOT / "libs" / "sponge-mixin-0.8.7.jar"
EXTRAS_JAR = ROOT / "libs" / "mixinextras-fabric-0.4.1.jar"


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
        str(CLASSES_DIR),
        str(ROOT / "libs" / "*"),
        str(SPONGE_JAR),
        str(EXTRAS_JAR),
    ]
    return os.pathsep.join(parts)


def compile_probe(jdk: pathlib.Path) -> int:
    CLASSES_DIR.mkdir(parents=True, exist_ok=True)
    javac = jdk / "bin" / ("javac.exe" if os.name == "nt" else "javac")
    sources = [str(PROBE_SRC)]
    for source in SELFTEST_SRC.rglob("*.java"):
        sources.append(str(source))
    cmd = [
        str(javac), "-proc:none", "-encoding", "UTF-8",
        "-cp", classpath(), "-d", str(CLASSES_DIR), *sources,
    ]
    proc = subprocess.run(cmd, capture_output=True, text=True,
                          encoding="utf-8", errors="replace")
    if proc.returncode != 0:
        sys.stderr.write("[self-test] probe compile failed:\n")
        sys.stderr.write((proc.stdout or "") + "\n" + (proc.stderr or "") + "\n")
    return proc.returncode


def run_probe(jdk: pathlib.Path) -> tuple[int, dict, str, str]:
    java = jdk / "bin" / ("java.exe" if os.name == "nt" else "java")
    cmd = [
        str(java),
        f"-Dselftest.classes={CLASSES_DIR}",
        "-cp", classpath(),
        "dev.puzzle.mixin_gate.SelfInjectorSelfTest",
    ]
    proc = subprocess.run(cmd, capture_output=True, text=True,
                          encoding="utf-8", errors="replace")
    report: dict = {}
    stdout = proc.stdout.strip()
    if stdout:
        first = stdout.find("{")
        payload = stdout[first:] if first >= 0 else stdout
        try:
            report = json.loads(payload)
        except json.JSONDecodeError as exc:
            report = {"probe": "self-injector-selftest", "parseError": str(exc),
                      "rawStdout": stdout}
    return proc.returncode, report, proc.stdout, proc.stderr


def main() -> int:
    parser = argparse.ArgumentParser(description="Self-owned native injector self-test")
    parser.add_argument("--keep-verify", action="store_true",
                        help="keep the private build_verify_mixin2/ directory")
    args = parser.parse_args()

    jdk = jdk_home()
    if not (jdk / "bin").exists():
        sys.stderr.write(f"[self-test] JDK not found at {jdk}\n")
        return 1

    if VERIFY_DIR.exists():
        shutil.rmtree(VERIFY_DIR, ignore_errors=True)
    try:
        rc = compile_probe(jdk)
        if rc != 0:
            return 1

        rc, report, stdout, stderr = run_probe(jdk)
        REPORT_JSON.write_text(json.dumps(report, ensure_ascii=False, indent=2),
                               encoding="utf-8")

        passed = bool(report.get("passed"))
        assertions = report.get("assertions", [])
        print(f"[self-test] report -> {REPORT_JSON}")
        print(f"[self-test] passed={passed} "
              f"assertions={len(assertions)} "
              f"changed={report.get('changed')} hookHits={report.get('hookHits')}")
        for assertion in assertions:
            mark = "ok" if assertion.get("passed") else "FAIL"
            print(f"[self-test]   {mark:4} {assertion.get('name')}")
        if report.get("error"):
            print(f"[self-test] error: {report['error']}")
        if stderr.strip():
            sys.stderr.write(stderr)
        if rc != 0 or not passed:
            return 1
        return 0
    finally:
        if not args.keep_verify and VERIFY_DIR.exists():
            shutil.rmtree(VERIFY_DIR, ignore_errors=True)


if __name__ == "__main__":
    sys.exit(main())
