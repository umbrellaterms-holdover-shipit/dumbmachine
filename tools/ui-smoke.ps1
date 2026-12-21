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
$sourceA = Join-Path $Root 'src\testfx\java\dumbmachine\StartupAcceptanceSmoke.java'
$classpath = "$Root\out\classes;$($d.Classpath)"
# Compile with the same module path as the real app; run the views on a real FX toolkit.
& cmd /c "`"$javac`" --release 17 -encoding UTF-8 -Xlint:none --module-path `"$($d.Fx)`" --add-modules javafx.controls,javafx.swing -classpath `"$classpath`" -d `"$out`" `"$source`" `"$sourceF`" `"$sourceG`" `"$sourceL`" `"$sourceLC`" `"$sourceS`" `"$sourceLL`" `"$sourceU`" `"$sourceR`" `"$sourceA`" 2>&1"
Assert-Exit 'UI smoke compilation'
# Every smoke is timed so STATUS.md can document measured runtimes, not estimates.
$swTotal = [System.Diagnostics.Stopwatch]::StartNew()
function Run-Smoke($label,$class,$modules){
    $sw = [System.Diagnostics.Stopwatch]::StartNew()
    & $java --enable-native-access=javafx.graphics,ALL-UNNAMED "--module-path=$($d.Fx)" --add-modules $modules "-Djava.library.path=$($d.NativePath)" -classpath "$out;$classpath" $class
    $code = $LASTEXITCODE
    Write-Output ("elapsed {0}: {1}s" -f $label, [int]$sw.Elapsed.TotalSeconds)
    if($code -ne 0){ throw "$label failed (exit $code)" }
}
Run-Smoke 'UI smoke (Gate E generate/export)' 'dumbmachine.GateEUiSmoke' 'javafx.controls'
Run-Smoke 'UI smoke (Gate F chat)' 'dumbmachine.GateFUiSmoke' 'javafx.controls'
Run-Smoke 'UI smoke (Generate screen)' 'dumbmachine.GateGenerateUiSmoke' 'javafx.controls'
Run-Smoke 'UI smoke (Learn / invalidation)' 'dumbmachine.GateLearnUiSmoke' 'javafx.controls'
Run-Smoke 'UI smoke (Learn continuous learning)' 'dumbmachine.GateLearnContinuousUiSmoke' 'javafx.controls'
Run-Smoke 'UI smoke (Sweep / coordinator cycle)' 'dumbmachine.GateSweepUiSmoke' 'javafx.controls'
Run-Smoke 'UI smoke (Learn lifecycle / operational safety)' 'dumbmachine.GateLearnLifecycleUiSmoke' 'javafx.controls'
Run-Smoke 'UI smoke (Responsive layouts / screenshots)' 'dumbmachine.GateResponsiveUiSmoke' 'javafx.controls,javafx.swing'
Run-Smoke 'UI smoke (STARTUP_RELIABILITY real-application acceptance)' 'dumbmachine.StartupAcceptanceSmoke' 'javafx.controls'
Write-Output ("elapsed ALL UI smokes: {0}s" -f [int]$swTotal.Elapsed.TotalSeconds)
Write-Output "PASS: real JavaFX generate/export, chat, Generate, Learn invalidation, Learn continuous learning, Sweep coordinator-cycle, Learn lifecycle/operational-safety, responsive-layout screenshots, and the STARTUP_RELIABILITY real-application acceptance"
