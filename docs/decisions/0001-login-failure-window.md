# 0001. Login failure window for the lockout counter

**Status:** Accepted
**Date:** 2026-12-25
**Related:** `odd/tasks/login-auth.md` (S7, S16, T10), verifier finding m3, BUG-001, `docs/flows/authentication.md`

> Scope change (user, 2026-12-25): "delete for now the historical data, only the part of renewing expiry on every failure. we have to analyze it :) but for now we have to decide that bounded list :)". The login history collection (S16) is deferred and removed from this draft; see "Deferred" at the end.

## Context

- `login_attempts` keeps one document per user (`_id` = user id): `{failedAttempts, lockedUntil}`. It is deleted only on a successful login. It has no TTL (finding m3).
- The real problem is **stale counters**: 4 failures made months ago still count, so one typo today locks the account. S7 says "5 consecutive failed logins", but nothing defines how long failures stay "consecutive".
- Today the failure path is two atomic updates: `$inc failedAttempts` by `_id` (`ReactiveLoginAttemptRepository.incrementFailedAttempts`), then, at the limit, `$set lockedUntil, failedAttempts: 0` (`lockUntil`).
- Constraints: MongoDB only (S10); lockout is a security concern outside the domain (L7); repositories use `ReactiveMongoRepository` with `@Query`/`@Update`, not `MongoTemplate`. Spring Data MongoDB 5.0.5 supports `@Update(pipeline = {...})` (checked in the jar), so an aggregation-pipeline update is available in one atomic statement.

## Required invariant (proposed)

**An account is locked only when at least `max-failed-attempts` failures happened within any `failure-window` ending at the latest failure.** Physical deletion (TTL) must never be needed for this to hold; it is storage cleanup only.

## Options

### A (previous decision, rejected by the review). Counter + `expiresAt` renewed on every failure

- Each failure sets `expiresAt = now + failure-window`; the TTL deletes the counter after a quiet period.
- **Why it fails the invariant:** renewing on every failure measures inactivity, not failures within a window. Failures at minutes 0, 14, 28, 42 and 56 keep the counter alive and lock on the fifth, although no 15-minute window holds more than two. Also, the `$inc` matches `_id` only, so an expired-but-not-yet-deleted row (TTL lag can exceed 60 s) still counts.

### D. Bounded list of failure timestamps (recommended)

- Document: `{_id, failures: [Instant, ...], lockedUntil, expiresAt}`. `failures` holds at most `max-failed-attempts` server timestamps.
- One atomic pipeline update per failure (upsert):
  1. `failures = last N of ( filter(failures, t > now - window) + [now] )` (`$filter`, `$concatArrays`, `$slice`; `$ifNull` for new or legacy rows).
  2. If `size(failures) >= N`: `lockedUntil = now + lock-duration`, `failures = []`.
  3. `expiresAt = max(lockedUntil, now + window)` — cleanup only.
- The use case does not read-then-decide: the lock is written by the same statement that records the failure.
- Success deletes the document (as today), so it clears the list.
- **Pros:** exact rolling window; logical expiry is inside the update, so a stale row cannot lock; bounded size (N entries); one round trip, atomic per document.
- **Cons:** the pipeline update is harder to read than `$inc`; it needs a focused test against a real MongoDB (we have no Testcontainers yet) because a unit test with mocks cannot prove the pipeline.

### E. Fixed window: `windowStart` + `count`

- A failure after `windowStart + window` restarts `count = 1, windowStart = now`; otherwise `count++`. Same single-update, logical-expiry shape as D.
- **Pros:** simplest pipeline; two scalar fields.
- **Cons:** breaks the invariant at window edges: 4 failures at the end of one window plus 4 at the start of the next give 8 failures in a few seconds without a lock.

## Rollout of legacy rows (both D and E)

- Keep a future `lockedUntil` (active locks stay active).
- Drop `failedAttempts` (`$unset`): undated failures are not carried into the new window.
- Rows without `expiresAt` get it on their next update; rows never touched again stay until a success deletes them, which is harmless because they no longer count.
- Tests must cover: spaced failures (the 0/14/28/42/56 case does not lock), expired-but-present rows, a legacy row with an active lock, a legacy row with `failedAttempts: 4`.

## Decision

**Option D** (user, 2026-12-25: "continue with decision d"): a bounded list of failure timestamps, recorded and evaluated by one atomic pipeline update, with `security.login.failure-window: 15m` (new setting). The TTL index on `expiresAt` is cleanup only. Option E is rejected because it lets up to `2 × max − 2` failures through at a window edge; option A because it measures inactivity, not a window.

## Consequences

- S7 changes from "5 consecutive failed logins" to "5 failed logins within the failure window (15 minutes)".
- New setting `security.login.failure-window`.
- `LoginAttemptDocument`: `failedAttempts` replaced by `failures` and `expiresAt`; `SecurityIndexInitializer` adds the TTL index.
- `ReactiveLoginAttemptRepository`: `incrementFailedAttempts` and `lockUntil` replaced by one pipeline update; `LoginAttemptSecurityAdapter.registerFailure` simplified.
- `docs/flows/authentication.md`: lockout section and the "no TTL" known limitation updated.
- BUG-001 (burst before the lock is written) is not fixed by this; D keeps the count exact for sequential requests only.

## Open questions

1. ~~Failure window length~~ — 15 minutes, the proposed default, accepted with D.

## Adversarial review

Run by the user on 2026-12-25 against the previous version (option A + history). Verdict: needs-attention.

| # | Concern | Severity | Suggested alternative | Opinion |
|---|---|---|---|---|
| 1 | Renewing `expiresAt` on every failure measures inactivity, not failures in a window (0/14/28/42/56 locks). | high | Bounded list of failure timestamps; TTL only for cleanup. | **Agree.** The arithmetic holds; it is a sequential bug, unrelated to BUG-001. Option D above. |
| 2 | An expired or pre-upgrade counter can still lock: `$inc` matches `_id` only; legacy rows lack `expiresAt` and never expire; TTL lag > 60 s. | high | Logical expiry inside the atomic update; defined rollout for legacy rows. | **Agree.** Verified: `incrementFailedAttempts` is `{ '_id': ?0 }` + `$inc`. Covered by D step 1 and "Rollout of legacy rows". |
| 3 | History can start without its TTL index (`SecurityIndexInitializer` runs async on `ApplicationReadyEvent` and only logs errors). | high | Gate history writes on a verified TTL index; alert. | **Deferred with the history.** Note: the same weakness applies to the counter's TTL index, but under D it is cleanup only, so a missing index cannot cause a wrong lock. |
| 4 | History promises complete capture and lossy delivery at once. | medium | Say "best effort, incomplete" with timeout/drop metrics, or require a durable ack. | **Deferred with the history.** Valid; to decide when the history is analyzed. |
| 5 | 180-day retention keeps identifiable data (unknown emails, IP, precise location) beyond the stated need. | medium | Omit or pseudonymize unknown emails; location off by default; document the need. | **Deferred with the history.** Valid under Ley 29733; to decide when the history is analyzed. |

## Deferred: login history (S16)

The `login_history` collection (geolocation, client time, IP, user agent, outcome, retention TTL) is removed from this decision and will be analyzed separately, in a new ADR draft. Moved to `0002-login-attempt-events-draft.md`; findings 3–5 above are its input.

## Verification

- Unit tests: `LoginAttemptSecurityAdapterTest` (update arguments, first insert, limit 1, concurrent first failure).
- Checked by hand against MongoDB 7.0.31 (throwaway container, not committed: no Testcontainers yet): spaced failures 0/14/28/42/56 do not lock; 5 failures in the window lock and empty the list; an expired record that still exists does not count; a legacy `failedAttempts: 4` is dropped without locking; a legacy active `lockedUntil` is kept; the TTL index is created.
