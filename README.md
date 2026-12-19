# Dumbmachine V3

> **Active architecture correction (2026-12-17):** [Standalone production architecture — corrective implementation mandate](docs/STANDALONE_PRODUCTION_CORRECTION.md) is the controlling implementation specification. Standalone DumbMachine must be independently tested and approved before AnaCat integration resumes. Conflicting prior architecture and integration directions below are historical, not active instructions. **Active completion extension (2026-12-18):** [Playable online learning and outstanding defects](docs/STANDALONE_ONLINE_LEARNING_COMPLETION.md) reopens incomplete learning, source and Chat requirements and requires D2/E2/F2/H/G2 before independent owner testing. Earlier fixture instructions are historical demonstrations, not the normal user workflow or acceptance evidence.

A clean JavaFX laboratory for active learning of compositional natural language production rules executed by CLIPS. This replaces the old Python project; see BUILD_PLAN.md for the roadmap and docs/STATUS.md for implemented scope.

## Run locally (Windows x64)
1. Use the same JDK 27 x64 as AnaCat, with JAVA_HOME pointing to it (or java and javac on PATH).
2. Place the downloaded libraries in lib/ as described in lib/README.md.
3. From the repository root run:
   ```powershell
   .\tools\check-deps.ps1
   .\tools\test.ps1
   .\tools\run.ps1
   ```
   No script downloads anything. If your PowerShell execution policy blocks a local script, invoke it using powershell -ExecutionPolicy Bypass -File tools/run.ps1.
4. Alternatively open this folder as an IntelliJ IDEA project, select the existing SDK named 27, just as in AnaCat, and select the shared Dumbmachine or Foundation Smoke configuration.

The app currently offers real dependency checks and an isolated CLIPS smoke test. A SQLite database at data/dumbmachine.db stores the foundation schema marker. The Wave 1 persistence core supports UTF-8 line corpus imports, structural fragments, versioned grammar snapshots and experimental evidence via Java APIs. JavaFX includes corpus import and bounded read-only laboratory inspectors. Author and generation are not implemented yet. The app works without credentials or network access.

Build with tools/build.ps1. Test with tools/test.ps1. Package a runnable folder with tools/package.ps1; Java 27 (Java 17 source level) must still be available on the target, and dependencies must be locally supplied before packaging.

## Conventions
JavaFX only. No Python, Maven or Gradle. CLIPSJNI is the actual inference engine. No secret keys or runtime databases committed. The previous implementation is available only in Git history.

## First generation experiment
Open Generator, click Install demonstration grammar, then Generate locally. It should compose eight three-token sentences from two adjectives, two nouns and two verbs, using actual CLIPS rules. The fixture is hand-authored and is not evidence of learning. The initial production subset is restricted binary composition; arbitrary CLIPS and complete recognition are not enabled. Shared configurations are located in .idea/runConfigurations.

## Oracle experiments
After generating sentences, click Queue outputs for validation. Synthetic demo uses a fixed synthetic label set, not an English-language authority. OpenRouter uses the configured exact model ID and a key entered in Experiments or OPENROUTER_API_KEY. No calls occur until Run / resume. Budget units are microdollars; reservations estimate cost and cannot guarantee a hard provider-side spending cap. Ambiguous calls are retained without automatic replay.

### Active acquisition
Choose IMPACT (default for new experiments) to rescore the pending pool after each batch. Optional adjacent-token rearrangements supply counterexample probes and two simple competing hypotheses. The oracle, not the mutation procedure, supplies labels. RANDOM remains the baseline. The attempt ledger records why a query was selected. Statistical reach and uncertainty are bounded heuristics.

## Import conversation archives
Corpus → Import text / archive ZIPs. Select the raw ChatGPT conversation export ZIP, the indexed conversation archive ZIP, or both. Choose TRAIN for overlapping historical archives. The importer reads conversations.json / conversations-NNN.json arrays and nested canonical_corpus/messages.jsonl only; no manual conversion. Both visible user and assistant text are included; code fences and Markdown table lines are excluded heuristically. Message content and normalized sentences are deduplicated, with source/message IDs retained locally. Archive messages displays per-source role counts. DEV/TEST imports reject exact overlap with other splits and do not populate vocabulary. A failed ZIP rolls back that ZIP, not earlier successful files. No archive data is uploaded by import.

## Theory Author
Choose a parent grammar ID and TRAIN offset, Build preview, review the excerpts, enter the author model ID and explicitly send one request (or paste a valid proposal JSON and save offline). Stage creates a new trial grammar without changing the parent. Prepare comparison runs local generation, saving an oracle experiment for later execution. Refresh comparison shows judgments after running that experiment. Use the trial ID in Generator or as the next author parent only when desired. Current binary CLIPS subset and active sample comparison are limited; no autonomous promotion or provider hard spending guarantee.

## Performance benchmarks
Performance → select grammar ID and settings, set validation oracle model, Prepare benchmark. Local generation freezes a uniform sample of distinct eligible composed outputs and creates a saved experiment; no provider requests during preparation. Run the experiment in Experiments, then Refresh measurements. Compare with a second matched run omitting a production ID to inspect marginal rule contribution. Only matching generation settings and oracle identity are plotted together. TEST surfaces are counted for exact intersection but never queued. Validity estimates require all sample labels to be binary and apply only to the observed bounded pool.

## Autonomous improvement
Improvement → enter author and validation model IDs, starting version, maximum cycles and estimated cost caps, Create session, then Run / resume. This explicitly permits sending bounded training excerpts and candidate sentences to OpenRouter. The session attempts one proposal per cycle, stages it, acquires active evidence, validates fixed random samples, and promotes only under the conservative development policy. Pause finishes current work at a checkpoint. Saved session IDs and linked experiment/benchmark IDs are inspectable. A blocked or stale RUNNING session is not automatically replayed. Budgets are estimates, not provider guarantees. No test-hit feedback is supplied to the author or promotion policy.

## Shared OpenRouter settings (AnaCat port)
Settings provides one locally persisted API key and separate author/oracle model defaults. Before the first local save, read the existing AnaCat settings as a read-only fallback; explicit local key takes precedence over environment, then AnaCat fallback. Clearing and saving a key disables AnaCat fallback but does not override an environment key. Local settings are unencrypted in Documents/Dumbmachine/Settings/model.properties, never in the repository or database. All new run setup screens use editable shared model pickers with the AnaCat default route, router aliases and an on-demand public catalog. Catalog is cached in memory; no startup network traffic or inference. Existing experiment/session model identities remain unchanged. Regression fixtures added; JavaFX/native target verification pending.

## Normal learning workflow
Learn is the default screen. Import a TRAIN corpus, configure OpenRouter once (AnaCat fallback works), choose 1, 3 or 10 cycles, then Start learning and confirm the estimated cost and remote-data disclosure. Defaults reserve $0.06 per cycle ($0.01 author, $0.01 active acquisition, $0.02 per benchmark); actual provider charges can exceed reservations. The first quick session starts from Root, subsequent sessions continue their last retained/promoted version and advance the training offset. Ready/paused sessions resume with saved settings, blocked/stale running sessions are not replayed. Live status, measured trial examples and judgment counts appear in Learn; the view survives navigation. Laboratory tools reveals all original specialist views. No new schema/dependencies. Quick-learning session fixtures added, target UI/runtime verification pending.

## Session telemetry
Like AnaCat, Dumbmachine automatically writes one timestamp/color/animal JSONL per application process in Documents/Dumbmachine/Telemetry, with a background disk writer, runtime samples, full chunked redacted model requests and responses, activity, errors, acquisition decisions, generated outputs and evaluation decisions. No export dialog or detail toggle. Pack session telemetry creates a 7z snapshot of only that process journal using installed 7-Zip or Windows System32/tar.exe with --format=7zip; otherwise the original JSONL is ready to send. The raw journal remains on disk, including after a crash. No database dump or earlier sessions in the bundle. Includes private model-visible text; review before sharing. Known credentials are redacted. Bounded queues and recording caps count dropped events. End blocked session preserves accounting; no automatic paid retry. Tests added; local JavaFX/native verification pending.

### Model completion budgets
Author and oracle request low reasoning effort. New learning sessions allow 8192 combined reasoning/answer tokens for author proposals; oracle calls allow 1024 combined tokens rather than 64. The author is encouraged to test one compact compositional hypothesis at a time. Provider reasoning-effort support varies; the total output cap still applies. Existing session budgets and records remain unchanged. A truncated response is never treated as a valid proposal or judgment.

### Inference settings
Settings exposes separate author/oracle max output tokens and reasoning effort. Defaults are 8192/1024 tokens and low effort; saved local settings apply to new learning sessions and requests. Author token limits and model identities are retained in existing sessions; reasoning effort and oracle token limits are snapshotted when each run/resume begins. Default effort omits the reasoning parameter; provider support varies. Existing settings files load the new defaults automatically. No database migration.

### Experimental author context
The author proposes falsifiable hypotheses; it is not responsible for judging all possible compositions before submission. The prompt describes isolated staging, real CLIPS generation, independent oracle acquisition, benchmark comparison and the stopping condition for a testable proposal. Training context selects up to 32 intact utterances across four bounded corpus neighborhoods, preferring prose over markup without modifying token coordinates or stored data. Only parent memberships and rule-referenced colors are exposed. Recent related trial outcomes (including rejections), benchmark summaries and stratified valid/invalid/uncertain development judgments are included; exact TEST utterances remain excluded. Existing token limits and reasoning settings are unchanged. Sampling is a lexical heuristic, not a learned sentence-quality classifier.

Packing telemetry seals the current JSONL part, creates and extracts a 7z to verify byte-for-byte equivalence, then removes the packed JSONL. Further activity creates a new numbered part under the same session ID. Compression/verification failure retains the raw part for retry; JSONL fallback never deletes it.

### Fragment experiments
New learning sessions use a two-token minimum for composed outputs and a separately versioned fragment-naturalness oracle (`fragment-v2`). Natural phrases and clauses are valid targets; incomplete sentences are not automatically invalid. Legacy sessions retain their original `natural-v1` criterion and three-token minimum. Historical judgments are not silently reused under the new criterion. Benchmark labels are read from the actual experiment candidates. No database migration; fragment validity is not equivalent to full-sentence validity.

Learn accepts a numeric cycle count (1–100, or 0 for unlimited). Unlimited quick-learning sessions have no total spend cap, retain the per-stage reservation/budget controls, and can be paused at a checkpoint. Ambiguous failures and inconclusive trials still stop the session. Schema v9 preserves existing sessions and cycle history while allowing a zero cycle limit.

### Recovery and correction
Settings now has separate request timeouts for the theory author and oracle (600 seconds by default, 10–3600 seconds). Existing local settings retain their model, token, and effort choices. A blocked oracle cycle can authorize retries from Learn, then resume the same experiment. Existing judgments and all prior charges/reservations remain recorded; only explicitly authorized finished ambiguous attempts are released. In-flight requests cannot be released. Existing experiment/session spending caps still apply. Schema v10 adds a retry authorization timestamp. Author proposals now support a `retract` array of numeric parent fragment/color ID pairs; a retraction-only patch is valid and removes only the association in the trial version. Historical proposals without the field remain readable. Promotion criteria are unchanged.
