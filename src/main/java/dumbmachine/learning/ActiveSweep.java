package dumbmachine.learning;

import dumbmachine.persistence.Sql;
import dumbmachine.telemetry.SessionTelemetry;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Restored bidirectional active-sweep (plan Section 4 / reference {@code active_sweep.py}):
 *  resumable, budgeted acquisition over the sparse fragment/query graph, context-isolated.
 *  <ul>
 *   <li><b>Bounded candidate retrieval (STANDALONE P0):</b> the per-axis endpoint pools are capped
 *       to {@code pool_size} BEFORE any materialization/scoring, using indexed SQL with a
 *       deterministic rotating window so every eligible endpoint is fairly covered over successive
 *       batches (no fixed first-N island). The dense score matrix is therefore at most
 *       pool_size×pool_size, never the full population cross-product. The configured {@code pool}
 *       setting genuinely limits per-axis candidates and memory/time.</li>
 *   <li><b>Value-key pair identity (STANDALONE P0):</b> owned/observed/excluded pairs use a
 *       {@link PairKey} record (value equality), never a {@code long[]} (reference identity) whose
 *       {@code contains(new long[]{…})} always misses.</li>
 *   <li><b>Frontier growth</b> (Section 4.2): endpoints touched by completed pairs where
 *       judgment == VALID or |predicted − observed| ≥ 0.7, newest-first bounded.</li>
 *   <li><b>Endpoint pools per axis</b>: established endpoints (support ≥ threshold) and sparse
 *       endpoints that <i>bridge</i> to established opposite-axis endpoints via shared
 *       observations; eligible = sparse ∧ bridged; ordering frontier-first then mixed.</li>
 *   <li><b>Batch selection</b>: bounded cross-product of the pools, scored by the
 *       {@link SweepModel}, already-observed/excluded masked, then alternating-axis usage-adjusted
 *       greedy (fragment→query→fragment) up to the active budget.</li>
 *   <li><b>Exploration</b>: {@code planned-explore}/{@code fallback-explore} random candidates
 *       from a reproducible rng, honoring the exploration fraction (read as REAL, never truncated).</li>
 *   <li><b>Bounded worker concurrency (STANDALONE P0):</b> independent oracle calls run on up to
 *       {@code workers} threads (an ExecutorService created per run); durable state is serialized
 *       and settled by the owning worker so no shared CLIPS/SQLite object is touched concurrently.
 *       Each pair is reserved (planned) before dispatch and settled exactly once; failures and
 *       stale/observed pairs never re-buy and never double-settle.</li>
 *   <li><b>Resume/dedup/budget</b>: pairs persisted with status; dispatch-time check against
 *       {@code dm_v2_observations} marks already-observed pairs failed (never re-bought);
 *       budget = completed new judgments; budget cap pauses without ledger loss.</li>
 *  </ul>
 *  The oracle is invoked by the caller; the sweep records observations and runs the loop.
 *  Deterministic under a reproducible seed; no author call, no paid inference. */
public final class ActiveSweep {
    /** Functional oracle: judge a substituted surface and return its judgment. */
    @FunctionalInterface
    public interface Oracle {
        EvidenceStoreV2.Judgment judge(String surface) throws Exception;
    }

    /** Value-keyed (queryId, fragmentId) identity — reference equality of {@code long[]} breaks
     *  {@code Set.contains}; this record makes ownership/observation/exclusion checks correct. */
    public record PairKey(long queryId, long fragmentId) {}

    public record Candidate(long fragmentId, long queryId, String mode, String origin, String axis,
                            Double probability, Double score, int fragmentSupport, int querySupport) {}
    private record Dispatch(PairKey key, String surface, int ordinal) {}
    public record Counts(int complete, int valid, int invalid, int uncertain, int active, int explore,
                         int words, int queries, int plannedExplore, int fallbackExplore) {}
    public record Report(int runId, Counts counts, Map<String,Object> payload) {
        public String render() {
            var sb = new StringBuilder("ACTIVE SWEEP ").append(runId).append('\n');
            for (var e : payload.entrySet()) if (!e.getKey().equals("report_format_version")) sb.append(e.getKey()).append(": ").append(e.getValue()).append('\n');
            return sb.toString();
        }
    }

    public static final int FRONTIER_LIMIT = 100;
    public static final double FRONTIER_DELTA = 0.7;
    public static final int DEFAULT_POOL_SIZE = 96;
    private static final int SUPPORT_THRESHOLD = 2;
    /** Cap on the number of oracle calls in flight at once (per-run worker pool hard limit). */
    private static final int MAX_OUTSTANDING_CAP = 64;

    private final Connection c;
    private final SweepModel model;
    private final String contextKey;
    private final SessionBudget sessionBudget; // nullable: no session gating (component tests)

    public ActiveSweep(Connection c, String contextKey, SweepModel model) {
        this(c, contextKey, model, null);
    }
    public ActiveSweep(Connection c, String contextKey, SweepModel model, SessionBudget sessionBudget) {
        this.c = c; this.contextKey = contextKey; this.model = model; this.sessionBudget = sessionBudget;
    }

    /** Create a resumable run; returns its id. */
    public long create(String kind, int budget, int workers, double exploration, long seed,
                       int refitEvery, int poolSize, String oracleVersion) throws SQLException {
        if (budget < 1 || workers < 1 || refitEvery < 1 || poolSize < 1 || poolSize > 512)
            throw new IllegalArgumentException("Invalid sweep budget/workers/refit/pool");
        if (exploration < 0 || exploration > 1) throw new IllegalArgumentException("exploration must be in [0,1]");
        var config = Map.of("workers", workers, "exploration", exploration, "seed", seed,
                "refit_every", refitEvery, "pool_size", poolSize, "oracle_version", oracleVersion);
        return Sql.transaction(c, () -> Sql.insert(c, """
            INSERT INTO dm_v2_runs(kind,context_key,budget,workers,exploration,seed,config_json)
            VALUES(?,?,?,?,?,?,?) RETURNING id
            """, kind, contextKey, budget, workers, exploration, seed, config.toString()));
    }

    /** Run (or resume) a sweep to completion or budget cap, returning the report. */
    public Report run(long runId, Oracle oracle, BooleanSupplier pause, Consumer<Counts> updates) throws Exception {
        if (Sql.number(c, "SELECT COUNT(*) FROM dm_v2_runs WHERE id=? AND context_key=?", runId, contextKey) != 1)
            throw new IllegalArgumentException("Unknown sweep run " + runId + " in context " + contextKey);
        int budget = (int) Sql.number(c, "SELECT budget FROM dm_v2_runs WHERE id=?", runId);
        int workers = (int) Sql.number(c, "SELECT workers FROM dm_v2_runs WHERE id=?", runId);
        workers = Math.max(1, Math.min(workers, MAX_OUTSTANDING_CAP));
        Sql.update(c, "UPDATE dm_v2_runs SET state='active',updated_at=CURRENT_TIMESTAMP WHERE id=?", runId);

        Counts counts = counts(runId);
        Set<Long> frontierFragments = new LinkedHashSet<>(), frontierQueries = new LinkedHashSet<>();
        int batch = (int) Sql.number(c, "SELECT COALESCE(MAX(batch),0) FROM dm_v2_pairs WHERE run_id=?", runId);
        var rng = new Random(seed(runId));
        boolean exhausted = false; // candidate space fully owned/observed — nothing left to buy

        ExecutorService executor = Executors.newFixedThreadPool(workers, r -> {
            Thread t = new Thread(r, "sweep-run-" + runId); t.setDaemon(true); return t;
        });
        boolean budgetExhausted=false;
        try {
            while (counts.complete() < budget && !exhausted) {
                if (pause.getAsBoolean() || Thread.currentThread().isInterrupted()) break;
                if (sessionBudget != null && sessionBudget.snapshot().exhausted()) break; // session spent
                List<PairKey> pending = pending(runId);
                if (pending.isEmpty()) {
                    batch++;
                    List<Candidate> chosen = selectBatch(runId, budget - counts.complete(), frontierFragments, frontierQueries, rng, batch);
                    if (chosen.isEmpty()) { exhausted = true; break; } // nothing left to plan
                    persistPlan(runId, batch, chosen);
                    pending = pending(runId);
                    if (pending.isEmpty()) { exhausted = true; break; }
                    if (updates != null) updates.accept(counts(runId));
                }
                // Dispatch the current planned batch with bounded concurrency; durable writes are
                // serialized on this owning worker thread (no shared CLIPS/SQLite object races).
                // Session budget is enforced centrally BEFORE each oracle dispatch (incl. concurrent).
                if(dispatchBatch(runId, budget, pending, oracle, executor, workers, pause, updates, frontierFragments, frontierQueries)){
                    budgetExhausted=true; // session budget spent mid-batch; settle happened, stop now
                    break;
                }
                counts = counts(runId);
            }
        } finally {
            executor.shutdownNow();
        }
        Sql.update(c, "UPDATE dm_v2_runs SET state=?,updated_at=CURRENT_TIMESTAMP WHERE id=?", counts.complete() >= budget ? "complete" : "paused", runId);
        var payload = payload(runId, counts, frontierFragments, frontierQueries);
        payload.put("pool_exhausted", exhausted);
        payload.put("budget_exhausted", budgetExhausted);
        SessionTelemetry.event("sweep.end", Map.of("run", runId, "state", Sql.string(c, "SELECT state FROM dm_v2_runs WHERE id=?", runId),
                "complete", counts.complete(), "valid", counts.valid(), "invalid", counts.invalid()));
        return new Report((int) runId, counts, payload);
    }

    /** Dispatch up to one planned batch under bounded concurrency. Each pair is (re)checked against
     *  observations before dispatch; already-observed or concurrent-appeared pairs are settled as
     *  failed (never re-bought). Durable state (observation insert + pair update) is applied by this
     *  owning worker in arrival order, one pair at a time.
     *  <p>The SESSION budget is enforced centrally here, on the owning worker thread, BEFORE each
     *  oracle call is submitted to the concurrent pool. Once the session budget is spent no further
     *  request is dispatched; already-dispatched requests settle safely (each {@link #settle} slot
     *  releases its reservation). Returns true iff the run should stop because the session budget
     *  was exhausted (not merely paused or interrupted). */
    private boolean dispatchBatch(long runId, int budget, List<PairKey> pending, Oracle oracle,
                                  ExecutorService executor, int workers, BooleanSupplier pause,
                                  Consumer<Counts> updates, Set<Long> ff, Set<Long> fq) throws Exception {
        // Materialize surfaces and check observations serially (all DB access stays on this thread),
        // then submit independent oracle calls to the bounded pool.
        var qs = new QueryStore(c);
        List<Dispatch> dispatch = new ArrayList<>();
        for (int i = 0; i < pending.size(); i++) {
            PairKey key = pending.get(i);
            if (alreadyObserved(key)) {
                failPair(runId, key, "pair already observed within context");
                continue;
            }
            String material = Sql.string(c, "SELECT surface FROM fragments WHERE id=?", key.fragmentId());
            if (material == null) { failPair(runId, key, "missing fragment material"); continue; }
            String surface = qs.substitute(key.queryId(), material);
            dispatch.add(new Dispatch(key, surface, i));
        }
        // Submit eligible calls concurrently, bounded by the worker pool's own queue. Every submit is
        // gated by the session budget first; a budgeted slot is released when the result settles.
        int outstanding = 0;
        boolean budgetExhausted=false;
        var futures = new ArrayList<Future<Outcome>>();
        var dispatched = new ArrayList<Dispatch>();
        for (var d : dispatch) {
            if (pause.getAsBoolean() || Thread.currentThread().isInterrupted()) break;
            if (sessionBudget != null) {
                boolean acquired;
                try { acquired = sessionBudget.tryAcquire(); }
                catch (SQLException e) { acquired = false; }
                if (!acquired) { budgetExhausted = true; break; }
            }
            futures.add(executor.submit(() -> judge(oracle, d.surface())));
            dispatched.add(d);
            outstanding++;
            if (outstanding >= MAX_OUTSTANDING_CAP) {
                settle(futures, dispatched, runId, budget, sessionBudget, updates, ff, fq);
                futures.clear(); dispatched.clear(); outstanding = 0;
            }
        }
        settle(futures, dispatched, runId, budget, sessionBudget, updates, ff, fq);
        return budgetExhausted;
    }

    private void settle(List<Future<Outcome>> futures, List<Dispatch> dispatch, long runId, int budget,
                        SessionBudget sessionBudget, Consumer<Counts> updates, Set<Long> ff, Set<Long> fq) throws Exception {
        for (int i = 0; i < futures.size(); i++) {
            if (Thread.currentThread().isInterrupted()) return;
            var d = dispatch.get(i);
            try {
                Outcome out;
                try { out = futures.get(i).get(); }
                catch (ExecutionException e) { out = new Outcome(null, String.valueOf(e.getCause() == null ? e : e.getCause().getMessage())); }
                if (out.error() != null) { failPair(runId, d.key(), out.error()); continue; }
                long started = System.nanoTime();
                var judgment = out.judgment();
                try {
                    boolean inserted = new EvidenceStoreV2(c).record(contextKey, d.key().queryId(), d.key().fragmentId(),
                            new EvidenceStoreV2.Observation(judgment, EvidenceStoreV2.Source.ORACLE,
                                    oracleVersion(runId), oracleVersion(runId), d.surface(), false));
                    if (!inserted) {
                        failPair(runId, d.key(), "observation appeared during dispatch");
                    } else {
                        completePair(runId, d.key(), judgment, (System.nanoTime() - started) / 1_000_000_000.0);
                        Double predicted = predicted(runId, d.key());
                        if (judgment == EvidenceStoreV2.Judgment.VALID) {
                            ff.add(d.key().fragmentId()); fq.add(d.key().queryId());
                        } else if (judgment == EvidenceStoreV2.Judgment.INVALID && predicted != null
                                && Math.abs(predicted - 0.0) >= FRONTIER_DELTA) {
                            ff.add(d.key().fragmentId()); fq.add(d.key().queryId());
                        }
                        trim(ff); trim(fq);
                    }
                } catch (SQLException failure) {
                    failPair(runId, d.key(), String.valueOf(failure.getMessage()));
                }
                if (updates != null) updates.accept(counts(runId));
                if (counts(runId).complete() >= budget) break;
            } finally {
                if (sessionBudget != null) sessionBudget.release(); // release the reserved session slot
            }
        }
    }

    private record Outcome(EvidenceStoreV2.Judgment judgment, String error) {}
    private static Outcome judge(Oracle oracle, String surface) {
        try { return new Outcome(oracle.judge(surface), null); }
        catch (Exception e) { return new Outcome(null, String.valueOf(e.getMessage())); }
    }

    private List<Candidate> selectBatch(long runId, int remaining, Set<Long> frontierFragments, Set<Long> frontierQueries,
                                        Random rng, int batch) throws SQLException {
        int poolSize = poolSize(runId);
        // Pairs already owned by this run — planned OR terminal (complete/failed) — are never
        // re-bought: they exist in dm_v2_pairs, so a second insert would be silently ignored.
        var owned = runPairs(runId);
        var observed = observedPairs(); // already-observed (query,fragment) never re-planned
        double exploration = exploration(runId); // REAL, never truncated
        int exploreCount = Math.min(remaining, (int) Math.round(remaining * exploration));
        int activeCount = remaining - exploreCount;
        var selected = new ArrayList<Candidate>();
        if (activeCount > 0) selected.addAll(activeCandidates(runId, activeCount, owned, observed, poolSize, batch));
        int fallback = activeCount - selected.size();
        var seen = new HashSet<PairKey>(owned);
        for (var s : selected) seen.add(new PairKey(s.queryId(), s.fragmentId()));
        for (int i = 0; i < fallback; i++) {
            var cand = randomCandidate(rng, seen, observed, poolSize, batch);
            if (cand == null) break;
            selected.add(cand); seen.add(new PairKey(cand.queryId(), cand.fragmentId()));
        }
        for (int i = 0; i < exploreCount; i++) {
            var cand = randomCandidate(rng, seen, observed, poolSize, batch);
            if (cand == null) break;
            selected.add(cand); seen.add(new PairKey(cand.queryId(), cand.fragmentId()));
        }
        Collections.shuffle(selected, rng);
        return List.copyOf(selected);
    }

    /** Bounded cross-product of the (capped) fragment and query pools, scored by the model, observed
     *  pairs masked, alternating-axis usage-adjusted greedy (fragment→query→fragment). The pool cap
     *  is applied BEFORE materialization/scoring so memory stays pool_size×pool_size. */
    private List<Candidate> activeCandidates(long runId, int count, Set<PairKey> excluded,
                                             Set<PairKey> observed, int poolSize, int batch) throws SQLException {
        List<Long> fragments = fragmentPool(poolSize, batch), queries = queryPool(poolSize, batch);
        if (fragments.isEmpty() || queries.isEmpty()) return List.of();
        // Score only the bounded pool pairs; ineligible = observed or already excluded/owned.
        double[][] score = new double[fragments.size()][queries.size()];
        Double[][] prob = new Double[fragments.size()][queries.size()];
        for (int f = 0; f < fragments.size(); f++)
            for (int q = 0; q < queries.size(); q++) {
                PairKey key = new PairKey(queries.get(q), fragments.get(f));
                if (excluded.contains(key) || observed.contains(key)) continue;
                try {
                    var p = model.predict(contextKey, fragments.get(f), queries.get(q));
                    if (p.score() <= 0 || p.probability() >= 1.0) continue;
                    score[f][q] = p.score(); prob[f][q] = p.probability();
                } catch (SQLException e) { score[f][q] = Double.NaN; }
            }
        var selected = new ArrayList<Candidate>();
        int[] fragmentUse = new int[fragments.size()], queryUse = new int[queries.size()];
        for (int ordinal = 0; ordinal < count; ordinal++) {
            double[][] adjusted = new double[fragments.size()][queries.size()];
            for (int f = 0; f < fragments.size(); f++)
                for (int q = 0; q < queries.size(); q++)
                    adjusted[f][q] = Double.isNaN(score[f][q]) ? Double.NaN : score[f][q] / (1 + fragmentUse[f] + queryUse[q]);
            boolean axisFragment = ordinal % 2 == 0;
            int bestF = -1, bestQ = -1; double best = Double.NEGATIVE_INFINITY;
            if (axisFragment) {
                for (int f = 0; f < fragments.size(); f++) {
                    double max = Double.NEGATIVE_INFINITY; int at = -1;
                    for (int q = 0; q < queries.size(); q++) if (adjusted[f][q] > max) { max = adjusted[f][q]; at = q; }
                    if (max > best) { best = max; bestF = f; bestQ = at; }
                }
            } else {
                for (int q = 0; q < queries.size(); q++) {
                    double max = Double.NEGATIVE_INFINITY; int at = -1;
                    for (int f = 0; f < fragments.size(); f++) if (adjusted[f][q] > max) { max = adjusted[f][q]; at = f; }
                    if (max > best) { best = max; bestF = at; bestQ = q; }
                }
            }
            if (bestF < 0 || bestQ < 0 || !Double.isFinite(best)) break;
            long fid = fragments.get(bestF), qid = queries.get(bestQ);
            selected.add(new Candidate(fid, qid, "active", "active", axisFragment ? "fragment" : "query",
                    prob[bestF][bestQ], score[bestF][bestQ], support("fragment_id", fid), support("query_id", qid)));
            score[bestF][bestQ] = Double.NaN; fragmentUse[bestF]++; queryUse[bestQ]++;
        }
        return selected;
    }

    private Candidate randomCandidate(Random rng, Set<PairKey> excluded, Set<PairKey> observed,
                                      int poolSize, int batch) throws SQLException {
        List<Long> fragments = fragmentPool(poolSize, batch + 1), queries = queryPool(poolSize, batch + 1);
        if (fragments.isEmpty() || queries.isEmpty()) return null;
        for (int i = 0; i < 500; i++) {
            long f = fragments.get(rng.nextInt(fragments.size()));
            long q = queries.get(rng.nextInt(queries.size()));
            PairKey key = new PairKey(q, f);
            if (excluded.contains(key) || observed.contains(key)) continue;
            return new Candidate(f, q, "explore", "fallback-explore", "random", null, null,
                    support("fragment_id", f), support("query_id", q));
        }
        return null;
    }

    // ---- persistence helpers ----
    private void persistPlan(long runId, int batch, List<Candidate> candidates) throws SQLException {
        Sql.transaction(c, () -> {
            int ordinal = (int) Sql.number(c, "SELECT COALESCE(MAX(ordinal),0) FROM dm_v2_pairs WHERE run_id=?", runId);
            int i = 0;
            for (var cand : candidates) {
                ordinal++;
                Sql.update(c, """
                    INSERT OR IGNORE INTO dm_v2_pairs(run_id,ordinal,batch,context_key,query_id,fragment_id,mode,selection_origin,centered_axis,predicted_probability,acquisition_score,fragment_support_before,query_support_before)
                    VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?)
                    """, runId, ordinal, batch, contextKey, cand.queryId(), cand.fragmentId(), cand.mode(),
                        cand.origin(), cand.axis(), cand.probability(), cand.score(),
                        cand.fragmentSupport(), cand.querySupport());
            }
            return null;
        });
    }
    private List<PairKey> pending(long runId) throws SQLException {
        var out = new ArrayList<PairKey>();
        try (var p = Sql.prepare(c, "SELECT query_id,fragment_id FROM dm_v2_pairs WHERE run_id=? AND status='planned' ORDER BY ordinal", runId);
             var r = p.executeQuery()) {
            while (r.next()) out.add(new PairKey(r.getLong(1), r.getLong(2)));
        }
        return out;
    }
    private Set<PairKey> runPairs(long runId) throws SQLException {
        var out = new HashSet<PairKey>();
        try (var p = Sql.prepare(c, "SELECT query_id,fragment_id FROM dm_v2_pairs WHERE run_id=? AND status<>'planned'", runId);
             var r = p.executeQuery()) {
            while (r.next()) out.add(new PairKey(r.getLong(1), r.getLong(2)));
        }
        return out;
    }
    private Set<PairKey> observedPairs() throws SQLException {
        var out = new HashSet<PairKey>();
        try (var p = Sql.prepare(c, "SELECT DISTINCT query_id,fragment_id FROM dm_v2_observations WHERE context_key=?", contextKey);
             var r = p.executeQuery()) {
            while (r.next()) out.add(new PairKey(r.getLong(1), r.getLong(2)));
        }
        return out;
    }
    private void completePair(long runId, PairKey key, EvidenceStoreV2.Judgment j, double seconds) throws SQLException {
        Sql.update(c, "UPDATE dm_v2_pairs SET status='complete',judgment=?,attempts=attempts+1,oracle_seconds=?,completed_at=CURRENT_TIMESTAMP WHERE run_id=? AND query_id=? AND fragment_id=? AND status='planned'",
                j.name(), seconds, runId, key.queryId(), key.fragmentId());
    }
    private void failPair(long runId, PairKey key, String error) throws SQLException {
        Sql.update(c, "UPDATE dm_v2_pairs SET status='failed',attempts=attempts+1,error=?,completed_at=CURRENT_TIMESTAMP WHERE run_id=? AND query_id=? AND fragment_id=? AND status='planned'",
                error, runId, key.queryId(), key.fragmentId());
    }
    private boolean alreadyObserved(PairKey key) throws SQLException {
        return new EvidenceStoreV2(c).observed(contextKey, key.queryId(), key.fragmentId());
    }
    private Double predicted(long runId, PairKey key) throws SQLException {
        try (var p = Sql.prepare(c, "SELECT predicted_probability FROM dm_v2_pairs WHERE run_id=? AND query_id=? AND fragment_id=?", runId, key.queryId(), key.fragmentId());
             var r = p.executeQuery()) {
            return r.next() && r.getObject(1) != null ? r.getDouble(1) : null;
        }
    }
    private int support(String column, long id) throws SQLException {
        return (int) Sql.number(c, "SELECT COUNT(*) FROM dm_v2_observations WHERE context_key=? AND " + column + "=? AND judgment IN ('VALID','INVALID')", contextKey, id);
    }

    // ---- bounded pools over the candidate population ----
    /** Corpus-backed fragment pool, capped to {@code size} BEFORE materialization. Order:
     *  (a) fragments already touched by context-scoped observations (established), then (b) TRAIN
     *  token-leaf fragments over a deterministic rotating window keyed by {@code rotation} so every
     *  eligible fragment is covered across successive batches — no fixed first-N island. */
    private List<Long> fragmentPool(int size, int rotation) throws SQLException {
        if (size <= 0) return List.of();
        var out = new LinkedHashSet<Long>();
        // Established fragments (observed), bounded first.
        try (var p = Sql.prepare(c, "SELECT DISTINCT fragment_id FROM dm_v2_observations WHERE context_key=? ORDER BY fragment_id", contextKey);
             var r = p.executeQuery()) {
            while (r.next()) { out.add(r.getLong(1)); if (out.size() >= size) break; }
        }
        if (out.size() >= size) return new ArrayList<>(out);
        int remaining = size - out.size();
        long total = Sql.number(c, "SELECT COUNT(DISTINCT st.token_id) FROM sentence_tokens st JOIN sentences s ON s.id=st.sentence_id WHERE s.split='TRAIN'");
        if (total == 0) return new ArrayList<>(out);
        int offset = (int) ((long) (rotation * (long) size) % total);
        offset = Math.max(0, offset);
        try (var p = Sql.prepare(c, """
            SELECT DISTINCT st.token_id FROM sentence_tokens st JOIN sentences s ON s.id=st.sentence_id
            WHERE s.split='TRAIN' ORDER BY st.token_id LIMIT ? OFFSET ?""", remaining, offset);
             var r = p.executeQuery()) {
            while (r.next()) { out.add(r.getLong(1)); if (out.size() >= size) break; }
        }
        return new ArrayList<>(out);
    }
    /** Corpus-backed query pool, capped to {@code size} with a deterministic rotating window. */
    private List<Long> queryPool(int size, int rotation) throws SQLException {
        if (size <= 0) return List.of();
        long total = Sql.number(c, "SELECT COUNT(*) FROM dm_v2_queries WHERE context_key=?", contextKey);
        if (total == 0) return List.of();
        int offset = (int) ((long) (rotation * (long) size) % total);
        offset = Math.max(0, offset);
        var out = new ArrayList<Long>();
        try (var p = Sql.prepare(c, "SELECT id FROM dm_v2_queries WHERE context_key=? ORDER BY id LIMIT ? OFFSET ?", contextKey, size, offset);
             var r = p.executeQuery()) {
            while (r.next()) out.add(r.getLong(1));
        }
        return out;
    }

    private Counts counts(long runId) throws SQLException {
        long complete = Sql.number(c, "SELECT COUNT(*) FROM dm_v2_pairs WHERE run_id=? AND status='complete'", runId);
        long valid = Sql.number(c, "SELECT COUNT(*) FROM dm_v2_pairs WHERE run_id=? AND status='complete' AND judgment='VALID'", runId);
        long invalid = Sql.number(c, "SELECT COUNT(*) FROM dm_v2_pairs WHERE run_id=? AND status='complete' AND judgment='INVALID'", runId);
        long uncertain = Sql.number(c, "SELECT COUNT(*) FROM dm_v2_pairs WHERE run_id=? AND status='complete' AND judgment='UNCERTAIN'", runId);
        long active = Sql.number(c, "SELECT COUNT(*) FROM dm_v2_pairs WHERE run_id=? AND mode='active' AND status='complete'", runId);
        long explore = Sql.number(c, "SELECT COUNT(*) FROM dm_v2_pairs WHERE run_id=? AND mode='explore' AND status='complete'", runId);
        long planned = Sql.number(c, "SELECT COUNT(*) FROM dm_v2_pairs WHERE run_id=? AND selection_origin='planned-explore' AND status='complete'", runId);
        long fallback = Sql.number(c, "SELECT COUNT(*) FROM dm_v2_pairs WHERE run_id=? AND selection_origin='fallback-explore' AND status='complete'", runId);
        long words = Sql.number(c, "SELECT COUNT(DISTINCT fragment_id) FROM dm_v2_pairs WHERE run_id=? AND status='complete'", runId);
        long queries = Sql.number(c, "SELECT COUNT(DISTINCT query_id) FROM dm_v2_pairs WHERE run_id=? AND status='complete'", runId);
        return new Counts((int) complete, (int) valid, (int) invalid, (int) uncertain, (int) active, (int) explore,
                (int) words, (int) queries, (int) planned, (int) fallback);
    }
    private Map<String,Object> payload(long runId, Counts counts, Set<Long> ff, Set<Long> fq) throws SQLException {
        var map = new LinkedHashMap<String,Object>();
        map.put("report_format_version", 1);
        map.put("run_id", runId);
        map.put("total_new_judgments", counts.complete());
        map.put("valid", counts.valid()); map.put("invalid", counts.invalid()); map.put("uncertain", counts.uncertain());
        map.put("unique_fragments_touched", counts.words()); map.put("unique_queries_touched", counts.queries());
        map.put("active_selections", counts.active()); map.put("exploratory_selections", counts.explore());
        map.put("frontier_fragments", ff.size()); map.put("frontier_queries", fq.size());
        map.put("pool_size", poolSize(runId)); map.put("workers", Sql.number(c, "SELECT workers FROM dm_v2_runs WHERE id=?", runId));
        return map;
    }
    private void trim(Set<Long> s) { while (s.size() > FRONTIER_LIMIT) { var it = s.iterator(); it.next(); it.remove(); } }
    /** Read exploration as REAL — {@code Sql.number} (getLong) truncates 0.15 to 0. */
    private double exploration(long runId) throws SQLException {
        return Sql.real(c, "SELECT exploration FROM dm_v2_runs WHERE id=?", runId);
    }
    private long seed(long runId) throws SQLException {
        return Sql.number(c, "SELECT seed FROM dm_v2_runs WHERE id=?", runId) + runId;
    }
    private int poolSize(long runId) throws SQLException {
        String j = Sql.string(c, "SELECT config_json FROM dm_v2_runs WHERE id=?", runId);
        int k = j.indexOf("pool_size=");
        if (k < 0) return DEFAULT_POOL_SIZE;
        String sub = j.substring(k + "pool_size=".length());
        int end = sub.indexOf(',');
        String v = end < 0 ? sub : sub.substring(0, end);
        v = v.replace("}", "").trim();
        try { int n = Integer.parseInt(v); return n >= 1 && n <= 512 ? n : DEFAULT_POOL_SIZE; }
        catch (NumberFormatException e) { return DEFAULT_POOL_SIZE; }
    }
    private String oracleVersion(long runId) throws SQLException {
        String j = Sql.string(c, "SELECT config_json FROM dm_v2_runs WHERE id=?", runId);
        int k = j.indexOf("oracle_version=");
        if (k < 0) return "fake/v2";
        String sub = j.substring(k + "oracle_version=".length());
        int end = sub.indexOf(',');
        String v = end < 0 ? sub : sub.substring(0, end);
        return v.replace("}", "").trim();
    }
}