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
# Stage F network transport evidence; mirrors tools/network_transport_check.sh.
$Root = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
Set-Location -LiteralPath $Root
. (Join-Path $Root 'tools/shell/portable.ps1')

$jdkHome = Require-PuzzleJdk 21 $true
if (-not $jdkHome) { exit 1 }
$java = Get-PuzzleJdkTool $jdkHome 'java'
if (-not $java) {
    [Console]::Error.WriteLine('[network-transport] 选中的 JDK 缺少 java')
    exit 1
}
$port = if ($args.Count -gt 0 -and $args[0]) { [string]$args[0] } else { '27197' }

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
$cpParts = @((Join-Path $Root 'build/classes'))
$cpParts += @(Get-ChildItem -LiteralPath 'libs' -Filter '*.jar' -File | Sort-Object Name | ForEach-Object { $_.FullName })
if ($gameJar) { $cpParts += $gameJar }
$cp = $cpParts -join $sep

$logDir = Join-Path $Root 'build/network-tcp'
New-Item -ItemType Directory -Force -Path $logDir | Out-Null
$serverLog = Join-Path $logDir 'server.log'
$serverErr = Join-Path $logDir 'server.err.log'
$clientLog = Join-Path $logDir 'client.log'
Set-Content -LiteralPath $serverLog -Value $null -NoNewline -Encoding utf8
Set-Content -LiteralPath $serverErr -Value $null -NoNewline -Encoding utf8
Set-Content -LiteralPath $clientLog -Value $null -NoNewline -Encoding utf8

function Quote-ProcessArg {
    param([string]$Text)
    if ($Text -notmatch '[\s"]') { return $Text }
    '"' + ($Text -replace '(\\*)"', '$1$1\"' -replace '(\\+)$', '$1$1') + '"'
}
$serverArgs = @('-cp', $cp, 'tools/kernel_selftest/NetworkSocketRoundTrip.java', 'server', $port) |
    ForEach-Object { Quote-ProcessArg $_ }
$serverArgLine = $serverArgs -join ' '

Write-Output "[network-transport] starting server JVM on port $port"
$isWindowsHost = ($env:OS -eq 'Windows_NT')
$startParams = @{
    FilePath               = $java
    ArgumentList           = $serverArgLine
    WorkingDirectory       = $Root
    RedirectStandardOutput = $serverLog
    RedirectStandardError  = $serverErr
    PassThru               = $true
}
if ($isWindowsHost) { $startParams['NoNewWindow'] = $true }
$proc = Start-Process @startParams

function Read-SharedText {
    param([string]$Path)
    if (-not (Test-Path -LiteralPath $Path -PathType Leaf)) { return '' }
    try {
        $stream = [System.IO.FileStream]::new($Path, [System.IO.FileMode]::Open, [System.IO.FileAccess]::Read, [System.IO.FileShare]::ReadWrite)
        try {
            $reader = New-Object System.IO.StreamReader($stream)
            return $reader.ReadToEnd()
        } finally {
            if ($reader) { $reader.Dispose() }
            $stream.Dispose()
        }
    } catch { return '' }
}

$listened = $false
for ($i = 0; $i -lt 150; $i++) {
    if ((Read-SharedText $serverLog) -match 'server listening') { $listened = $true; break }
    Start-Sleep -Milliseconds 100
}
if (-not $listened) {
    Write-Output '[network-transport] server did not listen in time'
    if (Test-Path -LiteralPath $serverLog) { Get-Content -LiteralPath $serverLog | Write-Output }
    if (Test-Path -LiteralPath $serverErr) { Get-Content -LiteralPath $serverErr | Write-Output }
    if (-not $proc.HasExited) { Stop-Process -Id $proc.Id -Force -ErrorAction SilentlyContinue }
    exit 1
}

Write-Output '[network-transport] starting client JVM'
& $java -cp $cp 'tools/kernel_selftest/NetworkSocketRoundTrip.java' client $port *> $clientLog
$clientExit = $LASTEXITCODE
if (-not $proc.HasExited) { Stop-Process -Id $proc.Id -Force -ErrorAction SilentlyContinue }
$proc.WaitForExit(2000) | Out-Null

Write-Output '[network-transport] ---- server log ----'
if (Test-Path -LiteralPath $serverLog) { Get-Content -LiteralPath $serverLog | Write-Output }
if (Test-Path -LiteralPath $serverErr) { Get-Content -LiteralPath $serverErr | Write-Output }
Write-Output '[network-transport] ---- client log ----'
if (Test-Path -LiteralPath $clientLog) { Get-Content -LiteralPath $clientLog | Write-Output }

$serverText = Read-SharedText $serverLog
$clientText = Read-SharedText $clientLog
if ($clientExit -eq 0 -and $serverText -match 'server received ping' -and $clientText -match 'client received pong') {
    Write-Output '[network-transport] PASS: C2S ping and S2C pong round-tripped over real TCP'
    exit 0
}
Write-Output '[network-transport] FAIL: two-process round-trip did not complete'
exit 1