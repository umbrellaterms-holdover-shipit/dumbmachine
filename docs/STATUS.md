# Implementation status

## Wave 0 — foundation implemented; target verification pending
- Clean Java source layout replaces tracked Python code and tests. Git history retained.
- Offline PowerShell dependency check, compile, launch, test and package scripts.
- Shared IDEA module and launch configurations.
- JavaFX foundation window with asynchronous diagnostics and real statuses.
- SQLite transactional schema bootstrap and in-memory round-trip smoke.
- Actual CLIPSJNI rule firing and result assertion in a disposable JVM, supervised with a wall-clock timeout. Trusted fixture only; not yet a sandbox for arbitrary authored rules.

**Verification:** source written against public CLIPSJNI 6.4 API; no installed Windows JDK/JavaFX/JDBC/JNI binaries accessible in this session. Compilation, launch and native tests are unverified until run locally. No binaries downloaded or committed. Packaging is a folder distribution requiring JDK 21, not a bundled runtime.

Next: Wave 1 (corpus, tokenization, immutable structural fragments, colors, memberships, observations, versioning, and persistent active-learning contracts). No later wave is implemented.
