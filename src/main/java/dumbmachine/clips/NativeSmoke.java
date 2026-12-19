package dumbmachine.clips;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

public final class NativeSmoke {
    private NativeSmoke() {}

    public static String run(Duration timeout) throws IOException, InterruptedException {
        if (timeout.isZero() || timeout.isNegative()) throw new IllegalArgumentException("Positive timeout required");
        String executable = System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java";
        Path java = Path.of(System.getProperty("java.home"), "bin", executable);
        Path log = Files.createTempFile("dumbmachine-clips-smoke-", ".log");
        Process process = null;
        try {
            process = new ProcessBuilder(java.toString(), "-Xmx128m", "--enable-native-access=ALL-UNNAMED",
                    "-Djava.library.path=" + System.getProperty("java.library.path"),
                    "-cp", System.getProperty("java.class.path"), SmokeWorker.class.getName())
                    .redirectErrorStream(true).redirectOutput(log.toFile()).start();
            if (!process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
                throw new IOException("CLIPS smoke worker timed out after " + timeout.toSeconds() + " seconds.");
            }
            String output = Files.readString(log, StandardCharsets.UTF_8).strip();
            if (process.exitValue() != 0 || !output.lines().anyMatch("CLIPS_SMOKE_OK"::equals)) {
                throw new IOException("CLIPS worker exit " + process.exitValue() + ": " + output);
            }
            return "CLIPSJNI: composition + suffix/has-color classification with derived-color composition verified";
        } finally {
            if (process != null && process.isAlive()) {
                process.destroyForcibly();
                process.waitFor(2, TimeUnit.SECONDS);
            }
            try { Files.deleteIfExists(log); } catch (IOException ignored) { log.toFile().deleteOnExit(); }
        }
    }
}
