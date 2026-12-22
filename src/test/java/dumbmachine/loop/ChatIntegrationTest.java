package dumbmachine.loop;

import com.microsoft.z3.Context;
import dumbmachine.corpus.CorpusStore;
import dumbmachine.corpus.HfTokenizer;
import dumbmachine.evidence.EvidenceStore;
import dumbmachine.grammar.Binder;
import dumbmachine.grammar.GrammarStore;
import dumbmachine.grammar.Machine;
import dumbmachine.telemetry.SessionTelemetry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Milestone 4 gate: chat is a surface over the SHARED machine — real tokenizer segmentation,
 *  native CLIPS recognition of the actual input, generation from learned COMPOSE rules with
 *  durable provenance, explicit failure when no derivation exists, UNKNOWN propagated as
 *  unresolved, and session export writing the truthful summary. Initial output need not be
 *  semantically good; it must be conditioned on the input and use learned rules. No paid calls. */
class ChatIntegrationTest {
    @TempDir
    Path temp;

    /** Fillers {cat,dog,fox} mined from the parallel utterances; doubled utterances give the
     *  adjacent same-color pairs the loop's COMPOSE adoption needs; hop stays evidence-unseen. */
    private static final String CORPUS = """
        the cat runs
        the dog runs
        the fox runs
        cat cat
        dog dog
        fox fox
        hop
        """;

    private record Env(CorpusStore store, LearningLoop loop, Chat chat) implements AutoCloseable {
        @Override public void close() { loop.close(); try { store.close(); } catch (Exception ignored) {} }
    }

    private Env env(Path dir, String corpus) throws Exception {
        CorpusStore store = CorpusStore.openOrCreate(dir);
        Path text = dir.resolve("corpus.txt");
        Files.writeString(text, corpus, StandardCharsets.UTF_8);
        store.importTextFile(text, CorpusStore.Split.TRAIN, p -> {});
        Machine machine = new Machine(new GrammarStore(store), new EvidenceStore(store),
            new Context(), 5_000);
        LearningLoop loop = new LearningLoop(store, machine, HfTokenizer.shared());
        loop.runOnce(); // mine → induce → adopt (validated natively inside the loop)
        Chat chat = new Chat(machine, new GrammarStore(store), new EvidenceStore(store),
            HfTokenizer.shared());
        return new Env(store, loop, chat);
    }

    /** The plain gate corpus with LONG surround words: the learned color covers only the short
     *  fillers, and no adjacent pair of tokens both hold it — no COMPOSE rule can be adopted. */
    private static final String NO_PAIR_CORPUS = """
        alpha cat omega
        alpha dog omega
        alpha fox omega
        hop
        """;

    @Test
    void chatUsesLearnedRulesShowsProvenanceAndConditionsOnInput() throws Exception {
        try (Env env = env(temp.resolve("store"), CORPUS)) {
            Chat.Turn turn = env.chat().turn("cat");
            assertTrue(turn.derived(), "status=" + turn.status() + " note=" + turn.note());
            assertFalse(turn.reply().isEmpty(), "reply: " + turn.reply());
            assertTrue(turn.recognizedMaterials().contains("cat"),
                "input was really tokenized and recognized: " + turn.recognizedMaterials());
            // Provenance: both contributing rules with their durable lineage.
            assertTrue(turn.provenance().stream().anyMatch(p -> p.name().startsWith("looped-r")),
                "learned CLASSIFY in provenance: " + turn.provenance());
            assertTrue(turn.provenance().stream().anyMatch(p -> p.name().startsWith("looped-pair")),
                "learned COMPOSE in provenance: " + turn.provenance());
            assertTrue(turn.provenance().stream().allMatch(p -> p.source().startsWith("loop:")),
                "lineage sources are durable: " + turn.provenance());
            assertTrue(turn.ms() >= 0 && turn.ms() < 60_000, "measured turn time " + turn.ms());

            // Paragraph: bounded consecutive generations over the same machine.
            Chat.Turn paragraph = env.chat().turn("dog and fox");
            assertTrue(paragraph.derived(), "paragraph status=" + paragraph.status());
            assertTrue(paragraph.reply().contains(" "), "multi-material paragraph: " + paragraph.reply());
        }
    }

    @Test
    void unknownInputNeverProducesMaterialOutsideTheLearnedEvidence() throws Exception {
        try (Env env = env(temp.resolve("store"), CORPUS)) {
            // "zzqqw" segmentizes into single letters that DO hold the learned color (len ≤ 3):
            // recognition is truthful, and the reply may only draw on evidence-validated
            // material — the machine may be silly, but it may not invent.
            Chat.Turn turn = env.chat().turn("zzqqw");
            for (String word : turn.reply().split(" ")) {
                if (word.isEmpty()) continue;
                assertTrue(List.of("cat", "dog", "fox", "hop").contains(word),
                    "invented material in reply: " + turn.reply());
            }
            assertTrue(turn.provenance().stream().allMatch(p -> p.source().startsWith("loop:")));
        }
    }

    @Test
    void chatWithoutAnyLearnedCompositionFailsExplicitly() throws Exception {
        // Same learned color, but no adjacent-pair corpus: recognition works, yet no COMPOSE
        // rule consumes the color — the turn must say so instead of answering something else.
        try (Env env = env(temp.resolve("store-nopair"), NO_PAIR_CORPUS)) {
            Chat.Turn turn = env.chat().turn("cat");
            assertFalse(turn.derived(), "status=" + turn.status());
            assertEquals("", turn.reply(), "never any substitute answer");
            assertTrue(turn.note().contains("no learned composition consumes"), turn.note());
        }
    }

    @Test
    void solverUnknownPropagatesToTheSurfaceAsUnresolved() throws Exception {
        try (Env env = env(temp.resolve("store"), CORPUS)) {
            // Injection seam (mirrors the milestone-3 UNKNOWN gate): a bounded-outcome binder
            // proves the SURFACE propagates unresolved instead of guessing or hanging.
            Context z3 = new Context();
            Binder unknown = new Binder(z3, 1_000) {
                @Override public Binding bind(SlotDomain[] domains, int[][] distinctPairs,
                                              long[][] forbidden) {
                    return new Binding(Outcome.UNKNOWN, java.util.Map.of());
                }
            };
            GrammarStore grammar = new GrammarStore(env.store());
            Machine machine = new Machine(grammar, new EvidenceStore(env.store()), unknown);
            Chat chat = new Chat(machine, grammar, new EvidenceStore(env.store()),
                HfTokenizer.shared());
            Chat.Turn turn = chat.turn("cat");
            assertEquals(Machine.Status.UNKNOWN, turn.status(),
                "UNKNOWN must reach the user, not a fake answer: " + turn.status() + " " + turn.note());
            assertEquals("", turn.reply());
            z3.close();
        }
    }

    @Test
    void sessionExportWritesTruthfulSummaryAndTelemetry() throws Exception {
        try (Env env = env(temp.resolve("store"), CORPUS)) {
            env.chat().turn("cat");
            SessionTelemetry.start(temp.resolve("telemetry"));
            try {
                Path target = temp.resolve("export").resolve("session.json");
                SessionExport.export(target, env.store(), env.loop().grammar(),
                    new EvidenceStore(env.store()), env.loop());
                String json = Files.readString(target);
                assertTrue(json.contains("\"productions\""), json.substring(0, Math.min(400, json.length())));
                assertTrue(json.contains("loop:induction"), "durable lineage exported");
                assertTrue(json.contains("\"paidCostMicros\": 0"), "external call count is exported");
                Path telemetry = target.resolveSibling("session.json.telemetry.jsonl");
                assertTrue(Files.exists(telemetry), "sealed telemetry copied alongside");
            } finally {
                SessionTelemetry.stop();
            }
        }
    }
}
