# Engineering rules

## ACTIVE WORK — read before making changes

Read **[docs/STANDALONE_PRODUCTION_CORRECTION.md](docs/STANDALONE_PRODUCTION_CORRECTION.md)** first. It is the controlling owner-approved implementation mandate, superseding conflicting earlier design plans, tests and integration requirements. Then read BUILD_PLAN.md and docs/STATUS.md as historical context and engineering guidance.

- One DumbMachine: fragments, overlapping colors, ordered productions of fixed material and colored slots. CLIPSJNI is the actual rule engine. Generation, recognition and completion share one production representation; no domain dispatch, typed parallel generator or hard-coded renderers/dialogue logic.
- Restore the original corpus-backed English generator's capabilities, then generalize its material and rules. Retire the rejected typed architecture; preserve existing corpus, grammar, learner, historical artifact and evidence data. Never silently rewrite sealed references or wipe user databases.
- Extend the existing JavaFX Corpus, Generator and Learn workflows for code, and add Chat in the same GUI using shared partial completion and existing telemetry. No standalone chatbot app.
- **AnaCat integration is frozen** until the owner independently tests and explicitly approves DumbMachine. Do not touch AnaCat or change the byte-identical shared production integration contract. Old integration requirements are suspended for this work.
- Follow the explicit implementation and acceptance gates in the controlling document. Commit coherent tested increments on main; preserve concurrent work, no force-push; no paid inference for implementation verification. Honest actual Windows/GUI/native test status is mandatory; fixture results do not prove autonomous learning.

## Platform and engineering constraints

This is a clean Java 27 (Java 17 source level) / JavaFX / CLIPSJNI / SQLite project. Do not reintroduce Python, Swing, automatic dependency downloads, or a replacement inference engine. Keep changes small and testable. Never claim a test ran when dependencies or target environment are unavailable.

- UI operations must be nonblocking; use background work and FX-thread updates.
- CLIPS environments belong to their owning worker; generated rules must not run unsandboxed in the GUI process. The current smoke worker runs only hardcoded trusted constructs, not arbitrary rules.
- SQLite is authoritative for durable state; unknown is distinct from invalid. Experiments must be budgeted, reproducible, deduplicated and resumable.
- LLM writes theories, local active learner chooses experiments, oracle labels them. Generation requires no LLM. Holdout answers are not author inputs.
- No mock metrics in live UI. Keep secret keys, databases and local binaries untracked.
- Build/test locally with tools scripts, not CI. Update status with real verification and blockers.
