package dumbmachine.persistence;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;

public final class Database {
    public static final int SCHEMA_VERSION = 33;
    private Database() {}

    public static Connection open(Path path) throws SQLException, IOException {
        Path absolute = path.toAbsolutePath().normalize();
        Files.createDirectories(absolute.getParent());
        return connect("jdbc:sqlite:" + absolute, true);
    }

    /** Lightweight connection for worker threads: no WAL pragma, no migration, larger busy timeout.
     *  The schema must already exist (the coordinator verifies it once before learner threads open). */
    public static Connection client(Path path) throws SQLException {
        return connect("jdbc:sqlite:" + path.toAbsolutePath().normalize(), false, 30000, false);
    }

    public static Connection memory() throws SQLException {
        return connect("jdbc:sqlite::memory:", false, 5000, true);
    }

    private static Connection connect(String url, boolean disk) throws SQLException {
        return connect(url, disk, 5000, true);
    }
    private static Connection connect(String url, boolean disk, int busyTimeout, boolean migrate) throws SQLException {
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
            if (migrate) migrate(c);
            return c;
        } catch (SQLException | RuntimeException e) {
            try { c.close(); } catch (SQLException close) { e.addSuppressed(close); }
            throw e;
        }
    }

    private static void migrate(Connection c) throws SQLException {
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
                if (version > SCHEMA_VERSION) throw new SQLException("Database schema is newer than this build");
                for (long next = version + 1; next <= SCHEMA_VERSION; next++) {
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

    public static String verify(Connection c) throws SQLException {
        try (Statement s = c.createStatement();
             var rows = s.executeQuery("SELECT sqlite_version(), (SELECT MAX(version) FROM schema_migrations)")) {
            if (!rows.next() || rows.getInt(2) != SCHEMA_VERSION) throw new SQLException("Unsupported schema");
            return "SQLite " + rows.getString(1) + " / schema " + rows.getInt(2);
        }
    }
}
