. "$PSScriptRoot\common.ps1"
& "$PSScriptRoot\build.ps1"
$d = Get-Dependencies
$java = Get-JavaTool 'java'
$javac = Get-JavaTool 'javac'
$out = Join-Path $Root 'out\smoke'
New-Item -ItemType Directory -Path $out -Force | Out-Null
$source = Join-Path $Root 'src\testfx\java\dumbmachine\GateEUiSmoke.java'
$classpath = "$Root\out\classes;$($d.Classpath)"
# Compile with the same module path as the real app; run the view on a real FX toolkit.
& cmd /c "`"$javac`" --release 17 -encoding UTF-8 -Xlint:none --module-path `"$($d.Fx)`" --add-modules javafx.controls -classpath `"$classpath`" -d `"$out`" `"$source`" 2>&1"
Assert-Exit 'UI smoke compilation'
& $java --enable-native-access=javafx.graphics,ALL-UNNAMED "--module-path=$($d.Fx)" --add-modules javafx.controls "-Djava.library.path=$($d.NativePath)" -classpath "$out;$classpath" dumbmachine.GateEUiSmoke
Assert-Exit 'UI smoke'
Write-Output "PASS: real JavaFX generate/export exercise"
