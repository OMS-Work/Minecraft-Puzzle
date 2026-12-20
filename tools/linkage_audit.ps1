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
# Linkage auditor launcher; mirrors tools/linkage_audit.sh.
$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$Root = if ($env:PUZZLE_ROOT) { $env:PUZZLE_ROOT } else { Split-Path -Parent $ScriptDir }
$sep = [string][System.IO.Path]::PathSeparator

$gameJar = Join-Path $Root 'run-test/.puzzle/game/minecraft-1.21.1-mojmap.jar'
$mods = if ($env:MODS) { $env:MODS } else { Join-Path $Root 'run-test/mods' }
$out = if ($env:OUT) { $env:OUT } else { Join-Path $Root 'run-test/linkage-report.json' }
$java = if ($env:JAVA) { $env:JAVA } else { 'java' }

$runtimeParts = @($gameJar, (Join-Path $Root 'build/classes'), (Join-Path $Root 'libs'))
$extras = @()
if ($env:PUZZLE_META) { $extras += (Join-Path $env:PUZZLE_META 'libraries') }
$extras += @(
    (Join-Path $Root 'run-test/.puzzle/libraries'),
    (Join-Path $Root 'run-test/.puzzle/jij'),
    (Join-Path $Root 'run-test/.puzzle/nested'))
foreach ($extra in $extras) {
    if ($extra -and (Test-Path -LiteralPath $extra -PathType Container)) { $runtimeParts += $extra }
}
$runtime = if ($env:RUNTIME) { $env:RUNTIME } else { $runtimeParts -join $sep }
$classpath = (Join-Path $Root 'build/classes') + $sep + (Join-Path $Root 'libs' '*')

Write-Output "[linkage-audit] root=$Root"
Write-Output "[linkage-audit] mods=$mods"
Write-Output "[linkage-audit] runtime=$runtime"
Write-Output "[linkage-audit] out=$out"

& $java -cp $classpath dev.puzzle.diag.LinkageAuditMain --mods $mods --runtime $runtime --out $out
exit $LASTEXITCODE