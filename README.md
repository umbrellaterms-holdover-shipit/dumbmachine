# DumbMachine V5

A deliberately empty JavaFX application for learning Java by building DumbMachine. The V4 implementation is preserved on the `v4` branch (starting point: `398ced6fe2801dd17a1a340ddc17391d05e5a3c3`); consult it as a parts bin when needed.

## Run in IntelliJ IDEA

1. Open the repository as a Maven project using `pom.xml`.
2. Select JDK 21 (or a compatible newer JDK) and let Maven import the JavaFX dependency.
3. Open `src/main/java/dumbmachine/ui/Launcher.java` and run its `main` method.

Alternatively, from the root on Windows:

```powershell
.\mvnw.cmd javafx:run
```

On Linux/macOS use `./mvnw javafx:run`. The Maven wrapper and the pinned JavaFX version come from V4; the first run may need internet access to fetch missing Maven artifacts. On Windows, `setup.ps1` can also compile the application without launching it.

The expected result is a blank 800 × 600 JavaFX scene titled **DumbMachine V5**, running without any database, tokenizer, CLIPS, learner, telemetry, model credentials, or network requests from the application.

Nothing in V5 reads, migrates, or deletes existing V4 data. Keep local data intact and do not commit it.
