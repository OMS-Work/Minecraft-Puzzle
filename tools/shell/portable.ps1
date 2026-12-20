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
# PowerShell host adapter; dot-source from .ps1 entry points.

function Get-PuzzleOs {
    if ($env:PUZZLE_OS) { return $env:PUZZLE_OS }
    if ($env:OS -eq 'Windows_NT') { return 'windows' }
    $platform = [System.Environment]::OSVersion.Platform
    if ($platform -eq [System.PlatformID]::MacOSX) { return 'macos' }
    if ($platform -eq [System.PlatformID]::Unix) {
        if (Test-Path '/System/Library') { return 'macos' }
        return 'linux'
    }
    return 'unknown'
}

function Split-PuzzleArgs {
    param([string]$Line)
    $result = New-Object System.Collections.Generic.List[string]
    if (-not $Line) { return ,$result.ToArray() }
    foreach ($m in [regex]::Matches($Line, '"([^"]*)"|''([^'']*)''|(\S+)')) {
        if ($m.Groups[1].Success) { $result.Add($m.Groups[1].Value) }
        elseif ($m.Groups[2].Success) { $result.Add($m.Groups[2].Value) }
        else { $result.Add($m.Groups[3].Value) }
    }
    return ,$result.ToArray()
}

function Get-PuzzleJdkTool {
    param([string]$JdkHome, [string]$Tool)
    if (-not $JdkHome -or -not $Tool) { return $null }
    foreach ($name in @($Tool, "$Tool.exe")) {
        $candidate = Join-Path (Join-Path $JdkHome 'bin') $name
        if (Test-Path -LiteralPath $candidate -PathType Leaf) { return $candidate }
    }
    return $null
}

function Get-PuzzleJdkMajor {
    param([string]$JdkHome)
    $release = Join-Path $JdkHome 'release'
    if (Test-Path -LiteralPath $release -PathType Leaf) {
        $line = Select-String -LiteralPath $release -Pattern '^JAVA_VERSION="([0-9]+)' -ErrorAction SilentlyContinue |
            Select-Object -First 1
        if ($line -and $line.Matches.Count -gt 0) {
            return [int]$line.Matches[0].Groups[1].Value
        }
    }
    $java = Get-PuzzleJdkTool $JdkHome 'java'
    if ($java) {
        $out = (& $java -version 2>&1 | Out-String)
        if ($out -match 'version "([0-9]+)') { return [int]$Matches[1] }
    }
    return 0
}

function Expand-PuzzleJdkRoot {
    param([string]$RootPath)
    if (-not $RootPath -or -not (Test-Path -LiteralPath $RootPath -PathType Container)) { return }
    $current = @($RootPath)
    for ($depth = 0; $depth -le 3; $depth++) {
        $next = New-Object System.Collections.Generic.List[string]
        foreach ($dir in $current) {
            if (-not $dir -or -not (Test-Path -LiteralPath $dir -PathType Container)) { continue }
            $java = Get-PuzzleJdkTool $dir 'java'
            if ($java) { Write-Output $dir }
            foreach ($child in Get-ChildItem -LiteralPath $dir -Directory -Force -ErrorAction SilentlyContinue) {
                $next.Add($child.FullName)
            }
        }
        $current = $next.ToArray()
        if ($current.Count -eq 0) { break }
    }
}

function Get-PuzzleJdkCandidates {
    $homes = New-Object System.Collections.Generic.List[string]
    $seen = New-Object 'System.Collections.Generic.HashSet[string]' ([System.StringComparer]::OrdinalIgnoreCase)
    $add = {
        param([string]$path)
        if ($path -and (Test-Path -LiteralPath $path -PathType Container) -and $seen.Add($path)) {
            $homes.Add($path)
        }
    }
    foreach ($var in @('PUZZLE_JAVA_HOME', 'JAVA_HOME')) {
        $value = [Environment]::GetEnvironmentVariable($var)
        if ($value) { & $add $value }
    }
    $roots = New-Object System.Collections.Generic.List[string]
    $os = Get-PuzzleOs
    if ($os -eq 'macos') {
        $roots.Add('/Library/Java/JavaVirtualMachines')
        $roots.Add((Join-Path $HOME 'Library/Java/JavaVirtualMachines'))
    } elseif ($os -eq 'linux') {
        foreach ($r in @('/usr/lib/jvm', '/opt/java', '/opt/jdk', '/usr/local/java', (Join-Path $HOME '.jdks'))) { $roots.Add($r) }
    } elseif ($os -eq 'windows') {
        foreach ($base in @($env:ProgramFiles, ${env:ProgramFiles(x86)})) {
            if (-not $base) { continue }
            foreach ($rel in @('Java', 'Eclipse Adoptium', 'Microsoft', 'Zulu', 'BellSoft', 'Amazon Corretto', 'Android\Android Studio\jbr')) {
                $roots.Add((Join-Path $base $rel))
            }
        }
        $roots.Add((Join-Path $HOME '.jdks'))
        $roots.Add((Join-Path $HOME 'scoop\apps'))
    }
    if ($env:PUZZLE_JDK_ROOTS) {
        foreach ($r in ($env:PUZZLE_JDK_ROOTS -split [regex]::Escape([string][System.IO.Path]::PathSeparator))) {
            if ($r) { $roots.Add($r) }
        }
    }
    foreach ($root in $roots) {
        if (-not (Test-Path -LiteralPath $root -PathType Container)) { continue }
        foreach ($found in Expand-PuzzleJdkRoot $root) { & $add $found }
    }
    return $homes.ToArray()
}

function Find-PuzzleJdk {
    param([int]$Want = 21, [bool]$PreferExact = $false)
    foreach ($var in @('PUZZLE_JAVA_HOME', 'JAVA_HOME')) {
        $pin = [Environment]::GetEnvironmentVariable($var)
        if ($pin -and (Test-Path -LiteralPath $pin -PathType Container) -and (Get-PuzzleJdkMajor $pin) -ge $Want) {
            return $pin
        }
    }
    $best = $null
    $bestMajor = 0
    $exact = $null
    foreach ($candidate in Get-PuzzleJdkCandidates) {
        $major = Get-PuzzleJdkMajor $candidate
        if ($major -lt $Want) { continue }
        if ($major -eq $Want -and -not $exact) { $exact = $candidate }
        if ($major -gt $bestMajor) {
            $bestMajor = $major
            $best = $candidate
        }
    }
    if ($PreferExact -and $exact) { return $exact }
    return $best
}

function Require-PuzzleJdk {
    param([int]$Want = 21, [bool]$PreferExact = $false)
    $jdk = Find-PuzzleJdk $Want $PreferExact
    if (-not $jdk) {
        [Console]::Error.WriteLine("[puzzle] 找不到 JDK ${Want}+（当前平台：$(Get-PuzzleOs)）")
        [Console]::Error.WriteLine('[puzzle] 请任选一种方式指定：')
        [Console]::Error.WriteLine('[puzzle]   $env:JAVA_HOME = "C:\path\to\jdk-21"')
        [Console]::Error.WriteLine('[puzzle]   $env:PUZZLE_JAVA_HOME = "C:\path\to\jdk-21"')
        [Console]::Error.WriteLine('[puzzle]   $env:PUZZLE_JDK_ROOTS = "C:\path\to\jdk-root"')
        return $null
    }
    return $jdk
}

function Get-PuzzleDefaultMeta {
    switch (Get-PuzzleOs) {
        'macos' { return (Join-Path $HOME 'Library/Application Support/ModrinthApp/meta') }
        'windows' {
            $appdata = $env:APPDATA
            if (-not $appdata) { $appdata = Join-Path $HOME 'AppData\Roaming' }
            return (Join-Path $appdata 'ModrinthApp\meta')
        }
        'linux' { return (Join-Path $HOME '.local/share/ModrinthApp/meta') }
        default { return (Join-Path $HOME '.minecraft') }
    }
}

function Get-PuzzlePythonCommand {
    if ($env:PUZZLE_PYTHON) {
        $parts = Split-PuzzleArgs $env:PUZZLE_PYTHON
        if ($parts.Count -gt 0) { return ,$parts }
    }
    foreach ($name in @('python3', 'python')) {
        $cmd = Get-Command $name -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
        if ($cmd) {
            & $cmd.Source -c 'import sys; sys.exit(0 if sys.version_info[0] == 3 else 1)' 2>$null | Out-Null
            if ($LASTEXITCODE -eq 0) { return ,@($cmd.Source) }
        }
    }
    $launcher = Get-Command 'py' -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($launcher) {
        & $launcher.Source -3 -c 'import sys; sys.exit(0 if sys.version_info[0] == 3 else 1)' 2>$null | Out-Null
        if ($LASTEXITCODE -eq 0) { return ,@($launcher.Source, '-3') }
    }
    return $null
}