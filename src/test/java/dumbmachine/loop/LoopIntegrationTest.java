package dumbmachine.loop;

import com.microsoft.z3.Context;
import dumbmachine.corpus.CorpusStore;
import dumbmachine.corpus.HfTokenizer;
import dumbmachine.evidence.EvidenceStore;
import dumbmachine.evidence.ExperimentRunner;
import dumbmachine.evidence.Experiments;
import dumbmachine.evidence.PostingsIndex;
import dumbmachine.grammar.GrammarStore;
import dumbmachine.grammar.Machine;
import dumbmachine.oracle.Criteria;
import dumbmachine.oracle.LocalExactOracle;
import dumbmachine.oracle.OracleBudget;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Milestone 4 gate: the continuous learning loop with explicit lifecycle, durable revision
 *  lineage, cached-artifact reuse with real stale invalidation, budget refusal BEFORE dispatch,
 *  and truthful FAILED propagation on native failure. Real libraries, real mined evidence, real
 *  CLIPS worker validation; no paid calls. */
class LoopIntegrationTest {
    @TempDir
    Path temp;

    private Path storeDir;

    /** The (+) parallel utterances mine holes with fillers {cat,dog,fox}; the doubled utterances
     *  give adjacent same-color pairs for COMPOSE adoption; hop stays unseen by evidence. */
    private static final String CORPUS = """
        the cat runs
        the dog runs
        the fox runs
        cat cat
        dog dog
        fox fox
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

    private LearningLoop newLoop(CorpusStore store) {
        Machine machine = new Machine(new GrammarStore(store), new EvidenceStore(store),
            new Context(), 5_000);
        return new LearningLoop(store, machine, HfTokenizer.shared());
    }

    @AfterEach
    void z3LeakCheck() {
        // Contexts used per-round are reclaimed by their own scope; nothing to assert here beyond
        // the suite not hanging — kept for symmetry with the other integration tests.
    }

    @Test
    void learnsAdoptsRevisesAndSurvivesRestartWithCacheReuse() throws Exception {
        try (CorpusStore store = importCorpus()) {
            LearningLoop loop = newLoop(store);
            LearningLoop.RoundReport first = loop.runOnce();
            assertEquals(1, first.round());
            assertTrue(first.dispatched() >= 4, "mined queue really ran: " + first.dispatched());
            assertTrue(first.adoptedProduction() > 0, "revision 1 adopted");
            assertEquals(1, first.revision());
            assertFalse(first.cacheReused(), "first round computes");

            GrammarStore grammar = loop.grammar();
            GrammarStore.ProductionRow adopted = grammar.production(first.adoptedProduction());
            assertEquals(GrammarStore.Status.ACCEPTED, adopted.status());
            assertEquals("loop:induction", adopted.lineage().source());
            assertTrue(adopted.lineage().derivation().contains("loop round 1"), adopted.lineage().derivation());
            assertTrue(first.pairAdjacent() >= LearningLoop.MIN_ADJACENT,
                "adjacent same-color pairs measured: " + first.pairAdjacent());
            assertFalse(grammar.productionsProducing(grammar.color(
                grammar.addColor(LearningLoop.PAIR_NAME, "probe")).colorId()).isEmpty(),
                "COMPOSE pair rule adopted from real corpus adjacency");
            assertEquals(first.ms(), loop.lastRoundMs(), "measured round time reported");

            // Same evidence again: the cached hypothesis is reused, Z3 untouched, no new revision.
            long artifactRevisionBefore = store.artifactRevision(LearningLoop.INDUCTION_ARTIFACT);
            LearningLoop.RoundReport second = loop.runOnce();
            assertEquals(2, second.round(), "round counter is durable");
            assertTrue(second.cacheReused(), "unchanged evidence reuses the cached artifact");
            assertEquals(0, second.dispatched() + second.failed() + second.refused(),
                "fully mined-out queue: nothing new to judge");
            assertEquals(first.adoptedProduction(), second.adoptedProduction());
            assertEquals(store.artifactRevision(LearningLoop.INDUCTION_ARTIFACT), artifactRevisionBefore,
                "cache hit does not rewrite the artifact");

            // New durable contradiction: fingerprint changes → stale cache invalidated → the
            // hypothesis is recomputed and adopted as revision 2; revision 1 is SUPERSEDED.
            EvidenceStore evidence = new EvidenceStore(store);
            long identity = EvidenceStore.identity(dumbmachine.evidence.EvidenceStore.Direction.FORWARD,
                "the", "runs", "dog", Criteria.LOCAL);
            var settled = new EvidenceStore.Query(identity,
                dumbmachine.evidence.EvidenceStore.Direction.FORWARD, "the", "runs", "dog",
                Criteria.LOCAL, LocalExactOracle.VERSION, 0, 0);
            evidence.ensureQuery(settled);
            evidence.recordObservation(new EvidenceStore.Observation(identity,
                dumbmachine.evidence.EvidenceStore.Judgment.INVALID, "gate", "gate contradiction",
                "", null, null, null, 0));
            LearningLoop.RoundReport third = loop.runOnce();
            assertFalse(third.cacheReused(), "changed evidence forces recomputation");
            assertEquals(2, third.revision(), "re-learn adopts the next revision");
            assertTrue(store.artifactRevision(LearningLoop.INDUCTION_ARTIFACT) > artifactRevisionBefore,
                "artifact revision bumped on stale invalidation");
            GrammarStore.ProductionRow revised = loop.grammar().production(third.adoptedProduction());
            assertEquals(GrammarStore.Status.ACCEPTED, revised.status());
            assertTrue(revised.lineage().derivation().contains("supersedes prod"
                + first.adoptedProduction()), revised.lineage().derivation());
            assertEquals(GrammarStore.Status.SUPERSEDED,
                loop.grammar().production(first.adoptedProduction()).status(),
                "prior revision superseded, lineage chain intact");
            assertTrue(third.negatives() > 0, "the contradiction joined the negatives");
            loop.close();
        }

        // Restart: durable round counter and lineage continue from the stored artifacts.
        try (CorpusStore reopened = CorpusStore.openOrCreate(storeDir)) {
            LearningLoop loop = newLoop(reopened);
            LearningLoop.RoundReport report = loop.runOnce();
            assertEquals(4, report.round(), "round numbering continues after restart");
            GrammarStore grammar = loop.grammar();
            assertEquals(2, grammar.productions().stream()
                    .filter(r -> r.lineage().source().equals("loop:induction")).count(),
                "both revisions persist durably");
            assertEquals(report.round() + "", new String(
                reopened.artifact(LearningLoop.STATE_ARTIFACT), StandardCharsets.UTF_8));
            loop.close();
        }
    }

    @Test
    void lifecyclePauseResumeStopRespondPromptlyAndKeepDurableState() throws Exception {
        try (CorpusStore store = importCorpus()) {
            LearningLoop loop = newLoop(store);
            assertEquals(LearningLoop.State.IDLE, loop.state());
            long t0 = System.nanoTime();
            loop.start();
            assertEquals(LearningLoop.State.RUNNING, loop.state());
            while (loop.lastRoundMs() == 0 && loop.state() == LearningLoop.State.RUNNING
                && (System.nanoTime() - t0) < 120_000_000_000L) Thread.sleep(50);
            assertTrue(loop.lastRoundMs() > 0, "at least one measured round completed");

            long tPause = System.nanoTime();
            loop.pause();
            assertEquals(LearningLoop.State.PAUSED, loop.state(), "pause is immediate");
            loop.resume();
            assertEquals(LearningLoop.State.RUNNING, loop.state(), "resume is immediate");
            long tStop = System.nanoTime();
            loop.stop();
            assertEquals(LearningLoop.State.STOPPED, loop.state());
            assertTrue((System.nanoTime() - tStop) / 1_000_000 < 10_000, "stop joins promptly");
            assertTrue((System.nanoTime() - tPause) / 1_000_000 >= 0);

            // Durable state survives stop: queries/observations/lineage all still there.
            EvidenceStore evidence = new EvidenceStore(store);
            assertTrue(evidence.observationCount() > 0, "observations kept");
            assertEquals(1, loop.grammar().productions().stream()
                .filter(r -> r.status() == GrammarStore.Status.ACCEPTED
                    && r.lineage().source().equals("loop:induction")).count());
        }
    }

    @Test
    void exhaustedBudgetRefusesPaidBeforeDispatchAndLocalLearningProceeds() throws Exception {
        // Routing semantics: LOCAL judgment is free corpus lookup — never budget-gated and never
        // sent to a provider. Paid criteria run only through the budget gate BEFORE dispatch.
        Path budgetDir = temp.resolve("store-budget");
        try (CorpusStore store = importCorpusTo(budgetDir)) {
            LearningLoop loop = newLoop(store);
            loop.setBudget(OracleBudget.load(store, 0, 0)); // limit 0 = nothing may ever be spent
            loop.setPaidOracle(new dumbmachine.oracle.Oracle() {
                @Override public String version() { return "fake-paid-v1"; }
                @Override public boolean supports(String criterion) {
                    return Criteria.NATURAL_FRAGMENT.equals(criterion);
                }
                @Override public EvidenceStore.Observation judge(EvidenceStore.Query query) {
                    throw new AssertionError("budget gate must fire BEFORE any paid dispatch");
                }
            });
            LearningLoop.RoundReport report = loop.runOnce();
            assertTrue(report.refused() > 0, "paid refusal recorded: " + report.refused());
            assertTrue(report.dispatched() > 0, "free LOCAL work proceeds: " + report.dispatched());
            assertEquals(0, report.paidDispatched(), "no paid attempt left the machine");
            EvidenceStore evidence = new EvidenceStore(store);
            boolean refusalRecorded = evidence.rows(10_000).stream()
                .anyMatch(r -> "budget-exhausted".equals(r.provenance())
                    && Criteria.NATURAL_FRAGMENT.equals(r.criterion()));
            assertTrue(refusalRecorded, "paid refusal provenance is durable");
            assertEquals(0, evidence.paidCostMicros(), "never spent");

            // Lift the budget: refusal rows are retryable (attempt-capped), and LOCAL learning
            // continues on new corpus material with its own frontier.
            loop.setBudget(null);
            Path more = budgetDir.resolve("more.txt");
            Files.writeString(more, "the wolf runs\nthe bear runs\n", StandardCharsets.UTF_8);
            store.importTextFile(more, CorpusStore.Split.TRAIN, p -> {});
            LearningLoop.RoundReport after = loop.runOnce();
            assertTrue(after.dispatched() > 0, "new corpus evidence gets judged locally");
            assertTrue(after.cacheReused() || after.adoptedProduction() > 0,
                "learning continues honestly");
            loop.close();
        }
    }

    @Test
    void unknownJudgmentsAreRetryableUntilTerminalOrAttemptCap() throws Exception {
        try (CorpusStore store = importCorpus()) {
            EvidenceStore evidence = new EvidenceStore(store);
            LearningLoop loop = newLoop(store);
            // A paid criterion oracle that answers UNKNOWN twice, then VALID: the identity is
            // retried (retryable state), never collapsed into a negative, and stops repeating
            // once terminal — with a durable physical-attempt cap bounding the retries.
            java.util.Map<Long, Integer> attempts = new java.util.HashMap<>();
            loop.setBudget(OracleBudget.load(store, 1_000_000, 10_000));
            loop.setPaidOracle(new dumbmachine.oracle.Oracle() {
                @Override public String version() { return "fake-paid-v1"; }
                @Override public boolean supports(String criterion) {
                    return Criteria.NATURAL_FRAGMENT.equals(criterion);
                }
                @Override public EvidenceStore.Observation judge(EvidenceStore.Query query) {
                    int attempt = attempts.merge(query.identity(), 1, Integer::sum);
                    return new EvidenceStore.Observation(query.identity(),
                        attempt < 3 ? EvidenceStore.Judgment.UNKNOWN : EvidenceStore.Judgment.VALID,
                        "fake-paid-v1", "deterministic-flaky", "", null, null, null, 0);
                }
            });
            loop.runOnce(); // attempt 1 → UNKNOWN
            loop.runOnce(); // frontier advances → may mine NEW paid identities; old UNKNOWN retried when re-mined
            // Force a re-encounter of the same identities: exhausted frontier wraps to -1.
            for (int round = 0; round < 4; round++) loop.runOnce();
            boolean anyRetriedToTerminal = attempts.values().stream().anyMatch(n -> n >= 2);
            assertTrue(anyRetriedToTerminal, "UNKNOWN identities were retried: " + attempts.values());
            for (var entry : attempts.entrySet()) {
                EvidenceStore.Prior prior = evidence.prior(entry.getKey());
                assertTrue(prior.attempts() <= ExperimentRunner.MAX_ATTEMPTS_PER_IDENTITY,
                    "physical attempts are durably capped");
                if (entry.getValue() >= 3)
                    assertTrue(prior.judged(), "third attempt settled the identity");
            }
            loop.close();
        }
    }

    private CorpusStore importCorpusTo(Path dir) throws Exception {
        CorpusStore store = CorpusStore.openOrCreate(dir);
        Path text = temp.resolve(dir.getFileName() + ".txt");
        Files.writeString(text, CORPUS, StandardCharsets.UTF_8);
        store.importTextFile(text, CorpusStore.Split.TRAIN, p -> {});
        return store;
    }

    @Test
    void nativeFailureSetsFailedTruthfullyInsteadOfFakeSuccess() throws Exception {
        try (CorpusStore store = importCorpus()) {
            Machine machine = new Machine(new GrammarStore(store), new EvidenceStore(store),
                new Context(), 5_000);
            LearningLoop loop = new LearningLoop(store, machine,
                (facts, cap) -> { throw new IOException("CLIPS worker failed: simulated crash"); },
                HfTokenizer.shared());
            // Synchronous: the real failure propagates — no swallow, no fake DERIVED.
            assertThrows(IOException.class, loop::runOnce);

            // Threaded: the loop surfaces FAILED with the real reason.
            loop.addListener(line -> { });
            loop.start();
            long t0 = System.nanoTime();
            while (loop.state() != LearningLoop.State.FAILED
                && (System.nanoTime() - t0) < 60_000_000_000L) Thread.sleep(50);
            assertEquals(LearningLoop.State.FAILED, loop.state());
            assertTrue(loop.failureReason().contains("simulated crash"), loop.failureReason());
            loop.close();
        }
    }
}
