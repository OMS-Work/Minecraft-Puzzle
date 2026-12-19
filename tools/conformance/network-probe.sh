#!/usr/bin/env bash
# Puzzle — Copyright (C) 2026 OMS Work! — AGPL-3.0-or-later + commercial license (see COMMERCIAL.md).
# WIP / incomplete: do not use for daily play.
#
# Reachability probe for the Tier B Modrinth source. Records HEAD status for the API and site.
set -euo pipefail

for url in "https://api.modrinth.com" "https://modrinth.com"; do
    echo "== ${url} =="
    curl -m 6 -sI -H "User-Agent: Puzzle-Conformance/1.0" "${url}" | sed -n '1,3p' || echo "unreachable"
done
