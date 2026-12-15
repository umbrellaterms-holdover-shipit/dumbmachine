package dumbmachine.app;

import javafx.application.Application;

/** Plain Java entry point so JavaFX does not depend on launcher heuristics. */
public final class Launcher {
    public static void main(String[] args) {
        Application.launch(DumbmachineApp.class, args);
    }
}
