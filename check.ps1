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
# Build and run the Reference Image checks; mirrors check.sh.
$Root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location -LiteralPath $Root
. (Join-Path $Root 'tools/shell/portable.ps1')

& (Join-Path $Root 'build.ps1')
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
Write-Output '[check] kernel gate (I1/I2 boundaries + G2 pipeline self-test)'
& (Join-Path $Root 'tools/kernel_gate.ps1')
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Output '[check] pdt audit'
& (Join-Path $Root 'pdt.ps1') audit --out matrix
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$latestLog = Get-ChildItem -Path @(
    'run-*/logs/latest.log', 'logs/latest.log',
    'matrix/packs/*/server.log', 'matrix/packs/*/client.log'
) -File -ErrorAction SilentlyContinue |
    Sort-Object LastWriteTime -Descending |
    Select-Object -First 1
if ($latestLog) {
    Write-Output "[check] pdt issues --log $($latestLog.FullName) (gate: --fail-on P0)"
    & (Join-Path $Root 'pdt.ps1') issues --log $latestLog.FullName --fail-on P0 --quiet --out matrix
    if ($LASTEXITCODE -ne 0) {
        [Console]::Error.WriteLine('[check] PDT 发现 P0 阻塞问题，详见 matrix/issues.md')
        exit 1
    }
}

$py = Get-PuzzlePythonCommand
if (-not $py) {
    [Console]::Error.WriteLine('[check] 需要 Python 3；可用 PUZZLE_PYTHON 指定解释器（例如 PUZZLE_PYTHON=python3）')
    exit 1
}
$all = @()
if ($py.Count -gt 1) { $all += $py[1..($py.Count - 1)] }
$all += 'tools/reference_check.py'
$all += $args
& $py[0] @all
exit $LASTEXITCODE