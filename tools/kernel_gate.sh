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
# Shim-level family self-tests (attachment / network) reference MC types such as Direction and
# FriendlyByteBuf; include the deobfuscated game jar when available so single-file source mode
# can resolve them (same candidates as build.sh).
GAME_JAR=""
for candidate in \
    "${PUZZLE_META:-}/.puzzle/game/minecraft-1.21.1-mojmap.jar" \
    "matrix/packs/mixed/game/.puzzle/game/minecraft-1.21.1-mojmap.jar" \
    "matrix/packs/fabric/game/.puzzle/game/minecraft-1.21.1-mojmap.jar" \
    "run-test/.puzzle/game/minecraft-1.21.1-mojmap.jar"; do
    if [ -f "$candidate" ]; then
        GAME_JAR="$candidate"
        break
    fi
done
CP_LIST="build/classes"
for jar in libs/*.jar; do
    CP_LIST="${CP_LIST}:${jar}"
done
if [ -n "$GAME_JAR" ]; then
    CP_LIST="${CP_LIST}:${GAME_JAR}"
fi
"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" tools/kernel_selftest/KernelPipelineSelfTest.java

echo "[gate] patch rule set self-test (kernel-patch)"
"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" tools/kernel_selftest/PatchRulesSelfTest.java

echo "[gate] event-bridge rule self-test (kernel-patch.eventbridge)"
"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" tools/kernel_selftest/EventBridgeRuleSelfTest.java

echo "[gate] stub tracker self-test (stub runtime hit counter)"
"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" tools/kernel_selftest/StubTrackerSelfTest.java

echo "[gate] kernel mapping self-test (kernel-mapping)"
"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" tools/kernel_selftest/KernelMappingSelfTest.java

echo "[gate] platform-forge-family self-test"
"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" tools/kernel_selftest/PlatformForgeFamilySelfTest.java

echo "[gate] platform-forge-family registry self-test (phase D)"
"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" tools/kernel_selftest/PlatformForgeFamilyRegistrySelfTest.java

echo "[gate] platform-forge-family attachment self-test (phase E)"
"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" tools/kernel_selftest/PlatformForgeFamilyAttachmentSelfTest.java

echo "[gate] platform-forge-family network self-test (phase F)"
"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" tools/kernel_selftest/PlatformForgeFamilyNetworkSelfTest.java

echo "[gate] platform-forge-family config self-test (phase G)"
"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" tools/kernel_selftest/PlatformForgeFamilyConfigSelfTest.java
