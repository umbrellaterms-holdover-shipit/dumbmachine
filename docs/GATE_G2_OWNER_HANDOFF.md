# Gate G2 — historical attempted owner handoff

> **Not accepted; superseded as an active handoff at baseline `0418b7b`.** The code/test review found that E2 is open, live NONE observations are excluded, and Gate H verifies a source-rule promotion without producing a newly supported Chat reply. See [the controlling specification §7](STANDALONE_ONLINE_LEARNING_COMPLETION.md#7-reopened-acceptance-after-the-attempted-g2-delivery-baseline-0418b7b). Retain the reported prior test results below as historical evidence only. The implementation agent must finish the corrective work and revised acceptance tests before supplying a new owner handoff.

> **Supersedes the old Gate G checklist** (`GATE_G_OWNER_TESTING.md`, commit `097d286`), which
> described a fixture-only workflow and the earlier two-turn chat. Per
> [STANDALONE_ONLINE_LEARNING_COMPLETION.md](STANDALONE_ONLINE_LEARNING_COMPLETION.md) §5-G2 this is the
> corrected handoff written only after **D2, E2, F2 and H** are implemented and all possible offline
> verification is done. It gives exact commands, a **no fixture install** runbook, and a clearly separate,
> owner-authorized, budgeted live-provider experiment with explicit success/failure criteria.
>
> This document is **not** an integration claim and **not** owner approval. Only the owner's own
> independent testing and explicit approval after this runbook can close the assignment or unfreeze AnaCat.

Controlling specifications:
- [STANDALONE_ONLINE_LEARNING_COMPLETION.md](STANDALONE_ONLINE_LEARNING_COMPLETION.md) — controlling corrective extension (gates D2/E2/F2/H/G2).
- [STANDALONE_PRODUCTION_CORRECTION.md](STANDALONE_PRODUCTION_CORRECTION.md) — the owner-approved architecture mandate.
- [STATUS.md](STATUS.md) — implementation evidence per gate.

---

## 1. Revision under test

- All gates D2, E2, F2, H are implemented on `main` and verified offline here. The latest checkpoint is
  **Gate H (online learning loop)**; the final handoff commit is the one carrying this document.
- Full offline suite (`tools\test.ps1`), real-JavaFX smokes (`tools\ui-smoke.ps1`), headless contract smoke
  (`tools\verify-headless.ps1`) and dependency check (`tools\check-deps.ps1`) were run green on this commit
  (real local JDK 27 + native CLIPSJNI + real Windows JavaFX 27, **no paid inference**).
- Working tree was clean at verification time. No automatic dependency downloads anywhere in the tool chain;
  libraries are vendored under `lib/`.

## 2. Prerequisites

| Need | Where it comes from |
|---|---|
| Windows with PowerShell 5.1+ (or 7.x) | any modern Windows |
| JDK 27 x64 with `JAVA_HOME` or `PATH` set | `java -version` must print 27.x |
| Vendored libraries (JavaFX, CLIPSJNI + `CLIPSJNI.dll`, sqlite-jdbc, sqlite natives) | `lib/javafx`, `lib/clips`, `lib/sqlite` already in the repo; do not download anything |

`tools/check-deps.ps1` verifies prerequisites before anything else.

## 3. Build, verify, run — exact commands

Run PowerShell from the repository root. All paths are relative to it.

```powershell
# 1. Dependency check — Java/compiler versions and SHA-256 of every vendored jar/dll.
powershell -NoProfile -ExecutionPolicy Bypass -File tools\check-deps.ps1

# 2. Full offline headless suite (compile + SQLite + REAL native CLIPSJNI + all gate tests and
#    retained regression groups). Every step must print PASS; final exit code 0.
powershell -NoProfile -ExecutionPolicy Bypass -File tools\test.ps1

# 3. Real-JavaFX UI smokes on a genuine off-screen Windows stage (Gate E generate/export + Gate F2 chat).
powershell -NoProfile -ExecutionPolicy Bypass -File tools\ui-smoke.ps1

# 4. Headless contract smoke + core-library end-to-end (no JavaFX dependency).
powershell -NoProfile -ExecutionPolicy Bypass -File tools\verify-headless.ps1

# 5. Launch the real application window.
powershell -NoProfile -ExecutionPolicy Bypass -File tools\run.ps1
```

`tools/package.ps1` runs the full suite then produces `dist\Dumbmachine` (a folder distribution with
`Dumbmachine.cmd`) that still **requires an installed Java 27**; there is no bundled JRE.

## 4. No-fixture-install owner runbook

Everything below uses the **ordinary** Corpus / Learn / Chat / Generator workflows — no fixture grammar
install, no special hand-authored grammar, no separate chatbot app.

### 4.1 Import ordinary material and enable learning

1. Launch with `tools\run.ps1`.
2. **Corpus** tab:
   - **Import a source folder** (recursive) — e.g. a small existing Java project. Watch the preview and
     secret-skip diagnostics; inspect the **File snapshots** page (exact stored bytes, spans, encoding).
   - **Import a conversation archive or a `USER:`/`ASSISTANT:` transcript** — ordinary material you
     already have. Inspect the **Transcripts** page (contribution order and role delimiters preserved).
   - Optional: import a plain English corpus the legacy English workflow can use.
3. **Settings** (or the Learn screen's **Model settings** button): configure an OpenRouter key and pick the
   author/oracle models you authorize. **This is where you explicitly consent to remote-data + cost.**
4. **Learn** tab:
   - Set **Learner** count (1–64), **Cycles/learner**, **Shared budget ($)**, and the Author/Oracle/Gen
     concurrency limits.
   - Choose **Scope** (`ALL` / `SOURCE` / `CONVERSATION`). Source-only and conversation-only scopes are
     usable even with **no** English TRAIN sentences. Selecting SOURCE/CONVERSATION auto-picks the matching
     **Criterion** so source fragments are never silently judged with the natural-English prompt.
   - Tick **Online learning** to opt in to the Gate H loop: each cycle materializes eligible live Chat
     contributions for this learner as scoped TRAIN evidence, so a promotion can offer an improved grammar
     version that subsequent Chat turns follow. (Provider calls, if any, still need your separate
     budget/cost authorization.)
   - **Start learning**. The learner list shows live state (running/paused/exhausted/failed), head version,
     cycles, stage, trial validity and spend. Pause/resume are per-learner on the same screen.

### 4.2 Converse while learning runs

1. Open **Chat** (basic list; runs on its own worker independent of the Learn population run, so chat stays
   responsive even while learning occupies the shared worker).
2. Choose **Follow learner's latest** (the learner you enabled online learning on) or pin a sealed version.
3. Type a message and press **Enter**. The reply is produced by the real local completion operation
   (**no provider call on the reply path**). **Shift+Enter** inserts a newline; **Stop** cancels an in-flight
   request. Every contribution is persisted even if a reply is unavailable/fails/cancels; `NONE` is an honest
   diagnostic, never a fabricated answer.

### 4.3 Inspect a discovery

1. When a cycle finishes, the **Learn** table shows the learner's advanced **Head** version.
2. Open **Improvement** (laboratory): the saved session shows state, outcome, criterion, head version,
   metrics and the prior hypothesis. A `PROMOTED` cycle means an improved version was sealed.
3. Return to **Chat** (still following the learner's latest) and send a related message: the reply now uses
   the improved version acquired during the open session. This is the Gate H loop closing.

### 4.4 Stop / restart

1. **Learn → Pause all** (or per-learner pause). State persists as `PAUSED`.
2. Close the app, then relaunch with `tools\run.ps1`. Open **Learn → Start learning** to resume: the prior
   session's state and budget/learner isolation are preserved; it is not auto-replayed into a fresh session.

### 4.5 Source workflow (Gate E)

1. **Generator** (laboratory): pick a learned sealed version, set seed/bounds, **Generate locally** — bounded
   CLIPS generation over the real grammar, listing exact outputs.
2. Select an output and **Export** to a folder you choose. The bytes are written **exactly** from the
   persisted derivation (a mismatch refuses the export). The app never executes generated code; if you
   compile an exported `.java`, do so yourself with the local JDK and be aware generated files are not
   sandboxed on your host.
3. **Theory Author / Experiments** (laboratory) can stage offline proposals and queue candidates with the
   built-in **Synthetic demo (free)** oracle — no provider call.

### 4.6 Pack telemetry

1. Sidebar → **Pack session telemetry**: compresses the current process journal (JSONL) with 7-Zip (or
   Windows' inbox `tar.exe`), verifies the archive against the source byte-for-byte before deleting the packed
   JSONL part, and opens the folder. If no compressor is found it reports the raw JSONL is ready to send.
2. **Review before sharing:** the journal can contain private model-visible text. Never share
   `model.properties`.

## 5. Offline verification already done (this commit, no paid inference)

- `tools\test.ps1` — all groups PASS (exit 0), including the gates: D2 scope/criterion, E source, F chat,
  F2 persistent chat, and **H online learning loop** (`GateHOnlineLearningTest`: live contribution
  materialized as scoped TRAIN evidence, online SOURCE session owned by a learner promotes, learner head
  advances, follow-latest reads the improved version), plus all retained regression groups and the headless
  contract/core groups.
- `tools\ui-smoke.ps1` — real JavaFX: `PASS: real JavaFX generate + derivation-exact export` and
  `PASS: real JavaFX chat — no fixture in the normal workflow … durable conversation` (exit 0).
- `tools\verify-headless.ps1` — both PASS (exit 0). `tools\check-deps.ps1` — Java 27, vendor hashes, exit 0.

### Honest status of every check class

| Check | Status | How |
|---|---|---|
| Compilation (JDK 27, release 17) | ✔ verified | real `javac` on this machine |
| SQLite schema/migrations (v25) + data preservation | ✔ verified | full suite incl. old-database reopen |
| Native CLIPSJNI rule execution | ✔ verified | real native CLIPS in every gate test (worker-quarantined) |
| Offline deterministic learning (scope/criterion/promotion/online loop) | ✔ verified | scripted injected authors/evaluators over real corpus + real CLIPS |
| Real JavaFX rendering/event flow | ✔ verified (partially) | genuine off-screen Stage; views driven by API, not a human |
| Human GUI interaction (typed keys, dialogs, real-screen layout, fonts/DPI) | ⛔ **not performed — §7 owner manual checklist** | smokes cannot simulate a person |
| Live provider requests (real OpenRouter author/oracle/learning) | ⛔ **not performed — no paid inference authorized** | requires explicit owner approval (§6) |

## 6. Owner-authorized, budgeted live-provider experiment (separate from §4/§5)

This is **explicitly separate** from the offline verification above. It costs paid inference and requires your
explicit authorization. Do **not** skip the budget and do **not** treat §4/§5 as evidence of autonomous
discovery.

**Setup (do this only after you have run §4 and reviewed §4.6):**

1. Confirm your OpenRouter key and the models you authorize in **Settings**; set a hard **budget** on the
   Learn screen lower than what you are willing to spend, and accept the remote-data/cost confirmation.
2. Import ordinary material (§4.1), pick a scope/criterion, enable **Online learning**, and start with a
   **small** cycle limit (e.g. 2–3 cycles per learner) and a modest shared budget.
3. While it runs, use **Chat** (follow the learner's latest) to send a few natural messages related to the
   imported material.

**Success criteria (all must hold):**

- The session raises real author/oracle queries to the configured provider (visible spend), honors your
  budget, and reports a valid promoted version (a real `PROMOTED` cycle on a live session) **OR** an honest
  rejected/blocked outcome with the reason — not a silent stall.
- The promoted version is **versioned evidence** (sealed `grammar_versions` row + recorded experiment +
  queries/observations with the selected criterion) and the learner's **head advances**.
- After promotion, a Chat turn that follows the learner's latest uses the **improved version** — i.e. a
  **changed local ability during the session** (a recognized/newly-composed span that was absent at session
  start), verified by the reply's status showing the promoted production.
- Pause/resume and restart (close/relaunch) behave as in §4.4.

**Failure criteria (any one = failure):**

- No promotion and no honest blocked/uncertain diagnosis (e.g. silent no-op, infinite loop, spend runaway).
- Budget not honored (spend exceeded the set cap / reservations not respected).
- No versioned evidence recorded for the promotion (no experiment/queries/observations under the chosen
  criterion).
- "Promotion" claimed on only scripted authors or a fixture while no real provider query was sent.
- Reply path contacted a remote model (local replies must never call a provider).

## 7. Short manual owner checklist

Run §3 steps 1–4 first, then the real app. Tick each; report anything that fails (with the status text and,
if possible, the telemetry pack).

1. ☐ `tools\check-deps.ps1` completes; Java 27 and vendor hashes shown.
2. ☐ `tools\test.ps1` finishes with every step PASS, exit 0.
3. ☐ `tools\ui-smoke.ps1` prints both real-JavaFX PASS lines, exit 0.
4. ☐ `tools\verify-headless.ps1` prints both PASS lines, exit 0.
5. ☐ `tools\run.ps1` opens the window; **Corpus, Learn, Chat** are in the basic list and **Generator /
   Improvement / Theory Author / Experiments** in the laboratory list.
6. ☐ **Corpus:** import a source folder and a transcript; inspect File snapshots and Transcripts.
7. ☐ **Learn:** set learner/budget/concurrency, choose a scope + criterion, tick **Online learning**, Start;
   per-learner pause/resume respond; head advances on a completed cycle.
8. ☐ **Chat (no fixture):** follow the learner's latest; send a message → real local completion; Enter sends,
   Shift+Enter newline, Stop cancels; app stays responsive; `NONE` is honest for unsupported input.
9. ☐ **Inspect a discovery:** Improvement shows a `PROMOTED` cycle + advanced head; a subsequent Chat turn
   follows the improved version.
10. ☐ **Stop/restart:** pause, close, relaunch, resume — state/budget preserved, not auto-replayed.
11. ☐ **Generator + export:** pick a learned version, generate locally, export exact bytes; optionally compile
    your own copy with the local JDK.
12. ☐ **Telemetry pack:** produces a `.7z` (or reports the JSONL fallback), verified before deletion.
13. ☐ **Same app:** Corpus + Learn + Chat + Generator all work in one app session, one after the other.
14. ☐ *(Only with explicit approval — paid)* **§6 experiment:** budget honored, real provider queries, versioned
    promotion, changed local ability in Chat, honest failure otherwise.
15. ☐ Record results and share the telemetry pack; then give (or withhold) explicit approval.

## 8. Known limitations (honest)

- **Human GUI interaction unverified**: smokes run the real toolkit off-screen and drive views by API; typed
  keys, dialogs, real-screen layout, fonts and DPI are covered only by §7.
- **Live providers unverified**: no paid inference was spent; OpenRouter author/oracle flows are compile- and
  fixture/scripted-tested only. §6 is the only live-provider test.
- **Online-learning live acquisition unverified**: `GateHOnlineLearningTest` drives the loop with an injected
  author/evaluator offline; live provider acquisition of a judgment over a materialized live contribution is a
  §6 item.
- **Chat scope**: replies exist for what the learned grammar supports; anything else is a truthful `NONE`.
  No conversational-quality, factuality or relevance claim is made — out of scope per spec.
- **Fixtures ≠ learning**: demo/fixture grammars are hand-authored demonstration only, not evidence of
  autonomous discovery.
- **Generated code is not sandboxed**: the app never runs generated output; compiling/running it happens on
  your host.
- **No bundled JRE**: requires installed Java 27 (`dist\Dumbmachine\Dumbmachine.cmd` needs it).
- **Bounded search**: budgets/depth caps are real; `INSUFFICIENTLY_BOUNDED` and `NONE` are honest statuses.
- **Schema/migrations**: v25 additive migrations; a crashed learning process can leave a `RUNNING`/`BLOCKED`
  session that is surfaced for review, never auto-replayed.
- **AnaCat**: frozen. The shared integration contract is unchanged and suspended; this standalone app's
  verification is a prerequisite, not a signal that integration is proceeding.

## 9. After owner testing

Per the controlling spec, the implementation agent waits for an explicit owner decision. Only after the owner
independently tests and approves is further work (fixes from the checklist, AnaCat unfreezing, subsequent
milestones) authorized. Tests passing never by themselves mark this release integration-ready.