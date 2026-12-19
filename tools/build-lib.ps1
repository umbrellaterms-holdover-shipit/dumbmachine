. "$PSScriptRoot\common.ps1"
$d = Get-Dependencies
$out = Join-Path $Root 'out\lib'
New-Item -ItemType Directory -Path $out -Force | Out-Null
Copy-Item -Path "$Root\src\main\resources\*" -Destination $out -Recurse -Force
$sources = @(Get-ChildItem -LiteralPath "$Root\src\main\java\dumbmachine" -Recurse -Filter '*.java' -File |
    Where-Object { $_.FullName -notmatch '\\ui\\' -and $_.FullName -notmatch '\\app\\' } |
    ForEach-Object { $_.FullName })
# Invoke javac through cmd so compiler notes/warnings (stderr) cannot become terminating
# errors under common.ps1's ErrorActionPreference; exit code still gates the build.
$javac = Get-JavaTool 'javac'
$sourceArg = $sources -join ' '
& cmd /c "`"$javac`" --release 17 -encoding UTF-8 -classpath `"$($d.Classpath)`" -d `"$out`" $sourceArg 2>&1"
Assert-Exit 'Core library compilation'
& (Get-JavaTool 'jar') --create --file "$out\dumbmachine-core.jar" -C $out .
Assert-Exit 'Core library jar'
Write-Output "Built $out\dumbmachine-core.jar"
