<!-- Ratchet generated index; do not edit. -->
# dumbmachine::DiscoveryTest

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/test/java/dumbmachine/DiscoveryTest.java](../../../../src/test/java/dumbmachine/DiscoveryTest.java) (snapshot line 20)

Gate H bridge (DumbMachine side): the additive externally-guidable discovery interface over the ONE fragment/color/rule machinery. Real imported English corpus, r
...\[excerpt omitted\]...
nce, genuine membership promotion, and the headless JSON-lines protocol. Pure Java + native CLIPS worker; no mock, no provider calls.

Doxygen XML: [classdumbmachine\_1\_1\_discovery\_test.xml](../../doxygen/xml/classdumbmachine_1_1_discovery_test.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [hypotheses](../database/hypotheses-3eb74861c9.md) — source line 14
- [derivations](../database/derivations-4008117351.md) — source line 16
- [discovery\_decisions](../database/discovery-decisions-3bde1c2d1f.md) — source line 18
- [colors](../database/colors-5f40adcebb.md) — source line 140
- [fragments](../database/fragments-d1525eb2d2.md) — source line 148
- [version\_memberships](../database/version-memberships-50583d2c85.md) — source line 152
- [queries](../database/queries-07193df400.md) — source line 195

## Tests mentioning this source symbol

(none found)

## Members

- final Duration dumbmachine.DiscoveryTest.TIMEOUT — snapshot line 22
  - Referenced by: [dumbmachine.DiscoveryTest.generationAndRecursion](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md)
- final Mechanics.Bounds dumbmachine.DiscoveryTest.BOUNDS — snapshot line 23
  - Referenced by: [dumbmachine.DiscoveryTest.corpusAndRecognition](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.DiscoveryTest.parseOf](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md)
- static void dumbmachine.DiscoveryTest.check(boolean v, String m) — snapshot line 21
  - Referenced by: [dumbmachine.DiscoveryTest.corpusAndRecognition](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.DiscoveryTest.generationAndRecursion](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.DiscoveryTest.longIn](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.DiscoveryTest.main](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.DiscoveryTest.promotion](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.DiscoveryTest.protocol](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md)
- static long dumbmachine.DiscoveryTest.first(Connection c, String sql, Object...args) — snapshot line 25
  - References: [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.DiscoveryTest.generationAndRecursion](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.DiscoveryTest.main](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.DiscoveryTest.promotion](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md)
- static long dumbmachine.DiscoveryTest.corpusAndRecognition(Connection c) — snapshot line 28
  - References: [dumbmachine.DiscoveryTest.BOUNDS](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.discovery.Discovery.Candidate](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.DiscoveryTest.check](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.discovery.Discovery.Kind.COLOR\_CHOICE](dumbmachine-discovery-Discovery-Kind-enumdumbmachine-1-1discovery-1-1--f9c8b9a26c.md), [dumbmachine.discovery.Discovery.corpusWords](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.installCorpus](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.generation.Mechanics.Mechanics](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.DiscoveryTest.parseOf](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.discovery.Discovery.recognitionChildren](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.recognitionHypotheses](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.generation.Mechanics.RecognizeRequest](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.generation.Mechanics.STATUS\_VERIFIED](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md)
  - Referenced by: [dumbmachine.DiscoveryTest.main](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md)
- static Mechanics.Parse dumbmachine.DiscoveryTest.parseOf(Connection c, long version, String material, Discovery.Candidate cand) — snapshot line 79
  - References: [dumbmachine.DiscoveryTest.BOUNDS](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.generation.Mechanics.Mechanics](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.generation.Mechanics.Parse](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.generation.Mechanics.RecognizeRequest](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md)
  - Referenced by: [dumbmachine.DiscoveryTest.corpusAndRecognition](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md)
- static long dumbmachine.DiscoveryTest.generationAndRecursion(Connection c, long version) — snapshot line 92
  - References: [dumbmachine.discovery.Discovery.advance](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.DiscoveryTest.check](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.discovery.Discovery.childBranches](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.DiscoveryTest.first](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.discovery.Discovery.Kind.GENERATION\_BRANCH](dumbmachine-discovery-Discovery-Kind-enumdumbmachine-1-1discovery-1-1--f9c8b9a26c.md), [dumbmachine.discovery.Discovery.generationBranches](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.DiscoveryTest.memoCorpus](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.generation.Generator.Request](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.persistence.Sql.string](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.DiscoveryTest.TIMEOUT](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md)
  - Referenced by: [dumbmachine.DiscoveryTest.main](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md)
- static Memo dumbmachine.DiscoveryTest.memoCorpus(Connection c) — snapshot line 138
  - References: [dumbmachine.DiscoveryTest.Memo](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.DiscoveryTest.generationAndRecursion](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.DiscoveryTest.promotion](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md)
- static void dumbmachine.DiscoveryTest.promotion(Connection c, long version) — snapshot line 147
  - References: [dumbmachine.DiscoveryTest.check](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.DiscoveryTest.first](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.DiscoveryTest.memoCorpus](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.discovery.Discovery.promoteMembership](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md)
  - Referenced by: [dumbmachine.DiscoveryTest.main](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md)
- static void dumbmachine.DiscoveryTest.protocol() — snapshot line 157
  - References: [dumbmachine.DiscoveryTest.check](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.DiscoveryTest.longIn](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.persistence.Database.SCHEMA\_VERSION](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md)
  - Referenced by: [dumbmachine.DiscoveryTest.main](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md)
- static long dumbmachine.DiscoveryTest.longIn(String json, String after) — snapshot line 181
  - References: [dumbmachine.DiscoveryTest.check](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md)
  - Referenced by: [dumbmachine.DiscoveryTest.protocol](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md)
- record dumbmachine.DiscoveryTest.Memo(long sent, long past, long pastc, long stem, long rep) — snapshot line 137
  - Referenced by: [dumbmachine.DiscoveryTest.memoCorpus](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md)
- static void dumbmachine.DiscoveryTest.main(String\[\] args) — snapshot line 190
  - References: [dumbmachine.DiscoveryTest.check](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.DiscoveryTest.corpusAndRecognition](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.DiscoveryTest.first](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.DiscoveryTest.generationAndRecursion](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.persistence.Database.memory](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.DiscoveryTest.promotion](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.DiscoveryTest.protocol](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md)
