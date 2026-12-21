<!-- Ratchet generated index; do not edit. -->
# dumbmachine::discovery::DiscoveryMain

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/discovery/DiscoveryMain.java](../../../../src/main/java/dumbmachine/discovery/DiscoveryMain.java) (snapshot line 31)

Headless JSON-lines discovery process for the Gate H bridge (dumbmachine side). Exposes the ONE fragment/color/rule machinery to an external director through a go
...\[excerpt omitted\]...
 path; else memory), corpus (install the checked-in corpus seed), recognize, generate, children, choose, promote, stats, hello, exit.

Doxygen XML: [classdumbmachine\_1\_1discovery\_1\_1\_discovery\_main.xml](../../doxygen/xml/classdumbmachine_1_1discovery_1_1_discovery_main.xml)

## Related documentation

(none found)

## SQL object mentions in current source

- [hypotheses](../database/hypotheses-3eb74861c9.md) — source line 19
- [discovery\_decisions](../database/discovery-decisions-3bde1c2d1f.md) — source line 22
- [colors](../database/colors-5f40adcebb.md) — source line 25
- [fragments](../database/fragments-d1525eb2d2.md) — source line 25
- [derivations](../database/derivations-4008117351.md) — source line 171

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/DiscoveryTest.java](../../../../src/test/java/dumbmachine/DiscoveryTest.java) — line 4

## Members

- Connection dumbmachine.discovery.DiscoveryMain.c — snapshot line 32
  - Referenced by: [dumbmachine.discovery.DiscoveryMain.closeDb](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.discovery.DiscoveryMain.count](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.discovery.DiscoveryMain.decision](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.discovery.DiscoveryMain.handleLine](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.discovery.DiscoveryMain.requireConnection](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
- final Map\<String,Map\<Integer,Discovery.Decision\> \> dumbmachine.discovery.DiscoveryMain.pending — snapshot line 33
  - Referenced by: [dumbmachine.discovery.DiscoveryMain.decision](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.discovery.DiscoveryMain.handleLine](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
- boolean dumbmachine.discovery.DiscoveryMain.closed — snapshot line 34
  - Referenced by: [dumbmachine.discovery.DiscoveryMain.requireOpen](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
- final Mechanics.Bounds dumbmachine.discovery.DiscoveryMain.DEFAULT\_BOUNDS — snapshot line 36
  - Referenced by: [dumbmachine.discovery.DiscoveryMain.handleLine](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
- final Duration dumbmachine.discovery.DiscoveryMain.OP\_TIMEOUT — snapshot line 37
  - Referenced by: [dumbmachine.discovery.DiscoveryMain.handleLine](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
- String dumbmachine.discovery.DiscoveryMain.handleLine(String line) — snapshot line 41
  - References: [dumbmachine.discovery.Discovery.advance](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.DiscoveryMain.c](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.discovery.Discovery.childBranches](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.DiscoveryMain.closeDb](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.discovery.Discovery.corpusWords](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.DiscoveryMain.count](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.discovery.DiscoveryMain.decision](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.discovery.DiscoveryMain.DEFAULT\_BOUNDS](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.discovery.DiscoveryMain.err](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.discovery.Discovery.generationBranches](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.DiscoveryMain.handleLine](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.discovery.Discovery.installCorpus](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.generation.Mechanics.Mechanics](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.persistence.Database.memory](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.discovery.DiscoveryMain.ok](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.discovery.DiscoveryMain.OP\_TIMEOUT](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.discovery.DiscoveryMain.optLong](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.discovery.DiscoveryMain.optString](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.generation.Mechanics.Parse](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.oracle.Json.parse](dumbmachine-oracle-Json-classdumbmachine-1-1oracle-1-1-json-814c68e2dd.md), [dumbmachine.discovery.DiscoveryMain.pending](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.discovery.Discovery.promoteMembership](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.recognitionChildren](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.recognitionHypotheses](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.generation.Mechanics.RecognizeRequest](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.discovery.DiscoveryMain.reqLong](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.generation.Generator.Request](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.discovery.DiscoveryMain.requireConnection](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.discovery.DiscoveryMain.requireOpen](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.persistence.Database.SCHEMA\_VERSION](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.discovery.DiscoveryMain.scoreAt](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.discovery.DiscoveryMain.text](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.oracle.Json.text](dumbmachine-oracle-Json-classdumbmachine-1-1oracle-1-1-json-814c68e2dd.md)
  - Referenced by: [dumbmachine.discovery.DiscoveryMain.handleLine](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
- String dumbmachine.discovery.DiscoveryMain.decision(String op, Discovery.Decision d) — snapshot line 187
  - References: [dumbmachine.discovery.DiscoveryMain.c](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.discovery.DiscoveryMain.ok](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.discovery.DiscoveryMain.pending](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
  - Referenced by: [dumbmachine.discovery.DiscoveryMain.handleLine](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
- void dumbmachine.discovery.DiscoveryMain.requireOpen() — snapshot line 206
  - References: [dumbmachine.discovery.DiscoveryMain.closed](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
  - Referenced by: [dumbmachine.discovery.DiscoveryMain.handleLine](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.discovery.DiscoveryMain.requireConnection](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
- void dumbmachine.discovery.DiscoveryMain.requireConnection() — snapshot line 209
  - References: [dumbmachine.discovery.DiscoveryMain.c](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.discovery.DiscoveryMain.requireOpen](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
  - Referenced by: [dumbmachine.discovery.DiscoveryMain.handleLine](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
- void dumbmachine.discovery.DiscoveryMain.closeDb() — snapshot line 213
  - References: [dumbmachine.discovery.DiscoveryMain.c](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
  - Referenced by: [dumbmachine.discovery.DiscoveryMain.handleLine](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
- long dumbmachine.discovery.DiscoveryMain.count(String sql, String arg) — snapshot line 216
  - References: [dumbmachine.discovery.DiscoveryMain.c](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.discovery.DiscoveryMain.handleLine](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
- static double dumbmachine.discovery.DiscoveryMain.scoreAt(List\< Object \> scores, int i) — snapshot line 224
  - References: [dumbmachine.discovery.DiscoveryMain.scoreAt](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
  - Referenced by: [dumbmachine.discovery.DiscoveryMain.handleLine](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.discovery.DiscoveryMain.scoreAt](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
- static String dumbmachine.discovery.DiscoveryMain.text(Map\<?,?\> m, String key) — snapshot line 231
  - Referenced by: [dumbmachine.discovery.DiscoveryMain.handleLine](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
- static String dumbmachine.discovery.DiscoveryMain.optString(Map\<?,?\> m, String key) — snapshot line 236
  - Referenced by: [dumbmachine.discovery.DiscoveryMain.handleLine](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
- static long dumbmachine.discovery.DiscoveryMain.reqLong(Map\<?,?\> m, String key) — snapshot line 240
  - Referenced by: [dumbmachine.discovery.DiscoveryMain.handleLine](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
- static long dumbmachine.discovery.DiscoveryMain.optLong(Map\<?,?\> m, String key, long def) — snapshot line 245
  - Referenced by: [dumbmachine.discovery.DiscoveryMain.handleLine](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
- static String dumbmachine.discovery.DiscoveryMain.ok(String op, Map\< String, Object \> extra) — snapshot line 249
  - References: [dumbmachine.discovery.JsonOut.write](dumbmachine-discovery-JsonOut-classdumbmachine-1-1discovery-1-1-json-o-89b33af1ba.md)
  - Referenced by: [dumbmachine.discovery.DiscoveryMain.decision](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.discovery.DiscoveryMain.handleLine](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
- static String dumbmachine.discovery.DiscoveryMain.err(String message) — snapshot line 256
  - References: [dumbmachine.discovery.JsonOut.write](dumbmachine-discovery-JsonOut-classdumbmachine-1-1discovery-1-1-json-o-89b33af1ba.md)
  - Referenced by: [dumbmachine.discovery.DiscoveryMain.handleLine](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
- static void dumbmachine.discovery.DiscoveryMain.main(String\[\] args) — snapshot line 262
  - JSON-lines over stdio: one request per line in, one response per line out.
