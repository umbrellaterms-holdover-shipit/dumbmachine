package dumbmachine.ui;

import javafx.application.Application;

import java.nio.file.Path;

/**
 * IDEA-friendly entry point: does NOT extend {@link Application}, so IntelliJ does not detect a
 * JavaFX main and stays out of module-path juggling — a plain classpath run of this class works
 * with no VM options. (Running {@link CorpusApp} directly, IDEA auto-inserts
 * {@code --add-modules javafx.controls,...} without putting the openjfx jars on the module path,
 * which fails the boot layer: "java.lang.module.FindException: Module javafx.controls not found".)
 * The canonical openjfx non-modular pattern: a plain launcher delegates to
 * {@link Application#launch}. {@code mvn javafx:run} keeps using CorpusApp directly and is
 * unaffected.
 */
public final class Launcher {
    public static void main(String[] args) {
        // Whole-application telemetry begins BEFORE JavaFX: journal, heartbeat, console/JUL
        // capture and uncaught-exception recording are live even if JavaFX launch itself fails.
        System.setProperty("dumbmachine.launch.args", String.join(" ", args));
        dumbmachine.telemetry.SessionTelemetry.boot(
            Path.of(System.getProperty("dumbmachine.telemetry.dir", "data/v4/telemetry")));
        Application.launch(CorpusApp.class, args);
    }
}
