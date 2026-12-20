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
# PowerShell wrapper for the conformance harness; mirrors tools/conformance.sh.
# Usage: .\tools\conformance.ps1 build|run|report|matrix [options]
$Root = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
. (Join-Path $Root 'tools/shell/portable.ps1')

$py = Get-PuzzlePythonCommand
if (-not $py) {
    [Console]::Error.WriteLine('[conformance] 需要 Python 3；可用 PUZZLE_PYTHON 指定解释器')
    exit 1
}
$all = @()
if ($py.Count -gt 1) { $all += $py[1..($py.Count - 1)] }
$all += (Join-Path $Root 'tools/conformance.py')
$all += $args
& $py[0] @all
exit $LASTEXITCODE