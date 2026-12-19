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
#
# Tier A conformance gate (ADR-0003 阶段 G / 方案 §8.2):
#   1. compile and package the Tier A probe set (tools/conformance.py build)
#   2. boot the dedicated server with the compiled probes (run --timeout 75)
#   3. assert each probe's contract lines against the captured log (verify; non-zero on failure)
#   4. aggregate report.json (report)
#
# This gate does NOT run tools/kernel_gate.sh and does not touch the shared kernel selftests;
# kernel boundaries / pipeline / mapping / platform-forge-family self-tests remain owned by the
# kernel gate. Environment variables PUZZLE_JAVA_HOME / PUZZLE_META / PUZZLE_VERSION_JSON are
# inherited when set; the JDK is resolved via tools/shell/portable.sh otherwise.
set -euo pipefail
cd "$(dirname "$0")/.."
# shellcheck source=tools/shell/portable.sh
. tools/shell/portable.sh

JDK_HOME="$(puzzle_require_jdk 21 1)"
export PUZZLE_JAVA_HOME="$JDK_HOME"
unset _JAVA_OPTIONS || true

if ! PY="$(puzzle_python)"; then
    echo "[tier-a-gate] 需要 Python 3；可用 PUZZLE_PYTHON 指定解释器（例如 PUZZLE_PYTHON=python3）" >&2
    exit 1
fi

RUN_TIMEOUT="${TIER_A_TIMEOUT:-75}"
RUN_PORT="${TIER_A_PORT:-25831}"

echo "[tier-a-gate] 1/4 Tier A probe build"
$PY tools/conformance.py build

echo "[tier-a-gate] 2/4 dedicated server boot with probes (timeout ${RUN_TIMEOUT}s, port ${RUN_PORT})"
$PY tools/conformance.py run --timeout "$RUN_TIMEOUT" --port "$RUN_PORT"

echo "[tier-a-gate] 3/4 per-probe contract assertions"
$PY tools/conformance.py verify

echo "[tier-a-gate] 4/4 aggregate conformance report"
$PY tools/conformance.py report

echo "[tier-a-gate] Tier A gate finished."
