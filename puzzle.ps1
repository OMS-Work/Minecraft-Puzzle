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
# PowerShell launcher; mirrors ./puzzle for Windows without Git Bash.
$Root = Split-Path -Parent $MyInvocation.MyCommand.Path
. (Join-Path $Root 'tools/shell/portable.ps1')

# PowerShell drops a bare -- before the script; rebuild it at the first game-only argument.
function Split-PuzzleLauncherArgs {
    param([string[]]$RawArgs)
    $valueOptions = @('--target', '--game-dir', '--mods', '--version-json', '--client-jar',
        '--libraries-dir', '--assets-dir', '--mc', '--username', '--uuid', '--access-token',
        '--user-type', '--jvm-args')
    $flagOptions = @('--accept-eula', '--prepare-only')
    $out = New-Object System.Collections.Generic.List[string]
    $i = 0
    while ($i -lt $RawArgs.Count) {
        $arg = [string]$RawArgs[$i]
        if ($arg -eq '--') {
            for (; $i -lt $RawArgs.Count; $i++) { $out.Add([string]$RawArgs[$i]) }
            break
        }
        if ($flagOptions -contains $arg) {
            $out.Add($arg)
            $i++
            continue
        }
        if ($valueOptions -contains $arg) {
            $out.Add($arg)
            $i++
            if ($i -lt $RawArgs.Count) { $out.Add([string]$RawArgs[$i]); $i++ }
            continue
        }
        $out.Add('--')
        for (; $i -lt $RawArgs.Count; $i++) { $out.Add([string]$RawArgs[$i]) }
        break
    }
    return ,$out.ToArray()
}

Write-Output '[Puzzle] WIP 0.1.0: 未完成的开发中版本，请勿用于日常游戏 / incomplete build'
$jar = Join-Path $Root 'build/puzzle.jar'
if (-not (Test-Path -LiteralPath $jar -PathType Leaf)) { $jar = Join-Path $Root 'puzzle.jar' }
$libs = Join-Path $Root 'libs'
$libJars = @(Get-ChildItem -LiteralPath $libs -Filter '*.jar' -File -ErrorAction SilentlyContinue)
if ($libJars.Count -eq 0) {
    [Console]::Error.WriteLine('[Puzzle] 缺少第三方依赖 libs/*.jar，请先运行: python tools/fetch_libs.py')
    exit 1
}

$jdkHome = Find-PuzzleJdk 21 $false
if (-not $jdkHome) {
    foreach ($pin in @($env:PUZZLE_JAVA_HOME, $env:JAVA_HOME)) {
        if ($pin -and (Get-PuzzleJdkTool $pin 'java')) { $jdkHome = $pin; break }
    }
    $fallback = if ($jdkHome) { $jdkHome } else { 'PATH 上的 java' }
    [Console]::Error.WriteLine("[Puzzle] warning: 没有找到 JDK 21+，回退到 $fallback；类版本不匹配会在加载时报告")
}
$java = $null
if ($jdkHome) { $java = Get-PuzzleJdkTool $jdkHome 'java' }
if (-not $java) {
    $cmd = Get-Command 'java' -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($cmd) { $java = $cmd.Source }
}
if (-not $java) {
    [Console]::Error.WriteLine('[Puzzle] 找不到 java：请安装 JDK 21+，或设置 JAVA_HOME / PUZZLE_JAVA_HOME')
    exit 1
}
$versionLine = ((& $java -version 2>&1 | Select-Object -First 1) | Out-String).Trim()
Write-Output "[Puzzle] runtime: $versionLine ($jdkHome)"

$sep = [string][System.IO.Path]::PathSeparator
$cp = "$jar$sep$(Join-Path $libs '*')"
$javaArgs = @()
if ($env:PUZZLE_JAVA_OPTS) { $javaArgs += Split-PuzzleArgs $env:PUZZLE_JAVA_OPTS }
if ($env:PUZZLE_DEV -eq '1') {
    Write-Output '[Puzzle] dev mode enabled (PUZZLE_DEV=1)'
    $javaArgs += '-Dpuzzle.dev.silent=true'
}
$javaArgs += "-Dpuzzle.home=$Root"
$javaArgs += @('-cp', $cp, 'dev.puzzle.launch.Launch')
$javaArgs += Split-PuzzleLauncherArgs @($args)
& $java @javaArgs
exit $LASTEXITCODE