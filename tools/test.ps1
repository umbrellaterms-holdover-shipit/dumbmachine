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

# ---- Run the independent groups concurrently ----
# Each test opens its own temp/in-memory SQLite and never touches shared on-disk state, so
# there is no correctness reason to serialize the whole suite. Launch up to 4 JVMs at a time,
# capture each group's output to out\test-logs\<class>.log (with the last lines echoed on
# failure), and fail loudly if ANY group exits non-zero. Native flag is harmless for the rest.
$tests = @(
    'dumbmachine.FoundationTest',
    'dumbmachine.PersistenceTest',
    'dumbmachine.SourceCorpusTest',
    'dumbmachine.GenerationTest',
    'dumbmachine.ContractTest',
    'dumbmachine.UnifiedEngineTest',
    'dumbmachine.GateCMechanicsTest',
    'dumbmachine.ClassificationTest',
    'dumbmachine.RuleTaskTest',
    'dumbmachine.SentenceGenerationTest',
    'dumbmachine.OnlineLearningTest',
    # Legacy AAC learning-flow gate tests (Improvement/QuickLearning/TrialRunner/AuthorGame and
    # scope/criterion/online variants) were retired with the author-driven learning path (owner
    # mandate 2026-12-19) and live on as history under src/test-retired, never compiled here.
    'dumbmachine.GateFChatTest',
    'dumbmachine.GateF2ChatTest',
    'dumbmachine.OracleTest',
    'dumbmachine.ActiveLearningTest',
    'dumbmachine.ArchiveTest',
    'dumbmachine.BenchmarkTest',
    'dumbmachine.LearningContextTest',
    'dumbmachine.QuerySubstrateTest',
    'dumbmachine.ActiveSweepTest',
    'dumbmachine.ActiveSweepScaleTest',
    'dumbmachine.CorpusBootstrapTest',
    'dumbmachine.CoordinatorTest',
    'dumbmachine.CoordinatorContinuousTest',
    'dumbmachine.RuleTaskCorrectnessTest',
    'dumbmachine.ColdStartAcceptanceTest',
    'dumbmachine.ModelSettingsTest',
    'dumbmachine.GenerateProseTest',
    'dumbmachine.PopulationCompareTest',
    'dumbmachine.RecombinationTest',
    'dumbmachine.TelemetryTest',
    'dumbmachine.DiscoveryTest',
    'dumbmachine.AttemptGateTest',
    'dumbmachine.StartupReliabilityTest',
    'dumbmachine.RealCorpusScaleAcceptanceTest'
)
$logDir = Join-Path $Root 'out\test-logs'
New-Item -ItemType Directory -Path $logDir -Force | Out-Null
$results = @{}          # class -> { Process, ExitCode }
$queue = New-Object System.Collections.Generic.List[string]
foreach ($t in $tests) { $queue.Add($t) }
$running = [System.Collections.Generic.List[string]]::new()

function LogPath([string]$t) {
    return (Join-Path $logDir (($t -replace '\.', '_') + '.log'))
}
function Start-One([string]$t) {
    # Windows PowerShell's Start-Process -PassThru never exposes ExitCode, so each JVM runs under
    # cmd /c with per-test stdout/stderr files plus a shell-written exit-code sidecar. The &&/||
    # groups evaluate only AFTER the JVM exits, so the sidecar is authoritative. Processes still
    # run in parallel; the poll loop below only checks HasExited and reads the sidecar.
    $log = LogPath $t
    $outFile = $log + '.out'
    $errFile = $log + '.err'
    $codeFile = $log + '.code'
    Remove-Item -LiteralPath $outFile, $errFile, $codeFile -ErrorAction SilentlyContinue
    # Write the exit code sidecar with the redirection BEFORE the echo text: cmd parses
    # 'echo 0>file' as a handle-0 redirection (empty file) and 'echo 1>file' as stdout-into-file
    # ('ECHO is on.'), which either fake-passed every test ([int]$null == 0) or crashed the cast.
    $inner = '"' + $java + '" --enable-native-access=ALL-UNNAMED "-Djava.library.path=' + $d.Clips +
        '" -classpath "' + $out + ';' + $cp + '" ' + $t +
        ' > "' + $outFile + '" 2> "' + $errFile + '"' +
        ' && (((echo 0) > "' + $codeFile + '")) || (((echo 1) > "' + $codeFile + '"))'
    $cmdline = '/c "' + $inner + '"'
    try {
        $p = Start-Process -FilePath 'cmd.exe' -ArgumentList $cmdline -NoNewWindow -PassThru
        $results[$t] = [pscustomobject]@{ Process = $p; Exit = -1; Log = $log; Sw = [System.Diagnostics.Stopwatch]::StartNew() }
        [void]$running.Add($t)
    } catch {
        $results[$t] = [pscustomobject]@{ Process = $null; Exit = 1; Log = $log }
    }
}

$sw = [System.Diagnostics.Stopwatch]::StartNew()
while ($queue.Count -gt 0 -or $running.Count -gt 0) {
    while ($queue.Count -gt 0 -and $running.Count -lt 4) {
        Start-One ($queue[0]); [void]$queue.RemoveAt(0)
    }
    foreach ($t in @($running)) {
        $proc = $results[$t].Process
        if ($proc -and $proc.HasExited) {
            [void]$running.Remove($t)
            $codeFile = $results[$t].Log + '.code'
            $code = if (Test-Path -LiteralPath $codeFile) { [int](Get-Content -LiteralPath $codeFile -Raw) } else { -1 }
            $elapsed = if ($results[$t].Sw) { [int]$results[$t].Sw.Elapsed.TotalSeconds } else { -1 }
            $results[$t] = [pscustomobject]@{ Process = $proc; Exit = $code; Log = $results[$t].Log }
            if ($code -eq 0) {
                Write-Host "PASS: $t (elapsed ${elapsed}s)"
            } else {
                $log = $results[$t].Log
                Write-Host "FAIL ($code): $t (elapsed ${elapsed}s) - last lines:"
                foreach ($lf in @($log + '.out', $log + '.err')) {
                    if (Test-Path -LiteralPath $lf) {
                        Get-Content -LiteralPath $lf -Tail 8 | ForEach-Object { Write-Host "  $_" }
                    }
                }
            }
        }
    }
    if ($running.Count -gt 0) { Start-Sleep -Milliseconds 200 }
}
Write-Host "Suite elapsed: $($sw.Elapsed)"
$failed = @($tests | Where-Object { $results[$_].Exit -ne 0 })
if ($failed.Count -gt 0) { throw "Test failures: $($failed -join ', ')" }

& "$PSScriptRoot\verify-headless.ps1"
