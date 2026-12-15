# Engineering rules

Read BUILD_PLAN.md and docs/STATUS.md first. This is a clean Java 27 (Java 17 source level) / JavaFX / CLIPSJNI / SQLite project. Do not reintroduce Python, Swing, automatic dependency downloads, or a replacement inference engine. Keep changes small and testable. Never claim a test ran when dependencies or target environment are unavailable.

- UI operations must be nonblocking; use background work and FX-thread updates.
- CLIPS environments belong to their owning worker; generated rules must not run unsandboxed in the GUI process. The current smoke worker runs only hardcoded trusted constructs, not arbitrary rules.
- SQLite is authoritative for durable state; unknown is distinct from invalid. Experiments must be budgeted, reproducible, deduplicated and resumable.
- LLM writes theories, local active learner chooses experiments, oracle labels them. Generation requires no LLM. Holdout answers are not author inputs.
- No mock metrics in live UI. Keep secret keys, databases and local binaries untracked.
- Build/test locally with tools scripts, not CI. Update status with real verification and blockers.
