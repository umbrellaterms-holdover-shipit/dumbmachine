<!-- Ratchet generated index; do not edit. -->
# dumbmachine::learning::CorpusBootstrap

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/learning/CorpusBootstrap.java](../../../../src/main/java/dumbmachine/learning/CorpusBootstrap.java) (snapshot line 43)

Cold-start bootstrap for a fresh (invalidated) active learning context (INTEGRATION\_COMPLETION §2.A), rebuilt for real-corpus scale (REAL\_CORPUS\_ACCEPTANCE P0). A
...\[excerpt omitted\]...
tokens.token\_id ) instead of assuming the token id equals the fragment id — the old accidental fresh-database id-lockstep assumption.

Doxygen XML: [classdumbmachine\_1\_1learning\_1\_1\_corpus\_bootstrap.xml](../../doxygen/xml/classdumbmachine_1_1learning_1_1_corpus_bootstrap.xml)

## Related documentation

- [Integration completion — call-path audit & implementation checklist](../../../INTEGRATION_AUDIT.md)
- [Real-corpus operational acceptance: scale, observability, responsive UI](../../../REAL_CORPUS_ACCEPTANCE.md)
- [Implementation status](../../../STATUS.md)
- [docs/ratchet INDEX](../../../ratchet/INDEX.md)
- [docs/ratchet INDEX](../../../ratchet/README.md)
- [REAL\_CORPUS\_ACCEPTANCE P0: Bounded Incremental Materialization Verified at Owner Scale](../../../ratchet/gaps/01-real-corpus-p0-materialization.md)
- [Stale / Contradictory Claims from Historical Notes vs Current Code](../../../ratchet/gaps/05-historical-claims-vs-code.md)
- [Bounded Incremental Corpus Materialization (CorpusBootstrap)](../../../ratchet/knowledge/01-bootstrap-incremental.md)

## SQL object mentions in current source

- [queries](../database/queries-07193df400.md) — source line 15
- [fragments](../database/fragments-d1525eb2d2.md) — source line 19
- [dm\_v2\_bootstrap](../database/dm-v2-bootstrap-63531ed120.md) — source line 23
- [sentences](../database/sentences-523411ab0c.md) — source line 24
- [sentence\_tokens](../database/sentence-tokens-8b7076447d.md) — source line 40
- [dm\_v2\_queries](../database/dm-v2-queries-bd0cf395ff.md) — source line 156
- [dm\_v2\_observations](../database/dm-v2-observations-73ed7ba95f.md) — source line 164
- [tokens](../database/tokens-c51e455b41.md) — source line 175

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/CorpusBootstrapTest.java](../../../../src/test/java/dumbmachine/CorpusBootstrapTest.java) — line 26
- [src/test/java/dumbmachine/RealCorpusScaleAcceptanceTest.java](../../../../src/test/java/dumbmachine/RealCorpusScaleAcceptanceTest.java) — line 42

## Members

- final String dumbmachine.learning.CorpusBootstrap.CRITERION — snapshot line 45
  - Criterion used for corpus-derived queries (matches the sweep/rule-task default).
  - Referenced by: [dumbmachine.learning.CorpusBootstrap.checkpoint](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.learning.CorpusBootstrap.commitWindow](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.RealCorpusScaleAcceptanceTest.main](dumbmachine-RealCorpusScaleAcceptanceTest-classdumbmachine-1-1-real-co-0e92277802.md), [dumbmachine.learning.CorpusBootstrap.materialize](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md)
- final int dumbmachine.learning.CorpusBootstrap.DEFAULT\_WINDOW\_SENTENCES — snapshot line 48
  - Default sentences materialized per coordinator cycle (the incremental extension budget).
  - Referenced by: [dumbmachine.learning.LearningCoordinator.runCycle](dumbmachine-learning-LearningCoordinator-classdumbmachine-1-1learning--5ad9534eb1.md)
- final long dumbmachine.learning.CorpusBootstrap.DEFAULT\_WINDOW\_MILLIS — snapshot line 50
  - Default wall-clock bound for one materialize call (keeps cycles responsive).
  - Referenced by: [dumbmachine.RealCorpusScaleAcceptanceTest.main](dumbmachine-RealCorpusScaleAcceptanceTest-classdumbmachine-1-1-real-co-0e92277802.md), [dumbmachine.learning.LearningCoordinator.runCycle](dumbmachine-learning-LearningCoordinator-classdumbmachine-1-1learning--5ad9534eb1.md)
- final int dumbmachine.learning.CorpusBootstrap.WINDOW\_SENTENCES — snapshot line 52
  - Sentences per keyset window (bounds memory and one transaction's write size).
  - Referenced by: [dumbmachine.learning.CorpusBootstrap.readWindow](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md)
- final Connection dumbmachine.learning.CorpusBootstrap.c — snapshot line 59
  - Referenced by: [dumbmachine.learning.CorpusBootstrap.checkpoint](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.learning.CorpusBootstrap.commitWindow](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.learning.CorpusBootstrap.CorpusBootstrap](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.learning.CorpusBootstrap.countTokenFragments](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.learning.CorpusBootstrap.materialize](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.learning.CorpusBootstrap.readWindow](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md)
- record dumbmachine.learning.CorpusBootstrap.Stats(long lastSentenceId, int scanned, int newQueries, int existingQueries, int provenance, int skipped, boolean complete) — snapshot line 54
  - Referenced by: [dumbmachine.learning.CorpusBootstrap.bootstrap](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.learning.CorpusBootstrap.materialize](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md)
- record dumbmachine.learning.CorpusBootstrap.Result(int sentences, int queries, int fragments, int provenance) — snapshot line 57
  - Referenced by: [dumbmachine.learning.CorpusBootstrap.bootstrap](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md)
- dumbmachine.learning.CorpusBootstrap.CorpusBootstrap(Connection c) — snapshot line 60
  - References: [dumbmachine.learning.CorpusBootstrap.c](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md)
  - Referenced by: [dumbmachine.CorpusBootstrapTest.main](dumbmachine-CorpusBootstrapTest-classdumbmachine-1-1-corpus-bootstrap--faf208ef28.md), [dumbmachine.RealCorpusScaleAcceptanceTest.main](dumbmachine-RealCorpusScaleAcceptanceTest-classdumbmachine-1-1-real-co-0e92277802.md), [dumbmachine.learning.LearningCoordinator.runCycle](dumbmachine-learning-LearningCoordinator-classdumbmachine-1-1learning--5ad9534eb1.md)
- Result dumbmachine.learning.CorpusBootstrap.bootstrap(String contextKey, String oracleVersion) — snapshot line 64
  - Unbounded compatibility entry point (tests, tiny corpora, explicit full passes): materialize the whole remaining corpus without pause. Production callers use materialize .
  - References: [dumbmachine.learning.CorpusBootstrap.countTokenFragments](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.learning.CorpusBootstrap.materialize](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.learning.CorpusBootstrap.Result](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.learning.CorpusBootstrap.Stats](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md)
- Stats dumbmachine.learning.CorpusBootstrap.materialize(String contextKey, String oracleVersion, int maxSentences, long maxMillis, BooleanSupplier pause, Consumer\< Stats \> progress) — snapshot line 72
  - Bounded incremental pass: at most maxSentences further TRAIN sentences, stopping after maxMillis milliseconds, honoring pause at window boundaries. Progress (when non-null) is notified after every committed window.
  - References: [dumbmachine.learning.CorpusBootstrap.c](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.learning.CorpusBootstrap.Checkpoint](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.learning.CorpusBootstrap.checkpoint](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.learning.CorpusBootstrap.commitWindow](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.learning.CorpusBootstrap.CRITERION](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.learning.CorpusBootstrap.readWindow](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.learning.CorpusBootstrap.Stats](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.learning.CorpusBootstrap.Window](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md)
  - Referenced by: [dumbmachine.learning.CorpusBootstrap.bootstrap](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md)
- record dumbmachine.learning.CorpusBootstrap.Checkpoint(long lastSentenceId, boolean complete) — snapshot line 103
  - Referenced by: [dumbmachine.learning.CorpusBootstrap.checkpoint](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.learning.CorpusBootstrap.materialize](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md)
- Checkpoint dumbmachine.learning.CorpusBootstrap.checkpoint(String contextKey, String oracleVersion) — snapshot line 104
  - References: [dumbmachine.learning.CorpusBootstrap.c](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.learning.CorpusBootstrap.Checkpoint](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.learning.CorpusBootstrap.CRITERION](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.learning.CorpusBootstrap.materialize](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md)
- record dumbmachine.learning.CorpusBootstrap.Window(long lastSentenceId, LinkedHashMap\< Long, String \> surfaces, Map\< Long, List\< Integer \> \> positions, Map\< Long, List\< Long \> \> frags, Map\< Long, String \> fragMaterial) — snapshot line 115
  - Referenced by: [dumbmachine.learning.CorpusBootstrap.commitWindow](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.learning.CorpusBootstrap.materialize](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.learning.CorpusBootstrap.readWindow](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md)
- Window dumbmachine.learning.CorpusBootstrap.readWindow(long afterSentenceId) — snapshot line 119
  - References: [dumbmachine.learning.CorpusBootstrap.c](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.learning.CorpusBootstrap.Window](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.learning.CorpusBootstrap.WINDOW\_SENTENCES](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md)
  - Referenced by: [dumbmachine.learning.CorpusBootstrap.materialize](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md)
- int\[\] dumbmachine.learning.CorpusBootstrap.commitWindow(String contextKey, String oracleVersion, Window w) — snapshot line 152
  - Materialize one window: all inserts + the checkpoint advance in ONE transaction. Returns {newQueries, existingQueries, provenanceInserted, skippedSentences}.
  - References: [dumbmachine.learning.CorpusBootstrap.c](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.persistence.Sql.countStatement](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.learning.CorpusBootstrap.CRITERION](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.corpus.Tokenizer.tokenByteSpans](dumbmachine-corpus-Tokenizer-classdumbmachine-1-1corpus-1-1-tokenizer-84f32f9365.md), [dumbmachine.persistence.Sql.transaction](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.learning.CorpusBootstrap.Window](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md)
  - Referenced by: [dumbmachine.learning.CorpusBootstrap.materialize](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md)
- int dumbmachine.learning.CorpusBootstrap.countTokenFragments() — snapshot line 224
  - References: [dumbmachine.learning.CorpusBootstrap.c](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.learning.CorpusBootstrap.bootstrap](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md)
