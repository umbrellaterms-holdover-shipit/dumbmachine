package dumbmachine.population;

import dumbmachine.persistence.Sql;
import dumbmachine.telemetry.SessionTelemetry;
import java.sql.*;
import java.util.Map;

/** Population-wide durable reservation ledger. Every physical paid attempt (author run or oracle attempt) is
 *  reserved once under the SQLite writer lock, checked against global and per-stage caps in the same
 *  transaction, settled with the reported cost or kept as an unknown reservation. No double counting.
 *  <p>Settled attempts count their <em>known actual charge</em>; only pending (RESERVED) attempts count their
 *  reservation. Actual overruns still count, so settled entries never lose money that was really spent, and
 *  unnecessary headroom held by settled reservations is returned to the available balance without deleting
 *  history or fabricating costs. */
public final class ResourceLedger {
    public static final String AUTHOR="AUTHOR", ORACLE="ORACLE";
    public static final String AUTHOR_RUN="AUTHOR_RUN", ORACLE_ATTEMPT="ORACLE_ATTEMPT";
    /** The shared spend cap (total or per-stage) would be exceeded by this reservation. This is an expected,
     *  resumable budget condition, never an infrastructure failure. */
    public static final class BudgetExceeded extends SQLException {
        public BudgetExceeded(String message){super(message);}
    }
    public record Summary(long population,long reservedMicros,long knownMicros,long accountedMicros,
                          long availableMicros,boolean overrun){
        public static Summary none(long population){return new Summary(population,0,0,0,0,false);}
    }
    private final Connection c;
    public ResourceLedger(Connection c){this.c=c;}

    public long reserveInTransaction(long population,String kind,String refKind,long refId,long amount)throws SQLException{
        if(c.getAutoCommit())throw new SQLException("Transaction required");
        if(amount<0)throw new IllegalArgumentException("Negative reservation");
        long existing;
        try(var p=Sql.prepare(c,"SELECT id FROM reservation_ledger WHERE ref_kind=? AND ref_id=?",refKind,refId);var r=p.executeQuery()){
            existing=r.next()?r.getLong(1):0;
        }
        if(existing!=0)return existing; // never reserve the same physical attempt twice
        long totalCap=cap(c,population,"total_cap_micros"),stageCap=cap(c,population,kind.equals(AUTHOR)?"author_cap_micros":"oracle_cap_micros");
        long accounted=accountedMicros(c,population);
        // Cap checks (including the current accounted base) happen in this same write transaction.
        if(totalCap>=0&&accounted+amount>totalCap)
            throw new BudgetExceeded("Population total spend cap would be exceeded (accounted $"+String.format(java.util.Locale.ROOT,"%.4f",accounted/1e6)+", reservation $"+String.format(java.util.Locale.ROOT,"%.4f",amount/1e6)+", cap $"+String.format(java.util.Locale.ROOT,"%.4f",totalCap/1e6)+")");
        if(stageCap>=0){
            long stage=stageMicros(c,population,kind);
            if(stage+amount>stageCap)
                throw new BudgetExceeded("Population "+kind+" spend cap would be exceeded (accounted $"+String.format(java.util.Locale.ROOT,"%.4f",stage/1e6)+", reservation $"+String.format(java.util.Locale.ROOT,"%.4f",amount/1e6)+", cap $"+String.format(java.util.Locale.ROOT,"%.4f",stageCap/1e6)+")");
        }
        long reserved=Sql.insert(c,"INSERT INTO reservation_ledger(population_id,kind,ref_kind,ref_id,amount_micros,state) VALUES(?,?,?,?,?,'RESERVED') RETURNING id",
            population,kind,refKind,refId,amount);
        SessionTelemetry.event("ledger.reserve",Map.of("population",population,"kind",kind,"ref",refKind+":"+refId,"amountMicros",amount));
        return reserved;
    }
    /** Settle a completed attempt with its reported cost; unknown cost keeps the reservation. */
    public void settleInTransaction(String refKind,long refId,Long actualMicros)throws SQLException{
        if(c.getAutoCommit())throw new SQLException("Transaction required");
        if(actualMicros==null)return;
        if(actualMicros<0)throw new IllegalArgumentException("Negative actual cost");
        if(Sql.update(c,"UPDATE reservation_ledger SET state='ACTUAL',actual_micros=?,settled_at=CURRENT_TIMESTAMP WHERE ref_kind=? AND ref_id=? AND state='RESERVED'",actualMicros,refKind,refId)!=0)
            SessionTelemetry.event("ledger.settle",Map.of("kind",refKind,"ref",refId,"actualMicros",actualMicros));
    }
    /** Return an unused reservation (a definitely pre-delivery failure that cannot have been charged). */
    public void releaseInTransaction(String refKind,long refId)throws SQLException{
        if(c.getAutoCommit())throw new SQLException("Transaction required");
        if(Sql.update(c,"UPDATE reservation_ledger SET state='RELEASED',settled_at=CURRENT_TIMESTAMP WHERE ref_kind=? AND ref_id=? AND state IN ('RESERVED','ACTUAL')",refKind,refId)!=0)
            SessionTelemetry.event("ledger.release",Map.of("kind",refKind,"ref",refId));
    }
    /**
     * A provider terminal finish=length author reply is a <em>completed paid request</em>, not an ambiguous
     * delivery failure: the author run row already stores the reported usage cost. Settle any still-pending
     * reservation with that recorded cost, so exhausted rounds neither hold budget headroom nor show as unknown.
     * Idempotent; uses only recorded costs, never estimates.
     */
    public void reconcileExhaustedInTransaction(long population)throws SQLException{
        if(c.getAutoCommit())throw new SQLException("Transaction required");
        int settled=Sql.update(c,"UPDATE reservation_ledger SET state='ACTUAL',actual_micros=(SELECT cost_micros FROM author_runs a WHERE a.id=reservation_ledger.ref_id),settled_at=CURRENT_TIMESTAMP WHERE population_id=? AND ref_kind=? AND state='RESERVED' AND EXISTS(SELECT 1 FROM author_runs a WHERE a.id=reservation_ledger.ref_id AND a.state='FAILED' AND a.error='Author reply finish=length' AND a.cost_micros IS NOT NULL)",population,AUTHOR_RUN);
        if(settled!=0)SessionTelemetry.event("ledger.reconcileExhausted",Map.of("population",population,"settled",settled));
    }
    /** Population owning the session, 0 when the session is unowned (legacy/manual accounting is unchanged). */
    public static long populationOf(Connection c,long sessionId)throws SQLException{
        try(var p=Sql.prepare(c,"SELECT COALESCE((SELECT l.population_id FROM learners l JOIN improvement_sessions s ON s.learner_id=l.id WHERE s.id=?),0)",sessionId);var r=p.executeQuery()){
            return r.next()?r.getLong(1):0;
        }
    }
    private static long cap(Connection c,long population,String column)throws SQLException{
        try(var p=Sql.prepare(c,"SELECT "+column+" FROM populations WHERE id=?",population);var r=p.executeQuery()){
            if(!r.next())throw new SQLException("Unknown population "+population);
            return r.getLong(1);
        }
    }
    /** Committed spend base for cap admission: settled rows count their known actual charge (overruns included),
     *  pending rows count their reservation. Released rows spend nothing. */
    private static long accountedMicros(Connection c,long population)throws SQLException{
        return Sql.number(c,"SELECT COALESCE(SUM(CASE WHEN state='ACTUAL' THEN COALESCE(actual_micros,amount_micros) ELSE amount_micros END),0) FROM reservation_ledger WHERE population_id=? AND state IN ('RESERVED','ACTUAL')",population);
    }
    private static long stageMicros(Connection c,long population,String kind)throws SQLException{
        return Sql.number(c,"SELECT COALESCE(SUM(CASE WHEN state='ACTUAL' THEN COALESCE(actual_micros,amount_micros) ELSE amount_micros END),0) FROM reservation_ledger WHERE population_id=? AND kind=? AND state IN ('RESERVED','ACTUAL')",population,kind);
    }
    public Summary summary(long population)throws SQLException{
        if(Sql.number(c,"SELECT COUNT(*) FROM populations WHERE id=?",population)==0)throw new SQLException("Unknown population");
        long reserved=Sql.number(c,"SELECT COALESCE(SUM(amount_micros),0) FROM reservation_ledger WHERE population_id=? AND state='RESERVED'",population);
        long known=Sql.number(c,"SELECT COALESCE(SUM(actual_micros),0) FROM reservation_ledger WHERE population_id=? AND state='ACTUAL'",population);
        long accounted=known+reserved;
        long totalCap=cap(c,population,"total_cap_micros");
        boolean overrun=totalCap>=0&&accounted>totalCap;
        long available=totalCap<0?-1:Math.max(0,totalCap-accounted);
        return new Summary(population,reserved,known,accounted,available,overrun);
    }
    /** Sum of currently-released reservations for reporting; unused budget is spendable again. */
    public long releasedMicros(long population)throws SQLException{
        return Sql.number(c,"SELECT COALESCE(SUM(amount_micros),0) FROM reservation_ledger WHERE population_id=? AND state='RELEASED'",population);
    }
}
