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
# Linkage auditor launcher (kernel-diag, see 《forge块重构方案》§4.1).
#
# Runs dev.puzzle.diag.LinkageAuditMain over run-test/mods against the current runtime classpath
# (vanilla mojmap jar + Puzzle build/classes + libs/*.jar) and writes linkage-report.json.
#
# Override via environment variables:
#   PUZZLE_ROOT   repo root (default: parent of this script's directory)
#   MODS          mod directory or jar list (default: $PUZZLE_ROOT/run-test/mods)
#   RUNTIME       colon/comma-separated runtime entries (defaults: game jar, build/classes, libs)
#   OUT           report JSON path (default: $PUZZLE_ROOT/run-test/linkage-report.json)
#   JAVA          java executable (default: java on PATH)
#
# Works in Git Bash / WSL / macOS and in PowerShell via `bash tools/linkage_audit.sh`.

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PUZZLE_ROOT="${PUZZLE_ROOT:-$(cd "$SCRIPT_DIR/.." && pwd)}"

# Detect OS and pick the classpath separator. Java itself parses paths via java.nio;
# this separator only affects the -cp argument assembled below.
case "$(uname -s 2>/dev/null || echo unknown)" in
    MINGW*|MSYS*|CYGWIN*|Windows_NT) CP_SEP=";" ;;
    *) CP_SEP=":" ;;
esac

GAME_JAR="$PUZZLE_ROOT/run-test/.puzzle/game/minecraft-1.21.1-mojmap.jar"
MODS="${MODS:-$PUZZLE_ROOT/run-test/mods}"
OUT="${OUT:-$PUZZLE_ROOT/run-test/linkage-report.json}"
JAVA="${JAVA:-java}"

RUNTIME_DEFAULT="$GAME_JAR$CP_SEP$PUZZLE_ROOT/build/classes$CP_SEP$PUZZLE_ROOT/libs"
# Add Minecraft's own libraries + JiJ/nested mod jars when present so companion libraries
# (brigadier, Guava, log4j, ...) resolve instead of being reported as unsupported noise.
for extra in \
    "${PUZZLE_META:-}/libraries" \
    "$PUZZLE_ROOT/run-test/.puzzle/libraries" \
    "$PUZZLE_ROOT/run-test/.puzzle/jij" \
    "$PUZZLE_ROOT/run-test/.puzzle/nested"; do
    if [ -n "$extra" ] && [ -d "$extra" ]; then
        RUNTIME_DEFAULT="$RUNTIME_DEFAULT$CP_SEP$extra"
    fi
done
RUNTIME="${RUNTIME:-$RUNTIME_DEFAULT}"

CLASSPATH="$PUZZLE_ROOT/build/classes$CP_SEP$PUZZLE_ROOT/libs/*"

# Native Windows java.exe does not understand MSYS `/e/...` paths in CLASSPATH or --args;
# convert them with cygpath when running under Git Bash / MSYS.
win_path() {
    if command -v cygpath >/dev/null 2>&1; then
        cygpath -w "$1"
    else
        printf '%s' "$1"
    fi
}
convert_list() {
    local IFS="$CP_SEP" out="" item
    for item in $1; do
        [ -z "$item" ] && continue
        out="${out:+$out$CP_SEP}$(win_path "$item")"
    done
    printf '%s' "$out"
}
if command -v cygpath >/dev/null 2>&1; then
    MODS="$(win_path "$MODS")"
    OUT="$(win_path "$OUT")"
    RUNTIME="$(convert_list "$RUNTIME")"
    CLASSPATH="$(convert_list "$CLASSPATH")"
fi

echo "[linkage-audit] root=$PUZZLE_ROOT"
echo "[linkage-audit] mods=$MODS"
echo "[linkage-audit] runtime=$RUNTIME"
echo "[linkage-audit] out=$OUT"

"$JAVA" -cp "$CLASSPATH" dev.puzzle.diag.LinkageAuditMain \
    --mods "$MODS" \
    --runtime "$RUNTIME" \
    --out "$OUT"
