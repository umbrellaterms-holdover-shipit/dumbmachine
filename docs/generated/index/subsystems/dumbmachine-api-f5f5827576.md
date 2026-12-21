<!-- Ratchet generated index; do not edit. -->
# dumbmachine::api

## Symbols

- [dumbmachine::api::Canonical](../symbols/dumbmachine-api-Canonical-classdumbmachine-1-1api-1-1-canonical-0175b3dde6.md) (class, 4 members) — [src/main/java/dumbmachine/api/Canonical.java](../../../../src/main/java/dumbmachine/api/Canonical.java)
  - Canonical deterministic JSON writer for contract boundaries. Keys are sorted recursively.
  - Members: Canonical, write, refMap, append
- [dumbmachine::api::Contract](../symbols/dumbmachine-api-Contract-classdumbmachine-1-1api-1-1-contract-7511dbe656.md) (class, 14 members) — [src/main/java/dumbmachine/api/Contract.java](../../../../src/main/java/dumbmachine/api/Contract.java)
  - Shared contract constants and canonical content hashing. Identifiers are strings, never DB row ids.
  - Members: VERSION, MAJOR\_VERSION, DOMAIN\_GRAMMAR\_ENGLISH, SCHEMA\_TOKEN\_SURFACE, SCHEMA\_SCENE\_CLAIMS, SCHEMA\_SOFTWARE\_SOURCE, NAMESPACE\_ARTIFACTS, NAMESPACE\_SYSTEMS, NAMESPACE\_EVIDENCE, Contract, hash, hashOf, randomId, requireVersion
- [dumbmachine::api::ContractService](../symbols/dumbmachine-api-ContractService-classdumbmachine-1-1api-1-1-contract-s-f67aec6963.md) (class, 38 members) — [src/main/java/dumbmachine/api/ContractService.java](../../../../src/main/java/dumbmachine/api/ContractService.java)
  - Public headless contract surface. Boundaries are canonical JSON maps; no numeric DB ids leak out. The typed execution/evaluation surface was retired with the reje
...\[excerpt omitted\]...
motion). Historical typed executions remain readable via inspectExecution(String) and artifact/content refs stay exact and immutable.
  - Members: c, ContractService, GenerationRequest, OutputRef, GenerationResult, capabilities, grammarVersionId, systemRefId, systemRef, systemHash, createSystem, fork, recomb
...\[excerpt omitted\]...
 artifacts, findArtifact, opId, hoistInt, hoistLong, mutateSystem, mutateConclusion, executeLegacy, storeArtifact, storeArtifactNamed
- [dumbmachine::api::EvidenceService](../symbols/dumbmachine-api-EvidenceService-classdumbmachine-1-1api-1-1-evidence-s-f7845617dd.md) (class, 20 members) — [src/main/java/dumbmachine/api/EvidenceService.java](../../../../src/main/java/dumbmachine/api/EvidenceService.java)
  - Event-based evidence: observations are authoritative source events, independent of interpretation. Criteria , judgments and conclusions are separate append-only records; corrections supersede an exact earlier ref without deleting it. Category of these does not overload the legacy one-answer per-query cache.
  - Members: c, EvidenceService, Flink, Event, Criterion, Judgment, Conclusion, recordEvent, submitObservation, addCriterion, criteria, addJudgment, judgmentsFor, addConclusion, conclusionsFor, hash, refsJson, flinksJson, parseRefs, parseFlinks
- [dumbmachine::api::OperationJournal](../symbols/dumbmachine-api-OperationJournal-classdumbmachine-1-1api-1-1-operation-77803c8610.md) (class, 16 members) — [src/main/java/dumbmachine/api/OperationJournal.java](../../../../src/main/java/dumbmachine/api/OperationJournal.java)
  - Durable idempotent operation record. Same ID and same request returns the existing status/result; same ID with a different request is a conflict. Resume is never a replay of paid calls.
  - Members: c, OperationJournal, Status, record, get, transition, storedResult, claim, started, completed, rejected, blocked, cancelled, recent, count, status

## Related documentation

- [Audit and removal plan — unified fragment/color/production machine](../../../AUDIT_REMOVAL_PLAN.md)
- [Gate G — owner independent testing (historical handoff)](../../../GATE_G_OWNER_TESTING.md)
- [Operational limits — production/1.0 implementation](../../../OPERATIONAL_LIMITS.md)
- [AnaCat–DumbMachine shared production contract](../../../PRODUCTION_INTEGRATION_CONTRACT.md)
- [Standalone production architecture — corrective implementation mandate](../../../STANDALONE_PRODUCTION_CORRECTION.md)
- [Implementation status](../../../STATUS.md)
- [Contract fixtures — production/1.0](../../../../src/test/resources/contract/README.md)

## SQL object mentions

- [artifacts](../database/artifacts-0f50505ce2.md)
- [contract\_operations](../database/contract-operations-e28dedfced.md)
- [criteria](../database/criteria-262d517bff.md)
- [derivations](../database/derivations-4008117351.md)
- [domains](../database/domains-1b0ec1954e.md)
- [evaluation\_criteria](../database/evaluation-criteria-0a330d1aa8.md)
- [evidence\_conclusions](../database/evidence-conclusions-acf2c96df2.md)
- [evidence\_events](../database/evidence-events-2e85bc0fa1.md)
- [evidence\_judgments](../database/evidence-judgments-cc96cd699e.md)
- [execution\_inputs](../database/execution-inputs-4c7915b743.md)
- [execution\_outputs](../database/execution-outputs-698db49a21.md)
- [execution\_ports](../database/execution-ports-613122ccbb.md)
- [execution\_runs](../database/execution-runs-53f12c8b8c.md)
- [grammar\_versions](../database/grammar-versions-d209d25486.md)
- [learners](../database/learners-dc2ae85746.md)
- [observations](../database/observations-bfc5a6b45b.md)
- [productions](../database/productions-1754e706ee.md)
- [recombinations](../database/recombinations-39d6248262.md)
- [tokens](../database/tokens-c51e455b41.md)
- [version\_memberships](../database/version-memberships-50583d2c85.md)
- [version\_parents](../database/version-parents-b750bece9f.md)
- [version\_productions](../database/version-productions-dc40c785fe.md)

## Tests mentioning source symbols

- [src/main/java/dumbmachine/HeadlessSmoke.java](../../../../src/main/java/dumbmachine/HeadlessSmoke.java)
- [src/test-retired/java/dumbmachine/GateESourceTest.java](../../../../src/test-retired/java/dumbmachine/GateESourceTest.java)
- [src/test/java/dumbmachine/ContractTest.java](../../../../src/test/java/dumbmachine/ContractTest.java)
- [src/test/java/dumbmachine/GateCMechanicsTest.java](../../../../src/test/java/dumbmachine/GateCMechanicsTest.java)
- [src/test/java/dumbmachine/UnifiedEngineTest.java](../../../../src/test/java/dumbmachine/UnifiedEngineTest.java)
