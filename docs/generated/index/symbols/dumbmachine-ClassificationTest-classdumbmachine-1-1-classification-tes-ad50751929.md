<!-- Ratchet generated index; do not edit. -->
# dumbmachine::ClassificationTest

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/test/java/dumbmachine/ClassificationTest.java](../../../../src/test/java/dumbmachine/ClassificationTest.java) (snapshot line 21)

Phase 3 acceptance (offline, in-memory + real native CLIPS worker): executable CLASSIFY rules on the real CLIPS boundary. Parser rejects free-form predicates and 
...\[excerpt omitted\]...
ange; observed INVALID evidence for a derived pair overrides the basis to EVIDENCE\_CONFLICT; classic COMPOSE semantics are unchanged.

Doxygen XML: [classdumbmachine\_1\_1\_classification\_test.xml](../../doxygen/xml/classdumbmachine_1_1_classification_test.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [fragments](../database/fragments-d1525eb2d2.md) — source line 5
- [colors](../database/colors-5f40adcebb.md) — source line 63
- [derivations](../database/derivations-4008117351.md) — source line 97
- [dm\_v2\_predictions](../database/dm-v2-predictions-989c72db61.md) — source line 132

## Tests mentioning this source symbol

(none found)

## Members

- static void dumbmachine.ClassificationTest.check(boolean ok, String message) — snapshot line 22
  - Referenced by: [dumbmachine.ClassificationTest.close](dumbmachine-ClassificationTest-classdumbmachine-1-1-classification-tes-ad50751929.md), [dumbmachine.ClassificationTest.main](dumbmachine-ClassificationTest-classdumbmachine-1-1-classification-tes-ad50751929.md)
- static void dumbmachine.ClassificationTest.close(double a, double b, double eps, String what) — snapshot line 23
  - References: [dumbmachine.ClassificationTest.check](dumbmachine-ClassificationTest-classdumbmachine-1-1-classification-tes-ad50751929.md)
  - Referenced by: [dumbmachine.ClassificationTest.main](dumbmachine-ClassificationTest-classdumbmachine-1-1-classification-tes-ad50751929.md)
- static boolean dumbmachine.ClassificationTest.rejected(Runnable r) — snapshot line 165
  - Referenced by: [dumbmachine.ClassificationTest.main](dumbmachine-ClassificationTest-classdumbmachine-1-1-classification-tes-ad50751929.md)
- static String dumbmachine.ClassificationTest.deep(int depth) — snapshot line 168
  - Referenced by: [dumbmachine.ClassificationTest.main](dumbmachine-ClassificationTest-classdumbmachine-1-1-classification-tes-ad50751929.md)
- static String dumbmachine.ClassificationTest.manyAtoms(int n) — snapshot line 175
  - Referenced by: [dumbmachine.ClassificationTest.main](dumbmachine-ClassificationTest-classdumbmachine-1-1-classification-tes-ad50751929.md)
- static void dumbmachine.ClassificationTest.main(String\[\] args) — snapshot line 25
  - References: [dumbmachine.ClassificationTest.check](dumbmachine-ClassificationTest-classdumbmachine-1-1-classification-tes-ad50751929.md), [dumbmachine.clips.CompositionRunner.classify](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md), [dumbmachine.ClassificationTest.close](dumbmachine-ClassificationTest-classdumbmachine-1-1-classification-tes-ad50751929.md), [dumbmachine.ClassificationTest.deep](dumbmachine-ClassificationTest-classdumbmachine-1-1-classification-tes-ad50751929.md), [dumbmachine.clips.CompositionRunner.Basis.EVIDENCE\_CONFLICT](dumbmachine-clips-CompositionRunner-Basis-enumdumbmachine-1-1clips-1-1-e79cb64eb2.md), [dumbmachine.clips.CompositionRunner.Fact](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md), [dumbmachine.fragments.Fragments.Fragments](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.production.GrammarStore.GrammarStore](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md), [dumbmachine.production.GrammarStore.State.INVALID](dumbmachine-production-GrammarStore-State-enumdumbmachine-1-1productio-cbdfd76ca6.md), [dumbmachine.ClassificationTest.manyAtoms](dumbmachine-ClassificationTest-classdumbmachine-1-1-classification-tes-ad50751929.md), [dumbmachine.production.GrammarStore.Membership](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md), [dumbmachine.persistence.Database.memory](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.production.GrammarStore.Basis.OBSERVED](dumbmachine-production-GrammarStore-Basis-enumdumbmachine-1-1productio-7144711882.md), [dumbmachine.learning.PredictionCache.PredictionCache](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.ClassificationTest.rejected](dumbmachine-ClassificationTest-classdumbmachine-1-1-classification-tes-ad50751929.md), [dumbmachine.clips.CompositionRunner.Basis.RULE](dumbmachine-clips-CompositionRunner-Basis-enumdumbmachine-1-1clips-1-1-e79cb64eb2.md), [dumbmachine.clips.CompositionRunner.Basis.RULE\_ALTERNATIVE](dumbmachine-clips-CompositionRunner-Basis-enumdumbmachine-1-1clips-1-1-e79cb64eb2.md), [dumbmachine.clips.CompositionRunner.Basis.RULE\_CONFLICT](dumbmachine-clips-CompositionRunner-Basis-enumdumbmachine-1-1clips-1-1-e79cb64eb2.md), [dumbmachine.learning.PredictionCache.rulesHash](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.clips.CompositionRunner.run](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md), [dumbmachine.learning.PredictionCache.statusOf](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.learning.MembershipSource.UNKNOWN](dumbmachine-learning-MembershipSource-enumdumbmachine-1-1learning-1-1--ee67138497.md)
