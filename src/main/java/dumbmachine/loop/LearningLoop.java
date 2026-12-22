package dumbmachine.loop;

import com.microsoft.z3.Context;
import dumbmachine.clips.CompositionRule;
import dumbmachine.corpus.CorpusStore;
import dumbmachine.corpus.HfTokenizer;
import dumbmachine.evidence.EvidenceStore;
import dumbmachine.evidence.ExperimentRunner;
import dumbmachine.evidence.Experiments;
import dumbmachine.evidence.PostingsIndex;
import dumbmachine.telemetry.LiveTelemetry;
import dumbmachine.telemetry.SessionTelemetry;
import dumbmachine.grammar.GrammarStore;
import dumbmachine.grammar.Induction;
import dumbmachine.grammar.Machine;
import dumbmachine.oracle.Criteria;
import dumbmachine.oracle.LocalExactOracle;
import dumbmachine.oracle.OpenRouterOracle;
import dumbmachine.oracle.Oracle;
import dumbmachine.oracle.OracleBudget;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/**
 * The continuous learning loop (milestone 4): the SAME evidence → search → rule-validation chain
 * as the gates, tied into explicit start/pause/resume/stop on one worker thread. Each round mines
 * real experiments (bounded queue, cancellation checked per identity, budget enforced BEFORE any
 * dispatch — local-only unless an authorized budget is passed), then re-learns the goal color from
 * the durable evidence. Re-learning creates a REVISION: the new CLASSIFY rule is adopted with a
 * lineage chain (previous revision SUPERSEDED, never deleted), and an induction artifact keyed by
 * an evidence fingerprint is reused when the evidence has not changed (cached artifact reuse with
 * real stale invalidation — a changed fingerprint forces recomputation and bumps the artifact
 * revision). Round state and the fingerprint are durable artifacts, so restart continues the same
 * lineage. Every phase timing and outcome is reported truthfully to the listener and to durable
 * telemetry; failures set FAILED with the real reason (never a silent skip or fake success).
 */
public final class LearningLoop implements AutoCloseable {
    public enum State { IDLE, RUNNING, PAUSED, STOPPED, FAILED }

    /** One measured round. cacheReused=true means Z3 induction was skipped via the fingerprint. */
    public record RoundReport(long round, long dispatched, long paidDispatched, long deduped,
                              long deferred, long refused, long failed,
                              boolean cacheReused, long adoptedProduction, int revision,
                              long positives, long negatives, long pairAdjacent, long ms, String note,
                              long anchorsExamined, boolean frontierWrapped) {
        public String line() {
            return "round " + round + " in " + ms + "ms — dispatched=" + dispatched
                + (paidDispatched > 0 ? " (paid " + paidDispatched + ")" : "") + " deduped="
                + deduped + " deferred=" + deferred + " refused=" + refused + " failed=" + failed
                + (cacheReused ? " cache=reused" : " cache=recomputed")
                + (adoptedProduction > 0 ? " adopted=prod" + adoptedProduction + "@r" + revision : "")
                + " pos=" + positives + " neg=" + negatives + " adjacent=" + pairAdjacent
                + " anchors=" + anchorsExamined + (frontierWrapped ? " frontier=wrapped" : "")
                + (note.isEmpty() ? "" : " — " + note);
        }
    }

    public static final String STATE_ARTIFACT = "loop/state-v1";
    public static final String INDUCTION_ARTIFACT = "loop/induction-v1";
    public static final String MINING_CURSOR_ARTIFACT = "loop/mining-cursor-v1";
    public static final String PAID_MINING_CURSOR_ARTIFACT = "loop/mining-cursor-paid-v1";
    /** Paid rounds mine a bounded sub-queue: charges stay deliberate, never a firehose. */
    public static final int PAID_LIMIT = 50;
    static final String RULE_NAME = "looped";
    static final String PAIR_NAME = "looped-pair";
    /** Adjacent same-color token pairs required before a COMPOSE pair rule is adopted. */
    static final int MIN_ADJACENT = 2;
    static final int ADJACENT_SAMPLE = 400;

    private final CorpusStore store;
    private final GrammarStore grammar;
    private final EvidenceStore evidence;
    private final Machine machine;
    private final Machine.Recognizer recognizer;
    private final HfTokenizer tokenizer;
    private final List<Consumer<String>> listeners = new ArrayList<>();
    private final AtomicBoolean pauseRequested = new AtomicBoolean();
    private final AtomicBoolean stopRequested = new AtomicBoolean();
    private final AtomicLong lastReport = new AtomicLong();

    private volatile State state = State.IDLE;
    private volatile String failure = "";
    private volatile Thread worker;
    private OracleBudget budget; // null = strictly local (never spends)
    /** Test seam: a deterministic paid-criterion oracle (no network). Production leaves null and
     *  the loop builds the configured OpenRouter adapter lazily on the first paid round. */
    private volatile Oracle paidOracleOverride;
    private volatile Oracle cachedPaidOracle;

    public LearningLoop(CorpusStore store, Machine machine, HfTokenizer tokenizer) {
        this(store, machine, machine::recognize, tokenizer);
    }

    /** Fault-injection form: {@code recognizer} replaces {@code machine::recognize} for the
     *  native-validation step (tests simulate worker crashes through it; production never does). */
    public LearningLoop(CorpusStore store, Machine machine, Machine.Recognizer recognizer,
                        HfTokenizer tokenizer) {
        this.store = store;
        this.grammar = new GrammarStore(store);
        this.evidence = new EvidenceStore(store);
        this.machine = machine;
        this.recognizer = recognizer;
        this.tokenizer = tokenizer;
    }

    public State state() { return state; }

    public String failureReason() { return failure; }

    public long lastRoundMs() { return lastReport.get(); }

    public GrammarStore grammar() { return grammar; }

    public void addListener(Consumer<String> listener) {
        synchronized (listeners) { listeners.add(listener); }
    }

    /** Authorized budget (paid attempts); null keeps the loop strictly local. */
    public void setBudget(OracleBudget budget) { this.budget = budget; }

    /** Deterministic paid-criterion oracle for tests; must support the criterion it judges. */
    public void setPaidOracle(Oracle oracle) { this.paidOracleOverride = oracle; }

    /** The paid adapter, built once from the configured settings + credential. Missing or blank
     *  credentials fail CLOSED here (null → no paid mining this round), never a partial spend. */
    private Oracle paidOracle() {
        Oracle overridden = paidOracleOverride;
        if (overridden != null) return overridden;
        Oracle cached = cachedPaidOracle;
        if (cached != null) return cached;
        try {
            String key = System.getProperty("openrouter.api.key", System.getenv("OPENROUTER_API_KEY"));
            var settings = dumbmachine.settings.ModelSettings.current();
            OpenRouterOracle built = new OpenRouterOracle(settings.oracleModel(), key,
                settings.oracleTokens(), settings.oracleEffort(), settings.oracleTimeoutSeconds(),
                budget.gate());
            cachedPaidOracle = built;
            return built;
        } catch (IllegalArgumentException missingCredential) {
            SessionTelemetry.event("loop", Map.of("paid", "unavailable",
                "reason", String.valueOf(missingCredential.getMessage())));
            return null;
        }
    }

    private void emit(String event) {
        synchronized (listeners) {
            for (var listener : listeners) listener.accept(event);
        }
        SessionTelemetry.event("loop", java.util.Map.of("line", event));
    }

    // ---------------------------------------------------------------- lifecycle

    public synchronized void start() {
        if (state == State.RUNNING) return;
        if (state == State.PAUSED) { resume(); return; }
        stopRequested.set(false);
        pauseRequested.set(false);
        failure = "";
        state = State.RUNNING;
        worker = new Thread(this::runForever, "learning-loop");
        worker.setDaemon(true);
        worker.start();
        emit("loop started (state=RUNNING)");
    }

    public synchronized void pause() {
        if (state != State.RUNNING) return;
        pauseRequested.set(true);
        state = State.PAUSED;
        emit("pause requested (finishes the current identity, then parks)");
    }

    public synchronized void resume() {
        if (state != State.PAUSED) return;
        pauseRequested.set(false);
        state = State.RUNNING;
        // The worker EXITS when paused (it returns after finishing its round); resume must
        // recreate it — flipping the state alone left a dead loop that looked RUNNING.
        if (worker == null || !worker.isAlive()) {
            worker = new Thread(this::runForever, "learning-loop");
            worker.setDaemon(true);
            worker.start();
        }
        emit("resumed (state=RUNNING)");
    }

    /** Stops promptly: the worker thread is interrupted mid-phase; durable state keeps everything.
     *  The join happens on the CALLER's thread — the UI must call this off the FX thread. */
    public synchronized void stop() {
        if (worker != null && worker.isAlive()) {
            stopRequested.set(true);
            worker.interrupt();
            try { worker.join(10_000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }
        worker = null;
        state = State.STOPPED;
        emit("stopped (durable state retained)");
    }

    @Override public void close() { stop(); }

    private void runForever() {
        try {
            while (!stopRequested.get()) {
                if (pauseRequested.get()) { Thread.sleep(50); continue; }
                runOnce();
                if (state == State.PAUSED || state == State.STOPPED) return;
            }
        } catch (InterruptedException interrupted) {
            state = State.STOPPED; // stop(): interruption is the prompt-stop path
        } catch (Exception failure) {
            this.failure = failure.getClass().getSimpleName() + ": " + failure.getMessage();
            state = State.FAILED;
            emit("FAILED — " + this.failure);
        }
    }

    // ---------------------------------------------------------------- one round

    /** One synchronous round: mine → dispatch (criterion-routed) → learn (or reuse cache) →
     *  adopt. Public so tests and the UI can drive deterministically; the background thread just
     *  calls this repeatedly. Every phase is a balanced stage span on the live surface, mining
     *  advances DURABLE keyset frontiers (local and paid separately) so an unchanged corpus still
     *  yields fresh contexts round after round, and failure ends the stage truthfully. */
    public RoundReport runOnce() throws Exception {
        long t0 = System.nanoTime();
        try {
            return runOnceMeasured(t0);
        } catch (Exception failure) {
            LiveTelemetry.stageEnd(LiveTelemetry.FAILED, String.valueOf(failure.getMessage()));
            throw failure;
        }
    }

    private RoundReport runOnceMeasured(long t0) throws Exception {
        long round = roundCounter() + 1;
        String stage = "round " + round;
        LiveTelemetry.stageBegin(stage, "postings");
        PostingsIndex postings = new PostingsIndex(store);
        postings.load(); // cached artifact reuse happens inside (artifactHits vs rebuilds)

        // Phase 1 — mine LOCAL criterion from the durable frontier: round N examines anchors
        // AFTER where round N-1 stopped; wrap-around is reported, never offset-zero repetition.
        LiveTelemetry.stageBegin(stage, "mining");
        var miner = new Experiments(store, postings);
        var build = miner.build(Criteria.LOCAL, LocalExactOracle.VERSION,
            Experiments.DEFAULT_LIMIT, miningCursor());
        saveMiningCursor(build.nextAfterDenseId());
        LiveTelemetry.countEvent("loop.anchors.examined", build.contextsExamined(),
            Map.of("round", round, "wrapped", build.wrapped()));

        // Criterion→oracle routing: each mined criterion goes to the adapter that supports it.
        // LOCAL is free corpus lookup — never budget-gated, never sent to a provider. Paid
        // criteria run ONLY with an authorized budget (and their own durable frontier), and fail
        // closed when no usable adapter exists.
        Oracle paidOracle = budget == null ? null : paidOracle();
        Experiments.Build paidBuild = null;
        if (paidOracle != null) {
            paidBuild = miner.build(Criteria.NATURAL_FRAGMENT, paidOracle.version(),
                PAID_LIMIT, paidMiningCursor());
            savePaidMiningCursor(paidBuild.nextAfterDenseId());
        }

        var local = new LocalExactOracle(store, postings, tokenizer);
        ExperimentRunner.Report report = new ExperimentRunner(evidence).run(
            build.queue(), local, null,
            id -> stopRequested.get() || pauseRequested.get() || Thread.currentThread().isInterrupted(),
            null);
        long paidDispatched = 0;
        if (paidBuild != null && !paidBuild.queue().isEmpty()) {
            ExperimentRunner.Report paid = new ExperimentRunner(evidence).run(
                paidBuild.queue(), paidOracle, budget,
                id -> stopRequested.get() || pauseRequested.get() || Thread.currentThread().isInterrupted(),
                null);
            paidDispatched = paid.dispatched();
            report = new ExperimentRunner.Report(report.dispatched() + paid.dispatched(),
                report.deduped() + paid.deduped(), report.deferred() + paid.deferred(),
                report.refused() + paid.refused(), report.failed() + paid.failed());
        }
        LiveTelemetry.countEvent("loop.dispatched", report.dispatched(), Map.of("round", round));
        if (paidDispatched > 0)
            LiveTelemetry.countEvent("loop.paid.dispatched", paidDispatched, Map.of("round", round));

        // Phase 2 — learn from the durable evidence in ONE keyset pass (positives, negatives and
        // the judged count together; UNKNOWN rows add nothing and invalidate nothing).
        LiveTelemetry.stageBegin(stage, "judging evidence");
        var positives = new ArrayList<String>();
        var negatives = new ArrayList<String>();
        long judged = 0;
        long after = Long.MIN_VALUE;
        while (true) {
            List<EvidenceStore.EvidenceRow> page = evidence.rowsAfter(after, 1_000);
            if (page.isEmpty()) break;
            for (EvidenceStore.EvidenceRow row : page) {
                after = row.identity();
                String material = row.candidate().strip();
                if ("VALID".equals(row.result())) {
                    judged++;
                    if (!positives.contains(material)) positives.add(material);
                } else if ("INVALID".equals(row.result())) {
                    judged++;
                    if (!negatives.contains(material)) negatives.add(material);
                }
            }
            if (page.size() < 1_000) break;
        }
        String fingerprint = fingerprint(positives, negatives, judged);
        boolean cacheReused = false;
        long adopted = 0;
        int revision = 0;
        long adjacent = 0;
        String note = "";

        if (positives.size() < 2) {
            note = "insufficient evidence to induce (need ≥2 positives)";
        } else if (fingerprint.equals(cachedFingerprint())) {
            cacheReused = true; // evidence unchanged: reuse the cached hypothesis, skip Z3
            revision = currentRevision();
            adopted = currentAdoptedProduction();
        } else {
            long goalColor = goalColor();
            Induction.Hypothesis hypothesis = new Induction(new Context())
                .learnColor(RULE_NAME, goalColor, positives, negatives);
            Revision adoptedRule = adoptRevision(hypothesis, negatives, round);
            adopted = adoptedRule.prodId();
            revision = adoptedRule.revision();
            // Native validation: the adopted rule must actually fire in the retained worker
            // before the round counts it as learned. A worker crash/timeout surfaces as FAILED —
            // never as silent success; a rule that provably cannot recognize its own positives
            // is REJECTED durably (the machine-owned loop does not keep what it cannot run).
            var validationFacts = new ArrayList<Machine.CandidateFact>();
            long validationHandle = 1;
            for (String positive : positives)
                validationFacts.add(new Machine.CandidateFact(validationHandle++, 0, positive));
            Machine.Result validated = recognizer.recognize(validationFacts, 100);
            if (validated.status() == Machine.Status.DERIVED) {
                adjacent = maybeAdoptPair(hypothesis.rule().predicate(), goalColor, round);
            } else {
                grammar.setStatus(adopted, GrammarStore.Status.REJECTED);
                note = "native validation " + validated.status() + " — rule rejected: "
                    + validated.note();
                adopted = 0;
                revision = 0;
            }
            putCachedFingerprint(fingerprint);
        }
        saveRound(round);

        long ms = (System.nanoTime() - t0) / 1_000_000;
        lastReport.set(ms); // every caller (thread, test, UI probe) reads the same measurement
        LiveTelemetry.stageEnd(LiveTelemetry.OK, "round " + round + " in " + ms + "ms");
        RoundReport out = new RoundReport(round, report.dispatched(), paidDispatched,
            report.deduped(), report.deferred(), report.refused(), report.failed(),
            cacheReused, adopted, revision,
            positives.size(), negatives.size(), adjacent, ms, note,
            build.contextsExamined(), build.wrapped());
        emit(out.line());
        return out;
    }

    /** Durable keyset frontier for LOCAL mining: where the last round's anchor sweep stopped. */
    private long miningCursor() {
        byte[] row = store.artifact(MINING_CURSOR_ARTIFACT);
        return row == null ? -1 : Long.parseLong(new String(row, StandardCharsets.UTF_8));
    }

    private void saveMiningCursor(long cursor) {
        store.putArtifact(MINING_CURSOR_ARTIFACT, Long.toString(cursor).getBytes(StandardCharsets.UTF_8));
    }

    /** Paid mining keeps its OWN frontier: local and paid sweeps advance independently, so one
     *  exhausted local window never hides unexplored paid questions. */
    private long paidMiningCursor() {
        byte[] row = store.artifact(PAID_MINING_CURSOR_ARTIFACT);
        return row == null ? -1 : Long.parseLong(new String(row, StandardCharsets.UTF_8));
    }

    private void savePaidMiningCursor(long cursor) {
        store.putArtifact(PAID_MINING_CURSOR_ARTIFACT, Long.toString(cursor).getBytes(StandardCharsets.UTF_8));
    }

    /** Durable fingerprint over the LEARNING-relevant state only: judged VALID/INVALID sets and
     *  their count. UNKNOWN rows (budget refusals, dispatch failures) must not invalidate the
     *  cached hypothesis — they add no positive and no negative. */
    private String fingerprint(List<String> positives, List<String> negatives, long judged) {
        String payload = judged + "|" + String.join(";", positives)
            + "|" + String.join(";", negatives);
        try {
            var digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(payload.getBytes(StandardCharsets.UTF_8));
            var hex = new StringBuilder();
            for (int i = 0; i < 16; i++) hex.append(String.format("%02x", hash[i]));
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    /** Cached induction artifact: reused only while the fingerprint matches (stale = recompute). */
    private String cachedFingerprint() {
        byte[] row = store.artifact(INDUCTION_ARTIFACT);
        return row == null ? "" : new String(row, StandardCharsets.UTF_8);
    }

    private void putCachedFingerprint(String fingerprint) {
        store.putArtifact(INDUCTION_ARTIFACT, fingerprint.getBytes(StandardCharsets.UTF_8));
    }

    /** The durable revision counter IS the grammar: max r<N> among loop-induced productions. */
    private int currentRevision() {
        int max = 0;
        String prefix = RULE_NAME + "-r";
        for (GrammarStore.ProductionRow row : grammar.productions())
            if (row.name().startsWith(prefix))
                try {
                    max = Math.max(max, Integer.parseInt(row.name().substring(prefix.length())));
                } catch (NumberFormatException malformed) {
                    // not a revision row after all
                }
        return max;
    }

    /** The latest loop-induced production that is not SUPERSEDED (ACCEPTED or REJECTED). */
    private long currentAdoptedProduction() {
        long best = 0;
        for (GrammarStore.ProductionRow row : grammar.productions())
            if (row.lineage().source().equals("loop:induction")
                && row.status() != GrammarStore.Status.SUPERSEDED)
                best = row.prodId(); // productions() is prodId-ordered: last wins
        return best;
    }

    private long roundCounter() {
        byte[] row = store.artifact(STATE_ARTIFACT);
        return row == null ? 0 : Long.parseLong(new String(row, StandardCharsets.UTF_8));
    }

    private void saveRound(long round) {
        store.putArtifact(STATE_ARTIFACT, Long.toString(round).getBytes(StandardCharsets.UTF_8));
    }

    private long goalColor() {
        GrammarStore.ColorRow color = grammar.color(grammar.addColor(RULE_NAME, "loop:induction"));
        return color.colorId();
    }

    /** Adopts the hypothesis as the next revision: name {@code looped@r<N>}, prior revision
     *  SUPERSEDED (lineage chain preserved, never deleted), measured lineage recorded. */
    private Revision adoptRevision(Induction.Hypothesis hypothesis, List<String> negatives,
                                   long round) {
        CompositionRule rule = hypothesis.rule();
        int revision = currentRevision() + 1;
        long prior = currentAdoptedProduction();
        String name = RULE_NAME + "-r" + revision;
        CompositionRule named = CompositionRule.parse(rule.id(), name,
            CompositionRule.classifySource(name, rule.predicate(), rule.output()));
        long violations = negatives.stream()
            .filter(n -> Induction.holds(named.predicate(), n)).count();
        double purity = negatives.isEmpty() ? 1.0 : 1.0 - (double) violations / negatives.size();
        String derivation = "loop round " + round + "; evidence-obs=" + evidence.observationCount()
            + "; induction=" + hypothesis.rule().encode()
            + (prior > 0 ? "; supersedes prod" + prior : "");
        long prodId = grammar.addProduction(named, GrammarStore.Status.ACCEPTED,
            new GrammarStore.Lineage("loop:induction", derivation, purity,
                hypothesis.rejectedAlternatives().size()));
        if (prior > 0) grammar.setStatus(prior, GrammarStore.Status.SUPERSEDED);
        return new Revision(prodId, revision);
    }

    private record Revision(long prodId, int revision) {}

    /** Machine-owned structure learning: when the corpus shows ≥MIN_ADJACENT adjacent ordered
     *  token pairs whose surfaces BOTH hold the learned predicate, adopt COMPOSE
     *  {@code looped-pair :: slot C, slot C => pairColor} (once; validated later by native CLIPS
     *  whenever generation uses it). Lineage records the measured adjacency. */
    private long maybeAdoptPair(CompositionRule.Predicate predicate, long goalColor, long round) {
        if (!grammar.productionsProducing(grammar.addColor(PAIR_NAME, "loop:adjacency")).isEmpty())
            return -1; // already adopted in an earlier round
        long pairColor = grammar.addColor(PAIR_NAME, "loop:adjacency");
        int adjacent = 0;
        String example = "";
        List<CorpusStore.UtteranceRow> rows = store.utterancesAfter(-1, ADJACENT_SAMPLE);
        for (CorpusStore.UtteranceRow row : rows) {
            // Exact spans, not raw BPE pieces: token surfaces are sliced out of the real text
            // (byte-level pieces like "Ġcat" are an encoding artifact, not the material).
            String surface = row.surface();
            List<HfTokenizer.Token> tokens = tokenizer.encode(surface);
            for (int i = 0; i + 1 < tokens.size(); i++) {
                String left = exactSurface(surface, tokens.get(i)).strip();
                String right = exactSurface(surface, tokens.get(i + 1)).strip();
                if (!left.isEmpty() && !right.isEmpty()
                    && Induction.holds(predicate, left) && Induction.holds(predicate, right)) {
                    adjacent++;
                    if (example.isEmpty()) example = left + " " + right;
                }
            }
        }
        if (adjacent < MIN_ADJACENT) return adjacent;
        CompositionRule pair = CompositionRule.parse(nextFreeRuleId(), PAIR_NAME + "-r1",
            CompositionRule.source(PAIR_NAME + "-r1",
                List.of(new CompositionRule.Slot(goalColor), new CompositionRule.Slot(goalColor)),
                pairColor));
        grammar.addProduction(pair, GrammarStore.Status.ACCEPTED,
            new GrammarStore.Lineage("loop:adjacency",
                "adjacent-pair count=" + adjacent + "; example=" + example + "; round " + round,
                1.0, 0));
        return adjacent;
    }

    /** The token's exact characters in the source text (span-based; falls back to the raw piece). */
    private static String exactSurface(String text, HfTokenizer.Token token) {
        return token.start() >= 0 && token.end() >= 0 && token.end() <= text.length()
            ? text.substring(token.start(), token.end())
            : token.surface();
    }

    private long nextFreeRuleId() {
        return grammar.productionCount() + 100; // dense stored ids are assigned by GrammarStore
    }
}
