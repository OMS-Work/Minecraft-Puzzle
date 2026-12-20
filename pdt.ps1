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
# PowerShell PDT launcher; mirrors ./pdt for Windows without Git Bash.
$ErrorActionPreference = 'Stop'
$Root = Split-Path -Parent $MyInvocation.MyCommand.Path
. (Join-Path $Root 'tools/shell/portable.ps1')
$env:PDT_ROOT = $Root

$osName = switch (Get-PuzzleOs) {
    'macos' { 'darwin' }
    'windows' { 'windows' }
    'linux' { 'linux' }
    default { Get-PuzzleOs }
}
$rawArch = $env:PROCESSOR_ARCHITECTURE
if (-not $rawArch) {
    try { $rawArch = [System.Runtime.InteropServices.RuntimeInformation]::OSArchitecture.ToString() } catch { $rawArch = '' }
}
$arch = switch -Regex ($rawArch.ToLowerInvariant()) {
    '^(amd64|x86_64)$' { 'amd64'; break }
    '^(arm64|aarch64)$' { 'arm64'; break }
    default { $rawArch.ToLowerInvariant() }
}
if (-not $arch) { $arch = 'amd64' }
$ext = if ($osName -eq 'windows') { '.exe' } else { '' }
$name = "pdt-$osName-$arch$ext"
$prebuilt = Join-Path $Root "tools/bin/$name"
$cacheDir = Join-Path $Root 'build/pdt'
$cache = Join-Path $cacheDir $name
$pdtGo = Join-Path $Root 'tools/pdt-go'

if (Test-Path -LiteralPath $pdtGo -PathType Container) {
    $needBuild = -not (Test-Path -LiteralPath $cache -PathType Leaf)
    if (-not $needBuild) {
        $cacheTime = (Get-Item -LiteralPath $cache).LastWriteTimeUtc
        $sources = @()
        $sources += Get-ChildItem -LiteralPath $pdtGo -Filter '*.go' -File -ErrorAction SilentlyContinue
        $mod = Join-Path $pdtGo 'go.mod'
        if (Test-Path -LiteralPath $mod -PathType Leaf) { $sources += Get-Item -LiteralPath $mod }
        foreach ($file in $sources) {
            if ($file.LastWriteTimeUtc -gt $cacheTime) { $needBuild = $true; break }
        }
    }
    if ($needBuild) {
        $go = Get-Command 'go' -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
        if (-not $go) {
            if (Test-Path -LiteralPath $prebuilt -PathType Leaf) {
                & $prebuilt @args
                exit $LASTEXITCODE
            }
            [Console]::Error.WriteLine("[pdt] 需要 Go 工具链（go 不在 PATH），或使用发布包内置的 tools/bin/$name")
            exit 1
        }
        if (-not (Test-Path -LiteralPath $cacheDir)) { New-Item -ItemType Directory -Force -Path $cacheDir | Out-Null }
        $tmp = "$cache.tmp.$PID"
        $oldCgo = $env:CGO_ENABLED
        $env:CGO_ENABLED = '0'
        Push-Location $pdtGo
        try {
            & $go.Source build -trimpath -o $tmp .
            $code = $LASTEXITCODE
        } finally {
            Pop-Location
            if ($null -eq $oldCgo) { Remove-Item Env:CGO_ENABLED -ErrorAction SilentlyContinue }
            else { $env:CGO_ENABLED = $oldCgo }
        }
        if ($code -ne 0) {
            if (Test-Path -LiteralPath $tmp) { Remove-Item -LiteralPath $tmp -Force }
            [Console]::Error.WriteLine('[pdt] 编译 Go PDT 失败')
            exit 1
        }
        if (Test-Path -LiteralPath $cache) { Remove-Item -LiteralPath $cache -Force }
        Move-Item -LiteralPath $tmp -Destination $cache -Force
    }
    & $cache @args
    exit $LASTEXITCODE
}

if (Test-Path -LiteralPath $prebuilt -PathType Leaf) {
    & $prebuilt @args
    exit $LASTEXITCODE
}
[Console]::Error.WriteLine('[pdt] 找不到 Go PDT 源或预编译二进制')
exit 1