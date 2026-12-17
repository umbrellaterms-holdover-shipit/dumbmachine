. "$PSScriptRoot\common.ps1"
$d = Get-Dependencies
$out = Join-Path $Root 'out\lib'
New-Item -ItemType Directory -Path $out -Force | Out-Null
Copy-Item -Path "$Root\src\main\resources\*" -Destination $out -Recurse -Force
$sources = @(Get-ChildItem -LiteralPath "$Root\src\main\java\dumbmachine" -Recurse -Filter '*.java' -File |
    Where-Object { $_.FullName -notmatch '\\ui\\' -and $_.FullName -notmatch '\\app\\' } |
    ForEach-Object { $_.FullName })
& (Get-JavaTool 'javac') --release 17 -encoding UTF-8 -classpath "$($d.Classpath)" -d $out @sources
Assert-Exit 'Core library compilation'
& (Get-JavaTool 'jar') --create --file "$out\dumbmachine-core.jar" -C $out .
Assert-Exit 'Core library jar'
Write-Output "Built $out\dumbmachine-core.jar"
