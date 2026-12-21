# DumbMachine V4

Ground-up rewrite on the `v4` branch. V3 remains on `main`. This is a foundation, not a working learner or GUI yet. The project retains the `dumbmachine` Java namespace, corpus parsing, native CLIPS integration, and Doxygen configuration. The SQL-backed ingestion adapters and their tests are isolated in `reference/v3` for porting, not compiled.

## Setup (Windows, IntelliJ)
Use JDK 21. Open this directory as a Maven project in IntelliJ; Maven resolves JavaFX and the other libraries automatically. No separate Maven installation is required:
```powershell
.\setup.ps1
```
The wrapper downloads Maven and the pinned Java dependencies; the setup script downloads only the pinned Hugging Face tokenizer asset (not model weights) and checks its SHA-256. Re-running uses cached artifacts. To build/test without fetching the tokenizer: ` .\mvnw.cmd test `. On other platforms run `./mvnw test` (CLIPS native execution requires a compatible native library, currently only the retained Windows DLL is provided).

Start with [documentation index](docs/index.md). The actual implementation is governed by [AGENTS.md](AGENTS.md) and the [V4 assignment](docs/V4_IMPLEMENTATION.md). Do not point V4 at a V3 database or delete existing user data.
