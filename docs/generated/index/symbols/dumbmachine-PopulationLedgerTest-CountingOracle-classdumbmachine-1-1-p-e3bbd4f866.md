<!-- Ratchet generated index; do not edit. -->
# dumbmachine::PopulationLedgerTest::CountingOracle

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/test-retired/java/dumbmachine/PopulationLedgerTest.java](../../../../src/test-retired/java/dumbmachine/PopulationLedgerTest.java) (snapshot line 19)

Doxygen XML: [classdumbmachine\_1\_1\_population\_ledger\_test\_1\_1\_counting\_oracle.xml](../../doxygen/xml/classdumbmachine_1_1_population_ledger_test_1_1_counting_oracle.xml)

## Related documentation

(none found)

## SQL object mentions in current source

- [reservation\_ledger](../database/reservation-ledger-4ac9612416.md) — source line 87
- [oracle\_attempts](../database/oracle-attempts-a78e69d2a1.md) — source line 152
- [improvement\_sessions](../database/improvement-sessions-75d1338e12.md) — source line 181
- [learners](../database/learners-dc2ae85746.md) — source line 198
- [author\_runs](../database/author-runs-bc9ec52355.md) — source line 291
- [sentences](../database/sentences-523411ab0c.md) — source line 312
- [improvement\_cycles](../database/improvement-cycles-d5e931a50c.md) — source line 328
- [colors](../database/colors-5f40adcebb.md) — source line 334

## Tests mentioning this source symbol

(none found)

## Members

- final String dumbmachine.PopulationLedgerTest.CountingOracle.version — snapshot line 20
  - Referenced by: [dumbmachine.PopulationLedgerTest.CountingOracle.CountingOracle](dumbmachine-PopulationLedgerTest-CountingOracle-classdumbmachine-1-1-p-e3bbd4f866.md), [dumbmachine.PopulationLedgerTest.CountingOracle.judge](dumbmachine-PopulationLedgerTest-CountingOracle-classdumbmachine-1-1-p-e3bbd4f866.md), [dumbmachine.PopulationLedgerTest.CountingOracle.version](dumbmachine-PopulationLedgerTest-CountingOracle-classdumbmachine-1-1-p-e3bbd4f866.md)
- final AtomicInteger dumbmachine.PopulationLedgerTest.CountingOracle.calls — snapshot line 20
  - Referenced by: [dumbmachine.PopulationLedgerTest.CountingOracle.judge](dumbmachine-PopulationLedgerTest-CountingOracle-classdumbmachine-1-1-p-e3bbd4f866.md)
- final long dumbmachine.PopulationLedgerTest.CountingOracle.delayMs — snapshot line 20
  - Referenced by: [dumbmachine.PopulationLedgerTest.CountingOracle.CountingOracle](dumbmachine-PopulationLedgerTest-CountingOracle-classdumbmachine-1-1-p-e3bbd4f866.md), [dumbmachine.PopulationLedgerTest.CountingOracle.judge](dumbmachine-PopulationLedgerTest-CountingOracle-classdumbmachine-1-1-p-e3bbd4f866.md)
- dumbmachine.PopulationLedgerTest.CountingOracle.CountingOracle(String version, long delayMs) — snapshot line 21
  - References: [dumbmachine.PopulationLedgerTest.CountingOracle.delayMs](dumbmachine-PopulationLedgerTest-CountingOracle-classdumbmachine-1-1-p-e3bbd4f866.md), [dumbmachine.PopulationLedgerTest.CountingOracle.version](dumbmachine-PopulationLedgerTest-CountingOracle-classdumbmachine-1-1-p-e3bbd4f866.md)
- String dumbmachine.PopulationLedgerTest.CountingOracle.version() — snapshot line 22
  - References: [dumbmachine.PopulationLedgerTest.CountingOracle.version](dumbmachine-PopulationLedgerTest-CountingOracle-classdumbmachine-1-1-p-e3bbd4f866.md)
- EvidenceStore.Observation dumbmachine.PopulationLedgerTest.CountingOracle.judge(EvidenceStore.Query q) — snapshot line 23
  - References: [dumbmachine.PopulationLedgerTest.CountingOracle.calls](dumbmachine-PopulationLedgerTest-CountingOracle-classdumbmachine-1-1-p-e3bbd4f866.md), [dumbmachine.PopulationLedgerTest.CountingOracle.delayMs](dumbmachine-PopulationLedgerTest-CountingOracle-classdumbmachine-1-1-p-e3bbd4f866.md), [dumbmachine.learning.EvidenceStore.Judgment.INVALID](dumbmachine-learning-EvidenceStore-Judgment-enumdumbmachine-1-1learnin-9436a26b3e.md), [dumbmachine.learning.EvidenceStore.Observation](dumbmachine-learning-EvidenceStore-classdumbmachine-1-1learning-1-1-ev-6776d4aa76.md), [dumbmachine.learning.EvidenceStore.Judgment.VALID](dumbmachine-learning-EvidenceStore-Judgment-enumdumbmachine-1-1learnin-9436a26b3e.md), [dumbmachine.PopulationLedgerTest.CountingOracle.version](dumbmachine-PopulationLedgerTest-CountingOracle-classdumbmachine-1-1-p-e3bbd4f866.md)
