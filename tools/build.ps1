. "$PSScriptRoot\common.ps1"
$d = Get-Dependencies
$javac = Get-JavaTool 'javac'
$out = Join-Path $Root 'out\classes'
if (Test-Path -LiteralPath $out) { Remove-Item -LiteralPath $out -Recurse -Force }
New-Item -ItemType Directory -Path $out -Force | Out-Null
$sources = @(Get-ChildItem -LiteralPath "$Root\src\main\java" -Recurse -Filter '*.java' -File | ForEach-Object FullName)
if ($sources.Count -eq 0) { throw 'No Java sources found.' }
# Invoke javac through cmd so compiler notes/warnings (stderr) cannot become terminating
# errors under common.ps1's ErrorActionPreference; exit code still gates the build.
# The source list goes in a javac @argfile so the command line never approaches the Windows
# CreateProcess length limit regardless of how many sources the tree accumulates.
$modulePath = [string]$d.Fx
$classpath = [string]$d.Classpath
$argfile = Join-Path $Root 'out\sources.rsp'
New-Item -ItemType Directory -Path (Split-Path $argfile) -Force | Out-Null
Set-Content -Path $argfile -Value ($sources -join "`n") -Encoding ASCII
& cmd /c "`"$javac`" --release 17 -encoding UTF-8 -Xlint:none --module-path `"$modulePath`" --add-modules javafx.controls -classpath `"$classpath`" -d `"$out`" @`"$argfile`" 2>&1"
Assert-Exit 'Compilation'
Remove-Item -LiteralPath $argfile -ErrorAction SilentlyContinue
$resources = Join-Path $Root 'src\main\resources'
if (Test-Path $resources) { Copy-Item -Path "$resources\*" -Destination $out -Recurse -Force }
Write-Host "Compiled $($sources.Count) Java sources."
