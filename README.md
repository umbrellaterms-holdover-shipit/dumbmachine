# DumbMachine V5

Owner-led exploration of programs through rule-directed transformations. V5 currently explores CLIPS rulesets recursively; it is not yet a general-purpose program evolution system. V4 remains on the `v4` branch (starting point `398ced6fe2801dd17a1a340ddc17391d05e5a3c3`) as a reference, not a mandate.

## Run

Open as a Maven project in IntelliJ IDEA, select JDK 21 or a compatible newer JDK, and run `javafx:run`. On Windows use `.\mvnw.cmd javafx:run`; on Linux/macOS use `./mvnw javafx:run`. The default main class in pom.xml is `dumbmachine.ui.DashboardApp`; select `dumbmachine.ui.DumbmachineApp` instead for the graph view. The Maven plugin forks the application JVM.

Local prerequisites: `data/tokenizer.json`, `data/rules.clp`, CLIPS JNI under `lib/clips`. The graph database lives at `data/graph`. For LLM authoring also provide `data/TheoryAuthorPrompt.md` and `OPENROUTER_API_KEY`. These local directories are ignored by Git; their contents cannot be inferred from the repository. No paid requests at startup.

## Architecture as implemented

| Class | Responsibility |
| --- | --- |
| Material | Language-independent text tokenization using DJL/Hugging Face; token spans, decoding, replacement of one token with zero or more tokens. |
| RulesEngine | Loads a CLIPS transformer after safety checks, asserts token facts, executes rules, reads colors and substitutions. |
| RuleSafety | Parses nested expressions and restricts constructs/functions. Discovers declared templates and slots; no mandatory theory- prefix. Not a sandbox or full CLIPS validator. |
| DumbMachine | Coordinates material, rules and graph; classifies and generates from arbitrary text; introduces and expands persisted CLIPS rulesets. |
| RuleGraph | ArcadeDB persistence, unique source text, cached Boolean validity, transformation provenance and applied-pair records. |
| ExpansionWorker | Background round-robin traversal of valid transformers against all known targets, including invalid targets. |
| TheoryAuthor | OpenRouter client; loads local prompt, submits invalid transformation examples, extracts returned CLIPS source, writes JSONL telemetry. |
| TheoryWorker | Queues invalid examples and introduces authored rulesets through ExpansionWorker. |
| DashboardApp | Population, novelty and throughput charts; exploration and LLM controls. |
| DumbmachineApp / NodeGraph / GraphLayout | Graph visualization, inspector and ELK layout. |

### Transformation and exploration

The root is read from data/rules.clp and stored in the graph. A valid transformer receives token facts with index, surface and length. Classification reads color facts (default black); generation reads substitute facts with position and replacement. Optional forbidden facts veto matching substitutions from the same execution. Each candidate replaces one token with a tokenized replacement string, then decodes the resulting sequence. This is not an AST rewrite or a guaranteed byte-preserving edit.

The public classify and generate methods already accept arbitrary text, including Java in principle. The persisted expansion path is narrower: every candidate is stored as a Ruleset and validated by CLIPS. Validation means the safety filter permits the source and CLIPS loads it; it does not prove execution succeeds or that a rule is useful. Execution has a 10,000 firing cap, not a wall-clock deadline. Validation is cached, so changes to safety or validation do not automatically recheck existing records.

A Transformation edge connects target to result and records transformer, token position and replacement. An Applied edge records a completed or failed transformer/target attempt. ExpansionWorker rotates valid transformers, tracks target cursors, skips previously recorded pairs, and registers newly discovered sources. Invalid sources remain targets but are not transformers. When exhausted, the worker waits for introductions. Search scheduling is Java code, not CLIPS-controlled.

### Theory authoring

In DashboardApp, enter the model ID (default deepseek/deepseek-v4-flash or DUMBMACHINE_MODEL), set the delay (default 5 seconds), and click Start LLM. Exploration Start/Pause is independent. Existing invalid nodes and new invalid discoveries are queued once per session; nodes without incoming transformations are skipped when forming examples.

Examples contain the transforming ruleset, target source, token position, replacement, invalid result and target tokens. Compiler diagnostics and safety rejection reasons are not currently passed to the author. The prompt is read from data/TheoryAuthorPrompt.md when the author is constructed. The author requests raw CLIPS source, not a structured rule-building interface. The request uses medium reasoning, 12,096 max tokens, temperature 0.3 and a 120-second HTTP timeout (20-second connect timeout). Non-stop finish reasons, empty or oversized source and provider errors are rejected. Request, response, theory and error events are appended to data/theory-telemetry.jsonl. The API key is not part of the logged request body.

Requests are sequential; delay starts after the request and local introduction. Stop LLM lets an in-flight request finish; shutdown interrupts the worker. Errors stop authoring and requeue the example. A returned ruleset is stored and validated like any other node. No new edge type represents LLM authorship. Attempts are not persisted across sessions.

### Interfaces and known limitation

DashboardApp shows valid/invalid counts, smoothed population, throughput and rolling novelty (new expansion rulesets divided by generated candidates, excluding direct LLM introductions); purple markers indicate new authored sources. The graph view provides Start/Pause, Auto Layout, Fit and a read-only ruleset inspector with token colors for valid rulesets. It does not expose the dashboard's LLM controls.

GraphLayout uses ELK layered layout, rightward direction, orthogonal routing and node spacing 40. DumbmachineApp calls refreshGraph synchronously during start and Auto Layout. Large or highly connected graphs can therefore block the JavaFX Application Thread. New discoveries are otherwise queued and processed with a per-frame time budget. The owner observed startup stalls in ELK crossing minimization; this is a known responsiveness issue, not evidence of a deadlock.

For debugging a Maven launch, attach to the forked application JVM rather than Maven (whose main thread normally waits in ProcessImpl.waitFor). A local JDWP option in the JavaFX plugin and an IntelliJ Remote JVM Debug configuration can automate this; keep debug-only options separate from normal launches. Pause the application and inspect the JavaFX Application Thread stack to locate UI stalls.

## Development direction (not implemented)

- Generalize persisted targets and evaluation so CLIPS transformers can explore Java or other text without requiring the resulting material to be a CLIPS ruleset. Material and the public generation path already provide a starting point.
- Preserve the distinction between transformer validity, target compilation, execution, and behavioral quality. Supply assignment/evaluator context (including compiler output where appropriate) to rules rather than assuming token facts alone suffice.
- Move candidate selection and search prioritization toward rule control; consider a structured interface for authoring CLIPS rather than relying on raw model-written source.
- Graph layout is a proposed interactive algorithm-exploration domain. Existing candidates are ELK, Chatterbox's force-directed implementation, and Ganglion's Reflow (bounded barycentric sweeps). Neither alternative is integrated in V5. The owner prefers downward flow and wants structural algorithm changes, not only numeric sliders. Java compilation and bounded isolated execution plus observable layouts would enable human evaluation of generated variants. No Java compiler/evaluator, Java mutation persistence, or layout evolution loop is currently implemented.

These are discussion directions, not authorization to implement them. Follow AGENTS.md and the owner's current assignment.

## Verification and data

This description is based on inspection of the V5 Java sources and pom.xml, not a fresh build or runtime test. Unit tests exist for RulesEngine and RuleSafety. Run `mvnw.cmd test` on Windows or `./mvnw test` on Linux/macOS with local prerequisites available. Do not erase or migrate local data or modify other branches.
