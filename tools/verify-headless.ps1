. "$PSScriptRoot\common.ps1"
# Build the headless core jar, then run HeadlessSmoke with no JavaFX on the classpath.
& "$PSScriptRoot\build-lib.ps1"
$d = Get-Dependencies
$jar = Join-Path $Root 'out\lib\dumbmachine-core.jar'
$classpath = "$jar;$($d.Classpath)"
& (Get-JavaTool 'java') --enable-native-access=ALL-UNNAMED "-Djava.library.path=$($d.Clips)" -classpath $classpath dumbmachine.HeadlessSmoke
Assert-Exit 'Headless smoke'
Write-Output "PASS: headless core library end to end"
