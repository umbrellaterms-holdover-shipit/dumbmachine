package dumbmachine.loop;

import com.microsoft.z3.Context;
import dumbmachine.corpus.CorpusStore;
import dumbmachine.corpus.HfTokenizer;
import dumbmachine.evidence.EvidenceStore;
import dumbmachine.evidence.PostingsIndex;
import dumbmachine.grammar.GrammarStore;
import dumbmachine.grammar.Machine;
import dumbmachine.telemetry.LiveTelemetry;
import dumbmachine.telemetry.SessionTelemetry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** SCRATCH real-scale probe (deleted after measurements are recorded): a generated diverse
 *  corpus above 400k utterances, three learning rounds, reopen without rebuild, deep paging,
 *  footprint, and a journal assertion of ZERO recurring Utterance full-type scan warnings. */
class ProbeRealScaleTest {
    @TempDir
    Path temp;

    @Test
    void scale() throws Exception {
        org.junit.jupiter.api.Assumptions.assumeTrue(
            Files.isRegularFile(HfTokenizer.assetPath()), "tokenizer asset required");
        Path telemetry = temp.resolve("telemetry");
        SessionTelemetry.boot(telemetry);

        // ---- diverse corpus: 420k TRAIN + 20k DEV utterances over wide vocabularies/lengths
        String[] openers = {"the", "a", "one", "our", "their", "this", "that", "some", "every", "no"};
        String[] subjects = {"cat", "dog", "fox", "owl", "wolf", "bear", "hawk", "deer", "moth", "elk",
            "smith", " clara", "river", "stone", "ember", "willow", "harbor", "meadow", "cipher", "anchor"};
        String[] verbs = {"runs", "waits", "sings", "drifts", "climbs", "watches", "returns", "listens",
            "wanders", "rests", "burns", "learns", "forgives", "remembers", "forgets"};
        String[] tails = {"quietly", "at dawn", "in the harbor", "without fear", "again", "toward home",
            "under rain", "beside the stone", "for a while", "until spring", "", "", ""};
        StringBuilder train = new StringBuilder(1 << 22);
        for (int i = 0; i < 420_000; i++)
            train.append(openers[i % openers.length]).append(' ').append(subjects[(i * 7 + 3) % subjects.length])
                .append(' ').append(verbs[(i * 11 + 5) % verbs.length]).append(' ')
                .append(tails[(i * 13 + 1) % tails.length]).append(" rune").append(i).append('\n');
        StringBuilder dev = new StringBuilder(1 << 18);
        for (int i = 0; i < 20_000; i++)
            dev.append("zeta quixote ").append(openers[i % openers.length]).append(" unpainted ").append(i).append('\n');
        Path trainFile = temp.resolve("train.txt");
        Files.writeString(trainFile, train, StandardCharsets.UTF_8);
        Path devFile = temp.resolve("dev.txt");
        Files.writeString(devFile, dev, StandardCharsets.UTF_8);

        Path storeDir = temp.resolve("corpus");
        long[] reopenMsBox = new long[1];
        long[] deepStats = new long[4];
        long t0 = System.nanoTime();
        try (CorpusStore store = CorpusStore.openOrCreate(storeDir)) {
            store.importTextFile(trainFile, CorpusStore.Split.TRAIN, p -> {});
            long importMs = (System.nanoTime() - t0) / 1_000_000;
            t0 = System.nanoTime();
            store.importTextFile(devFile, CorpusStore.Split.DEV, p -> {});
            long devMs = (System.nanoTime() - t0) / 1_000_000;
            var summary = store.summary();
            System.out.println("P IMPORT trainMs=" + importMs + " devMs=" + devMs
                + " utterances=" + summary.utterances() + " train=" + summary.trainUtterances()
                + " tokens=" + summary.tokens());

            // ---- three measured learning rounds on the REAL loop machinery
            Machine machine = new Machine(new GrammarStore(store), new EvidenceStore(store),
                new Context(), 5_000);
            LearningLoop loop = new LearningLoop(store, machine, HfTokenizer.shared());
            long[] roundMs = new long[3];
            LearningLoop.RoundReport[] reports = new LearningLoop.RoundReport[3];
            for (int r = 0; r < 3; r++) {
                t0 = System.nanoTime();
                reports[r] = loop.runOnce();
                roundMs[r] = (System.nanoTime() - t0) / 1_000_000;
            }
            for (int r = 0; r < 3; r++)
                System.out.println("P ROUND" + (r + 1) + " ms=" + roundMs[r] + " " + reports[r].line());
            loop.close();
        }

        // ---- reopen: postings must hydrate from the durable artifact, not rebuild
        t0 = System.nanoTime();
        try (CorpusStore reopened = CorpusStore.openOrCreate(storeDir)) {
            PostingsIndex postings = new PostingsIndex(reopened);
            postings.load();
            reopenMsBox[0] = (System.nanoTime() - t0) / 1_000_000;
            System.out.println("P REOPEN postingsMs=" + reopenMsBox[0] + " artifactHits=" + postings.artifactHits()
                + " rebuilds=" + postings.rebuilds() + " revision=" + postings.revision());

            // deep pagination on the populated store (post-learning, store warm)
            t0 = System.nanoTime();
            var deep = reopened.utterancesAfter(400_000, 200);
            long deepMs = (System.nanoTime() - t0) / 1_000_000;
            t0 = System.nanoTime();
            var deep2 = reopened.utterancesAfter(400_200, 200);
            long deep2Ms = (System.nanoTime() - t0) / 1_000_000;
            System.out.println("P DEEP rows=" + deep.size() + "@" + deepMs + "ms next=" + deep2.size()
                + "@" + deep2Ms + "ms");

            long dbMiB = Files.walk(storeDir).mapToLong(p -> {
                try { return Files.size(p); } catch (Exception e) { return 0L; }
            }).sum() / 1048576;
            Runtime rt = Runtime.getRuntime();
            System.out.println("P FOOTPRINT dbMiB=" + dbMiB
                + " heapUsedMiB=" + ((rt.totalMemory() - rt.freeMemory()) / 1048576)
                + " heapMaxMiB=" + (rt.maxMemory() / 1048576));
        }

        // ---- the gate: ZERO recurring unplanned Utterance full-type scan warnings, across ALL
        // journal parts (boot after stop opens a fresh part; the scan history is in the old ones)
        SessionTelemetry.stop();
        long utteranceTypeScans = 0;
        long fetchFromTypeSteps = 0;
        try (var parts = Files.list(telemetry)) {
            for (Path part : parts.filter(p -> p.toString().endsWith(".jsonl")).toList()) {
                for (String line : Files.readAllLines(part, StandardCharsets.UTF_8)) {
                    if (line.contains("FetchFromTypeExecutionStep") && line.contains("Utterance"))
                        utteranceTypeScans++;
                    if (line.contains("FetchFromTypeExecutionStep")) fetchFromTypeSteps++;
                }
            }
        }
        System.out.println("P SCANS utteranceTypeScanWarnings=" + utteranceTypeScans
            + " fetchFromTypeWarningsTotal=" + fetchFromTypeSteps);
        org.junit.jupiter.api.Assertions.assertEquals(0, utteranceTypeScans,
            "recurring unplanned Utterance full-type scans must be gone");
        LiveTelemetry.snapshot(); // touch for symmetry
    }
}
