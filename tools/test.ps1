. "$PSScriptRoot\common.ps1"
& "$PSScriptRoot\build.ps1"
$d = Get-Dependencies
$java = Get-JavaTool 'java'
$javac = Get-JavaTool 'javac'
$out = Join-Path $Root 'out\test'
New-Item -ItemType Directory -Path $out -Force | Out-Null
Copy-Item -Path "$Root\src\test\resources\*" -Destination $out -Recurse -Force
$cp = "$Root\out\classes;$($d.Classpath)"
$sources = @(Get-ChildItem -LiteralPath "$Root\src\test\java" -Recurse -Filter '*.java' -File | ForEach-Object FullName)
# Invoke javac through cmd so compiler notes/warnings (stderr) cannot become terminating
# errors under common.ps1's ErrorActionPreference; exit code still gates the compile step.
$classpath = "$Root\out\classes;$([string]$d.Classpath)"
$sourceArg = $sources -join ' '
& cmd /c "`"$javac`" --release 17 -encoding UTF-8 -Xlint:none -classpath `"$classpath`" -d `"$out`" $sourceArg 2>&1"
Assert-Exit 'Test compilation'
Push-Location $Root
try {
    & $java --enable-native-access=ALL-UNNAMED "-Djava.library.path=$($d.Clips)" -classpath "$out;$cp" dumbmachine.FoundationTest
    Assert-Exit 'Foundation tests'
    & $java --enable-native-access=ALL-UNNAMED -classpath "$out;$cp" dumbmachine.PersistenceTest
    Assert-Exit 'Persistence tests'
    & $java --enable-native-access=ALL-UNNAMED -classpath "$out;$cp" dumbmachine.SourceCorpusTest
    Assert-Exit 'Source corpus (Gate B) tests'
    & $java --enable-native-access=ALL-UNNAMED "-Djava.library.path=$($d.Clips)" -classpath "$out;$cp" dumbmachine.GenerationTest
    Assert-Exit 'Generation tests'
    & $java --enable-native-access=ALL-UNNAMED "-Djava.library.path=$($d.Clips)" -classpath "$out;$cp" dumbmachine.ContractTest
    Assert-Exit 'Contract tests'
    & $java --enable-native-access=ALL-UNNAMED "-Djava.library.path=$($d.Clips)" -classpath "$out;$cp" dumbmachine.UnifiedEngineTest
    Assert-Exit 'Unified engine (Gate A) tests'
    & $java --enable-native-access=ALL-UNNAMED "-Djava.library.path=$($d.Clips)" -classpath "$out;$cp" dumbmachine.GateCMechanicsTest
    Assert-Exit 'Gate C mechanics tests'
    & $java --enable-native-access=ALL-UNNAMED "-Djava.library.path=$($d.Clips)" -classpath "$out;$cp" dumbmachine.GateDLearningTest
    Assert-Exit 'Gate D learning tests'
    & $java --enable-native-access=ALL-UNNAMED "-Djava.library.path=$($d.Clips)" -classpath "$out;$cp" dumbmachine.GateD2ScopeTest
    Assert-Exit 'Gate D2 scope and criterion tests'
    & $java --enable-native-access=ALL-UNNAMED "-Djava.library.path=$($d.Clips)" -classpath "$out;$cp" dumbmachine.GateESourceTest
    Assert-Exit 'Gate E source output tests'
    & $java --enable-native-access=ALL-UNNAMED "-Djava.library.path=$($d.Clips)" -classpath "$out;$cp" dumbmachine.GateFChatTest
    Assert-Exit 'Gate F chat tests'
    & $java --enable-native-access=ALL-UNNAMED "-Djava.library.path=$($d.Clips)" -classpath "$out;$cp" dumbmachine.GateF2ChatTest
    Assert-Exit 'Gate F2 persistent chat tests'
    & $java --enable-native-access=ALL-UNNAMED "-Djava.library.path=$($d.Clips)" -classpath "$out;$cp" dumbmachine.GateHOnlineLearningTest
    Assert-Exit 'Gate H online learning tests'
    & $java --enable-native-access=ALL-UNNAMED -classpath "$out;$cp" dumbmachine.OracleTest
    Assert-Exit 'Oracle tests'
    & $java --enable-native-access=ALL-UNNAMED -classpath "$out;$cp" dumbmachine.ActiveLearningTest
    Assert-Exit 'Active learning tests'
    & $java --enable-native-access=ALL-UNNAMED -classpath "$out;$cp" dumbmachine.ArchiveTest
    Assert-Exit 'Archive tests'
    & $java --enable-native-access=ALL-UNNAMED -classpath "$out;$cp" dumbmachine.AuthorTest
    Assert-Exit 'Author tests'
    & $java --enable-native-access=ALL-UNNAMED -classpath "$out;$cp" dumbmachine.BenchmarkTest
    Assert-Exit 'Benchmark tests'
    & $java --enable-native-access=ALL-UNNAMED "-Djava.library.path=$($d.Clips)" -classpath "$out;$cp" dumbmachine.ImprovementTest
    Assert-Exit 'Improvement tests'
    & $java --enable-native-access=ALL-UNNAMED "-Djava.library.path=$($d.Clips)" -classpath "$out;$cp" dumbmachine.MultiLearnerTest
    Assert-Exit 'Multi-learner tests'
    & $java --enable-native-access=ALL-UNNAMED -classpath "$out;$cp" dumbmachine.ModelSettingsTest
    Assert-Exit 'Model settings tests'
    & $java --enable-native-access=ALL-UNNAMED -classpath "$out;$cp" dumbmachine.GenerateProseTest
    Assert-Exit 'Generate prose tests'
    & $java --enable-native-access=ALL-UNNAMED -classpath "$out;$cp" dumbmachine.QuickLearningTest
    Assert-Exit 'Quick learning tests'
    & $java --enable-native-access=ALL-UNNAMED -classpath "$out;$cp" dumbmachine.PopulationTest
    Assert-Exit 'Population tests'
    & $java --enable-native-access=ALL-UNNAMED "-Djava.library.path=$($d.Clips)" -classpath "$out;$cp" dumbmachine.PopulationLedgerTest
    Assert-Exit 'Population ledger tests'
    & $java --enable-native-access=ALL-UNNAMED "-Djava.library.path=$($d.Clips)" -classpath "$out;$cp" dumbmachine.PopulationCompareTest
    Assert-Exit 'Population comparison tests'
    & $java --enable-native-access=ALL-UNNAMED -classpath "$out;$cp" dumbmachine.RecombinationTest
    Assert-Exit 'Recombination tests'
    & $java --enable-native-access=ALL-UNNAMED -classpath "$out;$cp" dumbmachine.TelemetryTest
    Assert-Exit 'Telemetry tests'
    & $java --enable-native-access=ALL-UNNAMED "-Djava.library.path=$($d.Clips)" -classpath "$out;$cp" dumbmachine.DiscoveryTest
    Assert-Exit 'Discovery bridge tests'
} finally { Pop-Location }
& "$PSScriptRoot\verify-headless.ps1"
