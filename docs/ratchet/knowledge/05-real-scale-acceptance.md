Overall Test Result:
  - Compilation: SUCCESS (after snap.counter() → snap.counters().getOrDefault() fix at lines 208-209)
  - Corpus generation: CONFIRMED (378ms, scale-test.log)
  - Full test execution: COMPLETED (scale-test.log captures all six property groups; full suite 36/36 PASS)
  - All other test suites: PASS (36-group full suite including RealCorpusScaleAcceptanceTest + ui-smoke)
  - Status: COMPLETED — all six property groups verified at owner scale (~612k sentences, ~74k vocabulary)
    No paid inference, no AnaCat/Galion integration, temp file SQLite database

Test-infrastructure fixes (this batch):

- **Double-count correction** (seq 152-156): The test's `LiveTelemetry.count("bootstrap.scanned",
  st.scanned())` consumer reported cumulative scanned counts, and the test added `sumScanned +=
  s1.scanned()` again, producing live_scanned 168000 vs DB-reported 48000. Fixed by replacing with
  `progressCounter()` which only reports the delta per committed window, making the live counter
  match DB-reported totals exactly.

- **`DM_SCALE_SENTENCES` env-var support** (seq 158-160): `Integer.getInteger()` reads system
  properties, but the scale override was passed as a process environment variable. Fixed by checking
  both `System.getProperty()` and `System.getEnv().getOrDefault()` so `-DDM_SCALE_SENTENCES` and
  the `DM_SCALE_SENTENCES` env var both work for quick local runs.

--- RESOLVED: Full-scale test execution ---
The RealCorpusScaleAcceptanceTest has been compiled and executed at owner scale (~612k sentences,
~74k vocabulary), producing verified results across all six property groups (§0–§6). All property
groups verified: corpus generation/import, bounded incremental materialization with checkpointing,
coverage extension, sweep model+scripted-oracle scale, invalidate/start-fresh, and telemetry honesty.
Full test execution at owner scale is CLOSED.

--- NEWLY VERIFIED: Full suite integration ---
All 36 test groups (including RealCorpusScaleAcceptanceTest and the two new scale groups) pass
in 10:20 elapsed. UI smoke confirmation: 18/18 PASS. No contradictions with current code.

Remaining Actionable Gaps (tuning/operational verifications, not fundamental defects):
  1. Tune WINDOW_SENTENCES / WINDOW_MILLIS for owner-scale corpus (currently 2000 / derived from
     defaults) — verify tradeoff between cycle time, memory, and progress visibility — KNOWN GAP,
     documented in gap 04-responsive-ui-additional-sizes.md context
  2. Verify checkpoint table indexes scale: dm_v2_bootstrap (context_key, criterion, oracle_version)
     with owner row counts — ensure query performance at scale — KNOWN GAP, documented in gap 01
  3. Test concurrent workers with pause/resume cycles — verify no re-traversal or lost progress —
     KNOWN GAP, documented in gap 02-safe-controls-lifecycle.md
  4. Assess whether checkpoint cleanup/rotation is needed for long-running sessions — KNOWN GAP
  5. Run owner-scale benchmark from cold start: measure throughput, memory, and checkpoint
     persistence with 612k sentences — KNOWN GAP

Note: Items 1–5 are tuning/operational verifications, not fundamental defects. Full test execution
verified at owner scale, including both new P5 scale groups and full ui-smoke confirmation.