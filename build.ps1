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
# PowerShell build entry; mirrors build.sh for Windows without Git Bash.
$Root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location -LiteralPath $Root
. (Join-Path $Root 'tools/shell/portable.ps1')
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)
$sep = [string][System.IO.Path]::PathSeparator
$os = Get-PuzzleOs

$jdkHome = Require-PuzzleJdk 21 $true
if (-not $jdkHome) { exit 1 }
$javac = Get-PuzzleJdkTool $jdkHome 'javac'
$jarTool = Get-PuzzleJdkTool $jdkHome 'jar'
$java = Get-PuzzleJdkTool $jdkHome 'java'
if (-not $javac -or -not $jarTool -or -not $java) {
    [Console]::Error.WriteLine('[build] 选中的 JDK 缺少 javac / jar / java')
    exit 1
}
$javaVersion = ((& $java -version 2>&1 | Select-Object -First 1) | Out-String).Trim()
Write-Output "[build] platform $os · $javaVersion · $jdkHome"
if ($os -ne 'windows' -and -not (Test-Path -LiteralPath (Join-Path $jdkHome 'release')) -and -not $env:JAVA_HOME) {
    [Console]::Error.WriteLine('[build] hint: 已自动选择最高版本 JDK；需要锁定版本时设置 JAVA_HOME')
}

if (Test-Path -LiteralPath 'build') { Remove-Item -LiteralPath 'build' -Recurse -Force }
foreach ($dir in @('build/classes', 'build/demo-classes', 'run-test/mods')) {
    New-Item -ItemType Directory -Force -Path $dir | Out-Null
}

function Invoke-Javac {
    param([string]$Classpath, [string[]]$JavacArgs)
    $argCp = $Classpath.Replace('\', '/')
    [System.IO.File]::WriteAllText((Join-Path $Root 'build/cp.args'), "-cp `"$argCp`"`n", $utf8NoBom)
    & $javac '@build/cp.args' @JavacArgs
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}

function Invoke-Tool {
    param([string]$Exe, [string[]]$ToolArgs)
    & $Exe @ToolArgs
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}

function Write-JavaSources {
    param([string]$OutFile, [string[]]$Dirs)
    $lines = New-Object System.Collections.Generic.List[string]
    foreach ($rel in $Dirs) {
        $path = Join-Path $Root $rel
        if (-not (Test-Path -LiteralPath $path -PathType Container)) { continue }
        foreach ($file in Get-ChildItem -LiteralPath $path -Recurse -Filter '*.java' -File) {
            $lines.Add($file.FullName.Substring($Root.Length + 1).Replace('\', '/'))
        }
    }
    [System.IO.File]::WriteAllLines((Join-Path $Root $OutFile), $lines.ToArray(), $utf8NoBom)
    return $lines.Count
}

function Copy-TreeContents {
    param([string]$Source, [string]$Dest)
    if (-not (Test-Path -LiteralPath $Source -PathType Container)) { return }
    foreach ($item in Get-ChildItem -LiteralPath $Source -Force) {
        Copy-Item -LiteralPath $item.FullName -Destination $Dest -Recurse -Force
    }
}

if (-not (Test-Path -LiteralPath 'libs') -or
    @(Get-ChildItem -LiteralPath 'libs' -Filter '*.jar' -File -ErrorAction SilentlyContinue).Count -eq 0) {
    $py = Get-PuzzlePythonCommand
    if (-not $py) {
        [Console]::Error.WriteLine('[build] 需要 Python 3 来运行 tools/fetch_libs.py；可用 PUZZLE_PYTHON 指定解释器')
        exit 1
    }
    $all = @()
    if ($py.Count -gt 1) { $all += $py[1..($py.Count - 1)] }
    $all += 'tools/fetch_libs.py'
    & $py[0] @all
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}

$libJars = @(Get-ChildItem -LiteralPath 'libs' -Filter '*.jar' -File | Sort-Object Name | ForEach-Object FullName)
$cp = $libJars -join $sep
$metaHome = if ($env:PUZZLE_META) { $env:PUZZLE_META } else { Get-PuzzleDefaultMeta }
$gameDir = if ($env:PUZZLE_GAME_DIR) { $env:PUZZLE_GAME_DIR } else { 'run-test' }

function Resolve-VersionJson {
    if ($env:PUZZLE_VERSION_JSON) { return $env:PUZZLE_VERSION_JSON }
    $versions = Join-Path $metaHome 'versions'
    if (-not (Test-Path -LiteralPath $versions -PathType Container)) { return '' }
    $found = New-Object System.Collections.Generic.List[string]
    foreach ($dir in Get-ChildItem -LiteralPath $versions -Directory -ErrorAction SilentlyContinue) {
        $json = Join-Path $dir.FullName ($dir.Name + '.json')
        if (Test-Path -LiteralPath $json -PathType Leaf) { $found.Add($json) }
    }
    if ($found.Count -eq 1) { return $found[0] }
    return ''
}

function Compare-PuzzleVersion {
    param([string]$Left, [string]$Right)
    $a = $Left -split '[._-]'
    $b = $Right -split '[._-]'
    $count = [Math]::Max($a.Count, $b.Count)
    for ($i = 0; $i -lt $count; $i++) {
        $va = 0; $vb = 0
        if ($i -lt $a.Count -and $a[$i] -match '^(\d+)') { $va = [long]$Matches[1] }
        if ($i -lt $b.Count -and $b[$i] -match '^(\d+)') { $vb = [long]$Matches[1] }
        if ($va -ne $vb) { return [Math]::Sign($va - $vb) }
    }
    return 0
}

function Get-DedupLibraries {
    param([string]$LibRoot)
    $paths = @{}
    if (-not (Test-Path -LiteralPath $LibRoot -PathType Container)) { return @() }
    $best = @{}
    foreach ($file in Get-ChildItem -LiteralPath $LibRoot -Recurse -Filter '*.jar' -File -ErrorAction SilentlyContinue) {
        $parts = $file.FullName.Replace('\', '/') -split '/'
        if ($parts.Count -lt 3) { continue }
        $version = $parts[$parts.Count - 2]
        $key = ($parts[0..($parts.Count - 3)] -join '/')
        if (-not $best.ContainsKey($key) -or (Compare-PuzzleVersion $version $best[$key]) -gt 0) {
            $best[$key] = $version
            $paths[$key] = $file.FullName
        }
    }
    return @($paths.Values | Sort-Object)
}

$versionJson = Resolve-VersionJson
$jsonLibs = New-Object System.Collections.Generic.List[string]
$missing = 0
if ($versionJson -and (Test-Path -LiteralPath $versionJson -PathType Leaf)) {
    $text = [System.IO.File]::ReadAllText($versionJson)
    $searchRoots = @((Join-Path $metaHome 'libraries'), (Join-Path $gameDir '.puzzle/libraries'))
    foreach ($m in [regex]::Matches($text, '"path"\s*:\s*"([^"]*)"')) {
        $rel = $m.Groups[1].Value.Replace('/', [System.IO.Path]::DirectorySeparatorChar)
        $hit = $null
        foreach ($searchRoot in $searchRoots) {
            $candidate = Join-Path $searchRoot $rel
            if (Test-Path -LiteralPath $candidate -PathType Leaf) { $hit = (Get-Item -LiteralPath $candidate).FullName; break }
        }
        if ($hit) { $jsonLibs.Add($hit) } else { $missing++ }
    }
}

$allLibs = @(Get-DedupLibraries (Join-Path $metaHome 'libraries'))
$localLibs = @()
$localRoot = Join-Path $gameDir '.puzzle/libraries'
if (Test-Path -LiteralPath $localRoot -PathType Container) {
    $localLibs = @(Get-ChildItem -LiteralPath $localRoot -Recurse -Filter '*.jar' -File -ErrorAction SilentlyContinue |
        Sort-Object FullName | ForEach-Object FullName)
}
$mcPartList = @()
if ($jsonLibs.Count -gt 0) { $mcPartList += $jsonLibs.ToArray() }
if ($localLibs.Count -gt 0) { $mcPartList += $localLibs }
if ($allLibs.Count -gt 0) { $mcPartList += $allLibs }
$mcLibs = $mcPartList -join $sep

if ($mcLibs) {
    $jarCount = @($mcPartList).Count
    $extra = ''
    if ($missing -gt 0) { $extra = " · 版本 json 中 $missing 项未找到" }
    $jsonName = if ($versionJson) { " · json $(Split-Path -Leaf $versionJson)" } else { '' }
    Write-Output "[build] libs: $jarCount jars · $metaHome$jsonName$extra"
} else {
    [Console]::Error.WriteLine('[build] libs: 空（缺少 libraries/ 与版本 json；可用 PUZZLE_META / PUZZLE_VERSION_JSON 指定）')
}

Write-JavaSources -OutFile 'build/sources.txt' -Dirs @('src/main/java') | Out-Null
Invoke-Javac -Classpath $cp -JavacArgs @('--release', '21', '-proc:none', '-encoding', 'UTF-8', '-d', 'build/classes', '@build/sources.txt')

$gameJar = ''
foreach ($candidate in @(
        (Join-Path $metaHome '.puzzle/game/minecraft-1.21.1-mojmap.jar'),
        'matrix/packs/mixed/game/.puzzle/game/minecraft-1.21.1-mojmap.jar',
        'matrix/packs/fabric/game/.puzzle/game/minecraft-1.21.1-mojmap.jar',
        'run-test/.puzzle/game/minecraft-1.21.1-mojmap.jar')) {
    if (Test-Path -LiteralPath $candidate -PathType Leaf) { $gameJar = $candidate; break }
}
if (-not $gameJar) {
    [Console]::Error.WriteLine('warning: no deobfuscated game jar found; building core only (Fabric/NeoForge shims skipped).')
    [Console]::Error.WriteLine('         run the server or client once (.\puzzle.ps1 --game-dir run-test --accept-eula -- --nogui)')
    [Console]::Error.WriteLine('         to create $PUZZLE_META/.puzzle/game/minecraft-1.21.1-mojmap.jar, then rebuild.')
}
if ($gameJar) {
    Write-Output "[build] game jar: $gameJar"
    $shimCp = "build/classes$sep$cp$sep$gameJar"
    if ($mcLibs) { $shimCp += "$sep$mcLibs" }
    New-Item -ItemType Directory -Force -Path 'build/fabric-api-classes' | Out-Null
    Write-JavaSources -OutFile 'build/fabric-api-sources.txt' -Dirs @(
        'fabric-api-shim/src', 'fabric-api-shim/src-gen',
        'neoforge-shim/src', 'neoforge-shim/src-gen', 'forge-shim/src') | Out-Null
    Invoke-Javac -Classpath $shimCp -JavacArgs @('--release', '21', '-proc:none', '-encoding', 'UTF-8', '-d', 'build/fabric-api-classes', '@build/fabric-api-sources.txt')
    Copy-TreeContents -Source (Join-Path $Root 'build/fabric-api-classes') -Dest (Join-Path $Root 'build/classes')
    if (Test-Path -LiteralPath 'plus-shim/src' -PathType Container) {
        New-Item -ItemType Directory -Force -Path 'build/plus-shim-classes' | Out-Null
        $plusCount = Write-JavaSources -OutFile 'build/plus-shim-sources.txt' -Dirs @('plus-shim/src')
        if ($plusCount -gt 0) {
            Invoke-Javac -Classpath $shimCp -JavacArgs @('--release', '21', '-proc:none', '-encoding', 'UTF-8', '-d', 'build/plus-shim-classes', '@build/plus-shim-sources.txt')
            Invoke-Tool -Exe $jarTool -ToolArgs @('--create', '--file', 'build/plus-shim.jar', '-C', 'build/plus-shim-classes', '.')
        }
    }
} else {
    [Console]::Error.WriteLine('warning: skipping Fabric API shims (run the server once to create the deobf jar)')
}

Copy-TreeContents -Source (Join-Path $Root 'src/main/resources') -Dest (Join-Path $Root 'build/classes')
Invoke-Tool -Exe $jarTool -ToolArgs @('--create', '--file', 'build/puzzle.jar.new', '-C', 'build/classes', '.')
Move-Item -LiteralPath 'build/puzzle.jar.new' -Destination 'build/puzzle.jar' -Force
Write-Output 'built build/puzzle.jar'
Copy-Item -LiteralPath 'build/puzzle.jar' -Destination 'puzzle.jar.new' -Force
Move-Item -LiteralPath 'puzzle.jar.new' -Destination 'puzzle.jar' -Force
if (Test-Path -LiteralPath 'build/plus-shim.jar' -PathType Leaf) {
    Copy-Item -LiteralPath 'build/plus-shim.jar' -Destination 'plus-shim.jar.new' -Force
    Move-Item -LiteralPath 'plus-shim.jar.new' -Destination 'plus-shim.jar' -Force
}

Write-JavaSources -OutFile 'build/demo-sources.txt' -Dirs @('demo-mod/src') | Out-Null
Invoke-Javac -Classpath (Join-Path $Root 'build/puzzle.jar') -JavacArgs @('--release', '21', '-proc:none', '-encoding', 'UTF-8', '-d', 'build/demo-classes', '@build/demo-sources.txt')
New-Item -ItemType Directory -Force -Path 'build/demo-classes/META-INF' | Out-Null
$demoMeta = @"
{
  "id": "demo",
  "version": "1.0.0",
  "name": "Puzzle Demo",
  "entrypoints": { "main": ["dev.puzzle.demo.DemoMod"] },
  "depends": { "puzzle": ">=0.1.0" }
}
"@
[System.IO.File]::WriteAllText((Join-Path $Root 'build/demo-classes/META-INF/puzzle.mod.json'), $demoMeta, $utf8NoBom)
if (Test-Path -LiteralPath 'run-test/mods/demo.jar') { Remove-Item -LiteralPath 'run-test/mods/demo.jar' -Force }
Invoke-Tool -Exe $jarTool -ToolArgs @('--create', '--file', 'run-test/mods/demo.PulMod', '-C', 'build/demo-classes', '.')
Write-Output 'built run-test/mods/demo.PulMod'

$fabricCp = ''
if ($gameJar) {
    $mixinCp = "build/puzzle.jar$sep$cp$sep$gameJar"
    New-Item -ItemType Directory -Force -Path 'build/mixin-classes' | Out-Null
    Write-JavaSources -OutFile 'build/mixin-sources.txt' -Dirs @('demo-mixin/src') | Out-Null
    Invoke-Javac -Classpath $mixinCp -JavacArgs @('--release', '21', '-proc:none', '-encoding', 'UTF-8', '-d', 'build/mixin-classes', '@build/mixin-sources.txt')
    Copy-TreeContents -Source (Join-Path $Root 'demo-mixin/resources') -Dest (Join-Path $Root 'build/mixin-classes')
    if (Test-Path -LiteralPath 'run-test/mods/mixindemo.jar') { Remove-Item -LiteralPath 'run-test/mods/mixindemo.jar' -Force }
    Invoke-Tool -Exe $jarTool -ToolArgs @('--create', '--file', 'run-test/mods/mixindemo.PulMod', '-C', 'build/mixin-classes', '.')
    Write-Output 'built run-test/mods/mixindemo.PulMod'
} else {
    [Console]::Error.WriteLine('skipping mixin demo (run the server once to create the deobf jar)')
}

if ($gameJar) {
    $fabricCp = "build/classes$sep$cp$sep$gameJar"
    if ($mcLibs) { $fabricCp += "$sep$mcLibs" }
    New-Item -ItemType Directory -Force -Path 'build/fabric-demo-classes' | Out-Null
    Write-JavaSources -OutFile 'build/fabric-demo-sources.txt' -Dirs @('fabric-demo/src') | Out-Null
    Invoke-Javac -Classpath $fabricCp -JavacArgs @('--release', '21', '-proc:none', '-encoding', 'UTF-8', '-d', 'build/fabric-demo-classes', '@build/fabric-demo-sources.txt')
    Copy-TreeContents -Source (Join-Path $Root 'fabric-demo/resources') -Dest (Join-Path $Root 'build/fabric-demo-classes')
    Invoke-Tool -Exe $jarTool -ToolArgs @('--create', '--file', 'run-test/mods/fabdemo.jar', '-C', 'build/fabric-demo-classes', '.')
    Write-Output 'built run-test/mods/fabdemo.jar'
} else {
    [Console]::Error.WriteLine('skipping Fabric demo mod')
}

if ($gameJar) {
    New-Item -ItemType Directory -Force -Path 'build/neoforge-demo-classes' | Out-Null
    Write-JavaSources -OutFile 'build/neoforge-demo-sources.txt' -Dirs @('neoforge-demo/src') | Out-Null
    Invoke-Javac -Classpath $fabricCp -JavacArgs @('--release', '21', '-proc:none', '-encoding', 'UTF-8', '-d', 'build/neoforge-demo-classes', '@build/neoforge-demo-sources.txt')
    Copy-TreeContents -Source (Join-Path $Root 'neoforge-demo/resources') -Dest (Join-Path $Root 'build/neoforge-demo-classes')
    Invoke-Tool -Exe $jarTool -ToolArgs @('--create', '--file', 'run-test/mods/neodemo.jar', '-C', 'build/neoforge-demo-classes', '.')
    Write-Output 'built run-test/mods/neodemo.jar'
} else {
    [Console]::Error.WriteLine('skipping NeoForge demo mod')
}

if ($gameJar) {
    New-Item -ItemType Directory -Force -Path 'build/forge-demo-classes' | Out-Null
    Write-JavaSources -OutFile 'build/forge-demo-sources.txt' -Dirs @('forge-demo/src') | Out-Null
    Invoke-Javac -Classpath $fabricCp -JavacArgs @('--release', '21', '-proc:none', '-encoding', 'UTF-8', '-d', 'build/forge-demo-classes', '@build/forge-demo-sources.txt')
    Copy-TreeContents -Source (Join-Path $Root 'forge-demo/resources') -Dest (Join-Path $Root 'build/forge-demo-classes')
    Invoke-Tool -Exe $jarTool -ToolArgs @('--create', '--file', 'run-test/mods/forgedemo.jar', '-C', 'build/forge-demo-classes', '.')
    Write-Output 'built run-test/mods/forgedemo.jar'
} else {
    [Console]::Error.WriteLine('skipping Forge demo mod')
}