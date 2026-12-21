<!-- Ratchet generated index; do not edit. -->
# dumbmachine::corpus::ArchiveImporter

## Symbols

- [dumbmachine::corpus::ArchiveImporter::SentenceWriter](../symbols/dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md) (class, 12 members) — [src/main/java/dumbmachine/corpus/ArchiveImporter.java](../../../../src/main/java/dumbmachine/corpus/ArchiveImporter.java)
  - Reused prepared statements and bounded lexical cache avoid per-token SQL preparation.
  - Members: split, lookup, insert, addToken, getToken, addAtom, link, cache, SentenceWriter, write, token, close
- [dumbmachine::corpus::ArchiveImporter::State](../symbols/dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md) (class, 10 members) — [src/main/java/dumbmachine/corpus/ArchiveImporter.java](../../../../src/main/java/dumbmachine/corpus/ArchiveImporter.java)
  - Members: source, split, report, messages, duplicates, utterances, added, State, progress, message

## Related documentation

- [Gate G2 — corrected owner handoff (§7)](../../../GATE_G2_OWNER_HANDOFF.md)

## SQL object mentions

- [archive\_message\_occurrences](../database/archive-message-occurrences-1164425447.md)
- [archive\_message\_sentences](../database/archive-message-sentences-9b2a4d95cc.md)
- [archive\_messages](../database/archive-messages-f697724781.md)
- [corpus\_sources](../database/corpus-sources-8e1383afa8.md)
- [fragments](../database/fragments-d1525eb2d2.md)
- [sentence\_tokens](../database/sentence-tokens-8b7076447d.md)
- [sentences](../database/sentences-523411ab0c.md)
- [source\_sentences](../database/source-sentences-2575a68cc2.md)
- [tokens](../database/tokens-c51e455b41.md)

## Tests mentioning source symbols

- [src/test/java/dumbmachine/ArchiveTest.java](../../../../src/test/java/dumbmachine/ArchiveTest.java)
