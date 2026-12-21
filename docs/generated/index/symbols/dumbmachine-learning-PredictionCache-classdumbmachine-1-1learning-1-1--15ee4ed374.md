<!-- Ratchet generated index; do not edit. -->
# dumbmachine::learning::PredictionCache

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/learning/PredictionCache.java](../../../../src/main/java/dumbmachine/learning/PredictionCache.java) (snapshot line 21)

Lazy cache of derived color facts from executable CLASSIFY rules (plan Section 2.4). Predictions are INFERRED, never evidence: absent rows are UNKNOWN (never a la
...\[excerpt omitted\]...
lidate purges stale-hash rows explicitly. No eager classification: facts are derived only for the fragment candidates requested here.

Doxygen XML: [classdumbmachine\_1\_1learning\_1\_1\_prediction\_cache.xml](../../doxygen/xml/classdumbmachine_1_1learning_1_1_prediction_cache.xml)

## Related documentation

- [Integration completion — call-path audit & implementation checklist](../../../INTEGRATION_AUDIT.md)
- [Integration completion correction — 2026-12-19](../../../INTEGRATION_COMPLETION.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [dm\_v2\_predictions](../database/dm-v2-predictions-989c72db61.md) — source line 76
- [version\_memberships](../database/version-memberships-50583d2c85.md) — source line 114

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/ClassificationTest.java](../../../../src/test/java/dumbmachine/ClassificationTest.java) — line 7

## Members

- final Connection dumbmachine.learning.PredictionCache.c — snapshot line 25
  - Referenced by: [dumbmachine.learning.PredictionCache.invalidate](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.learning.PredictionCache.invalidateAll](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.learning.PredictionCache.isObservedInvalid](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.learning.PredictionCache.observedFacts](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.learning.PredictionCache.PredictionCache](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.learning.PredictionCache.predictions](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.learning.PredictionCache.store](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md)
- record dumbmachine.learning.PredictionCache.Derived(long fragmentId, long colorId, long productionId, CompositionRunner.Basis basis, double confidence) — snapshot line 22
  - Referenced by: [dumbmachine.learning.PredictionCache.classify](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md)
- record dumbmachine.learning.PredictionCache.Prediction(long fragmentId, long colorId, CompositionRunner.Basis basis, double confidence) — snapshot line 23
  - Referenced by: [dumbmachine.learning.LearningCoordinator.buildModel](dumbmachine-learning-LearningCoordinator-classdumbmachine-1-1learning--5ad9534eb1.md), [dumbmachine.ui.SweepView.contextConfig](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md), [dumbmachine.learning.CoordinatorRuntime.model](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md), [dumbmachine.learning.PredictionCache.predictions](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md)
- dumbmachine.learning.PredictionCache.PredictionCache(Connection c) — snapshot line 26
  - References: [dumbmachine.learning.PredictionCache.c](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md)
  - Referenced by: [dumbmachine.learning.LearningCoordinator.buildModel](dumbmachine-learning-LearningCoordinator-classdumbmachine-1-1learning--5ad9534eb1.md), [dumbmachine.ui.SweepView.contextConfig](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md), [dumbmachine.ClassificationTest.main](dumbmachine-ClassificationTest-classdumbmachine-1-1-classification-tes-ad50751929.md), [dumbmachine.learning.CoordinatorRuntime.model](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md)
- List\< Derived \> dumbmachine.learning.PredictionCache.classify(String contextKey, long versionId, String rulesHash, List\< CompositionRule \> rules, long fragmentId, String material, Map\< Long, Double \> ruleConfidence, Map\< Long, List\< Long \> \> derivedBy, int cap, Duration timeout) — snapshot line 51
  - Lazily classify one fragment under the given rule set and version, then store the derived facts in the cache. Observed (non-INVALID) memberships of the fragment u
...\[excerpt omitted\]...
NCE\_CONFLICT (routes that pair to acquisition/recheck). Returns the derived facts; empty when the fragment matches no rule (UNKNOWN).
  - References: [dumbmachine.clips.CompositionRunner.classify](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md), [dumbmachine.learning.PredictionCache.Derived](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.clips.CompositionRunner.Basis.EVIDENCE\_CONFLICT](dumbmachine-clips-CompositionRunner-Basis-enumdumbmachine-1-1clips-1-1-e79cb64eb2.md), [dumbmachine.learning.PredictionCache.isObservedInvalid](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.learning.PredictionCache.observedFacts](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.learning.PredictionCache.rulesHash](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.learning.PredictionCache.store](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md)
- List\< Prediction \> dumbmachine.learning.PredictionCache.predictions(String contextKey, long versionId, String rulesHash, long fragmentId) — snapshot line 74
  - Cached derived facts for one fragment under an exact context+version+rules\_hash key. Rows under any other hash (stale rule set) are never served.
  - References: [dumbmachine.learning.PredictionCache.c](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.learning.PredictionCache.Prediction](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.learning.PredictionCache.rulesHash](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md)
- int dumbmachine.learning.PredictionCache.invalidate(String contextKey, long versionId, String currentHash) — snapshot line 86
  - Invalidate cached predictions for a context+version whose rules set changed: purge rows derived under any hash other than the current one. Old rows stay in quarantine-equivalent history only if re-hashed; here they are removed so a changed rule set can never be confused with its predecessor.
  - References: [dumbmachine.learning.PredictionCache.c](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- int dumbmachine.learning.PredictionCache.invalidateAll(String contextKey, long versionId) — snapshot line 90
  - Invalidate every cached prediction of a context+version (context reset / version change).
  - References: [dumbmachine.learning.PredictionCache.c](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- static String dumbmachine.learning.PredictionCache.rulesHash(List\< CompositionRule \> rules) — snapshot line 30
  - Exact immutable identity of a rule set, in deterministic rule-id order. Any change to the rule set (accepted/competing/refined rule) changes the hash and invalidates the cache.
  - Referenced by: [dumbmachine.learning.LearningCoordinator.buildModel](dumbmachine-learning-LearningCoordinator-classdumbmachine-1-1learning--5ad9534eb1.md), [dumbmachine.learning.PredictionCache.classify](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.ui.SweepView.contextConfig](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md), [dumbmachine.ClassificationTest.main](dumbmachine-ClassificationTest-classdumbmachine-1-1-classification-tes-ad50751929.md), [dumbmachine.learning.CoordinatorRuntime.model](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md), [dumbmachine.learning.PredictionCache.predictions](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.learning.PredictionCache.store](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md)
- static MembershipSource dumbmachine.learning.PredictionCache.statusOf(List\< Prediction \> rows) — snapshot line 42
  - Prediction status for a (fragment,color) pair from cached/derived rows. Empty = UNKNOWN: a missing derivation is not nonmembership (confirmed by the status enum).
  - References: [dumbmachine.learning.MembershipSource.INFERRED](dumbmachine-learning-MembershipSource-enumdumbmachine-1-1learning-1-1--ee67138497.md), [dumbmachine.learning.MembershipSource.UNKNOWN](dumbmachine-learning-MembershipSource-enumdumbmachine-1-1learning-1-1--ee67138497.md)
  - Referenced by: [dumbmachine.ClassificationTest.main](dumbmachine-ClassificationTest-classdumbmachine-1-1-classification-tes-ad50751929.md)
- void dumbmachine.learning.PredictionCache.store(String contextKey, long versionId, String rulesHash, List\< Derived \> derived) — snapshot line 94
  - References: [dumbmachine.learning.PredictionCache.c](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.learning.PredictionCache.rulesHash](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.persistence.Sql.transaction](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.learning.PredictionCache.classify](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md)
- List\< CompositionRunner.Fact \> dumbmachine.learning.PredictionCache.observedFacts(long versionId, long fragmentId) — snapshot line 112
  - References: [dumbmachine.learning.PredictionCache.c](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.clips.CompositionRunner.Fact](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.learning.PredictionCache.classify](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md)
- boolean dumbmachine.learning.PredictionCache.isObservedInvalid(long versionId, long fragmentId, long colorId) — snapshot line 119
  - References: [dumbmachine.learning.PredictionCache.c](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.learning.PredictionCache.classify](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md)
