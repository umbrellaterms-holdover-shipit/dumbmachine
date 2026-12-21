<!-- Ratchet generated index; do not edit. -->
# dumbmachine::author::CoordinatorAuthor

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/author/CoordinatorAuthor.java](../../../../src/main/java/dumbmachine/author/CoordinatorAuthor.java) (snapshot line 14)

Production theory-author hook for the LearningCoordinator : calls the configured provider with the machine-defined brief (target color + evidence + capability sur
...\[excerpt omitted\]...
(budgeted, ledgered) before any parsing, so malformed or off-target rules fail honestly at scoring/promotion and never mutate a head.

Doxygen XML: [classdumbmachine\_1\_1author\_1\_1\_coordinator\_author.xml](../../doxygen/xml/classdumbmachine_1_1author_1_1_coordinator_author.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [settings](../database/settings-cde0fb0dec.md) — source line 6

## Tests mentioning this source symbol

(none found)

## Members

- final Connection dumbmachine.author.CoordinatorAuthor.c — snapshot line 15
  - Referenced by: [dumbmachine.author.CoordinatorAuthor.call](dumbmachine-author-CoordinatorAuthor-classdumbmachine-1-1author-1-1-co-11671b55a4.md), [dumbmachine.author.CoordinatorAuthor.CoordinatorAuthor](dumbmachine-author-CoordinatorAuthor-classdumbmachine-1-1author-1-1-co-11671b55a4.md)
- dumbmachine.author.CoordinatorAuthor.CoordinatorAuthor(Connection c) — snapshot line 16
  - References: [dumbmachine.author.CoordinatorAuthor.c](dumbmachine-author-CoordinatorAuthor-classdumbmachine-1-1author-1-1-co-11671b55a4.md)
- CompositionRule dumbmachine.author.CoordinatorAuthor.call(RuleTaskService.Brief brief) — snapshot line 19
  - References: [dumbmachine.author.AuthorStore.AuthorStore](dumbmachine-author-AuthorStore-classdumbmachine-1-1author-1-1-author-s-81c8466608.md), [dumbmachine.author.CoordinatorAuthor.c](dumbmachine-author-CoordinatorAuthor-classdumbmachine-1-1author-1-1-co-11671b55a4.md), [dumbmachine.author.OpenRouterAuthor.OpenRouterAuthor](dumbmachine-author-OpenRouterAuthor-classdumbmachine-1-1author-1-1-ope-03d33e26d9.md)
