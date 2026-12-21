<!-- Ratchet generated index; do not edit. -->
# dumbmachine::GateD2ScopeTest

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/test-retired/java/dumbmachine/GateD2ScopeTest.java](../../../../src/test-retired/java/dumbmachine/GateD2ScopeTest.java) (snapshot line 22)

Gate D2 — real corpus scope + criterion selection (spec §8/D2). Source-only and conversation-only learning must be usable even with NO legacy English TRAIN senten
...\[excerpt omitted\]...
e incompatible judgments, and TEST material must not be acquired. Deterministic offline injected author/evaluator; no paid inference.

Doxygen XML: [classdumbmachine\_1\_1\_gate\_d2\_scope\_test.xml](../../doxygen/xml/classdumbmachine_1_1_gate_d2_scope_test.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [sentences](../database/sentences-523411ab0c.md) — source line 18
- [queries](../database/queries-07193df400.md) — source line 19
- [criteria](../database/criteria-262d517bff.md) — source line 20
- [source\_files](../database/source-files-b2983be8c3.md) — source line 50
- [grammar\_versions](../database/grammar-versions-d209d25486.md) — source line 55
- [experiment\_candidates](../database/experiment-candidates-26af1d5b59.md) — source line 86
- [conversations](../database/conversations-5c0dc93918.md) — source line 89
- [colors](../database/colors-5f40adcebb.md) — source line 130
- [oracle\_attempts](../database/oracle-attempts-a78e69d2a1.md) — source line 147
- [experiments](../database/experiments-8b2df81cc3.md) — source line 147

## Tests mentioning this source symbol

(none found)

## Members

- static void dumbmachine.GateD2ScopeTest.check(boolean b, String s) — snapshot line 23
  - Referenced by: [dumbmachine.GateD2ScopeTest.main](dumbmachine-GateD2ScopeTest-classdumbmachine-1-1-gate-d2-scope-test-c07a3280a0.md), [dumbmachine.GateD2ScopeTest.runSourceSession](dumbmachine-GateD2ScopeTest-classdumbmachine-1-1-gate-d2-scope-test-c07a3280a0.md)
- static void dumbmachine.GateD2ScopeTest.runSourceSession(Connection c, long parent, Path sourceDir) — snapshot line 108
  - Scripted author discovery over the real source corpus in the SOURCE scope; must promote. The author is dispatched with the source-scope context and authors the canonical skeleton production over exact file byte spans (class-name and numeric-literal slots), mirroring Gate E.
  - References: [dumbmachine.GateD2ScopeTest.check](dumbmachine-GateD2ScopeTest-classdumbmachine-1-1-gate-d2-scope-test-c07a3280a0.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.oracle.Json.quote](dumbmachine-oracle-Json-classdumbmachine-1-1oracle-1-1-json-814c68e2dd.md), [dumbmachine.author.OpenRouterAuthor.Reply](dumbmachine-author-OpenRouterAuthor-classdumbmachine-1-1author-1-1-ope-03d33e26d9.md), [dumbmachine.oracle.Criteria.SOURCE](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md)
  - Referenced by: [dumbmachine.GateD2ScopeTest.main](dumbmachine-GateD2ScopeTest-classdumbmachine-1-1-gate-d2-scope-test-c07a3280a0.md)
- static void dumbmachine.GateD2ScopeTest.main(String\[\] args) — snapshot line 33
  - References: [dumbmachine.GateD2ScopeTest.check](dumbmachine-GateD2ScopeTest-classdumbmachine-1-1-gate-d2-scope-test-c07a3280a0.md), [dumbmachine.oracle.OracleQueue.Config](dumbmachine-oracle-OracleQueue-classdumbmachine-1-1oracle-1-1-oracle-q-f5f3217897.md), [dumbmachine.oracle.Criteria.ENGLISH](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md), [dumbmachine.learning.EvidenceStore.EvidenceStore](dumbmachine-learning-EvidenceStore-classdumbmachine-1-1learning-1-1-ev-6776d4aa76.md), [dumbmachine.corpus.FolderImporter.FolderImporter](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md), [dumbmachine.evaluation.Benchmark.heldoutMaterial](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.persistence.Sql.insert](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.learning.EvidenceStore.Judgment.INVALID](dumbmachine-learning-EvidenceStore-Judgment-enumdumbmachine-1-1learnin-9436a26b3e.md), [dumbmachine.persistence.Database.memory](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.learning.EvidenceStore.Observation](dumbmachine-learning-EvidenceStore-classdumbmachine-1-1learning-1-1-ev-6776d4aa76.md), [dumbmachine.oracle.OracleQueue.OracleQueue](dumbmachine-oracle-OracleQueue-classdumbmachine-1-1oracle-1-1-oracle-q-f5f3217897.md), [dumbmachine.learning.EvidenceStore.Query](dumbmachine-learning-EvidenceStore-classdumbmachine-1-1learning-1-1-ev-6776d4aa76.md), [dumbmachine.GateD2ScopeTest.runSourceSession](dumbmachine-GateD2ScopeTest-classdumbmachine-1-1-gate-d2-scope-test-c07a3280a0.md), [dumbmachine.oracle.Criteria.SOURCE](dumbmachine-oracle-Criteria-classdumbmachine-1-1oracle-1-1-criteria-f833c46873.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md), [dumbmachine.corpus.TranscriptImporter.TranscriptImporter](dumbmachine-corpus-TranscriptImporter-classdumbmachine-1-1corpus-1-1-t-9ae1f5b7af.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.learning.EvidenceStore.Judgment.VALID](dumbmachine-learning-EvidenceStore-Judgment-enumdumbmachine-1-1learnin-9436a26b3e.md)
