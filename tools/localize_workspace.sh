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
# Moves Puzzle's generated directories onto a local (non-iCloud) disk and leaves
# symlinks behind, so 388-mod verification runs stop fighting fileproviderd.
#
#   tools/localize_workspace.sh            # build/ + matrix/packs -> /tmp (symlinked)
#   tools/localize_workspace.sh --revert   # move them back into the workspace
#
# The generated data is rebuildable: ./build.sh recreates build/, ./pdt matrix
# recreates matrix/packs.
set -euo pipefail
cd "$(dirname "$0")/.."

LOCAL_ROOT="${PUZZLE_LOCAL_ROOT:-/tmp/puzzle-local}"
revert=0
[ "${1:-}" = "--revert" ] && revert=1

if pgrep -f "dev.puzzle.boot" >/dev/null 2>&1; then
    echo "refusing: a Puzzle game JVM is running" >&2
    exit 1
fi

move() {
    local name="$1"
    if [ -L "$name" ]; then
        echo "already localized: $name -> $(readlink "$name")"
        return
    fi
    [ -e "$name" ] || { echo "missing: $name" >&2; exit 1; }
    mkdir -p "$(dirname "$LOCAL_ROOT/$name")"
    if [ -e "$LOCAL_ROOT/$name" ]; then
        echo "refusing: $LOCAL_ROOT/$name already exists" >&2
        exit 1
    fi
    echo "moving $name -> $LOCAL_ROOT/$name"
    mv "$name" "$LOCAL_ROOT/$name"
    ln -s "$LOCAL_ROOT/$name" "$name"
}

unmove() {
    local name="$1"
    if [ ! -L "$name" ]; then
        echo "not localized: $name"
        return
    fi
    local target
    target="$(readlink "$name")"
    rm "$name"
    if [ -e "$target" ]; then
        mv "$target" "$name"
        echo "restored $name from $target"
    else
        echo "warning: $target missing, $name left absent (rebuild with ./build.sh)" >&2
    fi
}

if [ "$revert" = 1 ]; then
    unmove build
    unmove matrix/packs
else
    move build
    move matrix/packs
fi
echo "done"
