#!/usr/bin/env bash
# Puzzle — Copyright (C) 2026 OMS Work! — AGPL-3.0-or-later + commercial license (see COMMERCIAL.md). WIP / incomplete.
# Build and run the Reference Image checks.
set -euo pipefail
cd "$(dirname "$0")"
# shellcheck source=tools/shell/portable.sh
. tools/shell/portable.sh
./build.sh
echo "[check] kernel gate (I1/I2 boundaries + G2 pipeline self-test)"
./tools/kernel_gate.sh
echo "[check] pdt audit"
./pdt audit --out matrix
latest_log=""
for f in run-*/logs/latest.log logs/latest.log matrix/packs/*/server.log matrix/packs/*/client.log; do
    [ -f "$f" ] || continue
    if [ -z "$latest_log" ] || [ "$f" -nt "$latest_log" ]; then latest_log="$f"; fi
done
if [ -n "$latest_log" ]; then
    echo "[check] pdt issues --log $latest_log (gate: --fail-on P0)"
    if ! ./pdt issues --log "$latest_log" --fail-on P0 --quiet --out matrix; then
        echo "[check] PDT 发现 P0 阻塞问题，详见 matrix/issues.md" >&2
        exit 1
    fi
fi
if ! PY="$(puzzle_python)"; then
    echo "[check] 需要 Python 3；可用 PUZZLE_PYTHON 指定解释器（例如 PUZZLE_PYTHON=python3）" >&2
    exit 1
fi
exec $PY tools/reference_check.py "$@"