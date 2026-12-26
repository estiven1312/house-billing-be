# Feature 4 — billing-run-partitions

**As a** building admin, **I want** the monthly billing run split into partitions that only one app instance processes at a time and that are retried when they fail, **so that** every bill gets its monthly period and tenant rows exactly once, even with several instances.

## Acceptance Criteria
- AC1: Given N partitions and several instances, when the monthly run starts, then each partition of the month is processed by exactly one instance at a time.
- AC2: Given a partition whose lock is held by another instance, when an instance reaches it, then it skips that partition without error and continues with the next.
- AC3: Given a bill whose period already exists but some active tenants have no row, when the run processes it, then the missing tenant rows are created and the existing ones are untouched.
- AC4: Given a partition that failed in the monthly run, when the next catch-up run starts, then that partition is processed again and its bills are completed.
- AC5: Given the run is executed several times in the same month, when it finishes, then there are no duplicate periods and no duplicate tenant rows.
- AC6: Given a new bill, when it is created, then it is assigned its partition.

## Technical notes
- `billing.monthly-period.partitions` (default 8); `Bill.partition = floorMod(hash(billId), N)`, stored and indexed.
- ShedLock 7.13.0, `shedlock-provider-mongo-reactivestreams`, `ReactiveStreamsMongoLockProvider.create(db, true)` (database clock). Lock name `billing-period-<yyyy-MM>-p<i>`, `lockAtMostFor` 30m. Taken in the reactive pipeline with `Mono.usingWhen` (released when the work completes), **not** `@SchedulerLock` (unsafe with methods returning `Mono`, ADR 0005).
- Use case gets `executeForPartition(period, partition)`; the scheduler loops over partitions with bounded concurrency. Catch-up cron hourly on days 1–2.
- Unique indexes `(billId, billingPeriod)` on monthly bills and `(billMonthlyId, tenantId)` on tenant rows.
- Persistence adapters and both unique indexes exist (`_0003__CreateBillingIndexes`); this feature adds the `partition` field and its index as a new Flamingock change.

## Out of scope
A task collection with per-bill progress (ADR 0005, K3); a monitoring view of the runs.

## Definition of Done
Project-level Definition of Done applies (`definition-of-done.md`). Additional for this feature:
- [ ] ADR 0005 accepted; `docs/flows/billing-period.md` updated (partitions, locks, repair, catch-up)
