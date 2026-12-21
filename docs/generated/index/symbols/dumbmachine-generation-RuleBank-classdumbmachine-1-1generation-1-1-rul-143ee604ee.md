<!-- Ratchet generated index; do not edit. -->
# dumbmachine::generation::RuleBank

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/generation/RuleBank.java](../../../../src/main/java/dumbmachine/generation/RuleBank.java) (snapshot line 12)

Parses the executable rules of a sealed version into one ordered bank. Generation, recognition and completion all read the SAME rule representation from the SAME 
...\[excerpt omitted\]...
quence text are sealed typed-era artifacts from the retired engine and remain readable but are not executable on the unified surface.

Doxygen XML: [classdumbmachine\_1\_1generation\_1\_1\_rule\_bank.xml](../../doxygen/xml/classdumbmachine_1_1generation_1_1_rule_bank.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [artifacts](../database/artifacts-0f50505ce2.md) — source line 10
- [productions](../database/productions-1754e706ee.md) — source line 21
- [version\_productions](../database/version-productions-dc40c785fe.md) — source line 21

## Tests mentioning this source symbol

(none found)

## Members

- record dumbmachine.generation.RuleBank.Bank(List\< CompositionRule \> rules, Map\< Long, CompositionRule \> byId) — snapshot line 13
  - References: [dumbmachine.generation.RuleBank.Bank](dumbmachine-generation-RuleBank-classdumbmachine-1-1generation-1-1-rul-143ee604ee.md)
  - Referenced by: [dumbmachine.generation.RuleBank.Bank](dumbmachine-generation-RuleBank-classdumbmachine-1-1generation-1-1-rul-143ee604ee.md), [dumbmachine.generation.RuleBank.load](dumbmachine-generation-RuleBank-classdumbmachine-1-1generation-1-1-rul-143ee604ee.md)
- dumbmachine.generation.RuleBank.RuleBank() — snapshot line 16
- static Bank dumbmachine.generation.RuleBank.load(Connection c, long version, Set\< Long \> excludedRules) — snapshot line 17
  - References: [dumbmachine.generation.RuleBank.Bank](dumbmachine-generation-RuleBank-classdumbmachine-1-1generation-1-1-rul-143ee604ee.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.learning.LearningCoordinator.buildModel](dumbmachine-learning-LearningCoordinator-classdumbmachine-1-1learning--5ad9534eb1.md), [dumbmachine.generation.Mechanics.completeInternal](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.ui.SweepView.contextConfig](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md), [dumbmachine.generation.Generator.generate](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.generation.Mechanics.loadReservoir](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.generation.SentenceGenerator.minSentenceTokens](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md), [dumbmachine.learning.CoordinatorRuntime.model](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md), [dumbmachine.generation.Mechanics.recognizeInternal](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.generation.SentenceGenerator.sentenceColor](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md)
