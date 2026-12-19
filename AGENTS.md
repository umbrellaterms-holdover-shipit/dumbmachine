# Engineering rules

## ACTIVE WORK — read before making changes

Read **[docs/BIDIRECTIONAL_RULE_LEARNING.md](docs/BIDIRECTIONAL_RULE_LEARNING.md)** in full. This is the controlling owner-directed mandate (2026-12-19); it supersedes the author-driven architecture and conflicting instructions in the older standalone specifications, build plans, tests and acceptance gates. Read those other documents only for compatible engineering requirements and historical context.

- Reference the original Python DumbMachinev2 implementation in a separate read-only worktree at `9e5f41c6aa6773a47eeaa0da1d9ed5fd7ab79d69`. Recover its actual bidirectional active-sweep, sparse fragment/query observations, population-relative information gain, frontier growth and constraint search in Java. No Python runtime or second learner.
- One machine: fragments; corpus-derived queries/grammars with fixed material and colored slots; executable CLIPS color predicates; sparse empirical substitution evidence. Colors are executable compositional rules, not vectors or lists of memberships. Evaluate lazily. Predictions, observations, unknowns and inferred memberships are distinct.
- The machine determines which experiments to run and constructs evidence-derived rule unit tests. The **theory author writes production rule code only**. The author does not select experiments, source spans, individual memberships, grammars, objectives, expected labels or scores. The machine executes, measures, promotes/rejects and repeats. Recover active learning as the critical path, not a re-ranker inside LLM-authored grammar trials.
- **Invalidate existing learning:** quarantine all pre-correction learned state and old oracle cache from the new active context, preserve raw corpus/provenance, historical versions/artifacts and actual costs, and provide a repeatable, safe user-facing invalidate/start-fresh control. No deletion of the owner's database. No stale worker writes into fresh learning.
- Keep one CLIPSJNI production machine for classification, composition, recognition, completion and generation. Preserve existing UI/corpus/source/export/Chat functionality. Correct Generate to produce genuine complete sentence-level compositions with actual learned punctuation, not concatenated arbitrary fragments or cosmetic punctuation. Do not require fixture installations or paid generation.
- **AnaCat integration remains frozen.** Do not touch AnaCat or change the byte-identical shared production integration contract. Ganglion integration is outside this assignment.
- Finish the **entire** mandate. Implementation and actual user-visible plumbing take priority over elaborate test harnesses. A checkpoint, passing tests or handoff is not completion. Maintain an evidence-linked checklist; after each coherent implementation commit and push immediately continue all unblocked work. Preserve concurrent work, no force-push; do not send paid inference to verify implementation. Live learning is budgeted and explicitly owner-authorized. Report actual Windows/GUI/native verification honestly.

## Platform and engineering constraints

This is a clean Java 27 (Java 17 source level) / JavaFX / CLIPSJNI / SQLite project. Do not reintroduce Python, Swing, automatic dependency downloads, or a replacement inference engine. Keep changes proportionate and testable. Never claim a test ran when dependencies or target environment are unavailable.

- UI operations must be nonblocking; use background work and FX-thread updates.
- CLIPS environments belong to their owning worker; generated rules must not run unsandboxed in the GUI process. Validate permitted rule constructs and bound execution.
- SQLite is authoritative for durable state; unknown is distinct from invalid. Experiments must be budgeted, reproducible, deduplicated and resumable.
- LLM author writes rule code to machine-defined tests, local active learner chooses experiments, oracle labels exact substitutions. Generation requires no LLM. Holdout answers are not author inputs.
- No mock metrics in live UI. Keep secret keys, databases and local binaries untracked.
- Build/test locally with tools scripts, not CI. Update status with real verification and blockers.
