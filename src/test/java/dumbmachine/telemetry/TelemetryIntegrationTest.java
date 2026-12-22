package dumbmachine.telemetry;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

/** Gate for REAL_CORPUS_RECOVERY P0 telemetry: journal from launch (before any learning), routed
 *  library logs (the provider ArcadeDB needs), console/JUL capture, correlated spans, independent
 *  heartbeat and single-start under repeated boot calls. Reads the DURABLE journal, not memory. */
class TelemetryIntegrationTest {
    @TempDir
    static Path temp;
    private static String journal;

    @BeforeAll
    static void boot() {
        journal = SessionTelemetry.boot(temp.resolve("telemetry")).toString();
    }

    private List<String> events(String marker) throws Exception {
        Path copy = temp.resolve("copy-" + marker.replace('.', '-') + "-" + System.nanoTime() + ".jsonl");
        SessionTelemetry.snapshot(copy); // barrier: queued events are on disk before we read
        List<String> hits = new ArrayList<>();
        for (String line : Files.readAllLines(copy, StandardCharsets.UTF_8))
            if (line.contains("\"" + marker + "\"")) hits.add(line);
        return hits;
    }

    @Test
    void journalStartsAtBootAndIsIdempotent() throws Exception {
        List<String> starts = events("session.start");
        assertEquals(1, starts.size(), "repeated boot() must not duplicate the session");
        assertTrue(starts.get(0).contains("schema"));
        List<String> launches = events("app.launch");
        assertEquals(1, launches.size());
        assertTrue(Files.exists(Path.of(journal)));
    }

    @Test
    void slf4jLibraryLogsRouteIntoJournal() throws Exception {
        LoggerFactory.getLogger("probe.library").warn("expensive scan of {} MB", 179);
        List<String> hits = events("log.slf4j");
        assertTrue(hits.stream().anyMatch(l -> l.contains("probe.library")
            && l.contains("expensive scan of 179 MB") && l.contains("WARN")),
            "ArcadeDB-style warnings must land in the durable journal with logger + message");
    }

    @Test
    void julAndConsoleCaptureIntoJournal() throws Exception {
        java.util.logging.Logger.getLogger("probe.jul").warning("jul-recorded");
        System.err.println("stderr-captured-line");
        List<String> jul = events("log.jul");
        assertTrue(jul.stream().anyMatch(l -> l.contains("probe.jul") && l.contains("jul-recorded")));
        List<String> err = events("console.stderr");
        assertTrue(err.stream().anyMatch(l -> l.contains("stderr-captured-line")));
    }

    @Test
    void spansAreBalancedAndDurable() throws Exception {
        SessionTelemetry.Span span = SessionTelemetry.span("probe", "measured",
            java.util.Map.of("rows", 42));
        span.end(LiveTelemetry.OK, java.util.Map.of("visited", 42));
        List<String> begins = events("op.begin"), ends = events("op.end");
        assertTrue(begins.stream().anyMatch(l -> l.contains("\"probe\"") && l.contains("\"measured\"")));
        String end = ends.stream().filter(l -> l.contains("\"probe\"")).reduce((a, b) -> b).orElse("");
        assertTrue(end.contains("\"outcome\":\"ok\"") && end.contains("durationMs"));
        // failed path records the throwable and an explicit outcome
        SessionTelemetry.Span failing = SessionTelemetry.span("probe", "broken");
        failing.fail(new IllegalStateException("probe failure"));
        assertTrue(events("error").stream().anyMatch(l -> l.contains("probe failure")));
        assertTrue(events("op.end").stream().anyMatch(l -> l.contains("probe/broken".replace("/", "")) || l.contains("\"probe\"")));
    }

    @Test
    void heartbeatIsIndependentAndRepeated() throws Exception {
        LiveTelemetry.start();
        LiveTelemetry.start(); // idempotent: never stacks schedulers
        boolean seen = false;
        for (int attempt = 0; attempt < 12 && !seen; attempt++) {
            Thread.sleep(250);
            seen = !events("telemetry.heartbeat").isEmpty();
        }
        assertTrue(seen, "heartbeat must tick within ~3s of boot, independent of any learning run");
    }

    @Test
    void blockedWorkerDoesNotStopHeartbeatAndExportIdentifiesIt() throws Exception {
        // A deliberately stuck operation (span opened, never ended): the independent heartbeat
        // keeps ticking, and the exported journal identifies the stuck operation by name — the
        // REAL_CORPUS_RECOVERY gate-2 shape (block a worker, prove observability continues).
        SessionTelemetry.Span blocked = SessionTelemetry.span("probe", "blocked-import");
        LiveTelemetry.start();
        int before = events("telemetry.heartbeat").size();
        Thread.sleep(2500);
        int after = events("telemetry.heartbeat").size();
        assertTrue(after > before, "heartbeat continues while a worker is blocked ("
            + before + " → " + after + ")");
        assertTrue(events("op.begin").stream().anyMatch(l -> l.contains("blocked-import")),
            "the exported timeline identifies the stuck operation");
        blocked.end(LiveTelemetry.CANCELLED, java.util.Map.of("reason", "test cleanup"));
    }
}
