<!-- Ratchet generated index; do not edit. -->
# dumbmachine::discovery::Discovery

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/discovery/Discovery.java](../../../../src/main/java/dumbmachine/discovery/Discovery.java) (snapshot line 36)

Minimal externally-guidable discovery over the ONE fragment/color/rule machinery (Gate H bridge). The search space is exactly the real machine — nothing here is a
...\[excerpt omitted\]...
verified memberships into a new grammar version via promoteMembership (the genuine learner decision over real versioned memberships).

Doxygen XML: [classdumbmachine\_1\_1discovery\_1\_1\_discovery.xml](../../doxygen/xml/classdumbmachine_1_1discovery_1_1_discovery.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [fragments](../database/fragments-d1525eb2d2.md) — source line 5
- [hypotheses](../database/hypotheses-3eb74861c9.md) — source line 18
- [derivations](../database/derivations-4008117351.md) — source line 20
- [discovery\_decisions](../database/discovery-decisions-3bde1c2d1f.md) — source line 27
- [observations](../database/observations-bfc5a6b45b.md) — source line 32
- [tokens](../database/tokens-c51e455b41.md) — source line 223
- [derivation\_children](../database/derivation-children-955f43fdd8.md) — source line 247
- [version\_memberships](../database/version-memberships-50583d2c85.md) — source line 267

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/DiscoveryTest.java](../../../../src/test/java/dumbmachine/DiscoveryTest.java) — line 3

## Members

- final int dumbmachine.discovery.Discovery.HYPOTHESIS\_CAP — snapshot line 75
  - Referenced by: [dumbmachine.discovery.Discovery.recognitionHypotheses](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md)
- record dumbmachine.discovery.Discovery.Candidate(String identity, Kind kind, Map\< String, Object \> payload) — snapshot line 42
  - One externally-visible choice: an identity plus real symbolic payload for the director to score (all symbolic meaning stays in DumbMachine/caller).
  - References: [dumbmachine.discovery.Discovery.Candidate](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.payload](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md)
  - Referenced by: [dumbmachine.discovery.Discovery.Candidate](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.childBranches](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.Chosen](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.DiscoveryTest.corpusAndRecognition](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.discovery.Discovery.generationBranch](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.recognitionChildren](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.recognitionHypotheses](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.ScoreProvider.score](dumbmachine-discovery-Discovery-ScoreProvider-interfacedumbmachine-1-1-cade22c719.md)
- record dumbmachine.discovery.Discovery.Decision(int step, String sessionRef, Kind kind, String description, List\< Candidate \> candidates) — snapshot line 58
  - A real decision: one step of the search with its full candidate set.
  - References: [dumbmachine.discovery.Discovery.Decision](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md)
  - Referenced by: [dumbmachine.discovery.Discovery.advance](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.childBranches](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.Decision](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.generationBranches](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.recognitionChildren](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.recognitionHypotheses](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md)
- record dumbmachine.discovery.Discovery.Chosen(long decisionId, Candidate candidate, double score, boolean guided, long derivationId) — snapshot line 71
  - The persisted outcome of one advance.
  - References: [dumbmachine.discovery.Discovery.Candidate](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.Chosen](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md)
  - Referenced by: [dumbmachine.discovery.Discovery.advance](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.Chosen](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md)
- record dumbmachine.discovery.Discovery.Corpus(long version, long stem, long ed, long ing, long past, long pres, long sent, long pastc, long rep, List\< Long \> stems) — snapshot line 83
  - The installed real small English corpus seed: a new sealed version whose memberships come from the imported word material and whose rules are the authored sequence grammar over the ONE canonical CompositionRule elements (the same shape the whole machine uses).
  - Referenced by: [dumbmachine.discovery.Discovery.installCorpus](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md)
- dumbmachine.discovery.Discovery.Discovery() — snapshot line 77
  - Referenced by: [dumbmachine.discovery.Discovery.corpusWords](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md)
- static List\< String \> dumbmachine.discovery.Discovery.corpusWords() — snapshot line 88
  - The checked-in bridge corpus: real English verb stems plus the -ed/-ing suffix materials, one word per line, # comments allowed. Loaded from the classpath so both the headless process and the tests use the identical real data.
  - References: [dumbmachine.discovery.Discovery.Discovery](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md)
  - Referenced by: [dumbmachine.DiscoveryTest.corpusAndRecognition](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.discovery.DiscoveryMain.handleLine](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
- static Corpus dumbmachine.discovery.Discovery.installCorpus(Connection c, List\< String \> words) — snapshot line 111
  - Import the corpus through the real data path ( Tokenizer#normalize + Fragments#literal ) and author the sequence grammar: past :: stem+"ed", pres :: stem+ "ing", 
...\[excerpt omitted\]...
peting past rule per stem (stem literal + ed slot) so "wed" materials are genuinely ambiguous between the real past and pastc parses.
  - References: [dumbmachine.discovery.Discovery.Corpus](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.fragments.Fragments.Fragments](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.production.GrammarStore.GrammarStore](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md), [dumbmachine.production.GrammarStore.Membership](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md), [dumbmachine.corpus.Tokenizer.normalize](dumbmachine-corpus-Tokenizer-classdumbmachine-1-1corpus-1-1-tokenizer-84f32f9365.md), [dumbmachine.production.GrammarStore.Basis.OBSERVED](dumbmachine-production-GrammarStore-Basis-enumdumbmachine-1-1productio-7144711882.md), [dumbmachine.production.GrammarStore.Rule](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md), [dumbmachine.persistence.Sql.string](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.production.GrammarStore.State.VALID](dumbmachine-production-GrammarStore-State-enumdumbmachine-1-1productio-cbdfd76ca6.md)
  - Referenced by: [dumbmachine.DiscoveryTest.corpusAndRecognition](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.discovery.DiscoveryMain.handleLine](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
- static Decision dumbmachine.discovery.Discovery.recognitionHypotheses(Connection c, long version, String material, Mechanics.Bounds bounds, String sessionRef, int step) — snapshot line 167
  - Recognition decision set: the real ambiguous slot/color choices (hypotheses) for unfamiliar material, or the competing full-coverage parses when the material is verified — both from the real Mechanics chart. Same signature as the machine's own read-only query.
  - References: [dumbmachine.discovery.Discovery.Candidate](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.childrenJson](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.Kind.COLOR\_CHOICE](dumbmachine-discovery-Discovery-Kind-enumdumbmachine-1-1discovery-1-1--f9c8b9a26c.md), [dumbmachine.discovery.Discovery.Decision](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.HYPOTHESIS\_CAP](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.generation.Mechanics.Mechanics](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.discovery.Discovery.payload](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.generation.Mechanics.RecognizeRequest](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.generation.Mechanics.STATUS\_VERIFIED](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md)
  - Referenced by: [dumbmachine.DiscoveryTest.corpusAndRecognition](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.discovery.DiscoveryMain.handleLine](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
- static Decision dumbmachine.discovery.Discovery.recognitionChildren(long version, Mechanics.Parse parse, String sessionRef, int step) — snapshot line 194
  - Recursive recognition decision: the real immediate children of a chosen full-coverage parse. Every child is a real span parse (production, color, verified, exact material) so the external director can decide per level of the parse tree, then descend again.
  - References: [dumbmachine.discovery.Discovery.Candidate](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.Kind.COLOR\_CHOICE](dumbmachine-discovery-Discovery-Kind-enumdumbmachine-1-1discovery-1-1--f9c8b9a26c.md), [dumbmachine.discovery.Discovery.Decision](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.payload](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md)
  - Referenced by: [dumbmachine.DiscoveryTest.corpusAndRecognition](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.discovery.DiscoveryMain.handleLine](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
- static Candidate dumbmachine.discovery.Discovery.generationBranch(Generator.Output o, long version) — snapshot line 219
  - A true generation branch: a real Generator output with an actual persisted derivation.
  - References: [dumbmachine.discovery.Discovery.Candidate](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.Kind.GENERATION\_BRANCH](dumbmachine-discovery-Discovery-Kind-enumdumbmachine-1-1discovery-1-1--f9c8b9a26c.md), [dumbmachine.discovery.Discovery.payload](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md)
  - Referenced by: [dumbmachine.discovery.Discovery.generationBranches](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md)
- static Decision dumbmachine.discovery.Discovery.generationBranches(Connection c, Generator.Request req, long targetColor, String sessionRef, int step, int resultCap) — snapshot line 230
  - Generation decision set: the real bounded Generator outputs for the version, color and request bounds supplied by the director. Every output carries a real persisted derivation id, so a chosen branch is a real, durable, recursively expandable derivation.
  - References: [dumbmachine.discovery.Discovery.Decision](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.Kind.GENERATION\_BRANCH](dumbmachine-discovery-Discovery-Kind-enumdumbmachine-1-1discovery-1-1--f9c8b9a26c.md), [dumbmachine.discovery.Discovery.generationBranch](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.generation.Generator.Generator](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md)
  - Referenced by: [dumbmachine.DiscoveryTest.generationAndRecursion](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.discovery.DiscoveryMain.handleLine](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
- static Decision dumbmachine.discovery.Discovery.childBranches(Connection c, long version, long derivationId, String sessionRef, int step, int resultCap) — snapshot line 251
  - Recursive generation decisions: the real children of a chosen, persisted derivation branch. Because derivations nest (derivation\_children reference child derivati
...\[excerpt omitted\]...
cursive decisions the mandate requires. Literal leaves expose the fragment's ambiguous color choice (its memberships in the version).
  - References: [dumbmachine.discovery.Discovery.Candidate](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.Kind.COLOR\_CHOICE](dumbmachine-discovery-Discovery-Kind-enumdumbmachine-1-1discovery-1-1--f9c8b9a26c.md), [dumbmachine.discovery.Discovery.Decision](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.Kind.GENERATION\_BRANCH](dumbmachine-discovery-Discovery-Kind-enumdumbmachine-1-1discovery-1-1--f9c8b9a26c.md), [dumbmachine.discovery.Discovery.payload](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.stringOrNull](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.DiscoveryTest.generationAndRecursion](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.discovery.DiscoveryMain.handleLine](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
- static Chosen dumbmachine.discovery.Discovery.advance(Connection c, String sessionRef, long version, Decision d, ScoreProvider provider, int chosenIndex, String evidence) — snapshot line 285
  - Advance the bounded search by choosing a candidate from a real decision set. When provider is given and chosenIndex\<0 , candidates are ranked by the external (Gan
...\[excerpt omitted\]...
ided runs are comparable. The choice, rank, score and the director's oracle evidence are persisted in the discovery\_decisions ledger.
  - References: [dumbmachine.discovery.Discovery.Chosen](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.Decision](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.persistence.Sql.insert](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.DiscoveryTest.generationAndRecursion](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.discovery.DiscoveryMain.handleLine](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md)
- static long dumbmachine.discovery.Discovery.promoteMembership(Connection c, long parentVersion, String label, long fragment, long color, String evidence) — snapshot line 314
  - Genuine learner decision over real versioned memberships: fork a new sealed grammar version that promotes the chosen membership as OBSERVED evidence (oracle observation, not a Ganglion reward). Subsequent recognition/generation on the new version sees the promoted knowledge.
  - References: [dumbmachine.production.GrammarStore.GrammarStore](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md), [dumbmachine.production.GrammarStore.Membership](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md), [dumbmachine.production.GrammarStore.Basis.OBSERVED](dumbmachine-production-GrammarStore-Basis-enumdumbmachine-1-1productio-7144711882.md), [dumbmachine.production.GrammarStore.State.VALID](dumbmachine-production-GrammarStore-State-enumdumbmachine-1-1productio-cbdfd76ca6.md)
  - Referenced by: [dumbmachine.discovery.DiscoveryMain.handleLine](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.DiscoveryTest.promotion](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md)
- static Map\< String, Object \> dumbmachine.discovery.Discovery.payload(Object... kv) — snapshot line 156
  - Referenced by: [dumbmachine.discovery.Discovery.Candidate](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.childBranches](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.generationBranch](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.recognitionChildren](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.discovery.Discovery.recognitionHypotheses](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md)
- static List\< Map\< String, Object \> \> dumbmachine.discovery.Discovery.childrenJson(Mechanics.Parse p) — snapshot line 206
  - Referenced by: [dumbmachine.discovery.Discovery.recognitionHypotheses](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md)
