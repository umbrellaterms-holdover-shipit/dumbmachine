package dumbmachine.evidence;

import dumbmachine.corpus.CorpusStore;
import dumbmachine.evidence.EvidenceStore.Direction;
import dumbmachine.evidence.EvidenceStore.Judgment;
import dumbmachine.evidence.EvidenceStore.Observation;
import dumbmachine.evidence.EvidenceStore.Query;
import dumbmachine.oracle.LocalExactOracle;
import dumbmachine.oracle.Oracle;
import dumbmachine.oracle.OracleBudget;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/** Milestone 2 gate: canonical partial substitution with durable evidence identity over a real
 *  imported corpus, RoaringBitmap postings (no cross-products), deterministic bounded queue with
 *  provenance, local exact observations as corpus occurrence, unknown recorded separately, and
 *  restart reuse of observations and cached artifacts with zero duplicate dispatch. Deterministic
 *  test oracle only — never a paid call. */
class EvidenceIntegrationTest {
    @TempDir
    Path temp;

    private Path storeDir;
    private int callsAfterFirstPhase;

    /** Overlapping contexts: (the, wheel) fillers {red, blue, green}; (the, spoke) {red, blue}.
     *  Cross-context FORWARD ("the", "spoke", "green") must be locally INVALID. */
    private static final String CORPUS = """
        the red wheel
        the blue wheel
        the green wheel
        the red spoke
        the blue spoke
        """;

    @BeforeEach
    void open() {
        storeDir = temp.resolve("store");
    }

    private CorpusStore importCorpus() throws Exception {
        CorpusStore store = CorpusStore.openOrCreate(storeDir);
        Path text = temp.resolve("corpus.txt");
        java.nio.file.Files.writeString(text, CORPUS, StandardCharsets.UTF_8);
        store.importTextFile(text, CorpusStore.Split.TRAIN, p -> {});
        return store;
    }

    /** Deterministic oracle: identity → fixed judgment, counting every real dispatch. */
    private static final class CountingOracle implements Oracle {
        final AtomicInteger calls = new AtomicInteger();
        final String version = "test-oracle-v1";

        @Override
        public String version() {
            return version;
        }

        @Override
        public boolean supports(String criterion) {
            return "test-criterion-v1".equals(criterion);
        }

        @Override
        public Observation judge(Query query) {
            calls.incrementAndGet();
            int bucket = (int) Long.remainderUnsigned(query.identity(), 10);
            Judgment judgment = bucket < 6 ? Judgment.VALID : bucket < 9 ? Judgment.INVALID : Judgment.UNCERTAIN;
            return new Observation(query.identity(), judgment, version, "test-rubric", "",
                3, 2, null, 1);
        }
    }

    @Test
    void localOccurrenceJudgmentsWithProvenanceAndDeterministicQueue() throws Exception {
        try (CorpusStore store = importCorpus()) {
            PostingsIndex postings = new PostingsIndex(store);
            postings.load();
            assertTrue(postings.revision() > 0);
            assertEquals(store.summary().utterances(), countTrainRows(store));

            Experiments experiments = new Experiments(store, postings);
            Experiments.Build first = experiments.build(dumbmachine.oracle.Criteria.LOCAL,
                LocalExactOracle.VERSION, 50);
            Experiments.Build second = experiments.build(dumbmachine.oracle.Criteria.LOCAL,
                LocalExactOracle.VERSION, 50);
            assertTrue(first.queue().size() >= 4, "expected a mined queue, got " + first.queue().size());
            // Deterministic: identical corpora mine identical identity-ordered queues.
            assertEquals(first.queue(), second.queue());
            for (int i = 1; i < first.queue().size(); i++)
                assertTrue(first.queue().get(i - 1).identity() < first.queue().get(i).identity());

            // Provenance: every row names observed utterances; BACKWARD candidates really occur.
            for (Query q : first.queue()) {
                assertTrue(q.sourceDenseId() >= 0);
                assertTrue(q.candidateSourceDenseId() >= 0);
                if (q.direction() == Direction.BACKWARD) {
                    var detail = store.utteranceByDenseId(q.candidateSourceDenseId());
                    assertNotNull(detail);
                }
            }

            EvidenceStore evidence = new EvidenceStore(store);
            var local = new LocalExactOracle(store, postings, dumbmachine.corpus.HfTokenizer.shared());
            var report = new ExperimentRunner(evidence).run(first.queue(), local, null, null, null);
            assertEquals(0, report.failed());
            assertEquals(first.queue().size(), report.dispatched());

            // Distinct judgments recorded; FORWARD cross-context substitution produced negatives;
            // nothing was paid and no UNKNOWN collapses into INVALID.
            assertTrue(evidence.observationCount() == first.queue().size());
            long invalid = countJudgments(evidence, Judgment.INVALID);
            long valid = countJudgments(evidence, Judgment.VALID);
            assertTrue(valid > 0);
            assertTrue(invalid > 0, "cross-context substitution should yield corpus negatives");
            assertEquals(0, evidence.paidCostMicros(), "local exact observations are free");
            for (EvidenceStore.EvidenceRow row : evidence.rows(200, 0)) {
                assertNotNull(row.provenance(), "every judgment names why it was selected");
                assertEquals("corpus-occurrence-v1", row.criterion());
            }
        }
    }

    private static long countJudgments(EvidenceStore evidence, Judgment judgment) {
        return evidence.rows(10_000, 0).stream().filter(r -> r.result().equals(judgment.name())).count();
    }

    private static long countTrainRows(CorpusStore store) {
        long dense = 0;
        for (CorpusStore.UtteranceRow row : store.utterances(1000, 0))
            if (row.denseId() >= 0) dense++;
        return dense;
    }

    @Test
    void restartReusesPostingsAndObservationsWithoutDuplicateDispatch() throws Exception {
        CountingOracle oracle = new CountingOracle();
        List<Query> queue;
        try (CorpusStore store = importCorpus()) {
            PostingsIndex postings = new PostingsIndex(store);
            postings.load();
            queue = new Experiments(store, postings).build("test-criterion-v1", oracle.version(), 50).queue();
            EvidenceStore evidence = new EvidenceStore(store);
            var report = new ExperimentRunner(evidence).run(queue, oracle, null, null, null);
            assertEquals(queue.size(), report.dispatched());
            int callsAfterFirstRun = oracle.calls.get();
            assertEquals(queue.size(), callsAfterFirstRun);
            assertEquals(0, report.deduped(), "fresh store has no prior observations");
            callsAfterFirstPhase = callsAfterFirstRun;
        }

        // Restart: fresh processes over the same durable store.
        try (CorpusStore reopened = CorpusStore.openOrCreate(storeDir)) {
            PostingsIndex postings = new PostingsIndex(reopened);
            postings.load();
            assertEquals(0, postings.rebuilds(), "cached artifacts must hydrate, not rebuild");
            assertTrue(postings.artifactHits() >= 1, "artifact hit counters must show reuse");

            EvidenceStore evidence = new EvidenceStore(reopened);
            assertEquals(queue.size(), evidence.queryCount());
            assertEquals(queue.size(), evidence.observationCount());
            var report = new ExperimentRunner(evidence).run(queue, oracle, null, null, null);
            assertEquals(queue.size(), report.deduped(), "every identity must be reused");
            assertEquals(0, report.dispatched(), "no duplicate dispatch after restart");
            assertEquals(callsAfterFirstPhase, oracle.calls.get(), "no oracle call may repeat for judged identities");
        }
    }

    @Test
    void budgetRefusalRecordsUnknownSeparatelyWithoutDispatch() throws Exception {
        CountingOracle oracle = new CountingOracle();
        try (CorpusStore store = importCorpus()) {
            PostingsIndex postings = new PostingsIndex(store);
            postings.load();
            List<Query> queue = new Experiments(store, postings)
                .build("test-criterion-v1", oracle.version(), 20).queue();
            EvidenceStore evidence = new EvidenceStore(store);
            OracleBudget budget = OracleBudget.load(store, 0, 0); // nothing may ever be spent
            var report = new ExperimentRunner(evidence).run(queue, oracle, budget, null, null);
            assertEquals(queue.size(), report.refused());
            assertEquals(0, report.dispatched());
            assertEquals(0, oracle.calls.get(), "budget gate fires before any provider call");
            assertTrue(budget.exhausted());
            for (EvidenceStore.EvidenceRow row : evidence.rows(1000, 0)) {
                assertEquals("UNKNOWN", row.result(), "refusal must stay UNKNOWN, never INVALID");
                assertEquals("budget-exhausted", row.provenance());
            }
            // Budget is durable: a reload sees the same exhausted state.
            OracleBudget reloaded = OracleBudget.load(store, 0, 0);
            assertTrue(reloaded.exhausted());
        }
    }
}
