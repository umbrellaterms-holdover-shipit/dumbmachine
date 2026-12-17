# Dumbmachine headless core library

Builds `out/lib/dumbmachine-core.jar` from all main sources EXCEPT the JavaFX
shell (`dumbmachine.ui.*`, `dumbmachine.app.*`). The produced jar contains the
`dumbmachine.api` public contract, persistence, evidence, generation, typed
engine, learning and population packages and runs with no JavaFX on the
classpath.

Usage:

    # from the repository root
    .\tools\build-lib.ps1
    .\tools\verify-headless.ps1     # runs dumbmachine.HeadlessSmoke against the jar

`verify-headless.ps1` proves the headless surface end to end: database
migration, capabilities/describe, a real native CLIPS token generation through
the public contract, external evidence intake, and a policy-versioned promotion
conclusion. AnaCat adapters should depend on this jar and nothing from `ui/` or
`app/`.

Operational notes: CLIPS stays quarantined in worker JVMs; the typed worker
runs only host-validated descriptors; generated software is not sandboxed and
compiling/running it is explicit operator activity (see docs/OPERATIONAL_LIMITS.md).
