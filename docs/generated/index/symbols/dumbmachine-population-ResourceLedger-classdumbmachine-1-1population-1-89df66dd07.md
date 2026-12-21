<!-- Ratchet generated index; do not edit. -->
# dumbmachine::population::ResourceLedger

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/population/ResourceLedger.java](../../../../src/main/java/dumbmachine/population/ResourceLedger.java) (snapshot line 15)

Population-wide durable reservation ledger. Every physical paid attempt (author run or oracle attempt) is reserved once under the SQLite writer lock, checked agai
...\[excerpt omitted\]...
unnecessary headroom held by settled reservations is returned to the available balance without deleting history or fabricating costs.

Doxygen XML: [classdumbmachine\_1\_1population\_1\_1\_resource\_ledger.xml](../../doxygen/xml/classdumbmachine_1_1population_1_1_resource_ledger.xml)

## Related documentation

- [DumbMachine domain generalization — architecture plan](../../../DOMAIN_GENERALIZATION_PLAN.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [reservation\_ledger](../database/reservation-ledger-4ac9612416.md) — source line 34
- [author\_runs](../database/author-runs-bc9ec52355.md) — source line 75
- [learners](../database/learners-dc2ae85746.md) — source line 80
- [improvement\_sessions](../database/improvement-sessions-75d1338e12.md) — source line 80
- [populations](../database/populations-9293a7e0b9.md) — source line 85

## Tests mentioning this source symbol

- [src/test-retired/java/dumbmachine/PopulationLedgerTest.java](../../../../src/test-retired/java/dumbmachine/PopulationLedgerTest.java) — line 88

## Members

- final String dumbmachine.population.ResourceLedger.AUTHOR — snapshot line 16
  - Referenced by: [dumbmachine.population.ResourceLedger.reserveInTransaction](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.PopulationLedgerTest.settledAccountingSemantics](dumbmachine-PopulationLedgerTest-classdumbmachine-1-1-population-ledge-5b698687b6.md)
- final String dumbmachine.population.ResourceLedger.ORACLE — snapshot line 16
  - Referenced by: [dumbmachine.oracle.OracleQueue.reserve](dumbmachine-oracle-OracleQueue-classdumbmachine-1-1oracle-1-1-oracle-q-f5f3217897.md), [dumbmachine.PopulationLedgerTest.settledAccountingSemantics](dumbmachine-PopulationLedgerTest-classdumbmachine-1-1-population-ledge-5b698687b6.md)
- final String dumbmachine.population.ResourceLedger.AUTHOR\_RUN — snapshot line 17
  - Referenced by: [dumbmachine.population.ResourceLedger.reconcileExhaustedInTransaction](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.PopulationLedgerTest.settledAccountingSemantics](dumbmachine-PopulationLedgerTest-classdumbmachine-1-1-population-ledge-5b698687b6.md)
- final String dumbmachine.population.ResourceLedger.ORACLE\_ATTEMPT — snapshot line 17
  - Referenced by: [dumbmachine.oracle.OracleQueue.finish](dumbmachine-oracle-OracleQueue-classdumbmachine-1-1oracle-1-1-oracle-q-f5f3217897.md), [dumbmachine.oracle.OracleQueue.reserve](dumbmachine-oracle-OracleQueue-classdumbmachine-1-1oracle-1-1-oracle-q-f5f3217897.md), [dumbmachine.PopulationLedgerTest.settledAccountingSemantics](dumbmachine-PopulationLedgerTest-classdumbmachine-1-1-population-ledge-5b698687b6.md)
- final Connection dumbmachine.population.ResourceLedger.c — snapshot line 27
  - Referenced by: [dumbmachine.population.ResourceLedger.accountedMicros](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.population.ResourceLedger.cap](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.population.ResourceLedger.populationOf](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.population.ResourceLedger.reconcileExhaustedInTransaction](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.population.ResourceLedger.releasedMicros](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.population.ResourceLedger.releaseInTransaction](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.population.ResourceLedger.reserveInTransaction](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.population.ResourceLedger.ResourceLedger](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.population.ResourceLedger.settleInTransaction](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.population.ResourceLedger.stageMicros](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.population.ResourceLedger.summary](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md)
- record dumbmachine.population.ResourceLedger.Summary(long population, long reservedMicros, long knownMicros, long accountedMicros, long availableMicros, boolean overrun) — snapshot line 23
  - References: [dumbmachine.population.ResourceLedger.accountedMicros](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.population.ResourceLedger.Summary](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md)
  - Referenced by: [dumbmachine.population.ResourceLedger.Summary](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.population.ResourceLedger.summary](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md)
- dumbmachine.population.ResourceLedger.ResourceLedger(Connection c) — snapshot line 28
  - References: [dumbmachine.population.ResourceLedger.c](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md)
  - Referenced by: [dumbmachine.PopulationLedgerTest.settledAccountingSemantics](dumbmachine-PopulationLedgerTest-classdumbmachine-1-1-population-ledge-5b698687b6.md), [dumbmachine.PopulationLedgerTest.sharedQueryOneDispatchTwoConsumers](dumbmachine-PopulationLedgerTest-classdumbmachine-1-1-population-ledge-5b698687b6.md)
- long dumbmachine.population.ResourceLedger.reserveInTransaction(long population, String kind, String refKind, long refId, long amount) — snapshot line 30
  - References: [dumbmachine.population.ResourceLedger.accountedMicros](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.population.ResourceLedger.AUTHOR](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.population.ResourceLedger.BudgetExceeded.BudgetExceeded](dumbmachine-population-ResourceLedger-BudgetExceeded-classdumbmachine--f6164273e7.md), [dumbmachine.population.ResourceLedger.c](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.population.ResourceLedger.cap](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.telemetry.SessionTelemetry.event](dumbmachine-telemetry-SessionTelemetry-classdumbmachine-1-1telemetry-1-8e5ca0db38.md), [dumbmachine.persistence.Sql.insert](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.population.ResourceLedger.stageMicros](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md)
  - Referenced by: [dumbmachine.oracle.OracleQueue.reserve](dumbmachine-oracle-OracleQueue-classdumbmachine-1-1oracle-1-1-oracle-q-f5f3217897.md)
- void dumbmachine.population.ResourceLedger.settleInTransaction(String refKind, long refId, Long actualMicros) — snapshot line 54
  - Settle a completed attempt with its reported cost; unknown cost keeps the reservation.
  - References: [dumbmachine.population.ResourceLedger.c](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.telemetry.SessionTelemetry.event](dumbmachine-telemetry-SessionTelemetry-classdumbmachine-1-1telemetry-1-8e5ca0db38.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.oracle.OracleQueue.finish](dumbmachine-oracle-OracleQueue-classdumbmachine-1-1oracle-1-1-oracle-q-f5f3217897.md)
- void dumbmachine.population.ResourceLedger.releaseInTransaction(String refKind, long refId) — snapshot line 62
  - Return an unused reservation (a definitely pre-delivery failure that cannot have been charged).
  - References: [dumbmachine.population.ResourceLedger.c](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.telemetry.SessionTelemetry.event](dumbmachine-telemetry-SessionTelemetry-classdumbmachine-1-1telemetry-1-8e5ca0db38.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.oracle.OracleQueue.finish](dumbmachine-oracle-OracleQueue-classdumbmachine-1-1oracle-1-1-oracle-q-f5f3217897.md)
- void dumbmachine.population.ResourceLedger.reconcileExhaustedInTransaction(long population) — snapshot line 73
  - A provider terminal finish=length author reply is a completed paid request , not an ambiguous delivery failure: the author run row already stores the reported usa
...\[excerpt omitted\]...
ed cost, so exhausted rounds neither hold budget headroom nor show as unknown. Idempotent; uses only recorded costs, never estimates.
  - References: [dumbmachine.population.ResourceLedger.AUTHOR\_RUN](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.population.ResourceLedger.c](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.telemetry.SessionTelemetry.event](dumbmachine-telemetry-SessionTelemetry-classdumbmachine-1-1telemetry-1-8e5ca0db38.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- Summary dumbmachine.population.ResourceLedger.summary(long population) — snapshot line 98
  - References: [dumbmachine.population.ResourceLedger.c](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.population.ResourceLedger.cap](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.population.ResourceLedger.Summary](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md)
- long dumbmachine.population.ResourceLedger.releasedMicros(long population) — snapshot line 109
  - Sum of currently-released reservations for reporting; unused budget is spendable again.
  - References: [dumbmachine.population.ResourceLedger.c](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- static long dumbmachine.population.ResourceLedger.populationOf(Connection c, long sessionId) — snapshot line 79
  - Population owning the session, 0 when the session is unowned (legacy/manual accounting is unchanged).
  - References: [dumbmachine.population.ResourceLedger.c](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- static long dumbmachine.population.ResourceLedger.cap(Connection c, long population, String column) — snapshot line 84
  - References: [dumbmachine.population.ResourceLedger.c](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.population.ResourceLedger.reserveInTransaction](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.population.ResourceLedger.summary](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md)
- static long dumbmachine.population.ResourceLedger.accountedMicros(Connection c, long population) — snapshot line 92
  - Committed spend base for cap admission: settled rows count their known actual charge (overruns included), pending rows count their reservation. Released rows spend nothing.
  - References: [dumbmachine.population.ResourceLedger.c](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.population.ResourceLedger.reserveInTransaction](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.population.ResourceLedger.Summary](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md)
- static long dumbmachine.population.ResourceLedger.stageMicros(Connection c, long population, String kind) — snapshot line 95
  - References: [dumbmachine.population.ResourceLedger.c](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.population.ResourceLedger.reserveInTransaction](dumbmachine-population-ResourceLedger-classdumbmachine-1-1population-1-89df66dd07.md)
