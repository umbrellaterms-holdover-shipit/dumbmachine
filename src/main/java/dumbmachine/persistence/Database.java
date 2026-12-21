package dumbmachine.persistence;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;

public final class Database {
    public static final int SCHEMA_VERSION = 35;
    private Database() {}

    /** Progress listener for STARTUP_RELIABILITY: startup migration reports each applied version
     *  step (a step may legitimately take a while on owner-sized indexes) so readiness shows the
     *  exact operation instead of a blank placeholder. */
    public interface MigrationListener { void step(long version, int index, int total); }

    public static Connection open(Path path) throws SQLException, IOException {
        return open(path, null);
    }

    public static Connection open(Path path, MigrationListener listener) throws SQLException, IOException {
        Path absolute = path.toAbsolutePath().normalize();
        Files.createDirectories(absolute.getParent());
        return connect("jdbc:sqlite:" + absolute, true, 5000, true, listener);
    }

    /** Lightweight connection for worker threads: no WAL pragma, no migration, larger busy timeout.
     *  The schema must already exist (the coordinator verifies it once before learner threads open). */
    public static Connection client(Path path) throws SQLException {
        return connect("jdbc:sqlite:" + path.toAbsolutePath().normalize(), false, 30000, false, null);
    }

    public static Connection memory() throws SQLException {
        return connect("jdbc:sqlite::memory:", false, 5000, true, null);
    }

    private static Connection connect(String url, boolean disk) throws SQLException {
        return connect(url, disk, 5000, true, null);
    }
    private static Connection connect(String url, boolean disk, int busyTimeout, boolean migrate,
                                      MigrationListener listener) throws SQLException {
        Connection c = DriverManager.getConnection(url);
        try {
            try (Statement s = c.createStatement()) {
                s.execute("PRAGMA foreign_keys=ON");
                s.execute("PRAGMA busy_timeout=" + busyTimeout);
                if (disk) {
                    s.execute("PRAGMA journal_mode=WAL");
                    s.execute("PRAGMA synchronous=NORMAL");
                }
            }
            if (migrate) migrate(c, listener);
            return c;
        } catch (SQLException | RuntimeException e) {
            try { c.close(); } catch (SQLException close) { e.addSuppressed(close); }
            throw e;
        }
    }

    /** Current recorded schema version, or 0 when the migration bookkeeping does not exist yet. */
    private static long currentVersion(Connection c) {
        try (Statement s = c.createStatement();
             var rows = s.executeQuery("SELECT MAX(version) FROM schema_migrations")) {
            rows.next();
            return rows.getLong(1);
        } catch (SQLException missingBookkeeping) {
            return 0;
        }
    }

    private static void migrate(Connection c) throws SQLException {
        migrate(c, null);
    }

    private static void migrate(Connection c, MigrationListener listener) throws SQLException {
        // STARTUP_RELIABILITY: an already-current database must NOT pay a write transaction on
        // every open — ordinary reads, budget polls and navigation would otherwise contend for
        // the migration writer lock each time. The fast path is one read-only SELECT.
        long version = currentVersion(c);
        if (version == SCHEMA_VERSION) return;
        if (version > SCHEMA_VERSION) throw new SQLException("Database schema is newer than this build");
        Sql.transaction(c, () -> {
            // Re-read inside the write transaction: another process may have migrated while we
            // waited for the writer lock (busy_timeout), and re-applying steps is not idempotent.
            long start = currentVersion(c);
            if (start == SCHEMA_VERSION) return null;
            if (start > SCHEMA_VERSION) throw new SQLException("Database schema is newer than this build");
            try (Statement s = c.createStatement()) {
                s.execute("""
                    CREATE TABLE IF NOT EXISTS schema_migrations (
                        version INTEGER PRIMARY KEY,
                        applied_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
                s.execute("INSERT OR IGNORE INTO schema_migrations(version) VALUES (1)");
                long from = Sql.number(c,"SELECT MAX(version) FROM schema_migrations");
                if (from > SCHEMA_VERSION) throw new SQLException("Database schema is newer than this build");
                int total = (int) (SCHEMA_VERSION - Math.max(from, 0));
                int index = 0;
                for (long next = from + 1; next <= SCHEMA_VERSION; next++) {
                    index++;
                    if (listener != null) listener.step(next, index, Math.max(total, 1));
                    try (var in = Database.class.getResourceAsStream("/schema/v" + next + ".sql")) {
                        if (in == null) throw new SQLException("Missing migration " + next);
                        // Migration contains plain statements only; no trigger bodies.
                        String source = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                        // Strip whole-line -- comments before splitting so a comment can never be cut
                        // apart at a semicolon (the statements themselves contain no comments).
                        StringBuilder clean = new StringBuilder();
                        for (String line : source.split("\r?\n", -1)) {
                            if (line.stripLeading().startsWith("--")) continue;
                            clean.append(line).append('\n');
                        }
                        for (String statement : clean.toString().split(";")) {
                            if (!statement.isBlank()) s.execute(statement);
                        }
                    } catch (IOException e) { throw new SQLException("Reading migration", e); }
                    s.execute("INSERT INTO schema_migrations(version) VALUES (" + next + ")");
                }
            }
            return null;
        });
    }

    /** Apply migrations up to an explicit target version (test/bootstrap tooling: builds
     *  representative PRE-upgrade databases so startup/migration is verified against the schema
     *  the owner actually had, not only the current one). Same statement semantics as migrate. */
    public static void migrateTo(Connection c, int target) throws SQLException {
        if (target > SCHEMA_VERSION) throw new SQLException("Target schema is newer than this build");
        Sql.transaction(c, () -> {
            try (Statement s = c.createStatement()) {
                s.execute("""
                    CREATE TABLE IF NOT EXISTS schema_migrations (
                        version INTEGER PRIMARY KEY,
                        applied_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
                s.execute("INSERT OR IGNORE INTO schema_migrations(version) VALUES (1)");
                long version = Sql.number(c,"SELECT MAX(version) FROM schema_migrations");
                for (long next = version + 1; next <= target; next++) {
                    try (var in = Database.class.getResourceAsStream("/schema/v" + next + ".sql")) {
                        if (in == null) throw new SQLException("Missing migration " + next);
                        String source = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                        StringBuilder clean = new StringBuilder();
                        for (String line : source.split("\r?\n", -1)) {
                            if (line.stripLeading().startsWith("--")) continue;
                            clean.append(line).append('\n');
                        }
                        for (String statement : clean.toString().split(";")) {
                            if (!statement.isBlank()) s.execute(statement);
                        }
                    } catch (IOException e) { throw new SQLException("Reading migration", e); }
                    s.execute("INSERT INTO schema_migrations(version) VALUES (" + next + ")");
                }
            }
            return null;
        });
    }

    public static String verify(Connection c) throws SQLException {
        try (Statement s = c.createStatement();
             var rows = s.executeQuery("SELECT sqlite_version(), (SELECT MAX(version) FROM schema_migrations)")) {
            if (!rows.next() || rows.getInt(2) != SCHEMA_VERSION) throw new SQLException("Unsupported schema");
            return "SQLite " + rows.getString(1) + " / schema " + rows.getInt(2);
        }
    }
}
