# 0004. MongoDB index and schema migrations

**Status:** Accepted
**Date:** 2026-12-25
**Related:** `SecurityIndexInitializer`, ADR 0001 (TTL index on `login_attempts.expiresAt`), ADR 0001 adversarial review finding 3

## Context

- `SecurityIndexInitializer` creates 4 indexes on every start (`ApplicationReadyEvent`, asynchronous, `Flux.merge`). `createIndex` is idempotent, but: the first error can cancel the other indexes; the app takes traffic before the indexes exist; failures are only logged; a changed index definition fails with `IndexOptionsConflict` and needs a manual drop.
- User (2026-12-25), choosing from the alternatives table: "A migration tool (e.g. Mongock) use this :=".
- Stack: Java 26, Spring Boot 4, Spring Data MongoDB 5.0.5, MongoDB driver 5.6.5. The app uses the reactive driver, and the sync driver is also on the classpath (the startup log shows both a `reactive-streams` and a `sync` MongoClient, from `spring-boot-starter-mongodb`).

## Options

Facts checked 2026-12-25 (sources per row).

### M. Mongock

- Sources: https://docs.mongock.io, https://repo1.maven.org/maven2/io/mongock/
- "Mongock is sunsetting": critical bug fixes and security updates only; points to Flamingock. Last Maven release 5.5.1 (2025-03-15).
- No Spring Boot 4 / Spring Data 5 artifact (Spring Data drivers stop at `-v4-driver`, 2022). Reactive driver documented for driver 4.x and still blocks inside change units.
- **Verdict: not suitable** (deprecated and no support for our stack).

### F. Flamingock (Mongock's successor)

- Sources: https://github.com/flamingock/flamingock-java, https://docs.flamingock.io/frameworks/springboot-integration/introduction, https://docs.flamingock.io/target-systems/mongodb-target-system, https://repo1.maven.org/maven2/io/flamingock/
- Apache-2.0; community mode is local (audit store in MongoDB), no cloud service. Latest release v1.4.5.
- Docs say "compatible with Spring Boot versions 2.x through 4.x", but Maven Central only lists `-springboot-v2-integration` and `-springboot-v3-integration` (no v4 artifact seen). MongoDB target uses the **sync** driver ("4.0.0+"; 5.x not stated). Changes: `@Change(id, author)` with `@Apply` / `@Rollback`, enabled with `@EnableFlamingock`; a Gradle plugin `io.flamingock`.
- **Pros:** versioned, run-once changes with an audit log and a lock; rollback; handles index changes and data migrations (e.g. dropping `failedAttempts`).
- **Cons:** young project; Spring Boot 4 + Java 26 + driver 5.x not proven (needs a spike); new plugin and dependency; changes use the sync driver (already on the classpath).

### H. Keep the initializer, made stricter

- Create the indexes one by one, log each failure, and fail startup if a required index cannot be created.
- **Pros:** no dependency; small change; closes the three weaknesses.
- **Cons:** no versioning or run-once data migrations; a changed index still needs a manual step.

## Spike result (2026-12-25, branch `spike/flamingock`, commit f38a38b)

User: "do it!". Worktree `../house_bills_be-worktrees/flamingock-spike`, throwaway MongoDB 7.0.31.

- **Setup that works:** explicit dependencies, no Gradle plugin: `flamingock-springboot-integration`, `flamingock-mongodb-sync-targetsystem`, `flamingock-mongodb-sync-auditstore` (implementation) and `flamingock-processor` (annotationProcessor), all 1.4.5. Beans: `new MongoDBSyncTargetSystem("house-bills-db", mongoClient, databaseName)` and `MongoDBSyncAuditStore.from(target)`. `@EnableFlamingock(stages = @Stage(name = "database", location = "...persistence.migration"))`. Changes `_0001__CreateUserIndexes`, `_0002__CreateSecurityIndexes` with `@TargetSystem(id = ...)` (the docs show `@TargetSystem("id")`, which does not compile in 1.4.5), `@Change(..., transactional = false)` (index builds cannot run in a transaction), `@Apply` / `@Rollback`.
- **Java 26 + Spring Boot 4.0.6 + driver 5.6.5:** compiles (processor: "1 stages, 2 changes") and runs.
- **Fresh database:** report SUCCESS; all 5 indexes created (unique `users.email`; `refresh_tokens` unique `tokenDigest`, `userId`, TTL `expiresAt`; `login_attempts` TTL `expiresAt`); `flamingockAuditLog` shows both changes APPLIED.
- **Restart:** report NO CHANGES (runs once).
- **Database with the indexes already created by the old initializers:** SUCCESS (`createIndex` is idempotent).
- **Conflicting index** (non-unique `users.email` already present): report FAILED, "Application run failed", startup stops.
- **Finding 1 — JVM did not exit after a failed migration** (non-daemon `server` and `scheduling-1` threads kept it alive until killed). Fixed in the spike: `main` catches the startup exception and calls `System.exit(1)`; the conflicting run then exits with 1 after 5 s.
- **Finding 2 — default `ApplicationRunner` mode runs after Netty started**, so requests could arrive before the indexes. `flamingock.management-mode: INITIALIZING_BEAN` runs the changes before the web server starts (checked in the log order).
- **Finding 3 — Spring context tests need MongoDB** once Flamingock runs at startup (17 failed). `src/test/resources/application.properties` sets `flamingock.management-mode=UNMANAGED`; 69 tests pass.
- Extra runtime dependencies come with it, e.g. `kotlin-stdlib` 2.2.21 and `mongock-importer-mongodb`.

## Decision

**Option F, Flamingock 1.4.5** (user, 2026-12-25, answering "how should the new MongoDB indexes be created": "Flamingock (Recommended)"), with the setup proven in the spike: explicit dependencies (no Gradle plugin), `flamingock.management-mode: INITIALIZING_BEAN` (migrations before the web server), `main` exits with status 1 when startup fails, tests run with `flamingock.management-mode=UNMANAGED`. Option M (Mongock) is rejected as sunsetting; option H as not versioned.

## Consequences

- New dependencies (Flamingock modules 1.4.5, which also bring `kotlin-stdlib`); `PersistenceIndexInitializer` and `SecurityIndexInitializer` replaced by changes in `infrastructure.output.persistence.migration`, run before the app takes traffic.
- Every new index or data migration is a new `_NNNN__Name` change; a deployed change is never edited, only followed by a new one.
- Context tests do not run migrations; the changes themselves need a real MongoDB to test.
- Existing databases: the first run must accept indexes that already exist (idempotent `createIndex`).
- `docs/flows/authentication.md` (MongoDB section) and a new `docs/flows` note on migrations.

## Open questions

1. ~~Spike first?~~ Done, passed.
2. ~~Where to merge?~~ Into `feature/persistence-adapters`, created from `feature/login-auth` (user, 2026-12-25).
