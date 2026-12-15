# Implementation status

## Wave 0 — foundation implemented; target verification pending
- Clean Java source layout replaces tracked Python code and tests. Git history retained.
- Offline PowerShell dependency check, compile, launch, test and package scripts.
- Shared IDEA module and launch configurations.
- JavaFX foundation window with asynchronous diagnostics and real statuses.
- SQLite transactional schema bootstrap and in-memory round-trip smoke.
- Actual CLIPSJNI rule firing and result assertion in a disposable JVM, supervised with a wall-clock timeout. Trusted fixture only; not yet a sandbox for arbitrary authored rules.

**Verification:** source written against public CLIPSJNI 6.4 API; no installed Windows JDK/JavaFX/JDBC/JNI binaries accessible in this session. Compilation, launch and native tests are unverified until run locally. No binaries downloaded or committed. Packaging is a folder distribution requiring JDK 21, not a bundled runtime.

## Wave 1 — persistence core implemented; verification pending
- Transactional schema v2, corpus import (one UTF-8 utterance per line), normalized dedup and cross-split rejection. Only training tokens populate the lexicon.
- Structural fragments with stable IDs and ordered children; same surface may have multiple structures.
- Atomic sealed single-parent grammar snapshots with overlapping color properties and rule revisions. Sealing is currently enforced by repository API, not database triggers; merge, derivation writer and native rule validation remain later work.
- Versioned query identity, observed/uncertain/unknown distinction, cached labels, persistent hypotheses/candidates and deterministic random/impact selectors. No live oracle, reservation/dispatch or statistical model yet.
- Persistence integration test added to local test script.
- Target compilation and JDBC execution not yet verified. Exact normalized cross-split duplicate checking is not near-duplicate detection. Author-facing holdout access controls must still be enforced at the author boundary.
- JavaFX corpus import and paged inspectors for training sentences, tokens/colors, fragments, versions/rules, experiments and evidence. No live editing beyond corpus import yet.
Next: Wave 2 native production protocol and bounded generation. Windows build and runtime acceptance remain pending.
