# V4 documentation
- **[Production learner design — active assignment](LEARNER_DESIGN.md):** primary architecture and implementation contract; historical parity, canonical evidence graph, acquisition math, contextual rule tasks, grammar mining and solving.
- [Architecture and invariants](V4_ARCHITECTURE.md): retained storage, tool responsibilities and resource constraints; subordinate to learner design.
- [Implementation map](V4_IMPLEMENTATION.md): entry points for the production replacement.
- [Real-corpus recovery and application-wide telemetry](REAL_CORPUS_RECOVERY.md): operational and diagnostics requirements, scale history.
- [Status](STATUS.md): actual implemented/unimplemented state, verification, blockers.
- [V3 port reference](../reference/v3/README.md): only for specific ingestion format parity and integration details.
- Doxygen: `doxygen Doxyfile.agent` generates HTML/XML in `docs/generated/doxygen` from active source roots only. Regenerate locally when signatures change. Ratchet should maintain this index and current V4 decisions/findings here; old generated docs are not architectural authority.
