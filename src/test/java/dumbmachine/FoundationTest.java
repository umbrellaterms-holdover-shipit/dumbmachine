package dumbmachine;

import dumbmachine.clips.NativeSmoke;
import dumbmachine.persistence.Database;
import java.nio.file.Files;
import java.time.Duration;

public final class FoundationTest {
    public static void main(String[] args) throws Exception {
        try (var db = Database.memory()) {
            if (!Database.verify(db).contains("schema " + Database.SCHEMA_VERSION)) throw new AssertionError("Schema verification failed");
            try (var statement = db.createStatement()) {
                statement.execute("CREATE TABLE smoke (id INTEGER PRIMARY KEY, value TEXT NOT NULL)");
                statement.execute("INSERT INTO smoke VALUES (1, 'persisted')");
                try (var rows = statement.executeQuery("SELECT value FROM smoke WHERE id=1")) {
                    if (!rows.next() || !"persisted".equals(rows.getString(1))) throw new AssertionError("SQLite round trip failed");
                }
            }
        }
        var folder = Files.createTempDirectory("dumbmachine-db-test-");
        var path = folder.resolve("test.db");
        try {
            try (var db = Database.open(path); var s = db.createStatement()) {
                s.execute("CREATE TABLE persistence_probe (value TEXT)");
                s.execute("INSERT INTO persistence_probe VALUES ('hello')");
            }
            try (var db = Database.open(path); var s = db.createStatement();
                 var rows = s.executeQuery("SELECT value FROM persistence_probe")) {
                if (!rows.next() || !"hello".equals(rows.getString(1))) throw new AssertionError("Reopen failed");
            }
        } finally {
            Files.deleteIfExists(folder.resolve("test.db-wal"));
            Files.deleteIfExists(folder.resolve("test.db-shm"));
            Files.deleteIfExists(path);
            Files.deleteIfExists(folder);
        }
        System.out.println("PASS: SQLite round trip and reopen");
        System.out.println("PASS: " + NativeSmoke.run(Duration.ofSeconds(15)));
        System.out.println("Foundation tests passed.");
    }
}
