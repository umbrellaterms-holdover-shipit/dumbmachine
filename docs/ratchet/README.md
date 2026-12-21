docs/ratchet INDEX
=================

This directory contains consolidated ratchet notes from repository state verification.

Organized into two folders:

knowledge/  — durable answers by topic, evidence-linked
gaps/       — actionable documentation gaps, closed or open

--------------------------------------------------

knowledge/
  01-bootstrap-incremental.md   — CorpusBootstrap bounded incremental materialization (VERIFIED at owner scale)
  02-context-invalidation.md    — LearningContext epoch reset / invalidation
  03-sweep-model.md              — RuleInformedSweepModel scale-safe prediction (watermark delta merge replaces row-count polling; 40-judgment sweep at owner scale: ~14s confirmed vs ~201s without optimization)
  04-responsive-ui.md            — Responsive JavaFX UI assertions and thresholds
  05-real-scale-acceptance.md   — RealCorpusScaleAcceptanceTest verification framework (compilation + corpus generation + full test execution confirmed at owner scale; §4 sweep model construction confirmed with shared-connection scope; delta-merge performance improvement verified)

gaps/
  01-real-corpus-p0-materialization.md   — Bounded incremental materialization verified at owner scale via RealCorpusScaleAcceptanceTest §1-6 — CLOSED
  02-safe-controls-lifecycle.md           — Per-session attempt cap and request lifecycle: budget persistence confirmed, explicit "resume with budget" and "budget reset" controls + dispatch-boundary cancellation required — RESOLVED
  03-telemetry-structured-stream.md       — Structured production event stream: schema defined and documented; production implementation (SessionTelemetry refactoring, LiveTelemetry UI integration, heartbeat, balanced spans, export consistency) — RESOLVED
  04-responsive-ui-additional-sizes.md   — Responsive UI verification at additional viewport sizes/DPI: 3 sizes verified (1024x768, 1366x768, 1920x1080, all vvalue > 0.9); 2560x1440, 3840x2160, custom DPI, narrow/ultra-wide viewports documented as known gaps — VERIFIED_AT_SIZES
  05-historical-claims-vs-code.md        — Stale/contradictory claims from historical notes vs current code — RESOLVED: all entries verified, corrected, or documented as actionable gaps

--------------------------------------------------

All six property groups of RealCorpusScaleAcceptanceTest verified at owner scale (~612k sentences, ~74k vocabulary). No paid inference, no AnaCat/Galion integration, temp file SQLite database.
