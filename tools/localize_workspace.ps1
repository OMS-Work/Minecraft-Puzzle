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
# Moves Puzzle's generated directories onto a local disk and leaves symlinks behind.
# Usage: .\tools\localize_workspace.ps1 [--revert]
$Root = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
Set-Location -LiteralPath $Root
$localRoot = if ($env:PUZZLE_LOCAL_ROOT) { $env:PUZZLE_LOCAL_ROOT } else { Join-Path ([System.IO.Path]::GetTempPath()) 'puzzle-local' }
$revert = ($args.Count -gt 0 -and $args[0] -eq '--revert')
$isWindowsHost = ($env:OS -eq 'Windows_NT')

$running = $false
if ($isWindowsHost) {
    $javaProcs = Get-CimInstance Win32_Process -Filter "Name='java.exe'" -ErrorAction SilentlyContinue |
        Where-Object { $_.CommandLine -match 'dev\.puzzle\.boot' }
    if ($javaProcs) { $running = $true }
} else {
    & pgrep -f 'dev.puzzle.boot' *> $null
    if ($LASTEXITCODE -eq 0) { $running = $true }
}
if ($running) {
    [Console]::Error.WriteLine('refusing: a Puzzle game JVM is running')
    exit 1
}

function Get-LinkTarget {
    param([string]$Path)
    $item = Get-Item -LiteralPath $Path -Force
    $target = @($item.Target)[0]
    if (-not $target) { $target = @($item.LinkTarget)[0] }
    return $target
}

function Move-Local {
    param([string]$Name)
    $item = Get-Item -LiteralPath $Name -Force -ErrorAction SilentlyContinue
    if (-not $item) { [Console]::Error.WriteLine("missing: $Name"); exit 1 }
    if ($item.Attributes -band [System.IO.FileAttributes]::ReparsePoint) {
        Write-Output "already localized: $Name -> $(Get-LinkTarget $Name)"
        return
    }
    $target = Join-Path $localRoot $Name
    $parent = Split-Path -Parent $target
    if ($parent) { New-Item -ItemType Directory -Force -Path $parent | Out-Null }
    if (Test-Path -LiteralPath $target) {
        [Console]::Error.WriteLine("refusing: $target already exists")
        exit 1
    }
    Write-Output "moving $Name -> $target"
    Move-Item -LiteralPath $Name -Destination $target
    New-Item -ItemType SymbolicLink -Path $Name -Target $target | Out-Null
}

function Restore-Local {
    param([string]$Name)
    $item = Get-Item -LiteralPath $Name -Force -ErrorAction SilentlyContinue
    if (-not $item -or -not ($item.Attributes -band [System.IO.FileAttributes]::ReparsePoint)) {
        Write-Output "not localized: $Name"
        return
    }
    $target = Get-LinkTarget $Name
    Remove-Item -LiteralPath $Name -Force
    if ($target -and (Test-Path -LiteralPath $target)) {
        Move-Item -LiteralPath $target -Destination $Name
        Write-Output "restored $Name from $target"
    } else {
        [Console]::Error.WriteLine("warning: $target missing, $Name left absent (rebuild with build.ps1)")
    }
}

if ($revert) {
    Restore-Local 'build'
    Restore-Local 'matrix/packs'
} else {
    Move-Local 'build'
    Move-Local 'matrix/packs'
}
Write-Output 'done'