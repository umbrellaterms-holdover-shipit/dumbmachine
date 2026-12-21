<!-- Ratchet generated index; do not edit. -->
# dumbmachine::telemetry::TelemetryExport

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/telemetry/TelemetryExport.java](../../../../src/main/java/dumbmachine/telemetry/TelemetryExport.java) (snapshot line 9)

Compress just the current process journal, never historical database contents.

Doxygen XML: [classdumbmachine\_1\_1telemetry\_1\_1\_telemetry\_export.xml](../../doxygen/xml/classdumbmachine_1_1telemetry_1_1_telemetry_export.xml)

## Related documentation

(none found)

## SQL object mentions in current source

(none found)

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/TelemetryTest.java](../../../../src/test/java/dumbmachine/TelemetryTest.java) — line 29

## Members

- Path dumbmachine.telemetry.TelemetryExport.pending — snapshot line 11
  - Referenced by: [dumbmachine.telemetry.TelemetryExport.exportCurrent](dumbmachine-telemetry-TelemetryExport-classdumbmachine-1-1telemetry-1--beac9dbe11.md)
- Path dumbmachine.telemetry.TelemetryExport.lastPacked — snapshot line 11
  - Referenced by: [dumbmachine.telemetry.TelemetryExport.exportCurrent](dumbmachine-telemetry-TelemetryExport-classdumbmachine-1-1telemetry-1--beac9dbe11.md)
- dumbmachine.telemetry.TelemetryExport.TelemetryExport() — snapshot line 10
- static synchronized Path dumbmachine.telemetry.TelemetryExport.exportCurrent() — snapshot line 12
  - References: [dumbmachine.telemetry.TelemetryExport.compress](dumbmachine-telemetry-TelemetryExport-classdumbmachine-1-1telemetry-1--beac9dbe11.md), [dumbmachine.telemetry.TelemetryExport.lastPacked](dumbmachine-telemetry-TelemetryExport-classdumbmachine-1-1telemetry-1--beac9dbe11.md), [dumbmachine.telemetry.SessionTelemetry.path](dumbmachine-telemetry-SessionTelemetry-classdumbmachine-1-1telemetry-1-8e5ca0db38.md), [dumbmachine.telemetry.TelemetryExport.pending](dumbmachine-telemetry-TelemetryExport-classdumbmachine-1-1telemetry-1--beac9dbe11.md), [dumbmachine.telemetry.SessionTelemetry.sealForPacking](dumbmachine-telemetry-SessionTelemetry-classdumbmachine-1-1telemetry-1-8e5ca0db38.md), [dumbmachine.telemetry.TelemetryExport.sevenZip](dumbmachine-telemetry-TelemetryExport-classdumbmachine-1-1telemetry-1--beac9dbe11.md), [dumbmachine.telemetry.TelemetryExport.verify](dumbmachine-telemetry-TelemetryExport-classdumbmachine-1-1telemetry-1--beac9dbe11.md), [dumbmachine.telemetry.TelemetryExport.windowsTar](dumbmachine-telemetry-TelemetryExport-classdumbmachine-1-1telemetry-1--beac9dbe11.md)
  - Referenced by: [dumbmachine.TelemetryTest.main](dumbmachine-TelemetryTest-classdumbmachine-1-1-telemetry-test-3972f294cb.md)
- static Optional\< String \> dumbmachine.telemetry.TelemetryExport.sevenZip() — snapshot line 60
  - Referenced by: [dumbmachine.telemetry.TelemetryExport.compress](dumbmachine-telemetry-TelemetryExport-classdumbmachine-1-1telemetry-1--beac9dbe11.md), [dumbmachine.telemetry.TelemetryExport.exportCurrent](dumbmachine-telemetry-TelemetryExport-classdumbmachine-1-1telemetry-1--beac9dbe11.md), [dumbmachine.TelemetryTest.main](dumbmachine-TelemetryTest-classdumbmachine-1-1-telemetry-test-3972f294cb.md), [dumbmachine.telemetry.TelemetryExport.verify](dumbmachine-telemetry-TelemetryExport-classdumbmachine-1-1telemetry-1--beac9dbe11.md)
- static Optional\< String \> dumbmachine.telemetry.TelemetryExport.windowsTar() — snapshot line 73
  - Windows' inbox libarchive tar.exe supports 7zip output. Use the system binary, not an arbitrary PATH tar.
  - Referenced by: [dumbmachine.telemetry.TelemetryExport.compress](dumbmachine-telemetry-TelemetryExport-classdumbmachine-1-1telemetry-1--beac9dbe11.md), [dumbmachine.telemetry.TelemetryExport.exportCurrent](dumbmachine-telemetry-TelemetryExport-classdumbmachine-1-1telemetry-1--beac9dbe11.md), [dumbmachine.TelemetryTest.main](dumbmachine-TelemetryTest-classdumbmachine-1-1-telemetry-test-3972f294cb.md), [dumbmachine.telemetry.TelemetryExport.verify](dumbmachine-telemetry-TelemetryExport-classdumbmachine-1-1telemetry-1--beac9dbe11.md)
- static void dumbmachine.telemetry.TelemetryExport.verify(Path source, Path archive, Path work) — snapshot line 38
  - References: [dumbmachine.telemetry.TelemetryExport.sevenZip](dumbmachine-telemetry-TelemetryExport-classdumbmachine-1-1telemetry-1--beac9dbe11.md), [dumbmachine.telemetry.TelemetryExport.verifyWith](dumbmachine-telemetry-TelemetryExport-classdumbmachine-1-1telemetry-1--beac9dbe11.md), [dumbmachine.telemetry.TelemetryExport.windowsTar](dumbmachine-telemetry-TelemetryExport-classdumbmachine-1-1telemetry-1--beac9dbe11.md)
  - Referenced by: [dumbmachine.telemetry.TelemetryExport.exportCurrent](dumbmachine-telemetry-TelemetryExport-classdumbmachine-1-1telemetry-1--beac9dbe11.md)
- static void dumbmachine.telemetry.TelemetryExport.verifyWith(Path source, Path check, List\< String \> command) — snapshot line 52
  - Referenced by: [dumbmachine.telemetry.TelemetryExport.verify](dumbmachine-telemetry-TelemetryExport-classdumbmachine-1-1telemetry-1--beac9dbe11.md)
- static void dumbmachine.telemetry.TelemetryExport.compress(Path input, Path output) — snapshot line 80
  - References: [dumbmachine.telemetry.TelemetryExport.runCompressor](dumbmachine-telemetry-TelemetryExport-classdumbmachine-1-1telemetry-1--beac9dbe11.md), [dumbmachine.telemetry.TelemetryExport.sevenZip](dumbmachine-telemetry-TelemetryExport-classdumbmachine-1-1telemetry-1--beac9dbe11.md), [dumbmachine.telemetry.TelemetryExport.windowsTar](dumbmachine-telemetry-TelemetryExport-classdumbmachine-1-1telemetry-1--beac9dbe11.md)
  - Referenced by: [dumbmachine.telemetry.TelemetryExport.exportCurrent](dumbmachine-telemetry-TelemetryExport-classdumbmachine-1-1telemetry-1--beac9dbe11.md)
- static void dumbmachine.telemetry.TelemetryExport.runCompressor(Path input, Path output, List\< String \> command) — snapshot line 98
  - Referenced by: [dumbmachine.telemetry.TelemetryExport.compress](dumbmachine-telemetry-TelemetryExport-classdumbmachine-1-1telemetry-1--beac9dbe11.md)
