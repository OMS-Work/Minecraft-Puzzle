#!/usr/bin/env bash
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
# MC runtime dependencies (brigadier, datafixerupper, authlib, netty, ...) referenced by vanilla
# Fluid / Component / registry classes. Staged into build/runtime-libs and added as a directory
# wildcard so the expanded jar list never hits the OS argument-list limit. The version-json
# artifact list is the curated source; it excludes dev/mod-loader tool jars that must not sit on
# the self-test classpath.
MC_LIB_DIR="build/runtime-libs"
mkdir -p "$MC_LIB_DIR"
"$PY" - <<'PY'
import json, os, pathlib, shutil

out = pathlib.Path("build/runtime-libs")
out.mkdir(parents=True, exist_ok=True)
meta = os.environ.get("PUZZLE_META")
version_json = os.environ.get("PUZZLE_VERSION_JSON")
seen = set()

def add(path):
    p = pathlib.Path(path)
    if p.is_file() and p.name not in seen:
        seen.add(p.name)
        shutil.copy2(p, out / p.name)

if version_json and pathlib.Path(version_json).is_file():
    base = pathlib.Path(meta) / "libraries" if meta else pathlib.Path("libraries")
    data = json.load(open(version_json, encoding="utf-8"))
    for lib in data.get("libraries", []):
        rel = lib.get("downloads", {}).get("artifact", {}).get("path")
        if rel:
            add(base / rel)
elif meta:
    for p in pathlib.Path(meta, "libraries").rglob("*.jar"):
        add(p)
PY
CP_LIST="${CP_LIST}:${MC_LIB_DIR}/*"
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

echo "[gate] platform-forge-family AT SRG→Mojmap resolution self-test"
"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" tools/kernel_selftest/PlatformForgeFamilyAtSrgSelfTest.java

echo "[gate] platform-forge-family registry self-test (phase D)"
"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" tools/kernel_selftest/PlatformForgeFamilyRegistrySelfTest.java

echo "[gate] platform-forge-family attachment self-test (phase E)"
"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" tools/kernel_selftest/PlatformForgeFamilyAttachmentSelfTest.java

echo "[gate] platform-forge-family network self-test (phase F)"
"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" tools/kernel_selftest/PlatformForgeFamilyNetworkSelfTest.java

echo "[gate] platform-forge-family payload channel self-test (w2-13)"
"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" tools/kernel_selftest/PlatformForgeFamilyPayloadChannelSelfTest.java

echo "[gate] platform-forge-family config self-test (phase G)"
"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" tools/kernel_selftest/PlatformForgeFamilyConfigSelfTest.java

echo "[gate] platform-forge-family config socket self-test (w2-16)"
"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" tools/kernel_selftest/PlatformForgeFamilyConfigSocketSelfTest.java

echo "[gate] platform-forge reload listeners self-test (reload lifecycle)"
"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" tools/kernel_selftest/PlatformForgeReloadListenersSelfTest.java

echo "[gate] platform-forge fluid/item handler self-test (FORGE_COMPAT 7.4)"
"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" tools/kernel_selftest/PlatformForgeFluidItemHandlerSelfTest.java

echo "[gate] platform-forge eventbus lifecycle/builder/dispatch self-test (FORGE_COMPAT 7.5)"
"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" tools/kernel_selftest/PlatformForgeEventBusSemanticsSelfTest.java

echo "[gate] architectury support starter slice self-test (W2-2)"
"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" tools/kernel_selftest/ArchitecturySupportSelfTest.java

echo "[gate] kernel client-only class guard self-test (dedicated-server skip/degrade)"
"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" tools/kernel_selftest/ClientOnlyClassGuardSelfTest.java

echo "[gate] class tweaker interface injection self-test"
"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" tools/kernel_selftest/ClassTweakerSelfTest.java

echo "[gate] Bookshelf API fallback shim self-test (forge-w2-15)"
"$JAVA_BIN" -cp "$(puzzle_path_list "$CP_LIST")" tools/kernel_selftest/BookshelfShimSelfTest.java
