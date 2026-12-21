<!-- Ratchet generated index; do not edit. -->
# dumbmachine::learning::QueryStore

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/learning/QueryStore.java](../../../../src/main/java/dumbmachine/learning/QueryStore.java) (snapshot line 16)

Durable one-hole substitution queries (plan Section 2.2). A query is rooted in any exact source structure (sentence, source span, conversation contribution, or co
...\[excerpt omitted\]...
s are validated against the origin material at creation. Queries are machine-extracted from corpus structures; never author-invented.

Doxygen XML: [classdumbmachine\_1\_1learning\_1\_1\_query\_store.xml](../../doxygen/xml/classdumbmachine_1_1learning_1_1_query_store.xml)

## Related documentation

- [Integration completion — call-path audit & implementation checklist](../../../INTEGRATION_AUDIT.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [queries](../database/queries-07193df400.md) — source line 9
- [sentences](../database/sentences-523411ab0c.md) — source line 38
- [source\_spans](../database/source-spans-15ecec5dbc.md) — source line 39
- [chat\_messages](../database/chat-messages-5346bab86a.md) — source line 40
- [fragments](../database/fragments-d1525eb2d2.md) — source line 41
- [dm\_v2\_queries](../database/dm-v2-queries-bd0cf395ff.md) — source line 46
- [tokens](../database/tokens-c51e455b41.md) — source line 106

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/ActiveSweepScaleTest.java](../../../../src/test/java/dumbmachine/ActiveSweepScaleTest.java) — line 38
- [src/test/java/dumbmachine/ActiveSweepTest.java](../../../../src/test/java/dumbmachine/ActiveSweepTest.java) — line 35
- [src/test/java/dumbmachine/CorpusBootstrapTest.java](../../../../src/test/java/dumbmachine/CorpusBootstrapTest.java) — line 53
- [src/test/java/dumbmachine/OnlineLearningTest.java](../../../../src/test/java/dumbmachine/OnlineLearningTest.java) — line 109
- [src/test/java/dumbmachine/QuerySubstrateTest.java](../../../../src/test/java/dumbmachine/QuerySubstrateTest.java) — line 37
- [src/test/java/dumbmachine/RuleTaskCorrectnessTest.java](../../../../src/test/java/dumbmachine/RuleTaskCorrectnessTest.java) — line 37
- [src/test/java/dumbmachine/RuleTaskTest.java](../../../../src/test/java/dumbmachine/RuleTaskTest.java) — line 35

## Members

- final Connection dumbmachine.learning.QueryStore.c — snapshot line 23
  - Referenced by: [dumbmachine.learning.QueryStore.applicable](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.learning.QueryStore.create](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.learning.QueryStore.fragmentMaterial](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.learning.QueryStore.get](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.learning.QueryStore.originMaterial](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.learning.QueryStore.QueryStore](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md)
- record dumbmachine.learning.QueryStore.Query(long id, String contextKey, Kind kind, OriginType originType, long originId, Integer holeStart, Integer holeEnd, int slotMin, int slotMax, String criterion, String oracleVersion) — snapshot line 19
  - Referenced by: [dumbmachine.learning.QueryStore.applicable](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.learning.QueryStore.get](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.learning.QueryStore.isProvenance](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.learning.QueryStore.row](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.learning.QueryStore.substituteBytes](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md)
- dumbmachine.learning.QueryStore.QueryStore(Connection c) — snapshot line 24
  - References: [dumbmachine.learning.QueryStore.c](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md)
  - Referenced by: [dumbmachine.constraints.MachineCompose.build](dumbmachine-constraints-MachineCompose-classdumbmachine-1-1constraints-341ad294e2.md), [dumbmachine.learning.ActiveSweep.dispatchBatch](dumbmachine-learning-ActiveSweep-classdumbmachine-1-1learning-1-1-acti-8b4395de16.md), [dumbmachine.ActiveSweepScaleTest.main](dumbmachine-ActiveSweepScaleTest-classdumbmachine-1-1-active-sweep-sca-0433cd6afc.md), [dumbmachine.ActiveSweepTest.main](dumbmachine-ActiveSweepTest-classdumbmachine-1-1-active-sweep-test-ded3bb6a3c.md), [dumbmachine.CorpusBootstrapTest.main](dumbmachine-CorpusBootstrapTest-classdumbmachine-1-1-corpus-bootstrap--faf208ef28.md), [dumbmachine.OnlineLearningTest.main](dumbmachine-OnlineLearningTest-classdumbmachine-1-1-online-learning-te-69419195b1.md), [dumbmachine.QuerySubstrateTest.main](dumbmachine-QuerySubstrateTest-classdumbmachine-1-1-query-substrate-te-03d31ca9f4.md), [dumbmachine.RuleTaskCorrectnessTest.main](dumbmachine-RuleTaskCorrectnessTest-classdumbmachine-1-1-rule-task-cor-ad0a259c13.md), [dumbmachine.RuleTaskTest.main](dumbmachine-RuleTaskTest-classdumbmachine-1-1-rule-task-test-ed02d23983.md), [dumbmachine.learning.OnlineMaterializer.OnlineMaterializer](dumbmachine-learning-OnlineMaterializer-classdumbmachine-1-1learning-1-46df4450a4.md)
- String dumbmachine.learning.QueryStore.originMaterial(OriginType type, long originId) — snapshot line 27
  - Authoritative exact material of an origin structure (the byte-exact source of truth for holes).
  - References: [dumbmachine.learning.QueryStore.c](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.learning.QueryStore.originSql](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.learning.QueryStore.isProvenance](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.learning.OnlineMaterializer.materialize](dumbmachine-learning-OnlineMaterializer-classdumbmachine-1-1learning-1-46df4450a4.md), [dumbmachine.learning.QueryStore.substituteBytes](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.learning.QueryStore.validateHole](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md)
- Query dumbmachine.learning.QueryStore.get(long id) — snapshot line 45
  - References: [dumbmachine.learning.QueryStore.c](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.learning.QueryStore.Query](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.learning.QueryStore.row](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md)
- int dumbmachine.learning.QueryStore.validateHole(OriginType type, long originId, Integer holeStart, Integer holeEnd) — snapshot line 56
  - Validate a hole against the origin's exact material. Returns the byte length of the material. Explicit offsets are required: a whole-material hole is (0, len) (plan §2.2), which also keeps the UNIQUE dedup exact under SQLite's distinct-NULL semantics.
  - References: [dumbmachine.learning.QueryStore.originMaterial](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md)
  - Referenced by: [dumbmachine.learning.QueryStore.create](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md)
- long dumbmachine.learning.QueryStore.create(String contextKey, Kind kind, OriginType originType, long originId, Integer holeStart, Integer holeEnd, int slotMin, int slotMax, String criterion, String oracleVersion) — snapshot line 66
  - References: [dumbmachine.learning.QueryStore.c](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.learning.QueryStore.kindSql](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.transaction](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.learning.QueryStore.validateHole](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md)
  - Referenced by: [dumbmachine.learning.OnlineMaterializer.materialize](dumbmachine-learning-OnlineMaterializer-classdumbmachine-1-1learning-1-46df4450a4.md)
- String dumbmachine.learning.QueryStore.substitute(long queryId, String fragmentMaterial) — snapshot line 87
  - Byte-exact substitution: origin\[0,holeStart) + fragment material + origin\[holeEnd,).
  - References: [dumbmachine.learning.QueryStore.fragmentMaterial](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.learning.QueryStore.substituteBytes](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md)
- byte\[\] dumbmachine.learning.QueryStore.substituteBytes(long queryId, String fragmentMaterial) — snapshot line 90
  - References: [dumbmachine.learning.QueryStore.fragmentMaterial](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.learning.QueryStore.originMaterial](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.learning.QueryStore.Query](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md)
  - Referenced by: [dumbmachine.learning.QueryStore.substitute](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md)
- String dumbmachine.learning.QueryStore.fragmentMaterial(long fragmentId) — snapshot line 115
  - Exact material of a fragment (its authoritative surface).
  - References: [dumbmachine.learning.QueryStore.c](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.learning.QueryStore.isProvenance](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.learning.QueryStore.substitute](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.learning.QueryStore.substituteBytes](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md)
- boolean dumbmachine.learning.QueryStore.isProvenance(long queryId, long fragmentId) — snapshot line 124
  - True when the fragment's exact material is exactly the origin's own material at the hole — byte-for-byte provenance evidence that substituting it reproduces the origin exactly.
  - References: [dumbmachine.learning.QueryStore.fragmentMaterial](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.learning.QueryStore.originMaterial](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.learning.QueryStore.Query](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md)
- boolean dumbmachine.learning.QueryStore.applicable(long queryId, long fragmentId) — snapshot line 134
  - Whether a fragment is within the query's applicable span size window (\[slot\_min,slot\_max\] tokens).
  - References: [dumbmachine.learning.QueryStore.c](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.learning.QueryStore.Query](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md)
- static String dumbmachine.learning.QueryStore.originSql(OriginType type) — snapshot line 36
  - Referenced by: [dumbmachine.learning.QueryStore.originMaterial](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md)
- static Query dumbmachine.learning.QueryStore.row(ResultSet r) — snapshot line 143
  - References: [dumbmachine.learning.QueryStore.kindOf](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.learning.QueryStore.Query](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md)
  - Referenced by: [dumbmachine.learning.QueryStore.get](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md)
- static String dumbmachine.learning.QueryStore.kindSql(Kind k) — snapshot line 151
  - Persisted kind values are the lowercase enum name with hyphens for multi-word kinds (schema CHECK uses 'rule-target' , not the enum's rule\_target ).
  - References: [dumbmachine.learning.QueryStore.Kind.RULE\_TARGET](dumbmachine-learning-QueryStore-Kind-enumdumbmachine-1-1learning-1-1-q-4ba01798a6.md)
  - Referenced by: [dumbmachine.learning.QueryStore.create](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md)
- static Kind dumbmachine.learning.QueryStore.kindOf(String s) — snapshot line 152
  - References: [dumbmachine.learning.QueryStore.Kind.RULE\_TARGET](dumbmachine-learning-QueryStore-Kind-enumdumbmachine-1-1learning-1-1-q-4ba01798a6.md)
  - Referenced by: [dumbmachine.learning.QueryStore.row](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md)
- static int\[\] dumbmachine.learning.QueryStore.tokenByteSpan(String material, int from, int to) — snapshot line 107
  - Byte offsets (UTF-8) of tokens \[from,to) in the exact material, in tokenize order.
  - References: [dumbmachine.corpus.Tokenizer.tokenByteSpans](dumbmachine-corpus-Tokenizer-classdumbmachine-1-1corpus-1-1-tokenizer-84f32f9365.md)
  - Referenced by: [dumbmachine.ActiveSweepScaleTest.main](dumbmachine-ActiveSweepScaleTest-classdumbmachine-1-1-active-sweep-sca-0433cd6afc.md), [dumbmachine.ActiveSweepTest.main](dumbmachine-ActiveSweepTest-classdumbmachine-1-1-active-sweep-test-ded3bb6a3c.md), [dumbmachine.QuerySubstrateTest.main](dumbmachine-QuerySubstrateTest-classdumbmachine-1-1-query-substrate-te-03d31ca9f4.md), [dumbmachine.RuleTaskCorrectnessTest.main](dumbmachine-RuleTaskCorrectnessTest-classdumbmachine-1-1-rule-task-cor-ad0a259c13.md), [dumbmachine.RuleTaskTest.main](dumbmachine-RuleTaskTest-classdumbmachine-1-1-rule-task-test-ed02d23983.md)
