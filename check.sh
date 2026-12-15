#!/usr/bin/env bash
# Puzzle — Copyright (C) 2026 OMS Work! — AGPL-3.0-or-later + commercial license (see COMMERCIAL.md). WIP / incomplete.
# Build and run the Reference Image checks.
set -euo pipefail
cd "$(dirname "$0")"
# shellcheck source=tools/shell/portable.sh
. tools/shell/portable.sh
./build.sh
if ! PY="$(puzzle_python)"; then
    echo "[check] 需要 Python 3；可用 PUZZLE_PYTHON 指定解释器（例如 PUZZLE_PYTHON=python3）" >&2
    exit 1
fi
exec $PY tools/reference_check.py "$@"