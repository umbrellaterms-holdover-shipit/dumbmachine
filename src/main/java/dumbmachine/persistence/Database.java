package dumbmachine.persistence;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public final class Database {
    private Database() {}

    public static Connection open(Path path) throws SQLException, IOException {
        Path absolute = path.toAbsolutePath().normalize();
        Files.createDirectories(absolute.getParent());
        Connection connection = DriverManager.getConnection("jdbc:sqlite:" + absolute);
        try {
            configure(connection, true);
            migrate(connection);
            return connection;
        } catch (SQLException | RuntimeException e) {
            try { connection.close(); } catch (SQLException close) { e.addSuppressed(close); }
            throw e;
        }
    }

    public static Connection memory() throws SQLException {
        Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:");
        try {
            configure(connection, false);
            migrate(connection);
            return connection;
        } catch (SQLException | RuntimeException e) {
            try { connection.close(); } catch (SQLException close) { e.addSuppressed(close); }
            throw e;
        }
    }

    private static void configure(Connection connection, boolean disk) throws SQLException {
        try (Statement s = connection.createStatement()) {
            s.execute("PRAGMA foreign_keys=ON");
            s.execute("PRAGMA busy_timeout=5000");
            if (disk) {
                s.execute("PRAGMA journal_mode=WAL");
                s.execute("PRAGMA synchronous=NORMAL");
            }
        }
    }

    private static void migrate(Connection connection) throws SQLException {
        connection.setAutoCommit(false);
        try (Statement s = connection.createStatement()) {
            s.execute("""
                CREATE TABLE IF NOT EXISTS schema_migrations (
                    version INTEGER PRIMARY KEY,
                    applied_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                )
                """);
            s.execute("INSERT OR IGNORE INTO schema_migrations(version) VALUES (1)");
            connection.commit();
        } catch (SQLException | RuntimeException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    public static String verify(Connection connection) throws SQLException {
        try (Statement s = connection.createStatement();
             var rows = s.executeQuery("SELECT sqlite_version(), (SELECT MAX(version) FROM schema_migrations)")) {
            if (!rows.next() || rows.getInt(2) != 1) {
                throw new SQLException("Missing or unsupported foundation schema.");
            }
            return "SQLite " + rows.getString(1) + " / schema " + rows.getInt(2);
        }
    }
}
