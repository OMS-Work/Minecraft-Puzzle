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
# Kernel gate: boundary invariants (I1/I2) + transform pipeline property self-test (G2).
# Usage: .\tools\kernel_gate.ps1   (run .\build.ps1 first so build/classes is current)
$Root = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
Set-Location -LiteralPath $Root
. (Join-Path $Root 'tools/shell/portable.ps1')

$jdkHome = Require-PuzzleJdk 21 $true
if (-not $jdkHome) { exit 1 }
$java = Get-PuzzleJdkTool $jdkHome 'java'
if (-not $java) {
    [Console]::Error.WriteLine('[gate] 选中的 JDK 缺少 java')
    exit 1
}
$py = Get-PuzzlePythonCommand
if (-not $py) {
    [Console]::Error.WriteLine('[gate] 需要 Python 3；可用 PUZZLE_PYTHON 指定解释器')
    exit 1
}
function Invoke-Py {
    param([Parameter(ValueFromRemainingArguments = $true)][string[]]$PyArgs)
    $all = @()
    if ($py.Count -gt 1) { $all += $py[1..($py.Count - 1)] }
    $all += $PyArgs
    & $py[0] @all
}

Write-Output '[gate] kernel boundaries (I1/I2)'
Invoke-Py 'tools/check_boundaries.py'
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Output '[gate] transform pipeline self-test (G2)'
$gameJar = ''
$candidates = @(
    'matrix/packs/mixed/game/.puzzle/game/minecraft-1.21.1-mojmap.jar',
    'matrix/packs/fabric/game/.puzzle/game/minecraft-1.21.1-mojmap.jar',
    'run-test/.puzzle/game/minecraft-1.21.1-mojmap.jar')
if ($env:PUZZLE_META) { $candidates = @((Join-Path $env:PUZZLE_META '.puzzle/game/minecraft-1.21.1-mojmap.jar')) + $candidates }
foreach ($candidate in $candidates) {
    if (Test-Path -LiteralPath $candidate -PathType Leaf) { $gameJar = (Get-Item -LiteralPath $candidate).FullName; break }
}
$sep = [string][System.IO.Path]::PathSeparator
$cpParts = @('build/classes')
$cpParts += @(Get-ChildItem -LiteralPath 'libs' -Filter '*.jar' -File | Sort-Object Name | ForEach-Object { $_.FullName })
if ($gameJar) { $cpParts += $gameJar }
$cp = ($cpParts | ForEach-Object { $_.Replace('\', '/') }) -join $sep

$tests = @(
    [pscustomobject]@{ Title = 'patch rule set self-test (kernel-patch)'; File = 'tools/kernel_selftest/PatchRulesSelfTest.java' },
    [pscustomobject]@{ Title = 'event-bridge rule self-test (kernel-patch.eventbridge)'; File = 'tools/kernel_selftest/EventBridgeRuleSelfTest.java' },
    [pscustomobject]@{ Title = 'stub tracker self-test (stub runtime hit counter)'; File = 'tools/kernel_selftest/StubTrackerSelfTest.java' },
    [pscustomobject]@{ Title = 'kernel mapping self-test (kernel-mapping)'; File = 'tools/kernel_selftest/KernelMappingSelfTest.java' },
    [pscustomobject]@{ Title = 'platform-forge-family self-test'; File = 'tools/kernel_selftest/PlatformForgeFamilySelfTest.java' },
    [pscustomobject]@{ Title = 'platform-forge-family registry self-test (phase D)'; File = 'tools/kernel_selftest/PlatformForgeFamilyRegistrySelfTest.java' },
    [pscustomobject]@{ Title = 'platform-forge-family attachment self-test (phase E)'; File = 'tools/kernel_selftest/PlatformForgeFamilyAttachmentSelfTest.java' },
    [pscustomobject]@{ Title = 'platform-forge-family network self-test (phase F)'; File = 'tools/kernel_selftest/PlatformForgeFamilyNetworkSelfTest.java' },
    [pscustomobject]@{ Title = 'platform-forge-family config self-test (phase G)'; File = 'tools/kernel_selftest/PlatformForgeFamilyConfigSelfTest.java' },
    [pscustomobject]@{ Title = 'class tweaker interface injection self-test'; File = 'tools/kernel_selftest/ClassTweakerSelfTest.java' }
)
$first = $true
foreach ($test in $tests) {
    if ($first) {
        & $java -cp $cp 'tools/kernel_selftest/KernelPipelineSelfTest.java'
        if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
        $first = $false
    }
    Write-Output "[gate] $($test.Title)"
    & $java -cp $cp $test.File
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}