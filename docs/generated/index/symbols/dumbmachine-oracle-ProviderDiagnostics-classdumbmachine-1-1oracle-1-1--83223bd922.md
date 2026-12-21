<!-- Ratchet generated index; do not edit. -->
# dumbmachine::oracle::ProviderDiagnostics

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/oracle/ProviderDiagnostics.java](../../../../src/main/java/dumbmachine/oracle/ProviderDiagnostics.java) (snapshot line 7)

Doxygen XML: [classdumbmachine\_1\_1oracle\_1\_1\_provider\_diagnostics.xml](../../doxygen/xml/classdumbmachine_1_1oracle_1_1_provider_diagnostics.xml)

## Related documentation

(none found)

## SQL object mentions in current source

(none found)

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/TelemetryTest.java](../../../../src/test/java/dumbmachine/TelemetryTest.java) — line 19
- [src/test-retired/java/dumbmachine/PopulationLedgerTest.java](../../../../src/test-retired/java/dumbmachine/PopulationLedgerTest.java) — line 276
- [src/test-retired/java/dumbmachine/QuickLearningTest.java](../../../../src/test-retired/java/dumbmachine/QuickLearningTest.java) — line 45

## Members

- dumbmachine.oracle.ProviderDiagnostics.ProviderDiagnostics() — snapshot line 8
- record dumbmachine.oracle.ProviderDiagnostics.Usage(Integer input, Integer output, Long cost, String requestId) — snapshot line 9
  - Referenced by: [dumbmachine.oracle.ProviderDiagnostics.Failure.Failure](dumbmachine-oracle-ProviderDiagnostics-Failure-classdumbmachine-1-1ora-0c95c960f9.md), [dumbmachine.oracle.ProviderDiagnostics.Failure.usage](dumbmachine-oracle-ProviderDiagnostics-Failure-classdumbmachine-1-1ora-0c95c960f9.md), [dumbmachine.oracle.ProviderDiagnostics.usage](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md)
- static Map\<?,?\> dumbmachine.oracle.ProviderDiagnostics.map(Object x) — snapshot line 15
  - Referenced by: [dumbmachine.oracle.ProviderDiagnostics.invalid](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md), [dumbmachine.oracle.ProviderDiagnostics.parse](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md), [dumbmachine.oracle.ProviderDiagnostics.response](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md), [dumbmachine.oracle.ProviderDiagnostics.usage](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md)
- static Map\<?,?\> dumbmachine.oracle.ProviderDiagnostics.parse(String body) — snapshot line 16
  - References: [dumbmachine.oracle.ProviderDiagnostics.map](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md), [dumbmachine.oracle.Json.parse](dumbmachine-oracle-Json-classdumbmachine-1-1oracle-1-1-json-814c68e2dd.md)
  - Referenced by: [dumbmachine.oracle.ProviderDiagnostics.invalid](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md), [dumbmachine.oracle.ProviderDiagnostics.response](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md), [dumbmachine.oracle.ProviderDiagnostics.usage](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md)
- static Integer dumbmachine.oracle.ProviderDiagnostics.count(Object x) — snapshot line 19
  - References: [dumbmachine.oracle.Json.number](dumbmachine-oracle-Json-classdumbmachine-1-1oracle-1-1-json-814c68e2dd.md)
  - Referenced by: [dumbmachine.oracle.ProviderDiagnostics.response](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md), [dumbmachine.oracle.ProviderDiagnostics.usage](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md)
- static Long dumbmachine.oracle.ProviderDiagnostics.micros(Object x) — snapshot line 22
  - References: [dumbmachine.oracle.Json.number](dumbmachine-oracle-Json-classdumbmachine-1-1oracle-1-1-json-814c68e2dd.md)
  - Referenced by: [dumbmachine.oracle.ProviderDiagnostics.usage](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md)
- static String dumbmachine.oracle.ProviderDiagnostics.safeCode(Object x) — snapshot line 25
  - Referenced by: [dumbmachine.oracle.ProviderDiagnostics.invalid](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md), [dumbmachine.oracle.ProviderDiagnostics.response](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md)
- static Usage dumbmachine.oracle.ProviderDiagnostics.usage(String body) — snapshot line 29
  - References: [dumbmachine.oracle.ProviderDiagnostics.count](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md), [dumbmachine.oracle.ProviderDiagnostics.map](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md), [dumbmachine.oracle.ProviderDiagnostics.micros](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md), [dumbmachine.oracle.ProviderDiagnostics.parse](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md), [dumbmachine.oracle.ProviderDiagnostics.Usage](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md), [dumbmachine.oracle.ProviderDiagnostics.usage](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md)
  - Referenced by: [dumbmachine.oracle.ProviderDiagnostics.http](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md), [dumbmachine.oracle.ProviderDiagnostics.invalid](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md), [dumbmachine.oracle.ProviderDiagnostics.response](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md), [dumbmachine.oracle.ProviderDiagnostics.usage](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md)
- static void dumbmachine.oracle.ProviderDiagnostics.response(String actor, String ticket, int status, String body, long elapsedMs) — snapshot line 34
  - References: [dumbmachine.oracle.ProviderDiagnostics.count](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md), [dumbmachine.telemetry.SessionTelemetry.event](dumbmachine-telemetry-SessionTelemetry-classdumbmachine-1-1telemetry-1-8e5ca0db38.md), [dumbmachine.oracle.ProviderDiagnostics.map](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md), [dumbmachine.oracle.ProviderDiagnostics.parse](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md), [dumbmachine.oracle.ProviderDiagnostics.safeCode](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md), [dumbmachine.oracle.ProviderDiagnostics.usage](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md)
  - Referenced by: [dumbmachine.oracle.OpenRouterOracle.judge](dumbmachine-oracle-OpenRouterOracle-classdumbmachine-1-1oracle-1-1-ope-b7f3c8e77d.md), [dumbmachine.author.OpenRouterAuthor.propose](dumbmachine-author-OpenRouterAuthor-classdumbmachine-1-1author-1-1-ope-03d33e26d9.md)
- static Failure dumbmachine.oracle.ProviderDiagnostics.http(int code, String body) — snapshot line 49
  - References: [dumbmachine.oracle.ProviderDiagnostics.Failure.Failure](dumbmachine-oracle-ProviderDiagnostics-Failure-classdumbmachine-1-1ora-0c95c960f9.md), [dumbmachine.oracle.ProviderDiagnostics.usage](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md)
  - Referenced by: [dumbmachine.oracle.OpenRouterOracle.judge](dumbmachine-oracle-OpenRouterOracle-classdumbmachine-1-1oracle-1-1-ope-b7f3c8e77d.md), [dumbmachine.author.OpenRouterAuthor.propose](dumbmachine-author-OpenRouterAuthor-classdumbmachine-1-1author-1-1-ope-03d33e26d9.md)
- static Failure dumbmachine.oracle.ProviderDiagnostics.invalid(String actor, String body) — snapshot line 50
  - References: [dumbmachine.oracle.ProviderDiagnostics.Failure.Failure](dumbmachine-oracle-ProviderDiagnostics-Failure-classdumbmachine-1-1ora-0c95c960f9.md), [dumbmachine.oracle.ProviderDiagnostics.map](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md), [dumbmachine.oracle.ProviderDiagnostics.parse](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md), [dumbmachine.oracle.ProviderDiagnostics.safeCode](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md), [dumbmachine.oracle.ProviderDiagnostics.usage](dumbmachine-oracle-ProviderDiagnostics-classdumbmachine-1-1oracle-1-1--83223bd922.md)
  - Referenced by: [dumbmachine.PopulationLedgerTest.exhaustedAuthorSettlesLedger](dumbmachine-PopulationLedgerTest-classdumbmachine-1-1-population-ledge-5b698687b6.md), [dumbmachine.oracle.OpenRouterOracle.judge](dumbmachine-oracle-OpenRouterOracle-classdumbmachine-1-1oracle-1-1-ope-b7f3c8e77d.md), [dumbmachine.QuickLearningTest.main](dumbmachine-QuickLearningTest-classdumbmachine-1-1-quick-learning-test-ed3f5a805f.md), [dumbmachine.TelemetryTest.main](dumbmachine-TelemetryTest-classdumbmachine-1-1-telemetry-test-3972f294cb.md), [dumbmachine.author.OpenRouterAuthor.propose](dumbmachine-author-OpenRouterAuthor-classdumbmachine-1-1author-1-1-ope-03d33e26d9.md)
- static String dumbmachine.oracle.ProviderDiagnostics.describe(Exception e) — snapshot line 63
  - Referenced by: [dumbmachine.author.AuthorStore.fail](dumbmachine-author-AuthorStore-classdumbmachine-1-1author-1-1-author-s-81c8466608.md), [dumbmachine.oracle.OpenRouterOracle.judge](dumbmachine-oracle-OpenRouterOracle-classdumbmachine-1-1oracle-1-1-ope-b7f3c8e77d.md), [dumbmachine.author.OpenRouterAuthor.propose](dumbmachine-author-OpenRouterAuthor-classdumbmachine-1-1author-1-1-ope-03d33e26d9.md)
