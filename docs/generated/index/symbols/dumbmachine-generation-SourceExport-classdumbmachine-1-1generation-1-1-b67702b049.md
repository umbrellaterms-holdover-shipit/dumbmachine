<!-- Ratchet generated index; do not edit. -->
# dumbmachine::generation::SourceExport

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/generation/SourceExport.java](../../../../src/main/java/dumbmachine/generation/SourceExport.java) (snapshot line 16)

Exact source output for the common machine (spec §6, Gate E): a generated surface is exported only from its persisted derivation — position-keyed children rebuilt
...\[excerpt omitted\]...
 or a manifest. The exported bytes must equal the generated surface byte-for-byte, or the export fails instead of silently diverging.

Doxygen XML: [classdumbmachine\_1\_1generation\_1\_1\_source\_export.xml](../../doxygen/xml/classdumbmachine_1_1generation_1_1_source_export.xml)

## Related documentation

- [Gate G2 — corrected owner handoff (§7)](../../../GATE_G2_OWNER_HANDOFF.md)
- [Standalone completion: playable online learning and outstanding defects](../../../STANDALONE_ONLINE_LEARNING_COMPLETION.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [fragments](../database/fragments-d1525eb2d2.md) — source line 24
- [derivations](../database/derivations-4008117351.md) — source line 27
- [derivation\_children](../database/derivation-children-955f43fdd8.md) — source line 30

## Tests mentioning this source symbol

- [src/test-retired/java/dumbmachine/GateESourceTest.java](../../../../src/test-retired/java/dumbmachine/GateESourceTest.java) — line 6
- [src/testfx/java/dumbmachine/GateEUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateEUiSmoke.java) — line 178

## Members

- final Pattern dumbmachine.generation.SourceExport.CLASS\_NAME — snapshot line 19
  - Referenced by: [dumbmachine.generation.SourceExport.fileName](dumbmachine-generation-SourceExport-classdumbmachine-1-1generation-1-1-b67702b049.md)
- final Pattern dumbmachine.generation.SourceExport.SAFE\_NAME — snapshot line 21
  - Referenced by: [dumbmachine.generation.SourceExport.write](dumbmachine-generation-SourceExport-classdumbmachine-1-1generation-1-1-b67702b049.md)
- dumbmachine.generation.SourceExport.SourceExport() — snapshot line 17
- static String dumbmachine.generation.SourceExport.reconstruct(Connection c, long derivation) — snapshot line 26
  - Byte-for-byte exact material of a persisted derivation: literal leaves are the literal fragments' surfaces (exact slice material), slot leaves recurse into their child derivation (the composed child's own material), in position order.
  - References: [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.generation.SourceExport.reconstruct](dumbmachine-generation-SourceExport-classdumbmachine-1-1generation-1-1-b67702b049.md), [dumbmachine.persistence.Sql.string](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.generation.SourceExport.reconstruct](dumbmachine-generation-SourceExport-classdumbmachine-1-1generation-1-1-b67702b049.md), [dumbmachine.generation.SourceExport.write](dumbmachine-generation-SourceExport-classdumbmachine-1-1generation-1-1-b67702b049.md)
- static String dumbmachine.generation.SourceExport.fileName(String surface) — snapshot line 40
  - A safe default file name: the declared class/interface/enum name, else a fixed fallback.
  - References: [dumbmachine.generation.SourceExport.CLASS\_NAME](dumbmachine-generation-SourceExport-classdumbmachine-1-1generation-1-1-b67702b049.md)
  - Referenced by: [dumbmachine.GateEUiSmoke.buildFixture](dumbmachine-GateEUiSmoke-classdumbmachine-1-1-gate-e-ui-smoke-0dd5bc5558.md), [dumbmachine.generation.SourceExport.write](dumbmachine-generation-SourceExport-classdumbmachine-1-1generation-1-1-b67702b049.md), [dumbmachine.generation.SourceExport.write](dumbmachine-generation-SourceExport-classdumbmachine-1-1generation-1-1-b67702b049.md)
- static Path dumbmachine.generation.SourceExport.write(Connection c, Path dir, String fileName, long derivation, String expectedSurface) — snapshot line 51
  - Export the exact reconstructed bytes to dir/fileName . When a generated surface is supplied, the reconstructed material must equal it byte-for-byte. Rejects unsafe names. This 5-argument form never silently overwrites an existing file (spec §7 E2: safe overwrite).
  - References: [dumbmachine.generation.SourceExport.fileName](dumbmachine-generation-SourceExport-classdumbmachine-1-1generation-1-1-b67702b049.md), [dumbmachine.generation.SourceExport.write](dumbmachine-generation-SourceExport-classdumbmachine-1-1generation-1-1-b67702b049.md)
  - Referenced by: [dumbmachine.generation.SourceExport.write](dumbmachine-generation-SourceExport-classdumbmachine-1-1generation-1-1-b67702b049.md)
- static Path dumbmachine.generation.SourceExport.write(Connection c, Path dir, String fileName, long derivation, String expectedSurface, boolean overwrite) — snapshot line 58
  - Export with explicit overwrite authorization. When overwrite is false and the target already exists, the export refuses rather than silently clobbering the file (
...\[excerpt omitted\]...
al encoded as UTF-8, and are validated to round-trip losslessly (encoding validation) so text material is never silently mis-encoded.
  - References: [dumbmachine.generation.SourceExport.fileName](dumbmachine-generation-SourceExport-classdumbmachine-1-1generation-1-1-b67702b049.md), [dumbmachine.generation.SourceExport.reconstruct](dumbmachine-generation-SourceExport-classdumbmachine-1-1generation-1-1-b67702b049.md), [dumbmachine.generation.SourceExport.SAFE\_NAME](dumbmachine-generation-SourceExport-classdumbmachine-1-1generation-1-1-b67702b049.md)
