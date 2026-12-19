# Gate G — owner independent testing (historical handoff)

> **Superseded as the acceptance handoff on 2026-12-18.** See [STANDALONE_ONLINE_LEARNING_COMPLETION.md](STANDALONE_ONLINE_LEARNING_COMPLETION.md). The tests below describe their actual historical revision; the fixture-only workflow, live English-only source evaluator, nonpersistent two-turn Chat and shared learning worker do not meet the corrected standalone milestone. Do not use this document to declare the assignment complete. Replace the runbook at G2 after D2/E2/F2/H are implemented and verified; no owner sign-off has been given.

Controlling specification: [STANDALONE_PRODUCTION_CORRECTION.md](STANDALONE_PRODUCTION_CORRECTION.md) §7, Gate G.
This document is the build/run handoff for the owner's independent test of the one
fragment/color/rule machine: standalone JavaFX app with source-code generation/export and an
integrated Chat tab over the common completion operation. It is **not** an integration claim —
nothing here marks the app "integration-ready"; only the owner's explicit approval after testing
does.

---

## 1. Revision under test

- Gate A–F implementation and the full offline suite were verified on commit **`2b64229`**
  (`Gate F: integrated Chat over the common completion op + telemetry`, on `main`).
- This handoff (Gate G) adds only this document, the `docs/STATUS.md` Gate G entry, and a small
  robustness fix to `tools/check-deps.ps1` (native-stderr handling for PowerShell 7.4+ hosts);
  it changes no application code.
- Working tree was clean at verification time; results below were produced on the exact commit
  under test with the vendored libraries (`lib/javafx`, `lib/clips`, `lib/sqlite`). No automatic
  dependency downloads occur anywhere in the tool chain.

## 2. Prerequisites

| Need | Where it comes from |
|---|---|
| Windows with PowerShell 5.1+ (or 7.x) | any modern Windows |
| JDK 27 x64 with `JAVA_HOME` or `PATH` set | `java -version` must print 27.x |
| Vendored libraries (JavaFX, CLIPSJNI + `CLIPSJNI.dll`, sqlite-jdbc, sqlite natives) | `lib/javafx`, `lib/clips`, `lib/sqlite` already in the repo (`lib/README.md`); do not download anything |

`tools/check-deps.ps1` verifies prerequisites before anything else.

## 3. Build, verify, run — exact commands

All paths relative to the repository root. Run PowerShell from the repo root; the scripts set
their own working directory where it matters.

```powershell
# 1. Dependency check — prints Java/compiler versions and SHA-256 hashes of every vendored
#    jar/dll. "Native compatibility still requires test.ps1." is expected at the end.
powershell -NoProfile -ExecutionPolicy Bypass -File tools\check-deps.ps1

# 2. Full offline headless suite (code compile + SQLite + REAL native CLIPSJNI + all gate tests
#    and retained regression groups). Takes a few minutes. Every step must print PASS.
powershell -NoProfile -ExecutionPolicy Bypass -File tools\test.ps1

# 3. Real-JavaFX UI smokes on a genuine off-screen Windows stage (glass, event loop, layout,
#    CSS skins — not a fake): Gate E generate + derivation-exact .java export, and Gate F chat.
powershell -NoProfile -ExecutionPolicy Bypass -File tools\ui-smoke.ps1

# 4. Headless contract smoke + core-library end-to-end (no JavaFX dependency).
powershell -NoProfile -ExecutionPolicy Bypass -File tools\verify-headless.ps1

# 5. Launch the real application window.
powershell -NoProfile -ExecutionPolicy Bypass -File tools\run.ps1
```

`tools/build.ps1` compiles the main sources alone (used by the scripts above; not needed
separately). `tools/package.ps1` runs the full suite and then produces `dist\Dumbmachine` — a
folder distribution (with `Dumbmachine.cmd`) that still **requires an installed Java 27**; there
is no bundled JRE.

The GUI is started by `tools/run.ps1` as:

```
java --module-path lib\javafx --add-modules javafx.controls \
     --enable-native-access=javafx.graphics,ALL-UNNAMED \
     "-Djava.library.path=lib\javafx;lib\javafx\bin;lib\clips" \
     -cp "out\classes;lib\clips\*;lib\sqlite\*" dumbmachine.app.Launcher
```

## 4. What was verified (exact, as executed on `2b64229`)

Performed on this machine (Windows, JDK `27.0.1.1`, vendored libs, **no paid inference**):

- `tools\test.ps1` — every group PASS, including at the end of the pipeline:
  - `PASS: real Java corpus, scripted discovery, novel generation, derivation-exact export, local JDK compile` (Gate E)
  - `PASS: chat fixture, same-seed slot-color change, multi-turn context, derivation-exact replies, honest unknown diagnostics` (Gate F)
  - plus Foundation, Persistence, Gate B, Gate C, Gate D, Contract, Unified (Gate A), Oracle,
    ActiveLearning, Archive, Author, Benchmark, Improvement, MultiLearner, ModelSettings,
    QuickLearning, Population, PopulationLedger, PopulationCompare, Recombination, Telemetry,
    and the headless contract/core groups. Exit code 0.
- `tools\ui-smoke.ps1` — real JavaFX:
  - `PASS: real JavaFX generate + derivation-exact export (66 bytes)`
  - `PASS: real JavaFX chat — fixture install, same-seed completions, multi-turn boundaries, honest unknown diagnostic`
  - Exit code 0.
- `tools\verify-headless.ps1` — both PASS, exit code 0.
- `tools\check-deps.ps1` — Java 27.0.1.1, javac 27.0.1.1, SHA-256 hashes listed for every
  vendored jar/dll, "Dependency files present.", exit code 0.

The exact console output of that run is kept locally at `out\gate-g-verification.log`
(gitignored; regenerated by running the four commands in §3 on your machine).

### 4.1 Honest status of every check class

| Check | Status | How |
|---|---|---|
| Compilation (JDK 27, release 17) | ✔ verified | real `javac` on this machine |
| SQLite schema/migrations (v21) + data preservation | ✔ verified | full test suite incl. old-database reopen |
| Native CLIPSJNI rule execution | ✔ verified | real native CLIPS in every gate test (worker-quarantined) |
| Real JavaFX rendering/event flow | ✔ verified (partially) | genuine off-screen Stage on this Windows machine; views driven by API, not by a human |
| Human GUI interaction (typed Enter/Shift+Enter, dialogs, folder pickers, real-screen layout, fonts/DPI) | ⛔ **not performed — owner manual checklist (§9)** | smokes cannot simulate a person |
| Live provider requests (real OpenRouter author/oracle/learning) | ⛔ **not performed — no paid inference authorized** | mandate forbade it; requires owner approval (§7) |

## 5. Data and migration

- **Database:** `data\dumbmachine.db` (SQLite) in the repository root when launched via
  `tools/run.ps1`. Schema is v21 with additive migrations only; existing English corpora, sealed
  grammars, learner ownership/hashes, evidence and accounting remain readable and unchanged (the
  Gate A old-database fixture reopens an older database without altering identities). Nothing is
  ever reset destructively.
- **Backup before experimenting:** close the app, then copy `data\dumbmachine.db` together with
  any `data\dumbmachine.db-wal` / `-shm` files (SQLite WAL). Restore by replacing them with the
  app closed.
- **Local model settings** (API key, model defaults) live unencrypted in
  `%USERPROFILE%\Documents\Dumbmachine\Settings\model.properties`. **Never share or commit this
  file.** Clearing the key in Settings disables the read-only AnaCat fallback.
- **Telemetry:** see §8. Not part of the database.
- **Stale improvement sessions:** an interrupted learning run may leave a session in `RUNNING`;
  it is not replayed automatically and is surfaced for review/pause. This is historical behavior.

## 6. Sample interaction — Chat and source generation in one app

Launch with `tools/run.ps1`. In the left sidebar the basic list contains
**Learn, Corpus, Chat, Performance, Settings**; the **laboratory** list adds
Overview, Vocabulary / Colors, Fragments, Productions / Versions, Generator, Active Learning,
Experiments, Theory Author, Improvement. Both Chat and Generator are reachable in the same app
session.

### Chat (fixture — no cost, no provider)

1. Open **Chat**.
2. Click **Install chat fixture grammar**. The version field fills with the newly sealed version.
   This is a clearly labeled **hand-authored fixture**, not learned behavior: exact literals
   `hi` (question-class) and `bye` (statement-class) color memberships, canonical
   `lit`/`slot` productions, and a two-turn session rule.
3. Type `hi` and press **Enter** → the assistant turn is completed by the real common completion
   operation:
   ```
   USER: hi
   ASSISTANT: understood "hi"
   ```
   The status line shows `SUPPORTED — reply derived by production chat_q_turn (…)`,
   reconstruction status, firings and elapsed ms.
4. Type `bye` and press **Enter** → the reply is placed after the first turn's boundary
   (context and boundaries retained):
   ```
   USER: hi
   ASSISTANT: understood "hi"
   USER: bye
   ASSISTANT: understood "bye"
   ```
5. Type `qzx` and press **Enter** → an honest diagnostic: `NONE — no supported reply for this
   input (…)`, never a fabricated answer.
6. **Shift+Enter** inserts a newline in the composer; Enter sends. The UI does not freeze across
   sends (completions run on the background worker).
7. **Clear conversation** resets the transcript.
8. Open the telemetry folder (sidebar → **Telemetry folder**) and confirm the session JSONL
   contains `completion.start` / `completion.result` events with version, prefix, status,
   completions, firings and elapsed.

### Source generation/export (laboratory → Generator)

1. Open **Generator** (laboratory list).
2. Click **Install demonstration grammar**, then **Generate locally** — bounded CLIPS generation
   over the selected version, listing exact outputs.
3. Select an output; the export row derives a file name (e.g. from a class name). Choose an
   export folder (Browse opens a real `DirectoryChooser`), then **Export** — bytes are written
   exactly from the persisted derivation (a mismatch refuses the export). The app never executes
   generated code; if you compile an exported `.java`, do so yourself with the local JDK and be
   aware generated files are not sandboxed on your host.

## 7. Offline fixtures vs real (paid) learning

**Offline / no-cost paths (verification only, never presented as autonomous discovery):**

- The entire fixture suite in `tools\test.ps1`, notably Gate E (two real `.java` files, scripted
  author, novel combination `Alpha` with literal `9`, derivation-exact export, compile-only with
  the local JDK) and Gate F (chat fixture above).
- Chat fixture and Generator demo grammar from the UI (§6).
- **Theory Author** (laboratory) accepts offline pasted proposals and can stage them into a new
  trial version without any provider call; **Experiments** (laboratory) queues and judges
  candidates with the built-in **Synthetic demo (free)** oracle. The Improvement screen creates
  live sessions only; deterministic scripted improvement sessions (author `offline/scripted`,
  `fake/…` validation models) are exercised by the test suite rather than the UI.

**Real learning (paid — owner approval required):**

1. **Model settings** (or the Learn screen's **Model settings** button): configure an
   OpenRouter key once (a read-only AnaCat settings fallback exists until the first local save).
2. Import a TRAIN corpus first (**Corpus** tab, or **Import corpus** from Learn).
3. **Learn** — population control screen: learner count (1–64), cycles per learner, shared
   population spend cap, concurrency limits, then **Start learning** with the explicit
   remote-data and cost confirmation (reservations are estimates; provider charges can exceed
   them). Per-learner pause/resume/retry and head comparison are on the same screen.
4. The **Improvement** screen runs one explicit saved session with stored models/budgets after a
   second confirmation.

No paid inference was performed during implementation; live-provider behavior is **untested**.

## 8. Telemetry

- Every application process writes one JSONL (`Timestamp Color Animal.jsonl`) to
  `%USERPROFILE%\Documents\Dumbmachine\Telemetry` (background disk writer, redaction of known
  credentials, bounded queues, session.start with Java/JavaFX/OS/processors/heap). This is the
  **existing** SessionTelemetry infrastructure used by Chat and generation — no new logger.
- **Pack session telemetry** (sidebar) compresses only the current process journal with 7-Zip
  (or Windows' inbox `tar.exe`), verifies the archive against the source **byte-for-byte** before
  deleting the packed JSONL part, and opens the folder. If no compressor is found it reports that
  the raw JSONL is ready to send instead.
- **Review before sharing:** the journal can contain private model-visible text exchanged with an
  LLM. Do not share `model.properties`.

## 9. Short manual owner checklist

Run §3 steps 1–4 first; then the real app. Tick each item; report anything that fails (with the
status text and, if possible, the telemetry pack).

1. ☐ `tools\check-deps.ps1` completes; Java 27 and vendor hashes shown.
2. ☐ `tools\test.ps1` finishes with every step PASS (no FAIL/mixed line), exit 0.
3. ☐ `tools\ui-smoke.ps1` prints both real-JavaFX PASS lines, exit 0.
4. ☐ `tools\verify-headless.ps1` prints both PASS lines, exit 0.
5. ☐ `tools\run.ps1` opens the window; Learn is the default tab; **Chat** appears in the basic
   list and Generator in the laboratory list.
6. ☐ **Chat:** install the fixture; `hi` + Enter replies `understood "hi"`; `bye` + Enter appends
   the second turn; `qzx` + Enter reports an honest NONE diagnostic; Shift+Enter inserts a newline
   in the composer; the app stays responsive after every send.
7. ☐ **Chat telemetry:** status shows production/firings/elapsed; a `*completion.result*` event
   exists in the telemetry folder for the session.
8. ☐ **Generator + export:** install demonstration grammar, generate locally, export an output to
   a folder of your choice as exact bytes; verify the exported file content by eye; optionally
   compile your own copy with the local JDK.
9. ☐ **Corpus:** import a source folder (recursive, with preview/secret-skip diagnostics) and a
   `USER:`/`ASSISTANT:` transcript; inspect File snapshots and Transcripts pages.
10. ☐ **Same app:** Chat and source generation/export both work inside one app session, one after
    the other.
11. ☐ **Telemetry pack:** **Pack session telemetry** produces a `.7z` (or reports the JSONL
    fallback), verified before deletion.
12. ☐ *(Only with explicit approval — paid)* **Learn:** configure a key, set budget/learners,
    accept the remote-data/cost confirmation, start learning; pause/resume respond.
13. ☐ Record results and share the telemetry pack; then give (or withhold) explicit approval.

## 10. Known limitations (honest)

- **Human GUI interaction unverified**: the smokes run the real toolkit on an off-screen stage
  and drive views by API. Typed keystrokes, dialogs (folder/picker), real-screen layout, fonts
  and DPI are only covered by §9.
- **Live providers unverified**: no paid inference was performed; OpenRouter author/oracle
  flows are compile- and fixture-tested only.
- **Chat scope**: replies exist only for the two fixture input classes (`hi`/`bye`); anything
  else is a truthful NONE. There is no conversational quality, factuality or relevance claim —
  per spec, that is out of scope for the first Chat milestone.
- **Fixtures ≠ learning**: the demo grammar and chat fixture are hand-authored. They demonstrate
  the machine; they are not evidence of autonomous discovery.
- **Generated code is not sandboxed**: the app never runs generated output; compiling/running it
  yourself happens on your host.
- **No bundled JRE**: requires installed Java 27 (`dist\Dumbmachine\Dumbmachine.cmd` needs it).
- **Bounded search**: budgets/depth caps are real; `INSUFFICIENTLY_BOUNDED` and `NONE` are honest
  statuses, not claims about total language productivity.
- **Schema/migrations**: v21 additive migrations; a crashed learning process can leave a
  `RUNNING` session that is surfaced for review, never auto-replayed.
- **AnaCat**: frozen; the shared integration contract is unchanged and suspended. This standalone
  app's verification is a prerequisite, not a signal that integration is proceeding.

## 11. After owner testing

Per the controlling spec, the implementation agent waits for an explicit owner decision. Only
after the owner independently tests and approves is further work (fixes from the checklist,
AnaCat unfreezing, or subsequent milestones) authorized. Tests passing never by themselves mark
this release integration-ready.
