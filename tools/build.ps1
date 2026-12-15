. "$PSScriptRoot\common.ps1"
$d = Get-Dependencies
$javac = Get-JavaTool 'javac'
$out = Join-Path $Root 'out\classes'
if (Test-Path -LiteralPath $out) { Remove-Item -LiteralPath $out -Recurse -Force }
New-Item -ItemType Directory -Path $out -Force | Out-Null
$sources = @(Get-ChildItem -LiteralPath "$Root\src\main\java" -Recurse -Filter '*.java' -File | ForEach-Object FullName)
if ($sources.Count -eq 0) { throw 'No Java sources found.' }
& $javac --release 17 -encoding UTF-8 --module-path $d.Fx --add-modules javafx.controls -classpath $d.Classpath -d $out @sources
Assert-Exit 'Compilation'
$resources = Join-Path $Root 'src\main\resources'
if (Test-Path $resources) { Copy-Item -Path "$resources\*" -Destination $out -Recurse -Force }
Write-Host "Compiled $($sources.Count) Java sources."
