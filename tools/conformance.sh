#!/usr/bin/env bash
# Puzzle — Copyright (C) 2026 OMS Work! — AGPL-3.0-or-later + commercial license (see COMMERCIAL.md).
# WIP / incomplete: do not use for daily play.
#
# Bash wrapper for the conformance harness (§8.2 / §8.3).
# Usage: ./tools/conformance.sh build|run|report|matrix [options]
set -euo pipefail

DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

if command -v python3 >/dev/null 2>&1; then
    exec python3 "$DIR/conformance.py" "$@"
fi
exec python "$DIR/conformance.py" "$@"
