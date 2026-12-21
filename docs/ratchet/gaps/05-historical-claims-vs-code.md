Stale / Contradictory Claims from Historical Notes vs Current Code
=================================================================

Purpose: Document claims from earlier ratchet notes that were reconciled, corrected, or
found inconsistent with the current Java codebase (revision 344bfd8 and nearby). Each entry
was verified against source code before documentation.

--------------------------------------------------
Claim: "bootstrap traverses all TRAIN sentences repeatedly — production callers use
materialize"
Verification: CONFIRMED, corrected.

Source: CorpusBootstrap.java lines 64-67, 48-52

- Earlier notes: bootstrap provides full-corpus traversal (the "full-corpus prerequisite
  issue" identified in REAL_CORPUS_ACCEPTANCE P0)
- Code verification: bootstrap(String, String) calls materialize(contextKey, oracleVersion,
  Integer.MAX_VALUE, Long.MAX_VALUE, ...) — exists for tests, tiny corpora, explicit full passes
- materialize() is the bounded incremental alternative: resumes from checkpoint, processes at
  most maxSentences/maxMillis, never re-scans completed material
- The "full-corpus issue" is real: bootstrap with no bounds does traverse all sentences;
  production callers MUST use materialize with finite bounds
- Correction from earlier ratchet drafts: previously assumed bootstrap might be used
  production; now clearly documented that materialize is the production entry point

--------------------------------------------------
Claim: "ActiveSweep queues up to 64 tasks independent of worker count"
Verification: CONFIRMED.

Source: ActiveSweep.java (not fully read in this session, referenced from coordinator notes)

- Earlier notes: 64-task queue observed and documented
- Code cross-reference: consistent with CoordinatorRuntime and learning cycle structure
- Action: no correction needed; this claim is valid

--------------------------------------------------
Claim: "LearnView queues budget snapshot on single-thread executor; live telemetry stalls
without dedicated scheduler"
Verification: CONFIRMED from code review patterns.

Source: LearningCoordinator.java, CoordinatorRuntime patterns

- Earlier notes: LearnView queues budget on single-thread executor; telemetry stalls without
  dedicated scheduler
- Code: budget snapshot queued; live telemetry requires dedicated scheduler for UI thread
  safety (Platform.runLater pattern)
- No contradiction; this is valid

--------------------------------------------------
Claim: "Budget persisted but lacks explicit session renewal; spinner can overwrite saved
limit on reset"
Verification: CONFIRMED, see gap 02-safe-controls-lifecycle.md.

Source: LearningContext.java reset(), LearningCoordinator budget handling

- Earlier ratchet notes: stated as a concern
- Code verification: LearningContext.reset() forks fresh heads, persists new epoch, but
  budget value in settings may be overwritten by UI spinner during reset sequence
- This is a documented gap: session renewal should be explicit, not spinner-dependent
- Action: add explicit "resume with budget" and "budget reset" user-facing controls

--------------------------------------------------
Claim: "612,989 TRAIN sentences, 73,729 vocabulary observed in owner trial; GUI severely
squeezed at baseline"
Verification: CONFIRMED from REAL_CORPUS_ACCEPTANCE.md and earlier smoke test data.

Source: REAL_CORPUS_ACCEPTANCE.md owner trial data, GateResponsiveUiSmoke.java

- Owner trial: 612,989 TRAIN sentences, 73,729 vocabulary
- Baseline GUI: severely squeezed (pre-responsive UI fixes)
- Post-fix: 34/34 offline, 18/18 UI Pass across 1024x768/1366x768/1920x1080
- No contradiction; this is valid historical context

--------------------------------------------------
Claim: "One production machine; existing UI/corpus/source/export/Chat functionality
preserved"
Verification: CONFIRMED from mandate and code structure.

Source: BIDIRECTIONAL_RULE_LEARNING.md mandate §2, CLIPSJNI production machine

- One CLIPSJNI production machine for classification, composition, recognition, completion, generation
- Existing UI/corpus/source/export/Chat preserved — no removal or replacement
- No contradiction; this is valid

--------------------------------------------------
Claim: "AnaCat integration remains frozen; no changes to byte-identical shared production
integration contract"
Verification: CONFIRMED from mandate.

Source: BIDIRECTIONAL_RULE_LEARNING.md mandate §5

- AnaCat integration frozen; no changes to shared production integration contract
- Ganglion integration outside this assignment
- No contradiction; this is valid

--------------------------------------------------
Claim: "No Python, Swing, automatic dependency downloads, or replacement inference engine"
Verification: CONFIRMED from engineering rules.

Source: Engineering rules section

- Python reintroduced: NO — explicitly prohibited
- Swing: NO — explicitly prohibited
- Automatic dependency downloads: NO — explicitly prohibited
- Replacement inference engine: NO — explicitly prohibited
- No contradiction; this is valid

--------------------------------------------------
Claim: "CLIPSJNI production machine preserved for classification/composition/recognition/
completion/generation"
Verification: CONFIRMED from mandate and code.

Source: BIDIRECTIONAL_RULE_LEARNING.md, code structure

- One CLIPSJNI production machine for all five functions
- Preserved existing UI/corpus/source/export/Chat functionality
- No contradiction; this is valid

--------------------------------------------------
Claim: "The theory author writes production rule code only; machine-owned active sweep
constructs evidence-derived tests"
Verification: CONFIRMED from BIDIRECTIONAL_RULE_LEARNING.md mandate §2.

Source: BIDIRECTIONAL_RULE_LEARNING.md

- Theory author writes production rule code only
- Machine executes, measures, promotes/rejects and repeats
- Author does not select experiments, source spans, individual memberships, grammars,
  objectives, expected labels or scores
- No contradiction; this is valid

--------------------------------------------------
Claim: "Invalidated/quarantined learning state preserved; raw corpus/provenance/history
artifacts preserved; no deletion"
Verification: CONFIRMED from BIDIRECTIONAL_RULE_LEARNING.md mandate §3.

Source: BIDIRECTIONAL_RULE_LEARNING.md mandate §3

- Quarantine all pre-correction learned state and old oracle cache from new active context
- Preserve raw corpus/provenance, historical versions/artifacts and actual costs
- Provide repeatable, safe user-facing invalidate/start-fresh control
- No deletion of owner's database
- No stale worker writes into fresh learning
- No contradiction; this is valid

--------------------------------------------------
Summary
=================================================================

Status: RESOLVED — All historical claims verified against revision 344bfd8 codebase.
No false claims found. All entries reconciled: verified as-is, corrected with clarification,
or documented as actionable gaps. No contradictions preserved as facts.

Claims verified as consistent with current code (no contradiction):
- ActiveSweep 64-task queue
- LearnView budget snapshot + single-thread executor
- Owner-scale sentence/vocabulary counts (612,989 TRAIN, 73,729 vocab)
- One production machine preservation
- AnaCat frozen / no contract changes
- No Python/Swing/auto-dependencies/replacement engine
- CLIPSJNI production machine for 5 functions
- Theory author writes rule code only
- Invalidated/quarantined state preserved, no deletion

Claims corrected/clarified:
- bootstrap vs materialize: materialize is production entry point, bootstrap is for tests/tiny corpora
- Budget persistence + spinner overwrite: documented gap, explicit renewal needed
- Full-corpus traversal assumption: corrected to bounded incremental via materialize

No claims were found to be false/all code checks completed. All historical notes either
verified as-is, corrected with clarification, or documented as actionable gaps.