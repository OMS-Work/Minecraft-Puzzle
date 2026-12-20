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
# Tier A conformance gate; mirrors tools/tier_a_gate.sh.
$Root = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
Set-Location -LiteralPath $Root
. (Join-Path $Root 'tools/shell/portable.ps1')

$jdkHome = Require-PuzzleJdk 21 $true
if (-not $jdkHome) { exit 1 }
$env:PUZZLE_JAVA_HOME = $jdkHome
Remove-Item Env:_JAVA_OPTIONS -ErrorAction SilentlyContinue

$py = Get-PuzzlePythonCommand
if (-not $py) {
    [Console]::Error.WriteLine('[tier-a-gate] 需要 Python 3；可用 PUZZLE_PYTHON 指定解释器（例如 PUZZLE_PYTHON=python3）')
    exit 1
}
function Invoke-Py {
    param([Parameter(ValueFromRemainingArguments = $true)][string[]]$PyArgs)
    $all = @()
    if ($py.Count -gt 1) { $all += $py[1..($py.Count - 1)] }
    $all += $PyArgs
    & $py[0] @all
}

$runTimeout = if ($env:TIER_A_TIMEOUT) { $env:TIER_A_TIMEOUT } else { '75' }
$runPort = if ($env:TIER_A_PORT) { $env:TIER_A_PORT } else { '25831' }

Write-Output '[tier-a-gate] 1/4 Tier A probe build'
Invoke-Py 'tools/conformance.py' 'build'
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Output "[tier-a-gate] 2/4 dedicated server boot with probes (timeout ${runTimeout}s, port ${runPort})"
Invoke-Py 'tools/conformance.py' 'run' '--timeout' $runTimeout '--port' $runPort
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Output '[tier-a-gate] 3/4 per-probe contract assertions'
Invoke-Py 'tools/conformance.py' 'verify'
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Output '[tier-a-gate] 4/4 aggregate conformance report'
Invoke-Py 'tools/conformance.py' 'report'
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Output '[tier-a-gate] Tier A gate finished.'