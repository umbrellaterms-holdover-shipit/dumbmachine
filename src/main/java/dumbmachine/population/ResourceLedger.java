package dumbmachine.population;

import dumbmachine.persistence.Sql;
import dumbmachine.telemetry.SessionTelemetry;
import java.sql.*;
import java.util.Map;

/** Population-wide durable reservation ledger. Every physical paid attempt (author run or oracle attempt) is
 *  reserved once under the SQLite writer lock, checked against global and per-stage caps in the same
 *  transaction, settled with the reported cost or kept as an unknown reservation. No double counting. */
public final class ResourceLedger {
    public static final String AUTHOR="AUTHOR", ORACLE="ORACLE";
    public static final String AUTHOR_RUN="AUTHOR_RUN", ORACLE_ATTEMPT="ORACLE_ATTEMPT";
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
            throw new SQLException("Population total spend cap would be exceeded (accounted $"+String.format(java.util.Locale.ROOT,"%.4f",accounted/1e6)+", reservation $"+String.format(java.util.Locale.ROOT,"%.4f",amount/1e6)+", cap $"+String.format(java.util.Locale.ROOT,"%.4f",totalCap/1e6)+")");
        if(stageCap>=0){
            long stage=stageMicros(c,population,kind);
            if(stage+amount>stageCap)
                throw new SQLException("Population "+kind+" spend cap would be exceeded (accounted $"+String.format(java.util.Locale.ROOT,"%.4f",stage/1e6)+", reservation $"+String.format(java.util.Locale.ROOT,"%.4f",amount/1e6)+", cap $"+String.format(java.util.Locale.ROOT,"%.4f",stageCap/1e6)+")");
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
    private static long accountedMicros(Connection c,long population)throws SQLException{
        return Sql.number(c,"SELECT COALESCE(SUM(MAX(amount_micros,COALESCE(actual_micros,0))),0) FROM reservation_ledger WHERE population_id=? AND state IN ('RESERVED','ACTUAL')",population);
    }
    private static long stageMicros(Connection c,long population,String kind)throws SQLException{
        return Sql.number(c,"SELECT COALESCE(SUM(MAX(amount_micros,COALESCE(actual_micros,0))),0) FROM reservation_ledger WHERE population_id=? AND kind=? AND state IN ('RESERVED','ACTUAL')",population,kind);
    }
    public Summary summary(long population)throws SQLException{
        if(Sql.number(c,"SELECT COUNT(*) FROM populations WHERE id=?",population)==0)throw new SQLException("Unknown population");
        long reserved=Sql.number(c,"SELECT COALESCE(SUM(MAX(amount_micros,COALESCE(actual_micros,0))),0) FROM reservation_ledger WHERE population_id=? AND state IN ('RESERVED','ACTUAL')",population);
        long known=Sql.number(c,"SELECT COALESCE(SUM(actual_micros),0) FROM reservation_ledger WHERE population_id=? AND state='ACTUAL'",population);
        long totalCap=cap(c,population,"total_cap_micros");
        boolean overrun=totalCap>=0&&reserved>totalCap;
        long available=totalCap<0?-1:Math.max(0,totalCap-reserved);
        return new Summary(population,reserved,known,reserved,available,overrun);
    }
    /** Sum of currently-released reservations for reporting; unused budget is spendable again. */
    public long releasedMicros(long population)throws SQLException{
        return Sql.number(c,"SELECT COALESCE(SUM(amount_micros),0) FROM reservation_ledger WHERE population_id=? AND state='RELEASED'",population);
    }
}
