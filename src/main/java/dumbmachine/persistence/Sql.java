package dumbmachine.persistence;

import java.sql.*;
import java.util.concurrent.atomic.AtomicLong;

public final class Sql {
    private Sql() {}
    @FunctionalInterface public interface Work<T> { T run() throws SQLException; }

    // ---- aggregate DB telemetry (REAL_CORPUS_ACCEPTANCE P1): process-wide statement/transaction
    // counters, drained into live snapshots and heartbeat exports. Aggregate ONLY — never per-
    // statement logging. Direct PreparedStatement users (bulk windows) increment via countStatement().
    public static final AtomicLong STATEMENTS=new AtomicLong();
    public static final AtomicLong TRANSACTIONS=new AtomicLong();
    public static final AtomicLong STATEMENT_ERRORS=new AtomicLong();
    public static void countStatement(int n){if(n>0)STATEMENTS.addAndGet(n);}
    public static void countTransaction(){TRANSACTIONS.incrementAndGet();}

    public static <T> T transaction(Connection c, Work<T> work) throws SQLException {
        if (!c.getAutoCommit()) throw new SQLException("Nested transaction not allowed");
        c.setAutoCommit(false);
        TRANSACTIONS.incrementAndGet();
        try {
            T result = work.run();
            c.commit();
            return result;
        } catch (SQLException | RuntimeException e) {
            try { c.rollback(); } catch (SQLException rollback) { e.addSuppressed(rollback); }
            throw e;
        } finally { c.setAutoCommit(true); }
    }
    public static PreparedStatement prepare(Connection c, String sql, Object... args) throws SQLException {
        PreparedStatement p;
        try { p = c.prepareStatement(sql); STATEMENTS.incrementAndGet(); }
        catch (SQLException e) { STATEMENT_ERRORS.incrementAndGet(); throw e; }
        try {
            for (int i=0; i<args.length; i++) p.setObject(i+1,args[i]);
            return p;
        } catch (SQLException e) { p.close(); throw e; }
    }
    public static int update(Connection c, String sql, Object... args) throws SQLException {
        try (var p = prepare(c,sql,args)) { return p.executeUpdate(); }
    }
    public static long number(Connection c, String sql, Object... args) throws SQLException {
        try (var p = prepare(c,sql,args); var r = p.executeQuery()) {
            if (!r.next()) throw new SQLException("Expected a row");
            return r.getLong(1);
        }
    }
    /** Read a REAL (double) column — {@link #number} uses {@code getLong} which truncates
     *  fractional values such as exploration 0.15 to 0. Use this for any REAL column. */
    public static double real(Connection c, String sql, Object... args) throws SQLException {
        try (var p = prepare(c,sql,args); var r = p.executeQuery()) {
            if (!r.next()) throw new SQLException("Expected a row");
            return r.getDouble(1);
        }
    }
    public static String string(Connection c, String sql, Object... args) throws SQLException {
        try (var p = prepare(c,sql,args); var r = p.executeQuery()) {
            if (!r.next()) throw new SQLException("Expected a row");
            return r.getString(1);
        }
    }
    /** Single string value, or null when no row matches (missing optionals stay null). */
    public static String stringOrNull(Connection c, String sql, Object... args) throws SQLException {
        try (var p = prepare(c,sql,args); var r = p.executeQuery()) {
            return r.next() ? r.getString(1) : null;
        }
    }
    public static long insert(Connection c, String sql, Object... args) throws SQLException {
        try (var p = prepare(c,sql,args); var r = p.executeQuery()) {
            if (!r.next()) throw new SQLException("INSERT must return id");
            return r.getLong(1);
        }
    }
}
