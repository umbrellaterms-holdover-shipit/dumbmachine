package dumbmachine.learning;

import dumbmachine.persistence.Sql;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.atomic.AtomicInteger;

/** Cumulative session request budget covering ALL external inference (oracle judgments,
 *  theory-authoring, and provider-bound retries), enforced centrally and durably. It is distinct
 *  from the per-cycle {@code ActiveSweep} budget: the per-cycle budget bounds one cycle of
 *  acquisition, while the session budget bounds the total external requests the machine may
 *  dispatch across an entire learning session.
 *
 *  <p><b>Central enforcement.</b> Every external request must pass {@link #tryAcquire()} before it
 *  is dispatched, including concurrent requests. The gate is a single-row atomic
 *  {@code UPDATE session_budget SET consumed = consumed + 1 WHERE id = 1 AND consumed < limit},
 *  so competing workers (and the Learn and Sweep views) observe one cumulative count with no
 *  overshoot even under concurrency.
 *
 *  <p><b>Durability / no silent replenishment.</b> The consumed count and the operator-configured
 *  limit are persisted. A paused-then-resumed run and an application restart continue from the
 *  durable count — they never reset it. When {@link #tryAcquire()} returns false the session
 *  budget is exhausted; callers stop dispatching gracefully and preserve everything acquired.
 *
 *  <p>In-flight is process-local (a transient, never-durable figure used only for the live UI).
 *  A single machine run is active at a time (coordinator lock), so the static in-flight counter is
 *  unambiguous; it is reset when a fresh continuous run begins.
 */
public final class SessionBudget {
    public static final int DEFAULT_LIMIT = 100;
    private static final AtomicInteger IN_FLIGHT = new AtomicInteger();
    private final Connection c;

    public SessionBudget(Connection c){this.c=c;}

    /** Snapshot of the durable budget plus the process-local in-flight request count. */
    public record Snapshot(int consumed,int limit,int remaining,int inFlight){
        public boolean exhausted(){return remaining<=0;}
    }

    /** Configure the operator-set session limit (>=1). Durable; applies immediately. */
    public void setLimit(int limit)throws SQLException{
        if(limit<1)throw new IllegalArgumentException("Session budget limit must be >= 1");
        Sql.update(c,"INSERT INTO session_budget(id,consumed,budget_limit) VALUES(1,0,?)"
            +" ON CONFLICT(id) DO UPDATE SET budget_limit=excluded.budget_limit",limit);
    }

    /** Read the configured session limit. */
    public int limit()throws SQLException{
        return (int)Sql.number(c,"SELECT budget_limit FROM session_budget WHERE id=1");
    }

    /** Atomically reserve one external-request slot. Returns true if a slot was granted (the caller
     *  MUST {@link #release()} once the request settles, even on failure), false when the session
     *  budget is exhausted. Never throws on exhaustion. */
    public boolean tryAcquire()throws SQLException{
        try(var p=Sql.prepare(c,"UPDATE session_budget SET consumed=consumed+1 WHERE id=1 AND consumed<budget_limit RETURNING consumed");var r=p.executeQuery()){
            if(r.next()){IN_FLIGHT.incrementAndGet();return true;}
        }
        return false;
    }

    /** Release the in-flight slot for a request that was previously acquired. */
    public void release(){IN_FLIGHT.decrementAndGet();}

    /** Durable + in-flight figures for the live UI. */
    public Snapshot snapshot()throws SQLException{
        long consumed=Sql.number(c,"SELECT consumed FROM session_budget WHERE id=1");
        long limit=Sql.number(c,"SELECT budget_limit FROM session_budget WHERE id=1");
        return new Snapshot((int)consumed,(int)limit,(int)(limit-consumed),IN_FLIGHT.get());
    }

    /** Reset the process-local in-flight counter (a fresh continuous run starts with no outstanding
     *  requests; any prior run's releases have already completed). Never touches the durable count. */
    public static void resetInflight(){IN_FLIGHT.set(0);}
}