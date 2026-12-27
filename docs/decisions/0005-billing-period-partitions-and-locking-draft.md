# 0005. Monthly billing run: partitions and distributed locking

**Status:** Draft
**Date:** 2026-12-25
**Related:** `MonthlyBillingPeriodScheduler`, `StartNewBillingPeriodUseCaseImpl`, `docs/flows/billing-period.md` (known limitations), ADR 0004 (migrations, for new indexes)

## Context

- User (2026-12-25): "this should be used not for all, but use partition strategy and shedlock mechanism analyze first. :)"
- Today the scheduler calls `executeForAllBills()`: every instance runs the whole job at 00:05 on the 1st, one bill after another (`concatMap`). A failing bill is logged and skipped; nobody retries it.
- What already protects correctness: `BillMonthlyPort` requires a unique index on `(billId, billingPeriod)`, so two instances cannot create the same period twice; the insert itself is the claim. What is **not** protected:
  - duplicate work (every instance reads all bills);
  - **partial creation**: the period is saved, then the tenant rows; a failure in between leaves missing rows that no later run repairs (the existing-period path returns early);
  - one long sequential run: one slow bill delays all the others.
- Stack: WebFlux + reactive MongoDB; `@Scheduled` methods returning `Mono` (Spring subscribes to the result).

## ShedLock facts (checked 2026-12-25)

Sources: https://github.com/lukas-krecan/ShedLock (README), its RELEASES.md, Maven Central.

- Latest 7.13.0 (2026-12-20, security fix: "Don't evaluate SchedulerLock name twice" — matters if lock names use SpEL). Java ≥ 17; tested with Spring 7.0 / Spring Boot 4.x.
- Mongo providers: `shedlock-provider-mongo` (`MongoLockProvider`, sync) and `shedlock-provider-mongo-reactivestreams` (`ReactiveStreamsMongoLockProvider`). `create(db, true)` uses the **database clock** (Mongo ≥ 4.2) instead of the app servers' clocks; "ShedLock assumes that clocks on the nodes are synchronized" otherwise.
- `@SchedulerLock(name, lockAtMostFor, lockAtLeastFor)` works through an AOP proxy around the method (`PROXY_METHOD`, default).
- **Reactive methods are not documented.** The README says nothing about `Mono`/`Flux`. With a method proxy, the lock is released when the method *returns*; a method returning `Mono` returns before the work runs (the work starts when Spring subscribes). So the lock would likely be released before the work, protected only by `lockAtLeastFor`. **To verify in a spike**; until then, assume `@SchedulerLock` on a `Mono` method is unsafe.
- Locks can be taken at runtime with a `LockConfiguration(createdAt, name, lockAtMostFor, lockAtLeastFor)` through `LockProvider.lock(...)` / `LockingTaskExecutor`, so a lock name per partition is possible (not documented as a feature, but the API takes the name at runtime).

## Options

### Partitioning

| Option | How | Pros | Cons |
|---|---|---|---|
| **K1. Hash partitions** | `partition = hash(billId) mod N` stored on the bill (indexed); one lock and one run per partition | even spread; instances share the work; a failed partition does not block others | needs a stored `partition` field (or filtering all bills in memory); changing N means recomputing it |
| **K2. Natural partitions (by property or admin)** | one run per property | no new field; matches ownership | very uneven sizes; number of locks grows with properties |
| **K3. Task collection (work queue)** | a single locked planner creates one task per partition (or per bill) for the month; workers claim tasks with an atomic `findAndModify` + lease; a task is done only after its tenant rows are saved | retries and partial-creation repair come for free; progress is visible; scales | most code; ShedLock only for the planner (or not at all) |

### Locking

| Option | How | Pros | Cons |
|---|---|---|---|
| **L1. `@SchedulerLock` on the scheduler method** | annotation, one lock for the whole run | least code | one instance does everything (no partitioning); unsafe with `Mono` (see facts) |
| **L2. One ShedLock lock per partition, taken in a reactive pipeline** | for each partition: `lockProvider.lock(config("billing-period-<yyyy-MM>-p<i>"))` on `boundedElastic`, then `Mono.usingWhen(lock, work, unlock)` so the lock is released when the work **completes**; `lockAtMostFor` as a safety net; DB clock | partitions spread across instances; lock lifetime matches the reactive work | a bit of glue code; ShedLock's lock call is blocking (wrapped) |
| **L3. No lock, rely on the unique index** | every instance runs everything; duplicates fail on insert | no dependency | all the duplicate work stays; does not fix partial creation |

### Alternatives to ShedLock (user, 2026-12-25: "another alternatives to shedlock ?")

| Option | How | Pros | Cons |
|---|---|---|---|
| **L4. Own lease lock in MongoDB** | collection `scheduler_locks`, `_id` = lock name; claim with one atomic `findOneAndUpdate` (filter `lockUntil < now`, upsert; a duplicate key means taken), release by setting `lockUntil = now` when the `Mono` completes | fully reactive (no blocking call), ~60 lines, same `ReactiveMongoRepository` + `@Query`/`@Update` style as `login_attempts`, no dependency | own code to test (clock, expiry, release); what ShedLock already does |
| **L5. JobRunr** (v9.1.1, LGPL-3.0, `jobrunr-spring-boot-4-starter`, MongoDB storage in the open-source edition) | recurring job (cron) per month; one elected master schedules it; one job per partition with retries | retries, failure history and a dashboard for free; "guarantees execution by single scheduler instance using optimistic locking" | a whole job framework with its own collections; mutexes and time-outs are Pro-only; v9.1.1 fixed "a critical bug in the MongoDBStorageProvider where two servers could concurrently claim and process the same Job" (young Mongo support) |
| **L6. One scheduler instance** | `billing.monthly-period.enabled=true` on exactly one instance (or one worker deployment) | zero code; trivially correct | a deploy rule people must remember; no failover if that instance is down at 00:05 |
| **L7. External scheduler** | Kubernetes CronJob / cloud scheduler starts a one-off run (internal endpoint or command) | the platform guarantees one run; retries by the platform | ties the app to the deployment platform; an extra entry point to secure |
| **L3'. Unique indexes only** | now real (`_0003__CreateBillingIndexes`): a losing duplicate fails with `BillingPeriodAlreadyExistsException` | correct today with no lock | every instance still does all the work; logs one error per duplicate |

Not viable: Spring Integration `LockRegistry` (JDBC, Redis, Zookeeper only — https://docs.spring.io/spring-integration/reference/distributed-locks.html), Redis/Redisson and Zookeeper (new infrastructure), Quartz clustering and db-scheduler (relational database).

Sources: https://github.com/jobrunr/jobrunr (README, releases), https://www.jobrunr.io/en/documentation/.

### Required in every option

- **Repair partial creation**: when the period already exists, still ensure every active tenant has a row (unique index `(billMonthlyId, tenantId)`, insert missing ones). This makes re-running a partition safe, which partitions and retries rely on.
- Indexes through ADR 0004 (Flamingock) if accepted.

## Proposal (pending user decision)

**K1 + L2 + the partial-creation repair**: `N` hash partitions (`billing.monthly-period.partitions`, e.g. 8), a stored, indexed `partition` on bills, one ShedLock lock per partition and month taken with `Mono.usingWhen` on the reactive Mongo provider with database time, partitions processed with bounded concurrency per instance; a failed partition is retried on the next run (e.g. an hourly catch-up run on the 1st–2nd, idempotent). Move to K3 if retries and progress tracking per bill become a requirement.

Note on size: for a few hundred bills one run takes seconds; partitions mainly buy failure isolation and multi-instance safety, not speed.

## Open questions

1. Number of partitions `N` (proposed 8) and whether to store `partition` on the bill (proposed) or compute it on read.
2. Catch-up runs after the 1st (proposed hourly on days 1–2) or only the monthly run?
3. Spike first to confirm the `@SchedulerLock` + `Mono` behaviour, or go straight to L2 (which does not depend on it)?

4. User (2026-12-25): "should we use shedlock" — ShedLock (L2, lock taken in code with `Mono.usingWhen`, its blocking lock call on `boundedElastic`) or the own reactive lease lock (L4)? Waiting for the user.

## Decision

**Locking: ShedLock (L2)** — user, 2026-12-26: "shedlock use". ShedLock 7.13.0 with `shedlock-provider-mongo-reactivestreams` (`ReactiveStreamsMongoLockProvider.create(db, true)`, database clock), one lock per partition and month (`billing-period-<yyyy-MM>-p<i>`), taken in the reactive pipeline with `Mono.usingWhen` and released when the work completes; its blocking `lock()` call runs on `boundedElastic`. **Not** `@SchedulerLock` (released when a `Mono`-returning method returns, before the work). Rejected: L4 own lease lock (more own code), L5 JobRunr (a whole job framework), L6/L7 (operational rules), L1 (unsafe with `Mono`).

**Partitions and catch-up (questions 1-2):** K1 with N = 8, the partition stored and indexed on the bill, and an hourly catch-up run on days 1-2. Decided on 2026-12-26 by Claude on the user's instruction ("what happen here, let me know and decide now"). Stays a draft until the user has seen the adversarial review and accepts it.

## Consequences

- New dependency on ShedLock and a lock collection in MongoDB.
- Bills gain a stored `partition`; existing bills get it through a Flamingock change. Changing N later means recomputing it.
- A run can be repeated safely: it creates only the missing periods and tenant rows.
