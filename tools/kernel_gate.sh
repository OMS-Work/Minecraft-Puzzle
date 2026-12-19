#!/usr/bin/env bash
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
