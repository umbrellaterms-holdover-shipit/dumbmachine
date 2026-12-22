package dumbmachine.toolchain;

import dumbmachine.clips.NativeSmoke;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Milestone 0 toolchain proof: CLIPSJNI native forward execution on Windows. The smoke worker
 *  runs the classic binary composition AND a CLASSIFY rule with a suffix predicate plus a
 *  has-color dependency, plus a COMPOSE rule consuming the derived color, in a quarantined JVM. */
class ClipsNativeProofTest {
    @Test
    void nativeForwardCompositionAndClassification() throws Exception {
        assumeTrue(System.getProperty("os.name").toLowerCase().contains("windows"),
            "retained CLIPSJNI.dll is Windows-only; other platforms fail this gate by design");
        String outcome = assertDoesNotThrow(() -> NativeSmoke.run(Duration.ofSeconds(90)));
        assertTrue(outcome.contains("CLIPSJNI"), outcome);
    }
}
