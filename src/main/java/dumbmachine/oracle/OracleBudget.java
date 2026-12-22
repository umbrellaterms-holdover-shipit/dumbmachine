package dumbmachine.oracle;

import dumbmachine.corpus.CorpusStore;

import java.nio.charset.StandardCharsets;

/**
 * Durable paid-attempt budget for oracle work. Enforced at the HTTP attempt boundary BEFORE any
 * provider call (never after spend), persisted as a store artifact so a restart cannot forget
 * spend. Micro-units: USD × 10⁶ ceiling, matching provider usage.cost reporting.
 */
public final class OracleBudget {
    public static final String ARTIFACT = "oracle/budget-v1";

    /** Gate consulted before each paid attempt (including connect retries). */
    public interface AttemptGate {
        boolean tryAcquire(String actor, String purpose);
    }

    private final CorpusStore store;
    private final long limitMicros;
    private final int maxAttempts;
    private long spentMicros;
    private int attempts;

    private OracleBudget(CorpusStore store, long limitMicros, int maxAttempts) {
        this.store = store;
        this.limitMicros = limitMicros;
        this.maxAttempts = maxAttempts;
        load();
    }

    /** Builds (or reloads) the durable budget; limit 0 = nothing may ever be spent. */
    public static OracleBudget load(CorpusStore store, long limitMicros, int maxAttempts) {
        return new OracleBudget(store, limitMicros, maxAttempts);
    }

    private void load() {
        byte[] row = store.artifact(ARTIFACT);
        if (row == null) return;
        String[] parts = new String(row, StandardCharsets.UTF_8).split(",");
        if (parts.length == 2) {
            spentMicros = Long.parseLong(parts[0]);
            attempts = Integer.parseInt(parts[1]);
        }
    }

    private void save() {
        store.putArtifact(ARTIFACT, (spentMicros + "," + attempts).getBytes(StandardCharsets.UTF_8));
    }

    public boolean exhausted() {
        return spentMicros >= limitMicros || attempts >= maxAttempts;
    }

    public long spentMicros() {
        return spentMicros;
    }

    public int attempts() {
        return attempts;
    }

    /** Attempts one paid call: refuses when the cap is reached, otherwise records the attempt
     *  durably before the caller goes to the network. Charge actual cost afterwards. */
    public synchronized boolean tryAcquire(String actor, String purpose) {
        if (exhausted()) return false;
        attempts++;
        save();
        return true;
    }

    /** Records actual paid cost (usage.cost in micros); null = provider did not report cost. */
    public synchronized void charge(Long costMicros) {
        if (costMicros == null || costMicros <= 0) return;
        spentMicros += costMicros;
        save();
    }

    /** The gate handed to paid oracles. */
    public AttemptGate gate() {
        return this::tryAcquire;
    }
}
