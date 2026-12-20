#!/usr/bin/env bash
#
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
#
# Stage F network transport evidence: one-key two-process TCP round-trip.
#
# Launches an independent server JVM and an independent client JVM over a real localhost TCP
# socket, sends a C2S ping and asserts the S2C pong comes back. Evidence is written to
# build/network-tcp/{server,client}.log (gitignored). Exit 0 only when both directions are seen.
#
# Honest scope: this proves a real cross-process TCP byte round-trip. The family channel is NOT
# wired to the Minecraft client/server Netty channel yet; handlers run on the socket reader thread.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

# shellcheck source=tools/shell/portable.sh
source "$ROOT/tools/shell/portable.sh"

JDK_HOME="$(puzzle_require_jdk 21 1)"
JAVA_BIN="$(puzzle_jdk_tool "$JDK_HOME" java)"

PORT="${1:-27197}"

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
CP="$(puzzle_path_list "$CP_LIST")"

LOG_DIR="$ROOT/build/network-tcp"
mkdir -p "$LOG_DIR"
SERVER_LOG="$LOG_DIR/server.log"
CLIENT_LOG="$LOG_DIR/client.log"
: > "$SERVER_LOG"
: > "$CLIENT_LOG"

echo "[network-transport] starting server JVM on port $PORT"
"$JAVA_BIN" -cp "$CP" tools/kernel_selftest/NetworkSocketRoundTrip.java server "$PORT" \
    > "$SERVER_LOG" 2>&1 &
SERVER_PID=$!

LISTENED=0
for _ in $(seq 1 50); do
    if grep -q "server listening" "$SERVER_LOG" 2>/dev/null; then
        LISTENED=1
        break
    fi
    sleep 0.1
done
if [ "$LISTENED" -ne 1 ]; then
    echo "[network-transport] server did not listen in time"
    cat "$SERVER_LOG"
    kill "$SERVER_PID" 2>/dev/null || true
    exit 1
fi

echo "[network-transport] starting client JVM"
set +e
"$JAVA_BIN" -cp "$CP" tools/kernel_selftest/NetworkSocketRoundTrip.java client "$PORT" \
    > "$CLIENT_LOG" 2>&1
CLIENT_EXIT=$?
set -e

kill "$SERVER_PID" 2>/dev/null || true

echo "[network-transport] ---- server log ----"
cat "$SERVER_LOG"
echo "[network-transport] ---- client log ----"
cat "$CLIENT_LOG"

if [ "$CLIENT_EXIT" -eq 0 ] \
    && grep -q "server received ping" "$SERVER_LOG" \
    && grep -q "client received pong" "$CLIENT_LOG"; then
    echo "[network-transport] PASS: C2S ping and S2C pong round-tripped over real TCP"
    exit 0
fi

echo "[network-transport] FAIL: two-process round-trip did not complete"
exit 1
