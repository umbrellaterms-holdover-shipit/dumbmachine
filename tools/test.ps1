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
# The source list goes in a javac @argfile so the command line stays under the Windows limit.
$classpath = "$Root\out\classes;$([string]$d.Classpath)"
$argfile = Join-Path $Root 'out\test-sources.rsp'
New-Item -ItemType Directory -Path (Split-Path $argfile) -Force | Out-Null
Set-Content -Path $argfile -Value ($sources -join "`n") -Encoding ASCII
& cmd /c "`"$javac`" --release 17 -encoding UTF-8 -Xlint:none -classpath `"$classpath`" -d `"$out`" @`"$argfile`" 2>&1"
Assert-Exit 'Test compilation'
Remove-Item -LiteralPath $argfile -ErrorAction SilentlyContinue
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
    & $java --enable-native-access=ALL-UNNAMED "-Djava.library.path=$($d.Clips)" -classpath "$out;$cp" dumbmachine.ClassificationTest
    Assert-Exit 'Classification (Phase 3) tests'
    & $java --enable-native-access=ALL-UNNAMED "-Djava.library.path=$($d.Clips)" -classpath "$out;$cp" dumbmachine.RuleTaskTest
    Assert-Exit 'Rule task (Phase 5) tests'
    & $java --enable-native-access=ALL-UNNAMED "-Djava.library.path=$($d.Clips)" -classpath "$out;$cp" dumbmachine.SentenceGenerationTest
    Assert-Exit 'Sentence generation (Phase 6) tests'
    & $java --enable-native-access=ALL-UNNAMED "-Djava.library.path=$($d.Clips)" -classpath "$out;$cp" dumbmachine.OnlineLearningTest
    Assert-Exit 'Online learning (Phase 7) tests'
    # Legacy AAC learning-flow gate tests (Improvement/QuickLearning/TrialRunner/AuthorGame and
    # scope/criterion/online variants) were retired with the author-driven learning path (owner
    # mandate 2026-12-19) and live on as history under src/test-retired, never compiled here.
    & $java --enable-native-access=ALL-UNNAMED "-Djava.library.path=$($d.Clips)" -classpath "$out;$cp" dumbmachine.GateFChatTest
    Assert-Exit 'Gate F chat tests'
    & $java --enable-native-access=ALL-UNNAMED "-Djava.library.path=$($d.Clips)" -classpath "$out;$cp" dumbmachine.GateF2ChatTest
    Assert-Exit 'Gate F2 persistent chat tests'
    & $java --enable-native-access=ALL-UNNAMED -classpath "$out;$cp" dumbmachine.OracleTest
    Assert-Exit 'Oracle tests'
    & $java --enable-native-access=ALL-UNNAMED -classpath "$out;$cp" dumbmachine.ActiveLearningTest
    Assert-Exit 'Active learning tests'
    & $java --enable-native-access=ALL-UNNAMED -classpath "$out;$cp" dumbmachine.ArchiveTest
    Assert-Exit 'Archive tests'
    & $java --enable-native-access=ALL-UNNAMED -classpath "$out;$cp" dumbmachine.BenchmarkTest
    Assert-Exit 'Benchmark tests'
    & $java --enable-native-access=ALL-UNNAMED -classpath "$out;$cp" dumbmachine.LearningContextTest
    Assert-Exit 'Learning context (Phase 1) tests'
    & $java --enable-native-access=ALL-UNNAMED -classpath "$out;$cp" dumbmachine.QuerySubstrateTest
    Assert-Exit 'Query substrate (Phase 2) tests'
    & $java --enable-native-access=ALL-UNNAMED -classpath "$out;$cp" dumbmachine.ActiveSweepTest
    Assert-Exit 'Active sweep (Phase 4) tests'
    & $java --enable-native-access=ALL-UNNAMED -classpath "$out;$cp" dumbmachine.ModelSettingsTest
    Assert-Exit 'Model settings tests'
    & $java --enable-native-access=ALL-UNNAMED -classpath "$out;$cp" dumbmachine.GenerateProseTest
    Assert-Exit 'Generate prose tests'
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
