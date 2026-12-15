#!/usr/bin/env bash
# Puzzle — Copyright (C) 2026 OMS Work! — AGPL-3.0-or-later + commercial license (see COMMERCIAL.md). WIP / incomplete.
# Build and run the Reference Image checks.
set -euo pipefail
cd "$(dirname "$0")"
./build.sh
python3 tools/reference_check.py "$@"
