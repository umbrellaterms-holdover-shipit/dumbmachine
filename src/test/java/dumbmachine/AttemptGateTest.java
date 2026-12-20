package dumbmachine;

import dumbmachine.learning.SessionBudget;
import dumbmachine.persistence.*;
import java.util.*;

/** REAL_CORPUS_ACCEPTANCE P0 — per-HTTP-attempt budget accounting at the attempt boundary:
 *  a RETRY of an already-reserved logical request consumes an additional DURABLE slot
 *  (survives reopen; never replenished implicitly), is refused fail-closed when the budget is
 *  spent, and never inflates the in-flight gauge (that stays carried by the logical
 *  reservation). Logical reservations remain acquire/release pairs. */
public final class AttemptGateTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}

    public static void main(String[] args)throws Exception{
        try(var c=Database.memory()){
            var budget=new SessionBudget(c);
            budget.setLimit(3);

            // Logical reservation (in-flight) + two retry attempts: durable consumed grows to 3,
            // in-flight stays 1 (the logical reservation carries it; retries never bump it).
            check(budget.tryAcquire(),"logical reservation refused");
            check(budget.tryAcquireAttempt("Oracle","connect-retry-1"),"first retry refused with slots left");
            check(budget.tryAcquireAttempt("Oracle","connect-retry-2"),"second retry refused with slots left");
            var snap=budget.snapshot();
            check(snap.consumed()==3,"attempt retries not durably consumed: "+snap.consumed());
            check(snap.inFlight()==1,"retry attempt inflated the in-flight gauge: "+snap.inFlight());

            // Budget spent: further attempts refused FAIL-CLOSED (durable consumed stays 3).
            check(!budget.tryAcquireAttempt("Oracle","connect-retry-3"),"attempt granted beyond the durable cap");
            check(!budget.tryAcquire(),"logical slot granted beyond the durable cap");
            check(budget.snapshot().consumed()==3,"refused attempt changed durable consumed");

            // Durability: the consumption survives a fresh connection over the same database file
            // semantics (reopen) — here the same connection's durable row; resume/restart must not
            // replenish it.
            try(var p=Sql.prepare(c,"SELECT consumed,budget_limit FROM session_budget WHERE id=1");var r=p.executeQuery()){
                check(r.next()&&r.getLong(1)==3&&r.getLong(2)==3,"durable budget row wrong after attempts");
            }

            // Released logical slot frees ONLY the in-flight gauge, never durable consumed.
            budget.release();
            check(budget.snapshot().inFlight()==0,"release did not settle the in-flight gauge");
            check(budget.snapshot().consumed()==3,"release erroneously refunded durable consumption");

            // A refused gate must also work through the functional seam the provider adapters use.
            SessionBudget.AttemptGate gate=budget::tryAcquireAttempt;
            check(!gate.tryAcquire("Author","connect-retry-4"),"adapter seam granted beyond cap");
        }
        System.out.println("PASS: attempt-gate accounting — retries consume durable slots at the attempt boundary, fail-closed when spent, in-flight distinct");
    }
}
