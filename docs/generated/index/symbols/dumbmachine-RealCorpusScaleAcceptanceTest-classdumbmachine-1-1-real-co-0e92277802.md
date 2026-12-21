<!-- Ratchet generated index; do not edit. -->
# dumbmachine::RealCorpusScaleAcceptanceTest

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/test/java/dumbmachine/RealCorpusScaleAcceptanceTest.java](../../../../src/test/java/dumbmachine/RealCorpusScaleAcceptanceTest.java) (snapshot line 38)

REAL\_CORPUS\_ACCEPTANCE P5 — representative REAL-SCALE offline verification (owner scale: ~600k sentences, ~74k vocabulary), zero paid inference, scripted oracle, 
...\[excerpt omitted\]...
monotonicity, judgment counts) are hard. Set DM\_SCALE\_SENTENCES to shrink the corpus for quick local runs; the default is full scale.

Doxygen XML: [classdumbmachine\_1\_1\_real\_corpus\_scale\_acceptance\_test.xml](../../doxygen/xml/classdumbmachine_1_1_real_corpus_scale_acceptance_test.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)
- [docs/ratchet INDEX](../../../ratchet/INDEX.md)
- [docs/ratchet INDEX](../../../ratchet/README.md)
- [REAL\_CORPUS\_ACCEPTANCE P0: Bounded Incremental Materialization Verified at Owner Scale](../../../ratchet/gaps/01-real-corpus-p0-materialization.md)
- [REAL\_CORPUS\_ACCEPTANCE P3: Structured Telemetry Stream Verification](../../../ratchet/gaps/03-telemetry-structured-stream.md)
- [05-real-scale-acceptance.md](../../../ratchet/knowledge/05-real-scale-acceptance.md)

## SQL object mentions in current source

- [sentences](../database/sentences-523411ab0c.md) — source line 15
- [tokens](../database/tokens-c51e455b41.md) — source line 81
- [fragments](../database/fragments-d1525eb2d2.md) — source line 82
- [queries](../database/queries-07193df400.md) — source line 103
- [dm\_v2\_bootstrap](../database/dm-v2-bootstrap-63531ed120.md) — source line 109
- [dm\_v2\_queries](../database/dm-v2-queries-bd0cf395ff.md) — source line 140
- [colors](../database/colors-5f40adcebb.md) — source line 158

## Tests mentioning this source symbol

(none found)

## Members

- final int dumbmachine.RealCorpusScaleAcceptanceTest.SENTENCES — snapshot line 51
  - Full owner scale by default; shrink via -DDM\_SCALE\_SENTENCES (system property) or the DM\_SCALE\_SENTENCES environment variable for quick local runs.
  - Referenced by: [dumbmachine.RealCorpusScaleAcceptanceTest.generateCorpus](dumbmachine-RealCorpusScaleAcceptanceTest-classdumbmachine-1-1-real-co-0e92277802.md), [dumbmachine.RealCorpusScaleAcceptanceTest.main](dumbmachine-RealCorpusScaleAcceptanceTest-classdumbmachine-1-1-real-co-0e92277802.md)
- final int dumbmachine.RealCorpusScaleAcceptanceTest.VOCAB — snapshot line 53
  - Referenced by: [dumbmachine.RealCorpusScaleAcceptanceTest.generateCorpus](dumbmachine-RealCorpusScaleAcceptanceTest-classdumbmachine-1-1-real-co-0e92277802.md), [dumbmachine.RealCorpusScaleAcceptanceTest.main](dumbmachine-RealCorpusScaleAcceptanceTest-classdumbmachine-1-1-real-co-0e92277802.md)
- final int dumbmachine.RealCorpusScaleAcceptanceTest.TOKENS\_PER\_SENTENCE — snapshot line 54
  - Referenced by: [dumbmachine.RealCorpusScaleAcceptanceTest.generateCorpus](dumbmachine-RealCorpusScaleAcceptanceTest-classdumbmachine-1-1-real-co-0e92277802.md), [dumbmachine.RealCorpusScaleAcceptanceTest.main](dumbmachine-RealCorpusScaleAcceptanceTest-classdumbmachine-1-1-real-co-0e92277802.md)
- final int dumbmachine.RealCorpusScaleAcceptanceTest.WINDOW — snapshot line 55
  - Referenced by: [dumbmachine.RealCorpusScaleAcceptanceTest.main](dumbmachine-RealCorpusScaleAcceptanceTest-classdumbmachine-1-1-real-co-0e92277802.md)
- static void dumbmachine.RealCorpusScaleAcceptanceTest.check(boolean ok, String message) — snapshot line 39
  - Referenced by: [dumbmachine.RealCorpusScaleAcceptanceTest.main](dumbmachine-RealCorpusScaleAcceptanceTest-classdumbmachine-1-1-real-co-0e92277802.md)
- static java.util.function.Consumer\< CorpusBootstrap.Stats \> dumbmachine.RealCorpusScaleAcceptanceTest.progressCounter() — snapshot line 44
  - Progress-consumer that feeds the live counter ONLY the delta of each committed internal window ( CorpusBootstrap reports cumulative scanned), so the counter equals the DB-reported materialized total — counter honesty, not double counting.
  - References: [dumbmachine.telemetry.LiveTelemetry.count](dumbmachine-telemetry-LiveTelemetry-classdumbmachine-1-1telemetry-1-1--df411f967e.md)
  - Referenced by: [dumbmachine.RealCorpusScaleAcceptanceTest.main](dumbmachine-RealCorpusScaleAcceptanceTest-classdumbmachine-1-1-real-co-0e92277802.md)
- static void dumbmachine.RealCorpusScaleAcceptanceTest.generateCorpus(Path out) — snapshot line 255
  - 600k unique sentences, 8 tokens each, over EXACTLY 74k distinct words: the first VOCAB/8 sentences walk the vocabulary in order (guaranteeing full coverage), the rest are seeded-random draws (unique by construction in a 74k^8 space).
  - References: [dumbmachine.RealCorpusScaleAcceptanceTest.SENTENCES](dumbmachine-RealCorpusScaleAcceptanceTest-classdumbmachine-1-1-real-co-0e92277802.md), [dumbmachine.RealCorpusScaleAcceptanceTest.TOKENS\_PER\_SENTENCE](dumbmachine-RealCorpusScaleAcceptanceTest-classdumbmachine-1-1-real-co-0e92277802.md), [dumbmachine.RealCorpusScaleAcceptanceTest.VOCAB](dumbmachine-RealCorpusScaleAcceptanceTest-classdumbmachine-1-1-real-co-0e92277802.md)
  - Referenced by: [dumbmachine.RealCorpusScaleAcceptanceTest.main](dumbmachine-RealCorpusScaleAcceptanceTest-classdumbmachine-1-1-real-co-0e92277802.md)
- static void dumbmachine.RealCorpusScaleAcceptanceTest.main(String\[\] args) — snapshot line 57
  - References: [dumbmachine.learning.ActiveSweep.ActiveSweep](dumbmachine-learning-ActiveSweep-classdumbmachine-1-1learning-1-1-acti-8b4395de16.md), [dumbmachine.RealCorpusScaleAcceptanceTest.check](dumbmachine-RealCorpusScaleAcceptanceTest-classdumbmachine-1-1-real-co-0e92277802.md), [dumbmachine.learning.CorpusBootstrap.CorpusBootstrap](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.corpus.CorpusImporter.CorpusImporter](dumbmachine-corpus-CorpusImporter-classdumbmachine-1-1corpus-1-1-corpu-9c0b04e255.md), [dumbmachine.telemetry.LiveTelemetry.count](dumbmachine-telemetry-LiveTelemetry-classdumbmachine-1-1telemetry-1-1--df411f967e.md), [dumbmachine.learning.CorpusBootstrap.CRITERION](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.learning.CorpusBootstrap.DEFAULT\_WINDOW\_MILLIS](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.RealCorpusScaleAcceptanceTest.generateCorpus](dumbmachine-RealCorpusScaleAcceptanceTest-classdumbmachine-1-1-real-co-0e92277802.md), [dumbmachine.learning.LearningContext.LearningContext](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md), [dumbmachine.oracle.Json.number](dumbmachine-oracle-Json-classdumbmachine-1-1oracle-1-1-json-814c68e2dd.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.oracle.Json.object](dumbmachine-oracle-Json-classdumbmachine-1-1oracle-1-1-json-814c68e2dd.md), [dumbmachine.telemetry.LiveTelemetry.OK](dumbmachine-telemetry-LiveTelemetry-classdumbmachine-1-1telemetry-1-1--df411f967e.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.oracle.Json.parse](dumbmachine-oracle-Json-classdumbmachine-1-1oracle-1-1-json-814c68e2dd.md), [dumbmachine.telemetry.SessionTelemetry.path](dumbmachine-telemetry-SessionTelemetry-classdumbmachine-1-1telemetry-1-8e5ca0db38.md), [dumbmachine.RealCorpusScaleAcceptanceTest.progressCounter](dumbmachine-RealCorpusScaleAcceptanceTest-classdumbmachine-1-1-real-co-0e92277802.md), [dumbmachine.learning.RuleInformedSweepModel.RuleInformedSweepModel](dumbmachine-learning-RuleInformedSweepModel-classdumbmachine-1-1learni-fba4aecc7b.md), [dumbmachine.RealCorpusScaleAcceptanceTest.SENTENCES](dumbmachine-RealCorpusScaleAcceptanceTest-classdumbmachine-1-1-real-co-0e92277802.md), [dumbmachine.telemetry.LiveTelemetry.snapshot](dumbmachine-telemetry-LiveTelemetry-classdumbmachine-1-1telemetry-1-1--df411f967e.md), [dumbmachine.telemetry.LiveTelemetry.stageBegin](dumbmachine-telemetry-LiveTelemetry-classdumbmachine-1-1telemetry-1-1--df411f967e.md), [dumbmachine.telemetry.LiveTelemetry.stageEnd](dumbmachine-telemetry-LiveTelemetry-classdumbmachine-1-1telemetry-1-1--df411f967e.md), [dumbmachine.telemetry.LiveTelemetry.start](dumbmachine-telemetry-LiveTelemetry-classdumbmachine-1-1telemetry-1-1--df411f967e.md), [dumbmachine.telemetry.SessionTelemetry.start](dumbmachine-telemetry-SessionTelemetry-classdumbmachine-1-1telemetry-1-8e5ca0db38.md), [dumbmachine.persistence.Sql.STATEMENTS](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.oracle.Json.text](dumbmachine-oracle-Json-classdumbmachine-1-1oracle-1-1-json-814c68e2dd.md), [dumbmachine.RealCorpusScaleAcceptanceTest.TOKENS\_PER\_SENTENCE](dumbmachine-RealCorpusScaleAcceptanceTest-classdumbmachine-1-1-real-co-0e92277802.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md), [dumbmachine.persistence.Sql.TRANSACTIONS](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.RealCorpusScaleAcceptanceTest.VOCAB](dumbmachine-RealCorpusScaleAcceptanceTest-classdumbmachine-1-1-real-co-0e92277802.md), [dumbmachine.RealCorpusScaleAcceptanceTest.WINDOW](dumbmachine-RealCorpusScaleAcceptanceTest-classdumbmachine-1-1-real-co-0e92277802.md)
