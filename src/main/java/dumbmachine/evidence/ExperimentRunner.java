package dumbmachine.evidence;

import dumbmachine.evidence.EvidenceStore.Judgment;
import dumbmachine.evidence.EvidenceStore.Observation;
import dumbmachine.evidence.EvidenceStore.Query;
import dumbmachine.oracle.Oracle;
import dumbmachine.oracle.OracleBudget;

import java.util.List;

/**
 * Deterministic bounded dispatcher: walks the identity-ordered queue, skips identities that already
 * have a durable observation (dedup — a judged question is never dispatched again, paid or not),
 * refuses at the budget gate BEFORE any paid dispatch, records budget refusals and unsupported
 * criteria as UNKNOWN with explicit provenance (absence is never collapsed into INVALID), and
 * stops promptly on thread interruption. Restart reuses all prior observations; only unanswered
 * identities consume budget.
 */
public final class ExperimentRunner {
    /** Counters reported to UI/telemetry: dispatched, deduped, refused, failed. */
    public record Report(long dispatched, long deduped, long refused, long failed) {
        public String describe() {
            return "dispatched=" + dispatched + " deduped=" + deduped + " refused=" + refused
                + " failed=" + failed;
        }
    }

    private final EvidenceStore evidence;

    public ExperimentRunner(EvidenceStore evidence) {
        this.evidence = evidence;
    }

    /** Runs the queue in order through the oracle; {@code progress} fires after each identity. */
    public Report run(List<Query> queue, Oracle oracle, OracleBudget budget,
                      java.util.function.LongPredicate cancelCheck,
                      java.util.function.BiConsumer<Query, Judgment> progress) {
        long dispatched = 0, deduped = 0, refused = 0, failed = 0;
        for (Query query : queue) {
            if (cancelCheck != null && cancelCheck.test(query.identity()))
                break; // cancelled: durable state keeps everything recorded so far
            if (evidence.hasObservation(query.identity())) {
                deduped++;
                continue;
            }
            evidence.ensureQuery(query);
            if (!oracle.supports(query.criterion())) {
                evidence.recordObservation(new Observation(query.identity(), Judgment.UNKNOWN,
                    oracle.version(), "no-oracle-for-criterion:" + query.criterion(), "",
                    null, null, null, 0));
                refused++;
                continue;
            }
            if (budget != null && !budget.tryAcquire("Oracle", "dispatch")) {
                evidence.recordObservation(new Observation(query.identity(), Judgment.UNKNOWN,
                    oracle.version(), "budget-exhausted", "", null, null, null, 0));
                refused++;
                continue;
            }
            try {
                Observation observation = oracle.judge(query);
                if (budget != null && observation.costMicros() != null)
                    budget.charge(observation.costMicros());
                evidence.recordObservation(observation);
                dispatched++;
                if (progress != null) progress.accept(query, observation.result());
            } catch (Exception failure) {
                // Dispatch failure is recorded distinctly (UNKNOWN), never a silent negative.
                evidence.recordObservation(new Observation(query.identity(), Judgment.UNKNOWN,
                    oracle.version(), "dispatch-failed:" + failure.getClass().getSimpleName(), "",
                    null, null, null, 0));
                failed++;
            }
        }
        return new Report(dispatched, deduped, refused, failed);
    }
}
