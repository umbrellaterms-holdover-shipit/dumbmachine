# DumbMachine V5

An owner-led recursive CLIPS ruleset exploration experiment with a JavaFX dashboard. The V4 implementation is preserved on the `v4` branch (starting point: `398ced6fe2801dd17a1a340ddc17391d05e5a3c3`); consult it as a parts bin when needed.

## Run in IntelliJ IDEA

1. Open the repository as a Maven project using `pom.xml`.
2. Select JDK 21 (or a compatible newer JDK) and let Maven import the JavaFX dependency.
3. Run the Maven `javafx:run` goal (the default entrypoint is `dumbmachine.ui.DashboardApp`).

Alternatively, from the root on Windows:

```powershell
.\mvnw.cmd javafx:run
```

On Linux/macOS use `./mvnw javafx:run`. The Maven wrapper and the pinned JavaFX version come from V4; the first run may need internet access to fetch missing Maven artifacts. On Windows, `setup.ps1` can also compile the application without launching it.

The dashboard uses the local `data/tokenizer.json`, `data/rules.clp` and CLIPS JNI installation.
It opens the existing database at `data/graph`. No LLM calls occur at startup.

## Automatic theory authoring

- Set `OPENROUTER_API_KEY` in the environment of the IntelliJ/Maven run configuration.
- Enter an OpenRouter model ID in the dashboard (or set `DUMBMACHINE_MODEL`).
- Set the delay in seconds (default 5), then click **Start LLM**. This explicitly enables paid requests. Use **Stop LLM** to stop after the current request. Requests are sequential; the delay starts after each request and local introduction finish. A provider error stops authoring.
- The separate **Start/Pause** button controls exploration. Authoring can continue while exploration is paused; if enabled exploration exhausts its work, it waits for newly introduced nodes.
- Existing invalid nodes with incoming transformations and newly discovered invalid nodes are queued once per application session. Authoring attempts are not persisted.
- A returned ruleset is stored and validated like any other node, with no new edge type. Purple chart lines identify newly introduced nodes. The novelty chart excludes direct LLM introductions.
- An optional `forbidden` template with `position` and `replacement` slots vetoes matching substitute facts from that same execution. It never removes existing nodes.
- All newly loaded rulesets must pass a conservative declarative CLIPS allowlist before compilation. New fact/slot names can start with `theory-`. This is not a sandbox or a complete CLIPS validator; unsupported constructs are rejected, and the existing firing cap is not a wall-clock limit. Existing cached validity is not rewritten. An authored ruleset's validity does not prove it actually generalizes the intended constraint.

Nothing in V5 reads, migrates, or deletes existing V4 data. Keep local data intact and do not commit it.

