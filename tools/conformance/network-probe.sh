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
# Reachability probe for the Tier B Modrinth source. Records HEAD status for the API and site.
set -euo pipefail

for url in "https://api.modrinth.com" "https://modrinth.com"; do
    echo "== ${url} =="
    curl -m 6 -sI -H "User-Agent: Puzzle-Conformance/1.0" "${url}" | sed -n '1,3p' || echo "unreachable"
done
