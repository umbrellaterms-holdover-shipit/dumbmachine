<!-- Ratchet generated index; do not edit. -->
# dumbmachine::corpus

## Symbols

- [dumbmachine::corpus::ArchiveImporter](../symbols/dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md) (class, 11 members) — [src/main/java/dumbmachine/corpus/ArchiveImporter.java](../../../../src/main/java/dumbmachine/corpus/ArchiveImporter.java)
  - Content-addressed messages, source occurrences, sentence-level deduplication and ordered transcript/archive ingestion. The exact contribution text is retained (lossless); role and occurrence order are stable per source.
  - Members: c, Progress, Result, ArchiveImporter, importFile, importMessages, Sentence, digest, fileHash, sha, transcriptHash
- [dumbmachine::corpus::ConversationArchive](../symbols/dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md) (class, 13 members) — [src/main/java/dumbmachine/corpus/ConversationArchive.java](../../../../src/main/java/dumbmachine/corpus/ConversationArchive.java)
  - Read only visible chat text from supported exports, never extract entries onto disk.
  - Members: MAX\_RECORD, MAX\_ENTRY, MAX\_TOTAL, Message, ConversationArchive, read, recognized, visible, object, text, interrupt, nonspace, readObject
- [dumbmachine::corpus::CorpusImporter](../symbols/dumbmachine-corpus-CorpusImporter-classdumbmachine-1-1corpus-1-1-corpu-9c0b04e255.md) (class, 5 members) — [src/main/java/dumbmachine/corpus/CorpusImporter.java](../../../../src/main/java/dumbmachine/corpus/CorpusImporter.java)
  - UTF-8, one utterance per nonblank line. Holdouts never populate the lexicon.
  - Members: c, Result, CorpusImporter, importFile, hash
- [dumbmachine::corpus::FolderImporter](../symbols/dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md) (class, 16 members) — [src/main/java/dumbmachine/corpus/FolderImporter.java](../../../../src/main/java/dumbmachine/corpus/FolderImporter.java)
  - Lossless import of a local source-folder snapshot: exact bytes per file, detected encoding, reversible line segmentation, secret-file exclusion, VCS/build-dir skipping and bounded size. Source folders are snapshot material, not English sentences; vocabulary seeding does not apply.
  - Members: FILE\_MAX, TOTAL\_MAX, COUNT\_MAX, SKIP\_DIRS, c, Progress, Result, FolderImporter, importFolder, secretCount, registerSegments, sliceText, bomLength, walk, manifest, isSecret
- [dumbmachine::corpus::SourceFiles](../symbols/dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md) (class, 22 members) — [src/main/java/dumbmachine/corpus/SourceFiles.java](../../../../src/main/java/dumbmachine/corpus/SourceFiles.java)
  - Lossless source material: exact file bytes, detected encoding, and exact byte-offset spans. Offsets are byte offsets into the stored bytes; slicing a span and dec
...\[excerpt omitted\]...
act material. Segmentation is reversible: the ordered line spans of a file cover \[0,size) contiguously and rejoin to the exact bytes.
  - Members: c, FileRow, Span, Decoded, SourceFiles, file, files, bytes, text, span, segments, sliceBytes, sliceText, registerSpan, registerSpanInTransaction, decode, decodeStrictOr, len, sha256, decodeText, lineRanges
- [dumbmachine::corpus::Tokenizer](../symbols/dumbmachine-corpus-Tokenizer-classdumbmachine-1-1corpus-1-1-tokenizer-84f32f9365.md) (class, 9 members) — [src/main/java/dumbmachine/corpus/Tokenizer.java](../../../../src/main/java/dumbmachine/corpus/Tokenizer.java)
  - Members: TOKEN, SPACE, Token, Tokenizer, normalize, tokenize, render, tokenByteSpans, charToByte
- [dumbmachine::corpus::TranscriptImporter](../symbols/dumbmachine-corpus-TranscriptImporter-classdumbmachine-1-1corpus-1-1-t-9ae1f5b7af.md) (class, 6 members) — [src/main/java/dumbmachine/corpus/TranscriptImporter.java](../../../../src/main/java/dumbmachine/corpus/TranscriptImporter.java)
  - Ordered transcript ingestion with explicit role delimiters. Format (one contribution per marker): a line starting with USER: or ASSISTANT: opens a contribution (o
...\[excerpt omitted\]...
Role delimiters are unambiguous and never leak into stored message text. Contributions are stored in file order with stable ordinals.
  - Members: DELIMITER, c, TranscriptImporter, importFile, parse
- [dumbmachine::corpus::Transcripts](../symbols/dumbmachine-corpus-Transcripts-classdumbmachine-1-1corpus-1-1-transcri-1d1ed7e232.md) (class, 12 members) — [src/main/java/dumbmachine/corpus/Transcripts.java](../../../../src/main/java/dumbmachine/corpus/Transcripts.java)
  - Stable reversible transcript serialization (spec §3.1): ordered contributions with literal participant boundary material, escaping collisions so exact message tex
...\[excerpt omitted\]...
al U+0001 inside a message is doubled, so a single boundary marker can never be forged by message text. restore is the exact inverse.
  - Members: ESC, USER\_BOUNDARY, ASSISTANT\_BOUNDARY, END\_BOUNDARY, Turn, Transcripts, boundary, serialize, serializeTurns, restore, escape, unescape
- [dumbmachine::corpus::Utterances](../symbols/dumbmachine-corpus-Utterances-classdumbmachine-1-1corpus-1-1-utterance-fadf5aa2dc.md) (class, 2 members) — [src/main/java/dumbmachine/corpus/Utterances.java](../../../../src/main/java/dumbmachine/corpus/Utterances.java)
  - Heuristic English sentence segmentation, preserving case and punctuation.
  - Members: Utterances, fromMessage

## Related documentation

- [Audit and removal plan — unified fragment/color/production machine](../../../AUDIT_REMOVAL_PLAN.md)
- [DumbMachine — restore bidirectional learning with executable colors](../../../BIDIRECTIONAL_RULE_LEARNING.md)
- [DumbMachine domain generalization — architecture plan](../../../DOMAIN_GENERALIZATION_PLAN.md)
- [Gate G2 — corrected owner handoff (§7)](../../../GATE_G2_OWNER_HANDOFF.md)
- [Gate G — owner independent testing (historical handoff)](../../../GATE_G_OWNER_TESTING.md)
- [Integration completion — call-path audit & implementation checklist](../../../INTEGRATION_AUDIT.md)
- [Standalone completion: playable online learning and outstanding defects](../../../STANDALONE_ONLINE_LEARNING_COMPLETION.md)
- [Implementation status](../../../STATUS.md)
- [Responsive UI Smoke Test Documentation](../../../ratchet/RESPONSIVE_UI_SMOKE.md)

## SQL object mentions

- [archive\_message\_occurrences](../database/archive-message-occurrences-1164425447.md)
- [archive\_message\_sentences](../database/archive-message-sentences-9b2a4d95cc.md)
- [archive\_messages](../database/archive-messages-f697724781.md)
- [conversations](../database/conversations-5c0dc93918.md)
- [corpus\_sources](../database/corpus-sources-8e1383afa8.md)
- [fragments](../database/fragments-d1525eb2d2.md)
- [queries](../database/queries-07193df400.md)
- [sentence\_tokens](../database/sentence-tokens-8b7076447d.md)
- [sentences](../database/sentences-523411ab0c.md)
- [source\_files](../database/source-files-b2983be8c3.md)
- [source\_sentences](../database/source-sentences-2575a68cc2.md)
- [source\_spans](../database/source-spans-15ecec5dbc.md)
- [tokens](../database/tokens-c51e455b41.md)

## Tests mentioning source symbols

- [src/test-retired/java/dumbmachine/AuthorTest.java](../../../../src/test-retired/java/dumbmachine/AuthorTest.java)
- [src/test-retired/java/dumbmachine/GateD2ScopeTest.java](../../../../src/test-retired/java/dumbmachine/GateD2ScopeTest.java)
- [src/test-retired/java/dumbmachine/GateDLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateDLearningTest.java)
- [src/test-retired/java/dumbmachine/GateESourceTest.java](../../../../src/test-retired/java/dumbmachine/GateESourceTest.java)
- [src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java)
- [src/test-retired/java/dumbmachine/ImprovementTest.java](../../../../src/test-retired/java/dumbmachine/ImprovementTest.java)
- [src/test-retired/java/dumbmachine/MultiLearnerTest.java](../../../../src/test-retired/java/dumbmachine/MultiLearnerTest.java)
- [src/test-retired/java/dumbmachine/PopulationLedgerTest.java](../../../../src/test-retired/java/dumbmachine/PopulationLedgerTest.java)
- [src/test-retired/java/dumbmachine/PopulationTest.java](../../../../src/test-retired/java/dumbmachine/PopulationTest.java)
- [src/test-retired/java/dumbmachine/QuickLearningTest.java](../../../../src/test-retired/java/dumbmachine/QuickLearningTest.java)
- [src/test/java/dumbmachine/ActiveSweepScaleTest.java](../../../../src/test/java/dumbmachine/ActiveSweepScaleTest.java)
- [src/test/java/dumbmachine/ActiveSweepTest.java](../../../../src/test/java/dumbmachine/ActiveSweepTest.java)
- [src/test/java/dumbmachine/ArchiveTest.java](../../../../src/test/java/dumbmachine/ArchiveTest.java)
- [src/test/java/dumbmachine/BenchmarkTest.java](../../../../src/test/java/dumbmachine/BenchmarkTest.java)
- [src/test/java/dumbmachine/ColdStartAcceptanceTest.java](../../../../src/test/java/dumbmachine/ColdStartAcceptanceTest.java)
- [src/test/java/dumbmachine/ContractTest.java](../../../../src/test/java/dumbmachine/ContractTest.java)
- [src/test/java/dumbmachine/CoordinatorContinuousTest.java](../../../../src/test/java/dumbmachine/CoordinatorContinuousTest.java)
- [src/test/java/dumbmachine/CoordinatorTest.java](../../../../src/test/java/dumbmachine/CoordinatorTest.java)
- [src/test/java/dumbmachine/CoordinatorWalk.java](../../../../src/test/java/dumbmachine/CoordinatorWalk.java)
- [src/test/java/dumbmachine/CorpusBootstrapTest.java](../../../../src/test/java/dumbmachine/CorpusBootstrapTest.java)
- [src/test/java/dumbmachine/GateF2ChatTest.java](../../../../src/test/java/dumbmachine/GateF2ChatTest.java)
- [src/test/java/dumbmachine/GateFChatTest.java](../../../../src/test/java/dumbmachine/GateFChatTest.java)
- [src/test/java/dumbmachine/LearningContextTest.java](../../../../src/test/java/dumbmachine/LearningContextTest.java)
- [src/test/java/dumbmachine/PersistenceTest.java](../../../../src/test/java/dumbmachine/PersistenceTest.java)
- [src/test/java/dumbmachine/PopulationCompareTest.java](../../../../src/test/java/dumbmachine/PopulationCompareTest.java)
- [src/test/java/dumbmachine/QuerySubstrateTest.java](../../../../src/test/java/dumbmachine/QuerySubstrateTest.java)
- [src/test/java/dumbmachine/RealCorpusScaleAcceptanceTest.java](../../../../src/test/java/dumbmachine/RealCorpusScaleAcceptanceTest.java)
- [src/test/java/dumbmachine/RecombinationTest.java](../../../../src/test/java/dumbmachine/RecombinationTest.java)
- [src/test/java/dumbmachine/RuleTaskCorrectnessTest.java](../../../../src/test/java/dumbmachine/RuleTaskCorrectnessTest.java)
- [src/test/java/dumbmachine/RuleTaskTest.java](../../../../src/test/java/dumbmachine/RuleTaskTest.java)
- [src/test/java/dumbmachine/SentenceGenerationTest.java](../../../../src/test/java/dumbmachine/SentenceGenerationTest.java)
- [src/test/java/dumbmachine/SourceCorpusTest.java](../../../../src/test/java/dumbmachine/SourceCorpusTest.java)
- [src/test/java/dumbmachine/UnifiedEngineTest.java](../../../../src/test/java/dumbmachine/UnifiedEngineTest.java)
- [src/testfx/java/dumbmachine/GateEUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateEUiSmoke.java)
- [src/testfx/java/dumbmachine/GateFUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateFUiSmoke.java)
- [src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java)
- [src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java)
- [src/testfx/java/dumbmachine/GateLearnUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnUiSmoke.java)
- [src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java)
- [src/testfx/java/dumbmachine/GateSweepUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateSweepUiSmoke.java)
