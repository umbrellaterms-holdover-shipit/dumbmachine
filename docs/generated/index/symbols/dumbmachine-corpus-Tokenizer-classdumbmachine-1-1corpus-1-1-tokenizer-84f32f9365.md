<!-- Ratchet generated index; do not edit. -->
# dumbmachine::corpus::Tokenizer

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/corpus/Tokenizer.java](../../../../src/main/java/dumbmachine/corpus/Tokenizer.java) (snapshot line 9)

Doxygen XML: [classdumbmachine\_1\_1corpus\_1\_1\_tokenizer.xml](../../doxygen/xml/classdumbmachine_1_1corpus_1_1_tokenizer.xml)

## Related documentation

- [Audit and removal plan — unified fragment/color/production machine](../../../AUDIT_REMOVAL_PLAN.md)
- [DumbMachine domain generalization — architecture plan](../../../DOMAIN_GENERALIZATION_PLAN.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [tokens](../database/tokens-c51e455b41.md) — source line 26
- [queries](../database/queries-07193df400.md) — source line 39

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/PersistenceTest.java](../../../../src/test/java/dumbmachine/PersistenceTest.java) — line 33
- [src/test/java/dumbmachine/SentenceGenerationTest.java](../../../../src/test/java/dumbmachine/SentenceGenerationTest.java) — line 34
- [src/test/java/dumbmachine/SourceCorpusTest.java](../../../../src/test/java/dumbmachine/SourceCorpusTest.java) — line 203
- [src/test/java/dumbmachine/UnifiedEngineTest.java](../../../../src/test/java/dumbmachine/UnifiedEngineTest.java) — line 5
- [src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java) — line 92

## Members

- final Pattern dumbmachine.corpus.Tokenizer.TOKEN — snapshot line 10
  - Referenced by: [dumbmachine.corpus.Tokenizer.tokenByteSpans](dumbmachine-corpus-Tokenizer-classdumbmachine-1-1corpus-1-1-tokenizer-84f32f9365.md), [dumbmachine.corpus.Tokenizer.tokenize](dumbmachine-corpus-Tokenizer-classdumbmachine-1-1corpus-1-1-tokenizer-84f32f9365.md)
- final Pattern dumbmachine.corpus.Tokenizer.SPACE — snapshot line 11
  - Referenced by: [dumbmachine.corpus.Tokenizer.normalize](dumbmachine-corpus-Tokenizer-classdumbmachine-1-1corpus-1-1-tokenizer-84f32f9365.md)
- record dumbmachine.corpus.Tokenizer.Token(String surface, boolean word) — snapshot line 12
  - Referenced by: [dumbmachine.generation.DemoGrammar.install](dumbmachine-generation-DemoGrammar-classdumbmachine-1-1generation-1-1--4e36fb3685.md), [dumbmachine.PersistenceTest.main](dumbmachine-PersistenceTest-classdumbmachine-1-1-persistence-test-f5efdca6b2.md), [dumbmachine.SentenceGenerationTest.main](dumbmachine-SentenceGenerationTest-classdumbmachine-1-1-sentence-gener-d0e034f5a2.md), [dumbmachine.UnifiedEngineTest.token](dumbmachine-UnifiedEngineTest-classdumbmachine-1-1-unified-engine-test-acba482989.md), [dumbmachine.corpus.Tokenizer.tokenize](dumbmachine-corpus-Tokenizer-classdumbmachine-1-1corpus-1-1-tokenizer-84f32f9365.md)
- dumbmachine.corpus.Tokenizer.Tokenizer() — snapshot line 13
- static String dumbmachine.corpus.Tokenizer.normalize(String text) — snapshot line 14
  - References: [dumbmachine.corpus.Tokenizer.SPACE](dumbmachine-corpus-Tokenizer-classdumbmachine-1-1corpus-1-1-tokenizer-84f32f9365.md)
  - Referenced by: [dumbmachine.corpus.Utterances.fromMessage](dumbmachine-corpus-Utterances-classdumbmachine-1-1corpus-1-1-utterance-fadf5aa2dc.md), [dumbmachine.discovery.Discovery.installCorpus](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.GateHOnlineLearningTest.main](dumbmachine-GateHOnlineLearningTest-classdumbmachine-1-1-gate-h-online-e9b2c3cdb4.md), [dumbmachine.corpus.Tokenizer.tokenize](dumbmachine-corpus-Tokenizer-classdumbmachine-1-1corpus-1-1-tokenizer-84f32f9365.md), [dumbmachine.SourceCorpusTest.tokenizerRoundTrip](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md)
- static List\< Token \> dumbmachine.corpus.Tokenizer.tokenize(String text) — snapshot line 17
  - References: [dumbmachine.corpus.Tokenizer.normalize](dumbmachine-corpus-Tokenizer-classdumbmachine-1-1corpus-1-1-tokenizer-84f32f9365.md), [dumbmachine.corpus.Tokenizer.TOKEN](dumbmachine-corpus-Tokenizer-classdumbmachine-1-1corpus-1-1-tokenizer-84f32f9365.md), [dumbmachine.corpus.Tokenizer.Token](dumbmachine-corpus-Tokenizer-classdumbmachine-1-1corpus-1-1-tokenizer-84f32f9365.md)
  - Referenced by: [dumbmachine.clips.CompositionRunner.classify](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md), [dumbmachine.learning.Frontier.mutations](dumbmachine-learning-Frontier-classdumbmachine-1-1learning-1-1-frontie-21db744ffa.md), [dumbmachine.learning.ActiveScoring.slots](dumbmachine-learning-ActiveScoring-classdumbmachine-1-1learning-1-1-ac-7587f37147.md), [dumbmachine.SourceCorpusTest.tokenizerRoundTrip](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.write](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md)
- static String dumbmachine.corpus.Tokenizer.render(List\< String \> tokens) — snapshot line 26
  - Referenced by: [dumbmachine.generation.Generator.collect](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.fragments.Fragments.composeInTransaction](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.generation.Generator.generate](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.learning.Frontier.mutations](dumbmachine-learning-Frontier-classdumbmachine-1-1learning-1-1-frontie-21db744ffa.md), [dumbmachine.SourceCorpusTest.tokenizerRoundTrip](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md)
- static List\< int\[\]\> dumbmachine.corpus.Tokenizer.tokenByteSpans(String text) — snapshot line 40
  - Byte offsets (UTF-8) of each token in the exact material, in tokenize order. Corpus material is stored normalized, so scanning the stored material with the same token pattern reproduces the token stream; offsets are used for byte-exact one-hole queries (plan Section 2.2) and are never a reconstruction primitive.
  - References: [dumbmachine.corpus.Tokenizer.charToByte](dumbmachine-corpus-Tokenizer-classdumbmachine-1-1corpus-1-1-tokenizer-84f32f9365.md), [dumbmachine.corpus.Tokenizer.TOKEN](dumbmachine-corpus-Tokenizer-classdumbmachine-1-1corpus-1-1-tokenizer-84f32f9365.md)
  - Referenced by: [dumbmachine.learning.CorpusBootstrap.commitWindow](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.learning.QueryStore.tokenByteSpan](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md)
- static int dumbmachine.corpus.Tokenizer.charToByte(String text, int charOffset) — snapshot line 48
  - Referenced by: [dumbmachine.corpus.Tokenizer.tokenByteSpans](dumbmachine-corpus-Tokenizer-classdumbmachine-1-1corpus-1-1-tokenizer-84f32f9365.md)
