package dumbmachine.loop;

import dumbmachine.corpus.CorpusStore;
import dumbmachine.evidence.EvidenceStore;
import dumbmachine.telemetry.SessionTelemetry;
import dumbmachine.grammar.GrammarStore;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;

/**
 * Session export (milestone 4): one JSON document with the truthful state of the session — corpus
 * summary, every production with its durable lineage, evidence counts, loop state and measured
 * last-round time — plus a sealed copy of the append-only telemetry JSONL. Written to a
 * user-chosen path; never a fixture, never redacted beyond the telemetry's own secret rules.
 */
public final class SessionExport {
    private SessionExport() {}

    public static Path export(Path target, CorpusStore store, GrammarStore grammar,
                              EvidenceStore evidence, LearningLoop loop) throws IOException {
        var json = new StringBuilder();
        json.append("{\n  \"exportedAt\": \"").append(Instant.now()).append("\",\n");
        CorpusStore.CorpusSummary corpus = store.summary();
        json.append("  \"corpus\": {\"sources\": ").append(corpus.sources())
            .append(", \"utterances\": ").append(corpus.utterances())
            .append(", \"trainUtterances\": ").append(corpus.trainUtterances()).append("},\n");
        json.append("  \"grammar\": {\n    \"colors\": ").append(grammar.colorCount())
            .append(",\n    \"productions\": [\n");
        var rows = grammar.productions();
        for (int i = 0; i < rows.size(); i++) {
            GrammarStore.ProductionRow row = rows.get(i);
            json.append("      {\"id\": ").append(row.prodId())
                .append(", \"name\": \"").append(escape(row.name()))
                .append("\", \"kind\": \"").append(row.kind())
                .append("\", \"status\": \"").append(row.status())
                .append("\", \"source\": \"").append(escape(row.lineage().source()))
                .append("\", \"derivation\": \"").append(escape(row.lineage().derivation()))
                .append("\", \"heldOutScore\": ").append(row.lineage().heldOutScore())
                .append(", \"rejectedAlternatives\": ").append(row.lineage().rejectedAlternatives())
                .append("}").append(i + 1 < rows.size() ? "," : "").append('\n');
        }
        json.append("    ]\n  },\n");
        json.append("  \"evidence\": {\"queries\": ").append(evidence.queryCount())
            .append(", \"observations\": ").append(evidence.observationCount())
            .append(", \"paidCostMicros\": ").append(evidence.paidCostMicros()).append("},\n");
        json.append("  \"loop\": {\"state\": \"").append(loop.state())
            .append("\", \"lastRoundMs\": ").append(loop.lastRoundMs())
            .append(loop.failureReason().isEmpty() ? "" : ", \"failure\": \"" + escape(loop.failureReason()) + "\"")
            .append("}\n}\n");

        Path file = target.toAbsolutePath();
        if (file.getParent() != null) Files.createDirectories(file.getParent());
        Files.writeString(file, json.toString(), StandardCharsets.UTF_8);
        // Sealed telemetry alongside: the append-only JSONL copy for this session. A telemetry
        // sealing failure is recorded in the export (it must not silently vanish), but the
        // summary export itself still succeeds.
        try {
            Path sealed = SessionTelemetry.sealForPacking();
            if (sealed != null)
                Files.copy(sealed, file.resolveSibling(file.getFileName() + ".telemetry.jsonl"),
                    StandardCopyOption.REPLACE_EXISTING);
            else
                Files.writeString(file.resolveSibling(file.getFileName() + ".telemetry.jsonl"),
                    "{\"telemetry\":\"not started this session\"}\n", StandardCharsets.UTF_8);
        } catch (Exception telemetryFailure) {
            Files.writeString(file.resolveSibling(file.getFileName() + ".telemetry.jsonl"),
                "{\"telemetryError\":\"" + escape(String.valueOf(telemetryFailure)) + "\"}\n",
                StandardCharsets.UTF_8);
        }
        return file;
    }

    private static String escape(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"")
            .replace("\n", "\\n").replace("\r", "").replace("\t", " ");
    }
}
