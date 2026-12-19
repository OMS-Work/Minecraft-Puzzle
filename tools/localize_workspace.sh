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
