package dumbmachine.grammar;

import com.microsoft.z3.Context;
import dumbmachine.clips.CompositionRule;
import dumbmachine.corpus.CorpusStore;
import dumbmachine.corpus.HfTokenizer;
import dumbmachine.evidence.EvidenceStore;
import dumbmachine.evidence.ExperimentRunner;
import dumbmachine.evidence.Experiments;
import dumbmachine.evidence.PostingsIndex;
import dumbmachine.oracle.Criteria;
import dumbmachine.oracle.LocalExactOracle;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Milestone 3 gate: the authoritative grammar store re-validates canonical rules on every read;
 *  machine-owned induction learns a color from REAL mined evidence (corpus → postings → local
 *  exact oracle) that generalizes to an unseen corpus token; recognition and generation run the
 *  retained native CLIPS worker over ACCEPTED grammar rules with Z3 finite-domain binding; durable
 *  contradictions are refused (never silently kept); cyclic grammars terminate bounded; solver
 *  UNKNOWN is reported unresolved rather than falsely rejected. No paid calls. */
class GrammarIntegrationTest {
    @TempDir
    Path temp;

    private Path storeDir;

    /** Three parallel utterances give one hole shape (the,runs) with fillers {cat,dog,fox};
     *  "hop" is a corpus token NO hole can mine (single-token utterance) — unseen by evidence. */
    private static final String CORPUS = """
        the cat runs
        the dog runs
        the fox runs
        hop
        """;

    @BeforeEach
    void open() {
        storeDir = temp.resolve("store");
    }

    private CorpusStore importCorpus() throws Exception {
        CorpusStore store = CorpusStore.openOrCreate(storeDir);
        Path text = temp.resolve("corpus.txt");
        Files.writeString(text, CORPUS, StandardCharsets.UTF_8);
        store.importTextFile(text, CorpusStore.Split.TRAIN, p -> {});
        return store;
    }

    /** The real mined-evidence pipeline: import → postings → deterministic queue → local exact. */
    private EvidenceStore mineAndJudge(CorpusStore store, PostingsIndex postings) throws Exception {
        var build = new Experiments(store, postings).build(Criteria.LOCAL, LocalExactOracle.VERSION, 200, -1);
        EvidenceStore evidence = new EvidenceStore(store);
        var local = new LocalExactOracle(store, postings, HfTokenizer.shared());
        var report = new ExperimentRunner(evidence).run(build.queue(), local, null, null, null);
        assertEquals(0, report.failed());
        assertTrue(report.dispatched() >= 4, "expected a mined queue, got " + report.dispatched());
        return evidence;
    }

    /** Uncontradicted VALID candidate surfaces, stripped of span whitespace (feature extraction on
     *  the raw surface; the durable rows keep the raw text). */
    private static List<String> validMaterials(EvidenceStore evidence) {
        var out = new ArrayList<String>();
        for (EvidenceStore.EvidenceRow row : evidence.rows(10_000, 0))
            if ("VALID".equals(row.result()) && !out.contains(row.candidate().strip()))
                out.add(row.candidate().strip());
        return out;
    }

    @Test
    void grammarStorePersistsCanonicalRulesWithLineageAndRevalidates() throws Exception {
        long colorA, colorB, colorC;
        try (CorpusStore store = importCorpus()) {
            GrammarStore grammar = new GrammarStore(store);
            colorA = grammar.addColor("surface", "test-vocabulary");
            colorB = grammar.addColor("pair", "test-vocabulary");
            colorC = grammar.addColor("aux", "test-vocabulary");
            assertEquals(colorA + 1, colorB, "color ids are dense from a durable counter");

            CompositionRule rule = CompositionRule.parse(1, "pairing",
                "pairing :: slot " + colorA + ", slot " + colorA + " => " + colorB);
            long prodId = grammar.addProduction(rule, GrammarStore.Status.ACCEPTED,
                new GrammarStore.Lineage("hand-authored-gate", "gate-fixture", 1.0, 0));
            assertThrows(IllegalStateException.class, () -> grammar.addProduction(rule,
                GrammarStore.Status.PROPOSED,
                new GrammarStore.Lineage("dup", "dup", 0, 0)), "production names are unique");

            grammar.setStatus(prodId, GrammarStore.Status.REJECTED);
            assertEquals(0, grammar.productionsProducing(colorB).size(), "REJECTED rules never serve");
            grammar.setStatus(prodId, GrammarStore.Status.ACCEPTED);

            // SlotAt edges carry order and repeats: slotPositionsOf lists both positions.
            var positions = grammar.slotPositionsOf(colorA);
            assertEquals(2, positions.size());
            assertEquals(List.of(0L, 1L), positions.stream().map(p -> p[1]).sorted().toList());
            assertTrue(grammar.productionsProducing(colorB).stream().allMatch(p -> p.prodId() == prodId));
        }

        // Restart: the stored canonical text is re-validated on read; lineage survives.
        try (CorpusStore reopened = CorpusStore.openOrCreate(storeDir)) {
            GrammarStore grammar = new GrammarStore(reopened);
            assertEquals(3, grammar.colorCount());
            assertEquals(1, grammar.productionCount());
            GrammarStore.ProductionRow row = grammar.productions().get(0);
            assertEquals(GrammarStore.Status.ACCEPTED, row.status());
            assertEquals("hand-authored-gate", row.lineage().source());
            assertEquals("pairing :: slot " + colorA + ", slot " + colorA + " => " + colorB,
                row.rule().encode(), "canonical encoding is stable across restart");
            assertEquals(List.of(colorA, colorA), row.rule().slotColors(), "repeats stay repeated");
            assertNotNull(grammar.rule(row.prodId()));
            assertNull(grammar.color(999));
        }
    }

    @Test
    void inductionFromMinedEvidenceLearnsColorGeneralizingToUnseenCorpusToken() throws Exception {
        try (CorpusStore store = importCorpus()) {
            PostingsIndex postings = new PostingsIndex(store);
            postings.load();
            EvidenceStore evidence = mineAndJudge(store, postings);
            List<String> positives = validMaterials(evidence);
            assertTrue(positives.size() >= 2, "real evidence must yield ≥2 positives: " + positives);
            assertFalse(positives.contains("hop"), "hop must be unseen by evidence for this gate");
            assertEquals(0, evidence.paidCostMicros());

            try (Context z3 = new Context()) {
                GrammarStore grammar = new GrammarStore(store);
                long color = grammar.addColor("induced-short", "induction");
                Induction induction = new Induction(z3);
                Induction.Hypothesis hypothesis = induction.learnColor(
                    "shortfinder", color, positives, List.of());

                // The hypothesis covers every positive (hard constraint) and GENERALIZES to the
                // unseen corpus token hop — the evidence never mentioned it to the learner.
                for (String material : positives)
                    assertTrue(Induction.holds(hypothesis.rule().predicate(), material),
                        "must cover positive " + material);
                assertTrue(Induction.holds(hypothesis.rule().predicate(), "hop"),
                    "learned color must generalize to unseen corpus material 'hop'");
                assertTrue(hypothesis.complexity() > 0);
                assertTrue(hypothesis.rejectedAlternatives().isEmpty(),
                    "no negatives: both weighting regimes agree");

                // Held-out measurement: one positive withheld from the learner accepts.
                String heldOut = positives.get(positives.size() - 1);
                List<String> train = positives.subList(0, positives.size() - 1);
                Induction.Hypothesis check = induction.learnColor("heldout", color, train, List.of());
                double heldOutScore = Induction.holds(check.rule().predicate(), heldOut) ? 1.0 : 0.0;

                // Adopt with durable lineage; the rule text carries the real allocated color id.
                long prodId = grammar.addProduction(hypothesis.rule(), GrammarStore.Status.PROPOSED,
                    new GrammarStore.Lineage("induction-z3-optimize",
                        "evidence:" + evidence.observationCount() + "-observations/"
                            + positives.size() + "-positives", heldOutScore,
                        hypothesis.rejectedAlternatives().size()));
                grammar.setStatus(prodId, GrammarStore.Status.ACCEPTED);
                GrammarStore.ProductionRow row = grammar.production(prodId);
                assertEquals(CompositionRule.Kind.CLASSIFY, row.kind());
                assertEquals("induction-z3-optimize", row.lineage().source());
                assertTrue(row.lineage().heldOutScore() >= 0);
            }
        }
    }

    @Test
    void recognitionAndGenerationRunNativeClipsWithEvidenceVeto() throws Exception {
        try (CorpusStore store = importCorpus()) {
            PostingsIndex postings = new PostingsIndex(store);
            postings.load();
            EvidenceStore evidence = mineAndJudge(store, postings);
            List<String> positives = validMaterials(evidence);

            // Durable contradiction: a recorded INVALID observation for "dog" (as a prior run
            // would have left it). ensureQuery + recordObservation, the runner's own flow.
            long identity = EvidenceStore.identity(EvidenceStore.Direction.BACKWARD,
                "the", "runs", "dog", Criteria.LOCAL);
            var settled = new EvidenceStore.Query(identity, EvidenceStore.Direction.BACKWARD,
                "the", "runs", "dog", Criteria.LOCAL, LocalExactOracle.VERSION, 0, 0);
            evidence.ensureQuery(settled);
            evidence.recordObservation(new EvidenceStore.Observation(identity,
                EvidenceStore.Judgment.INVALID, LocalExactOracle.VERSION, "gate-contradiction", "",
                null, null, null, 1));

            try (Context z3 = new Context()) {
                GrammarStore grammar = new GrammarStore(store);
                long induced = grammar.addColor("induced-short", "induction");
                long pair = grammar.addColor("pair-color", "test-vocabulary");
                var induction = new Induction(z3);
                var hypothesis = induction.learnColor("shortfinder", induced, positives, List.of());
                grammar.addProduction(hypothesis.rule(), GrammarStore.Status.ACCEPTED,
                    new GrammarStore.Lineage("induction-z3-optimize", "gate", 1.0, 0));
                CompositionRule compose = CompositionRule.parse(2, "pairing",
                    "pairing :: slot " + induced + ", slot " + induced + " => " + pair);
                grammar.addProduction(compose, GrammarStore.Status.ACCEPTED,
                    new GrammarStore.Lineage("hand-authored-gate", "gate-fixture", 1.0, 0));

                Machine machine = new Machine(grammar, evidence, z3, 5_000);

                // Recognition through native CLIPS: positives derive the learned color.
                var facts = new ArrayList<Machine.CandidateFact>();
                long handle = 1;
                for (String material : positives) {
                    facts.add(new Machine.CandidateFact(handle, 0, material));
                    handle++;
                }
                facts.add(new Machine.CandidateFact(handle, 0, "hop")); // unseen corpus token
                Machine.Result recognized = machine.recognize(facts, 50);
                assertEquals(Machine.Status.DERIVED, recognized.status(), recognized.note());
                assertTrue(recognized.derivations().stream()
                    .anyMatch(d -> d.color() == induced && "hop".equals(d.rendered())));
                // ... and the contradicted material is refused, never silently kept.
                Machine.Result contradicted = machine.recognize(
                    List.of(new Machine.CandidateFact(99, 0, "dog")), 50);
                assertEquals(Machine.Status.REFUSED, contradicted.status(), contradicted.note());
                assertTrue(contradicted.derivations().isEmpty());

                // The shared loop: recognition's derived color facts feed generation. Dog was
                // dropped by the veto, so it never becomes a generation candidate.
                var derived = new ArrayList<Machine.CandidateFact>();
                for (Machine.Derivation d : recognized.derivations())
                    if (d.color() == induced)
                        derived.add(new Machine.CandidateFact(d.slotHandles().get(0), induced, d.rendered()));
                assertTrue(derived.size() >= 2);

                // Generation, unbound: the compose rule fires natively over solver bindings.
                Machine.Result generated = machine.generate(pair, java.util.Map.of(), derived);
                assertEquals(Machine.Status.DERIVED, generated.status(), generated.note());
                assertFalse(generated.derivations().isEmpty());
                assertFalse(generated.derivations().stream().anyMatch(d -> d.rendered().contains("dog")),
                    "vetoed material is never bound");
                for (Machine.Derivation d : generated.derivations()) {
                    assertEquals(pair, d.color());
                    assertEquals(2, d.slotHandles().size(), "repeated slots stay two positions");
                    assertTrue(d.rendered().matches("[a-z]+ [a-z]+"), d.rendered());
                }

                // Partially bound goal: slot 0 fixed to cat's handle, slot 1 solved.
                assertTrue(derived.stream().anyMatch(f -> f.material().equals("cat")));
                assertTrue(derived.stream().noneMatch(f -> f.material().equals("dog")),
                    "vetoed material never becomes a generation candidate");
                long catHandle = derived.stream().filter(f -> f.material().equals("cat"))
                    .findFirst().orElseThrow().handle();
                Machine.Result partial = machine.generate(pair, java.util.Map.of(0, catHandle), derived);
                assertEquals(Machine.Status.DERIVED, partial.status(), partial.note());
                assertTrue(partial.derivations().stream().allMatch(d -> d.rendered().startsWith("cat ")),
                    "bound slot honored: " + partial.derivations());

                // Fully vetoed slot: REFUSED, distinct from UNSAT.
                Machine.Result refused = machine.generate(pair, java.util.Map.of(),
                    List.of(new Machine.CandidateFact(99, induced, "dog")));
                assertEquals(Machine.Status.REFUSED, refused.status(), refused.note());
                assertTrue(refused.note().startsWith("refused:"));
            }
        }
    }

    @Test
    void cyclicGrammarTerminatesBoundedAndUnknownIsNotFalselyRejected() throws Exception {
        try (CorpusStore store = importCorpus()) {
            GrammarStore grammar = new GrammarStore(store);
            EvidenceStore evidence = new EvidenceStore(store);
            long selfColor = grammar.addColor("selfish", "cycle-gate");
            grammar.addProduction(CompositionRule.parse(1, "selfloop",
                "selfloop :: slot " + selfColor + " => " + selfColor),
                GrammarStore.Status.ACCEPTED, new GrammarStore.Lineage("cycle-gate", "gate", 0, 0));

            try (Context z3 = new Context()) {
                Machine machine = new Machine(grammar, evidence, z3, 5_000);
                Machine.Result cycled = machine.generate(selfColor, java.util.Map.of(), List.of());
                assertEquals(Machine.Status.BOUNDED, cycled.status(),
                    "self-consuming production must cut, not hang or fake UNSAT: " + cycled.note());
                assertTrue(cycled.note().contains("cyclic"));
                assertEquals(1, new Projection(grammar).cyclicProductionGroups().size(),
                    "JGraphT SCC must detect the self-loop cycle");

                // UNKNOWN propagation: a bounded-outcome binder must surface as UNKNOWN —
                // unresolved, never rejected as UNSAT and never guessed as a derivation.
                Machine bounded = new Machine(grammar, evidence, new Binder(z3, 1) {
                    @Override
                    public Binding bind(SlotDomain[] slots, int[][] distinctPairs, long[][] forbidden) {
                        return new Binding(Outcome.UNKNOWN, java.util.Map.of());
                    }
                });
                Machine.Result unknown = bounded.generate(selfColor, java.util.Map.of(),
                    List.of(new Machine.CandidateFact(1, selfColor, "whatever")));
                assertEquals(Machine.Status.UNKNOWN, unknown.status(), unknown.note());
                assertTrue(unknown.derivations().isEmpty());
                assertTrue(unknown.note().contains("unresolved"));
            }
        }
    }
}
