<!-- Ratchet generated index; do not edit. -->
# dumbmachine::discovery

## Symbols

- [dumbmachine::discovery::Discovery](../symbols/dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md) (class, 17 members) — [src/main/java/dumbmachine/discovery/Discovery.java](../../../../src/main/java/dumbmachine/discovery/Discovery.java)
  - Minimal externally-guidable discovery over the ONE fragment/color/rule machinery (Gate H bridge). The search space is exactly the real machine — nothing here is a
...\[excerpt omitted\]...
verified memberships into a new grammar version via promoteMembership (the genuine learner decision over real versioned memberships).
  - Members: HYPOTHESIS\_CAP, Candidate, Decision, Chosen, Corpus, Discovery, corpusWords, installCorpus, recognitionHypotheses, recognitionChildren, generationBranch, generationBranches, childBranches, advance, promoteMembership, payload, childrenJson
- [dumbmachine::discovery::DiscoveryMain](../symbols/dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md) (class, 19 members) — [src/main/java/dumbmachine/discovery/DiscoveryMain.java](../../../../src/main/java/dumbmachine/discovery/DiscoveryMain.java)
  - Headless JSON-lines discovery process for the Gate H bridge (dumbmachine side). Exposes the ONE fragment/color/rule machinery to an external director through a go
...\[excerpt omitted\]...
 path; else memory), corpus (install the checked-in corpus seed), recognize, generate, children, choose, promote, stats, hello, exit.
  - Members: c, pending, closed, DEFAULT\_BOUNDS, OP\_TIMEOUT, handleLine, decision, requireOpen, requireConnection, closeDb, count, scoreAt, text, optString, reqLong, optLong, ok, err, main
- [dumbmachine::discovery::JsonOut](../symbols/dumbmachine-discovery-JsonOut-classdumbmachine-1-1discovery-1-1-json-o-89b33af1ba.md) (class, 4 members) — [src/main/java/dumbmachine/discovery/JsonOut.java](../../../../src/main/java/dumbmachine/discovery/JsonOut.java)
  - Minimal dependency-free JSON writer for the DiscoveryMain line protocol. The runtime has no general JSON writer ( oracle.Json provides reading and string quoting 
...\[excerpt omitted\]...
ers/booleans/null — exactly what the response envelopes need. Never passed NaN/infinity (finite scores only; non-finite become null).
  - Members: JsonOut, write, emit, emit0

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions

- [colors](../database/colors-5f40adcebb.md)
- [derivation\_children](../database/derivation-children-955f43fdd8.md)
- [derivations](../database/derivations-4008117351.md)
- [discovery\_decisions](../database/discovery-decisions-3bde1c2d1f.md)
- [fragments](../database/fragments-d1525eb2d2.md)
- [hypotheses](../database/hypotheses-3eb74861c9.md)
- [observations](../database/observations-bfc5a6b45b.md)
- [tokens](../database/tokens-c51e455b41.md)
- [version\_memberships](../database/version-memberships-50583d2c85.md)

## Tests mentioning source symbols

- [src/test/java/dumbmachine/DiscoveryTest.java](../../../../src/test/java/dumbmachine/DiscoveryTest.java)
