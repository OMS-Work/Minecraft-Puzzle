#!/usr/bin/env bash
# Puzzle — Copyright (C) 2026 OMS Work! — AGPL-3.0-or-later + commercial license (see COMMERCIAL.md). WIP / incomplete.
# Kernel gate: boundary invariants (I1/I2) + transform pipeline property self-test (G2).
# Usage: tools/kernel_gate.sh   (run ./build.sh first so build/classes is current)
set -euo pipefail
cd "$(dirname "$0")/.."
# shellcheck source=tools/shell/portable.sh
. tools/shell/portable.sh

JDK_HOME="$(puzzle_require_jdk 21 1)"
JAVA_BIN="$(puzzle_jdk_tool "$JDK_HOME" java)"
PY="$(puzzle_python)"

echo "[gate] kernel boundaries (I1/I2)"
"$PY" tools/check_boundaries.py

echo "[gate] transform pipeline self-test (G2)"
CP_LIST="build/classes"
for jar in libs/*.jar; do
    CP_LIST="${CP_LIST}:${jar}"
done
"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" tools/kernel_selftest/KernelPipelineSelfTest.java

echo "[gate] patch rule set self-test (kernel-patch)"
"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" tools/kernel_selftest/PatchRulesSelfTest.java

echo "[gate] kernel mapping self-test (kernel-mapping)"
"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" tools/kernel_selftest/KernelMappingSelfTest.java

echo "[gate] platform-forge-family self-test"
"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" tools/kernel_selftest/PlatformForgeFamilySelfTest.java