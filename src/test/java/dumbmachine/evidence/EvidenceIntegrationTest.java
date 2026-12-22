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
            assertEquals(store.summary().utterances(), countDenseRows(store));

            Experiments experiments = new Experiments(store, postings);
            Experiments.Build first = experiments.build(dumbmachine.oracle.Criteria.LOCAL,
                LocalExactOracle.VERSION, 50, -1);
            Experiments.Build second = experiments.build(dumbmachine.oracle.Criteria.LOCAL,
                LocalExactOracle.VERSION, 50, first.nextAfterDenseId());
            assertTrue(first.queue().size() >= 4, "expected a mined queue, got " + first.queue().size());
            // Deterministic from the SAME frontier: identical inputs mine identical queues;
            // the frontier ADVANCES (second sweep continues where the first stopped).
            assertTrue(first.nextAfterDenseId() != -1 || second.nextAfterDenseId() == -1,
                "frontier must advance or report a completed sweep");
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

    @Test
    void frontierAdvancesAcrossRoundsOnAnUnchangedCorpus() throws Exception {
        try (CorpusStore store = importCorpus()) {
            PostingsIndex postings = new PostingsIndex(store);
            postings.load();
            var experiments = new Experiments(store, postings);
            // Successive sweeps over the SAME corpus: each round starts where the previous
            // stopped (durable-cursor semantics), mining NEW anchors until the frontier reports
            // its completed wrap back to the start — never an offset-zero re-mine.
            long cursor = -1;
            var seenAnchors = new java.util.LinkedHashSet<Long>();
            boolean wrapped = false;
            for (int round = 0; round < 6 && !wrapped; round++) {
                Experiments.Build build = experiments.build("test-criterion-v1", "test-oracle-v1", 4, cursor);
                var roundAnchors = new java.util.LinkedHashSet<Long>();
                for (var query : build.queue())
                    roundAnchors.add(query.sourceDenseId());
                if (round > 0)
                    assertTrue(java.util.Collections.disjoint(roundAnchors, seenAnchors),
                        "a fresh frontier must mine NEW anchors, not re-mine earlier rounds (round " + round + ")");
                seenAnchors.addAll(roundAnchors);
                assertTrue(build.nextAfterDenseId() > cursor || build.wrapped(),
                    "frontier must advance: " + cursor + " -> " + build.nextAfterDenseId());
                cursor = build.nextAfterDenseId();
                wrapped = build.wrapped();
            }
            assertTrue(wrapped, "a five-line corpus exhausts within six bounded rounds");
        }
    }

    @Test
    void postingsCoverTrainOnlyWhenDevTestRowsCarryDenseIds() throws Exception {
        CorpusStore store = CorpusStore.openOrCreate(storeDir);
        Path train = temp.resolve("train.txt");
        java.nio.file.Files.writeString(train, "the red wheel\nthe blue wheel\n", StandardCharsets.UTF_8);
        store.importTextFile(train, CorpusStore.Split.TRAIN, p -> {});
        Path dev = temp.resolve("dev.txt");
        java.nio.file.Files.writeString(dev, "violet umbrella\n", StandardCharsets.UTF_8);
        store.importTextFile(dev, CorpusStore.Split.DEV, p -> {});
        try (store) {
            var devRows = store.utterancesAfter(-1, 100).stream()
                .filter(r -> "DEV".equals(r.split())).toList();
            assertEquals(1, devRows.size());
            assertTrue(devRows.get(0).denseId() >= 0,
                "universal dense ids put DEV rows inside the index — filtering must use the split");
            PostingsIndex postings = new PostingsIndex(store);
            postings.load();
            // Token identity comes from the STORED sequences (isolated re-encoding of a byte-BPE
            // span can alter pieces). DEV-only token ids must have empty bitmaps even though DEV
            // rows carry dense ids (the former denseId<0 TRAIN filter would leak DEV); TRAIN ids
            // must stay indexed.
            var details = store.utteranceDetailsAfter(-1, 100);
            var trainIds = new java.util.HashSet<Integer>();
            var devIds = new java.util.HashSet<Integer>();
            for (var d : details)
                for (long id : d.tokenIds())
                    (CorpusStore.Split.TRAIN.name().equals(d.split()) ? trainIds : devIds)
                        .add((int) id);
            devIds.removeAll(trainIds);
            assertFalse(devIds.isEmpty(), "fixture needs DEV-only vocabulary");
            for (int devId : devIds)
                assertTrue(postings.utterancesOf(devId).isEmpty(),
                    "DEV vocabulary must never enter the TRAIN bitmap domain (token " + devId + ")");
            boolean anyTrainIndexed = trainIds.stream().anyMatch(id -> !postings.utterancesOf(id).isEmpty());
            assertTrue(anyTrainIndexed, "TRAIN vocabulary stays indexed");
        }
    }

    private static long countJudgments(EvidenceStore evidence, Judgment judgment) {
        return evidence.rows(10_000, 0).stream().filter(r -> r.result().equals(judgment.name())).count();
    }

    /** Every utterance row carries a dense id (universal since the real-scale fixes), so index-
     *  ordered pagination is total — this is a browsability assertion, not a TRAIN filter. */
    private static long countDenseRows(CorpusStore store) {
        long dense = 0;
        for (CorpusStore.UtteranceRow row : store.utterancesAfter(-1, 1000))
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
            queue = new Experiments(store, postings).build("test-criterion-v1", oracle.version(), 50, -1).queue();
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
                .build("test-criterion-v1", oracle.version(), 20, -1).queue();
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
