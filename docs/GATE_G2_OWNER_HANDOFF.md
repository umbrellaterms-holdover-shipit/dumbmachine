# Gate G2 — corrected owner handoff (§7)

> **Revision for §7 acceptance.** The earlier handoff at `0418b7b` was rejected: E2 had no
> GeneratorView/SourceExport changes, live `NONE` observations were excluded from online-learning evidence,
> and the Gate H test promoted an unrelated Java rule without producing a newly supported Chat reply. Those
> confirmed defects are now implemented and the acceptance is proven with decisive tests (see
> [the controlling specification §7](STANDALONE_ONLINE_LEARNING_COMPLETION.md#7-reopened-acceptance-after-the-attempted-g2-delivery-baseline-0418b7b)
> and the [STATUS §7.3 matrix](STATUS.md)). This is the **corrected** owner handoff written only after
> D2, E2, F2 and H implementation and all possible offline verification. It is **not** owner approval and
> **not** an integration claim; only your independent testing and explicit approval can close the assignment
> or unfreeze AnaCat.

Controlling specifications:
- [STANDALONE_ONLINE_LEARNING_COMPLETION.md](STANDALONE_ONLINE_LEARNING_COMPLETION.md) — controlling corrective extension, gates D2/E2/F2/H/G2.
- [STANDALONE_PRODUCTION_CORRECTION.md](STANDALONE_PRODUCTION_CORRECTION.md) — the owner-approved architecture mandate.
- [STATUS.md](STATUS.md) — the §7.3 requirement → file/symbol → assertion → result matrix.

---

## 1. Revision under test

- All gates D2, E2, F2, H implemented on `main`. Final handoff commit: the one carrying this document.
- Full offline suite (`tools\test.ps1`), real-JavaFX smokes (`tools\ui-smoke.ps1`), headless contract smoke
  (`tools\verify-headless.ps1`) and dependency check (`tools\check-deps.ps1`) run green on this commit
  (real local JDK 27 + native CLIPSJNI + real Windows JavaFX 27, **no paid inference**).
- Working tree clean at verification time. No automatic dependency downloads; libraries vendored under `lib/`.

## 2. What changed for §7 acceptance (defects fixed, not just re-tested)

| §7 item | Confirmed defect | Fix landed |
|---|---|---|
| 7.1.1 | `liveContributions` filtered `status!='NONE'` so unsupported inputs were excluded from evidence | filter removed; every contribution (NONE/OK/PENDING/CANCELLED) is an observation |
| 7.1.2 | live material flattened through the English tokenizer, losing exact spans/provenance | `materializeLiveAsMessages`: exact `archive_messages` rows (raw text) under a learner-scoped `LIVE` corpus source with provenance occurrences, idempotent by chat-message id; proposals reference a real immutable `{"message": id}` span |
| 7.1.3 | `completeOnce` accepted an arbitrary tail; raw `USER:`/`ASSISTANT:` concatenation | `ChatView.completeOnce` validates the completion reproduces the exact prefix and is exactly ONE assistant contribution ending at its closed boundary (fabricated turns rejected before display) |
| 7.1.4 | learner/follow/pin not persisted on select; no request-id idempotency; cancel only via failure; no feedback capture | learner/follow/pin round-trip on conversation select; `appendUser` idempotent by request id; real FX `setOnCancelled` + stale-result epoch guard; durable `chat_feedback` (schema v26) with Good/Bad/Correction UI |
| E2 | no SourceExport/GeneratorView changes; silent overwrite; no prefix control | `SourceExport.write(..., overwrite)` refuses silent overwrite + lossless-UTF-8 validation; GeneratorView required-prefix filter + overwrite confirm; real FX export + prefix workflow |
| H / §7.2 | H test promoted an unrelated Java rule, never a Chat reply | `GateHOnlineLearningTest` proves an untrained learner acquires NEW conversational abilities (two classes, distinct response slots under one seed) from unsupported live inputs through real learning→experimentation→promotion→Chat-completion |

## 3. Prerequisites

| Need | Where it comes from |
|---|---|
| Windows with PowerShell 5.1+ (or 7.x) | any modern Windows |
| JDK 27 x64 with `JAVA_HOME` or `PATH` set | `java -version` must print 27.x |
| Vendored libraries (JavaFX, CLIPSJNI + `CLIPSJNI.dll`, sqlite-jdbc, sqlite natives) | `lib/javafx`, `lib/clips`, `lib/sqlite` already in the repo; do not download |

`tools/check-deps.ps1` verifies prerequisites before anything else.

## 4. Build, verify, run — exact commands

Run PowerShell from the repository root. All paths relative to it.

```powershell
# 1. Dependency check — Java/compiler versions and SHA-256 of every vendored jar/dll.
powershell -NoProfile -ExecutionPolicy Bypass -File tools\check-deps.ps1

# 2. Full offline headless suite (compile + SQLite + REAL native CLIPSJNI + all gate tests incl.
#    GateHOnlineLearningTest §7.2 and GateESourceTest E2 overwrite/encoding). Every step PASS, exit 0.
powershell -NoProfile -ExecutionPolicy Bypass -File tools\test.ps1

# 3. Real-JavaFX smokes on a genuine off-screen Windows stage (Gate E generate/export + prefix filter,
#    Gate F2 chat + user-authorized feedback + cancellation).
powershell -NoProfile -ExecutionPolicy Bypass -File tools\ui-smoke.ps1

# 4. Headless contract smoke + core-library end-to-end (no JavaFX dependency).
powershell -NoProfile -ExecutionPolicy Bypass -File tools\verify-headless.ps1

# 5. Launch the real application window.
powershell -NoProfile -ExecutionPolicy Bypass -File tools\run.ps1
```

`tools/package.ps1` runs the full suite then produces `dist\Dumbmachine` (a folder distribution with
`Dumbmachine.cmd`) that still **requires an installed Java 27**; no bundled JRE.

## 5. No-fixture-install owner runbook

Everything below uses the **ordinary** Corpus / Learn / Chat / Generator workflows — no fixture grammar
install, no hand-authored chat grammar, no separate chatbot app.

### 5.1 Import ordinary material and enable learning

1. Launch with `tools\run.ps1`.
2. **Corpus** tab: import a source folder (recursive) and a conversation archive / `USER:`/`ASSISTANT:`
   transcript through the ordinary import controls. Inspect **File snapshots** and **Transcripts**.
3. **Settings** (or the Learn screen's **Model settings**): configure the OpenRouter key and models you
   authorize. **This is where you explicitly consent to remote data + cost.**
4. **Learn** tab:
   - Set learner count, cycles/learner, shared budget, concurrency limits.
   - Choose **Scope** (`ALL`/`SOURCE`/`CONVERSATION`). Source-only and conversation-only scopes work with no
     English TRAIN sentences; selecting SOURCE/CONVERSATION auto-picks the matching criterion so source
     fragments are never silently judged with the natural-English prompt.
   - Tick **Online learning** to opt in to the Gate H loop: each cycle materializes eligible live Chat
     contributions for this learner as scoped TRAIN evidence, so a promotion can offer an improved grammar
     version that subsequent Chat turns follow. (Provider calls still need your separate budget authorization.)
   - **Start learning**. Learner list shows state, head version, cycles, stage, trial validity and spend.
     Pause/resume are per-learner on the same screen.

### 5.2 Converse while learning runs

1. Open **Chat** (basic list; runs on its own worker independent of the Learn population run, so chat stays
   responsive while learning occupies the shared worker).
2. Choose **Follow learner's latest** (the online learner) or pin a sealed version.
3. Type and press **Enter**. The reply is a real local completion (**no provider call on the reply path**).
   **Shift+Enter** inserts a newline; **Stop** cancels with a real interrupt. Every contribution persists even
   when a reply is unavailable/fails/cancels; `NONE` is an honest diagnostic, never a fabricated answer. Use
   **Good / Bad / Correction** on the latest reply to record optional user-authorized feedback as durable
   external evidence.

### 5.3 Inspect a discovery

1. When a cycle finishes, the **Learn** table shows the learner's advanced **Head** version.
2. Open **Improvement** (laboratory): the saved session shows state, outcome, criterion, head version and
   metrics; a `PROMOTED` cycle means an improved version was sealed.
3. Return to **Chat** (still following the learner's latest) and send a related message: the reply now uses
   the improved version acquired during the open session. This is the Gate H loop closing.

### 5.4 Stop / restart

1. **Learn → Pause all** (or per-learner pause). State persists as `PAUSED`.
2. Close and relaunch with `tools\run.ps1`. Open **Learn → Start learning** to resume: the prior session's
   state and budget/learner isolation are preserved, not auto-replayed.

### 5.5 Source workflow (Gate E)

1. **Generator** (laboratory): pick a learned sealed version, set seed/bounds, set an optional required
   literal-prefix material, and **Generate locally** — bounded CLIPS generation over the real grammar.
2. Select an output and **Export** to a folder you choose. Bytes are written **exactly** from the persisted
   derivation (a mismatch refuses the export). The app never silently overwrites an existing file and never
   executes generated code; compile an exported `.java` yourself with the local JDK if you wish.
3. **Theory Author / Experiments** (laboratory) can stage offline proposals and queue candidates with the
   built-in **Synthetic demo (free)** oracle — no provider call.

### 5.6 Pack telemetry

1. Sidebar → **Pack session telemetry**: compresses the current process journal (JSONL) with 7-Zip (or
   Windows' inbox `tar.exe`), verifies the archive byte-for-byte before deleting the packed JSONL part, and
   opens the folder. If no compressor is found it reports the raw JSONL is ready to send.
2. **Review before sharing:** the journal can contain private model-visible text. Never share `model.properties`.

## 6. Offline verification already done (this commit, no paid inference)

- `tools\test.ps1` — all groups PASS (exit 0). Decisive §7 assertions live in `GateHOnlineLearningTest`
  (initial NONE + no fabrication; exact live-span proposal reference; actual promotion; old-vs-new completion;
  persistent reply; pinned-vs-following; two classes same seed distinct slots; user-authorized feedback;
  zero provider calls on the reply path) and `GateESourceTest` (E2 safe overwrite + encoding validation).
- `tools\ui-smoke.ps1` — real JavaFX: `PASS: real JavaFX generate + derivation-exact export + prefix/material
  filter` and `PASS: real JavaFX chat — … user-authorized feedback capture` (exit 0).
- `tools\verify-headless.ps1` — both PASS (exit 0). `tools\check-deps.ps1` — Java 27, vendor hashes, exit 0.

### Honest status of every check class

| Check | Status | How |
|---|---|---|
| Compilation (JDK 27, release 17) | ✔ verified | real `javac` on this machine |
| SQLite schema/migrations (v26) + data preservation | ✔ verified | full suite incl. old-database reopen |
| Native CLIPSJNI rule execution | ✔ verified | real native CLIPS in every gate test (worker-quarantined) |
| Offline deterministic learning (scope/criterion/promotion/online loop) | ✔ verified | scripted injected authors/evaluators over real corpus + real CLIPS |
| §7.2 conversational acquisition end to end | ✔ verified | `GateHOnlineLearningTest` full loop (offline scripted author/evaluator) |
| E2 safe overwrite + encoding + prefix filter | ✔ verified | `GateESourceTest` + real FX `GateEUiSmoke` |
| Real JavaFX rendering/event flow | ✔ verified (partially) | genuine off-screen Stage; views driven by API, not a human |
| Human GUI interaction (typed keys, dialogs, real-screen layout, fonts/DPI) | ⛔ **not performed — §7 owner manual checklist** | smokes cannot simulate a person |
| Live provider requests (real OpenRouter author/oracle/learning) | ⛔ **not performed — no paid inference authorized** | requires explicit owner approval (§7) |

## 7. Owner-authorized, budgeted live-provider experiment (separate from §5/§6)

This costs paid inference and requires your explicit authorization. Do **not** skip the budget and do **not**
treat §5/§6 as evidence of autonomous discovery.

**Setup (after running §5 and reviewing §5.6):**

1. Confirm your OpenRouter key and models in **Settings**; set a hard **budget** on the Learn screen below
   what you will spend; accept the remote-data/cost confirmation.
2. Import ordinary material (§5.1), pick a scope/criterion, enable **Online learning**, start with a **small**
   cycle limit (2–3 per learner) and a modest shared budget.
3. While it runs, use **Chat** (follow the learner's latest) to send a few natural messages related to the
   imported material.

**Success criteria (all must hold):**

- The session raises real author/oracle queries (visible spend), honors your budget, and reports a valid
  promoted version (a real `PROMOTED` cycle on a live session) **OR** an honest rejected/blocked outcome with
  the reason — not a silent stall.
- The promoted version is **versioned evidence** (sealed `grammar_versions` row + recorded experiment +
  queries/observations under the selected criterion) and the learner's **head advances**.
- After promotion, a Chat turn that follows the learner's latest uses the **improved version** — a changed
  local ability during the session (a recognized/newly-composed span absent at session start), verified by the
  reply's status showing the promoted production.
- Pause/resume and restart behave as in §5.4.

**Failure criteria (any one = failure):**

- No promotion and no honest blocked/uncertain diagnosis (silent no-op, infinite loop, spend runaway).
- Budget not honored (spend exceeded the cap / reservations not respected).
- No versioned evidence recorded for the promotion.
- "Promotion" claimed on only scripted authors or a fixture while no real provider query was sent.
- Reply path contacted a remote model (local replies must never call a provider).

## 8. Short manual owner checklist

Run §4 steps 1–4 first, then the real app. Tick each; report anything that fails (with the status text and, if
possible, the telemetry pack).

1. ☐ `tools\check-deps.ps1` completes; Java 27 and vendor hashes shown.
2. ☐ `tools\test.ps1` finishes with every step PASS, exit 0.
3. ☐ `tools\ui-smoke.ps1` prints both real-JavaFX PASS lines, exit 0.
4. ☐ `tools\verify-headless.ps1` prints both PASS lines, exit 0.
5. ☐ `tools\run.ps1` opens the window; **Corpus, Learn, Chat** in the basic list and **Generator / Improvement /
   Theory Author / Experiments** in the laboratory list.
6. ☐ **Corpus:** import a source folder and a transcript; inspect File snapshots and Transcripts.
7. ☐ **Learn:** set learner/budget/concurrency, choose a scope + criterion, tick **Online learning**, Start;
   per-learner pause/resume respond; head advances on a completed cycle.
8. ☐ **Chat (no fixture):** follow the learner's latest; send a message → real local completion; Enter sends,
   Shift+Enter newline, Stop cancels; app responsive; `NONE` honest for unsupported input; Good/Bad/Correction
   records feedback.
9. ☐ **Inspect a discovery:** Improvement shows a `PROMOTED` cycle + advanced head; a subsequent Chat turn
   follows the improved version.
10. ☐ **Stop/restart:** pause, close, relaunch, resume — state/budget preserved, not auto-replayed.
11. ☐ **Generator + export:** pick a learned version, set a prefix, generate locally, export exact bytes;
    confirm overwrite is refused/confirmed; optionally compile your own copy with the local JDK.
12. ☐ **Telemetry pack:** produces a `.7z` (or reports the JSONL fallback), verified before deletion.
13. ☐ **Same app:** Corpus + Learn + Chat + Generator all work in one app session, one after the other.
14. ☐ *(Only with explicit approval — paid)* **§7 experiment:** budget honored, real provider queries, versioned
    promotion, changed local ability in Chat, honest failure otherwise.
15. ☐ Record results and share the telemetry pack; then give (or withhold) explicit approval.

## 9. Known limitations (honest)

- **Human GUI interaction unverified**: smokes run the real toolkit off-screen and drive views by API; typed
  keys, dialogs, real-screen layout, fonts and DPI are covered only by §8.
- **Live providers unverified**: no paid inference was spent; OpenRouter author/oracle flows are compile- and
  scripted-tested only. §7 is the only live-provider test.
- **Live online acquisition unverified**: `GateHOnlineLearningTest` drives the loop with injected author and
  evaluator offline; live provider acquisition of a judgment over a materialized live contribution is a §7 item.
- **Chat scope**: replies exist for what the learned grammar supports; anything else is a truthful `NONE`. No
  conversational-quality, factuality or relevance claim is made — out of scope per spec.
- **Fixtures ≠ learning**: demo/fixture grammars are hand-authored demonstration only, not evidence of
  autonomous discovery.
- **Generated code is not sandboxed**: the app never runs generated output; compiling/running it happens on
  your host.
- **No bundled JRE**: requires installed Java 27 (`dist\Dumbmachine\Dumbmachine.cmd` needs it).
- **Bounded search**: budgets/depth caps are real; `INSUFFICIENTLY_BOUNDED` and `NONE` are honest statuses.
- **Schema/migrations**: v26 additive migrations; a crashed learning process can leave a `RUNNING`/`BLOCKED`
  session that is surfaced for review, never auto-replayed.
- **AnaCat**: frozen. The shared integration contract is unchanged and suspended; this standalone app's
  verification is a prerequisite, not a signal that integration is proceeding.

## 10. After owner testing

Per the controlling spec, the implementation agent waits for an explicit owner decision. Only after the owner
independently tests and approves is further work (fixes from the checklist, AnaCat unfreezing, subsequent
milestones) authorized. Tests passing never by themselves mark this release integration-ready.