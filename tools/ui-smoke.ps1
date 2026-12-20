. "$PSScriptRoot\common.ps1"
& "$PSScriptRoot\build.ps1"
$d = Get-Dependencies
$java = Get-JavaTool 'java'
$javac = Get-JavaTool 'javac'
$out = Join-Path $Root 'out\smoke'
New-Item -ItemType Directory -Path $out -Force | Out-Null
$source = Join-Path $Root 'src\testfx\java\dumbmachine\GateEUiSmoke.java'
$sourceF = Join-Path $Root 'src\testfx\java\dumbmachine\GateFUiSmoke.java'
$sourceG = Join-Path $Root 'src\testfx\java\dumbmachine\GateGenerateUiSmoke.java'
$sourceL = Join-Path $Root 'src\testfx\java\dumbmachine\GateLearnUiSmoke.java'
$sourceLC = Join-Path $Root 'src\testfx\java\dumbmachine\GateLearnContinuousUiSmoke.java'
$sourceS = Join-Path $Root 'src\testfx\java\dumbmachine\GateSweepUiSmoke.java'
$sourceLL = Join-Path $Root 'src\testfx\java\dumbmachine\GateLearnLifecycleUiSmoke.java'
$sourceU = Join-Path $Root 'src\testfx\java\dumbmachine\Ui.java'
$sourceR = Join-Path $Root 'src\testfx\java\dumbmachine\GateResponsiveUiSmoke.java'
$classpath = "$Root\out\classes;$($d.Classpath)"
# Compile with the same module path as the real app; run the views on a real FX toolkit.
& cmd /c "`"$javac`" --release 17 -encoding UTF-8 -Xlint:none --module-path `"$($d.Fx)`" --add-modules javafx.controls,javafx.swing -classpath `"$classpath`" -d `"$out`" `"$source`" `"$sourceF`" `"$sourceG`" `"$sourceL`" `"$sourceLC`" `"$sourceS`" `"$sourceLL`" `"$sourceU`" `"$sourceR`" 2>&1"
Assert-Exit 'UI smoke compilation'
& $java --enable-native-access=javafx.graphics,ALL-UNNAMED "--module-path=$($d.Fx)" --add-modules javafx.controls "-Djava.library.path=$($d.NativePath)" -classpath "$out;$classpath" dumbmachine.GateEUiSmoke
Assert-Exit 'UI smoke (Gate E generate/export)'
& $java --enable-native-access=javafx.graphics,ALL-UNNAMED "--module-path=$($d.Fx)" --add-modules javafx.controls "-Djava.library.path=$($d.NativePath)" -classpath "$out;$classpath" dumbmachine.GateFUiSmoke
Assert-Exit 'UI smoke (Gate F chat)'
& $java --enable-native-access=javafx.graphics,ALL-UNNAMED "--module-path=$($d.Fx)" --add-modules javafx.controls "-Djava.library.path=$($d.NativePath)" -classpath "$out;$classpath" dumbmachine.GateGenerateUiSmoke
Assert-Exit 'UI smoke (Generate screen)'
& $java --enable-native-access=javafx.graphics,ALL-UNNAMED "--module-path=$($d.Fx)" --add-modules javafx.controls "-Djava.library.path=$($d.NativePath)" -classpath "$out;$classpath" dumbmachine.GateLearnUiSmoke
Assert-Exit 'UI smoke (Learn / invalidation)'
& $java --enable-native-access=javafx.graphics,ALL-UNNAMED "--module-path=$($d.Fx)" --add-modules javafx.controls "-Djava.library.path=$($d.NativePath)" -classpath "$out;$classpath" dumbmachine.GateLearnContinuousUiSmoke
Assert-Exit 'UI smoke (Learn continuous learning)'
& $java --enable-native-access=javafx.graphics,ALL-UNNAMED "--module-path=$($d.Fx)" --add-modules javafx.controls "-Djava.library.path=$($d.NativePath)" -classpath "$out;$classpath" dumbmachine.GateSweepUiSmoke
Assert-Exit 'UI smoke (Sweep / coordinator cycle)'
& $java --enable-native-access=javafx.graphics,ALL-UNNAMED "--module-path=$($d.Fx)" --add-modules javafx.controls "-Djava.library.path=$($d.NativePath)" -classpath "$out;$classpath" dumbmachine.GateLearnLifecycleUiSmoke
Assert-Exit 'UI smoke (Learn lifecycle / operational safety)'
& $java --enable-native-access=javafx.graphics,ALL-UNNAMED "--module-path=$($d.Fx)" --add-modules javafx.controls,javafx.swing "-Djava.library.path=$($d.NativePath)" -classpath "$out;$classpath" dumbmachine.GateResponsiveUiSmoke
Assert-Exit 'UI smoke (Responsive layouts / screenshots)'
Write-Output "PASS: real JavaFX generate/export, chat, Generate, Learn invalidation, Learn continuous learning, Sweep coordinator-cycle, Learn lifecycle/operational-safety, and responsive-layout screenshot exercises"
