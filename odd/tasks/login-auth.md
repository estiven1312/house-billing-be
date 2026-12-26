# Feature: login-auth

Objective: login handled by this API with account security measures (decision D1). Branch: `feature/login-auth` (base `dd25ee4`). Delivery: `ask-on-risk`. Test runner: `./gradlew test` (JUnit 5, Mockito, StepVerifier).

## Specs

- **S1 — Login.** `POST /api/v1/auth/login` with email + password returns an access token (JWT, ~15 min) and a refresh token (~7 days). Wrong email or password → 401 with a generic message.
- **S2 — Refresh.** `POST /api/v1/auth/refresh` with a refresh token returns a new access token and a rotated refresh token; the old one is revoked. Unknown, expired or revoked token → 401. The refresh token is resolved without being used up, the user status is checked first (blocked/disabled → 403, token untouched), and the status is checked again after the new tokens are issued; if the user was blocked meanwhile, the new refresh token is revoked and the call fails with 403 (L14, M2).
- **S3 — Logout.** `POST /api/v1/auth/logout` revokes the refresh token → 204 (idempotent).
- **S4 — Password storage.** Passwords are hashed with BCrypt, never stored in plain text. Assumption: minimum length 8, validated as request input (web layer / bootstrap properties), not in the domain.
- **S5 — Account status.** `ACTIVE` / `BLOCKED` / `DISABLED`. Blocked or disabled users cannot log in or refresh (→ 403).
- **S6 — Block / unblock.** ADMIN-only `PATCH /api/v1/users/{id}/status` with `{"status": "BLOCKED" | "ACTIVE"}` → 204 (L5). Blocking revokes all refresh tokens of the user. An admin cannot block themselves.
- **S7 — Lockout.** 5 failed logins within the failure window (15 minutes) lock the account for 15 minutes; failures spread over a longer time do not (ADR 0001, L19). While locked, login answers 401 with the same generic message as wrong credentials, so a lock does not reveal that the account exists (L14, m1; assumption: replaces the earlier 423). A successful login resets the counter. The limits are security configuration (`security.login.max-failed-attempts`, `security.login.lock-duration`), not domain (L7): `application.port.LoginAttemptPort`, attempts stored in MongoDB.
- **S8 — Authorization.** Every endpoint requires a valid access token except login, refresh and logout. Roles `ADMIN` / `TENANT` come from the token. `CurrentUserPort` resolves the logged-in user from the security context.
- **S9 — User creation.** User decision: "Seed admin + admin creates (Recommended)" — on startup, create one ADMIN from environment variables if no admin exists; ADMIN-only `POST /api/v1/users` creates admins/tenants (→ 201; duplicate email → 409). No public sign-up.
- **S10 — Persistence.** User statement: "remember, all persistence layer is mongodb". Collections `users` (unique email) and `refresh_tokens` (refresh tokens stored as SHA-256 digests).
- **S12 — Tokens are not domain.** Refresh/access tokens are a technical session concern (L6): no token entity or port in `domain`; the application owns `AuthTokenPort`, implemented in `infrastructure.output.security`.
- **S13 — No account enumeration (m1).** Every login attempt runs one password hash comparison, whether the email exists or not and whether the account is locked or not; unknown email, wrong password and locked account all return the same 401 body.
- **S14 — Security errors as ProblemDetail (m4).** 401 (missing/invalid token) and 403 (insufficient role) from the security filter chain return `application/problem+json` bodies like every other error.
- **S15 — No internal messages in 400 (m7).** `IllegalArgumentException` maps to 400 with the generic detail "Invalid request"; the original message is only logged.
- **S16 — Login attempt history (deferred by the user, L17; out of ADR 0001).** User request: "create a collection of historical login_attemps, where you can save metadata such as geografical position (lat and long coordinates), time if trhey are available)". Async publication (L18): "for the history, add the use of kafka or rabbit (an async) to store in another db or microservice the result of login_attemps. The main purpose of this is to evaluate in a future version with AI the ilegitimate attempts depending on a user :)". Decided in `docs/decisions/0002-login-attempt-events-draft.md`.
- **S11 — Architecture.** Functional routes + handlers (D9); hexagonal layering per `CLAUDE.md`. Rename `Role.TEENANT` → `TENANT` (no persisted data yet).

## Tasks

| ID | Specs | Route | Status | Commit |
|----|-------|-------|--------|--------|
| T1 | S4, S5, S7, S11, S12 | inline | ✅ domain: User status (block/unblock), UserPort, PasswordHasherPort, exceptions, Role rename, `Id` without netty; tokens → `AuthTokenPort`, lockout → `LoginAttemptPort` (application) | e8d670e, 4d3cec6, lockout refactor |
| T2 | S1–S7, S9 | inline | ✅ application: login, refresh session, logout, change user status, create user, bootstrap admin; `PasswordHasherPort` moved to application; stub adapters for new ports | T2 commit |
| T3 | S1–S3, S6–S10, S12 | inline | ✅ infrastructure: Mongo adapters (users, refresh_tokens, login_attempts + indexes), BCrypt off event loop, HS256 JWT, SecurityWebFilterChain, functional routes + ProblemDetail errors, bootstrap admin runner, Email normalization | T3 commit |
| T4 | all | delegated | ✅ independent verification: PASS WITH RESERVATIONS, no blocker; M1, M3, m5, m6 fixed with regression tests; rest recorded as follow-ups (L10) | verifier fix commit |

| T5 | S2 | inline | ✅ M2: refresh checks status before using the token and re-checks after issuing (RED: compile errors → GREEN 62) | a52ecca |
| T6 | S7, S13 | inline | ✅ m1: decoy BCrypt for unknown emails, lock checked after password, locked → generic 401 (RED compile → GREEN 63) | 0b0bb44 |
| T7 | S14 | inline | ✅ m4: `SecurityProblemHandler` reuses `ErrorResponseMapper` (RED 3 failing → GREEN 64) | 0a7e45d |
| T8 | S15 | inline | ✅ m7: generic "Invalid request" (RED 1 failing → GREEN 65) | 4adba26 |
| T9 | — | inline | ✅ m2 → BUG-001 (S3) in `docs/backlog/bugs-open.md` | |
| T10 | S7 (m3) | inline | ✅ m3 failure window: ADR 0001 accepted (option D); RED compile → GREEN 65 tests; pipeline checked by hand on MongoDB 7 | (pending commit) |
| T11 | S16 | — | ⏸ Login history deferred (L17); ADR 0002 draft (async events via Kafka/RabbitMQ, L18) waiting for user decision | |

Risk: item 2 (authentication, credentials, guards) and item 5 (new dependencies).

## Log

- **L1 (2026-12-20, user):** "lets go with the login feature. remember, all persistence layer is mongodb"
- **L2:** Accepted D1 proposal: email + password, JWT access token (~15 min) + revocable refresh token (~7 days), BCrypt, ACTIVE/BLOCKED/DISABLED, block revokes refresh tokens, lockout 5 failures / 15 min, logout revokes. Password reset out of scope.
- **L3:** User setup answer: "Seed admin + admin creates (Recommended)".
- **L4:** MongoDB not running locally; reactive driver connects lazily, so context tests run without it. Adapter integration tests against a real Mongo are out of scope (no Testcontainers yet).
- **L5 (2026-12-20, user):** "something bad- **S6 — Block / unblock.** ADMIN-only `POST /api/v1/users/{id}/block` and `/unblock` → 204. Blocking revokes all refresh tokens of the user. An admin cannot block themselves. this is not POST, i think patch should be the suitable alternative" → S6 rewritten as `PATCH /api/v1/users/{id}/status`.
- **L6 (2026-12-20, user):** "refresh token is not an atribute or something that business cares about." → RefreshToken entity and token ports removed from the domain; `AuthTokenPort` added in `application.port` (S12). T1 reopened and re-closed.
- **L7 (2026-12-20, user):** "also this decision is not for the scope of business   public static final int MAX_FAILED_LOGIN_ATTEMPTS = 5; public static final Duration LOCK_DURATION = Duration.ofMinutes(15);" → lockout state and limits removed from `User`; `LoginAttemptPort` + `AccountLockedException` in application; limits become configuration (S7).
- **L8:** T2 GREEN: 27 tests pass (`./gradlew test`). RED observed first (18 compile errors). Eager `then(port.call())` bug found by tests and fixed with `Mono.defer`.
- **L9:** T3 GREEN: 50 tests pass. RED observed first (7 compile errors). Manual layer check clean for new code; pre-existing violation: `domain/entity/BillItem` imports Spring `StringUtils` (out of scope). Email now normalized to lower case to prevent duplicate accounts.
- **L10:** Independent verifier (T4): S1–S3, S6, S8, S9, S11, S12 PASS; S4, S5, S7 PARTIAL; S10 unverifiable without Mongo. Fixed in one correction batch (RED 4 tests → GREEN, 54 tests): M1 `block()` only from ACTIVE (a DISABLED user could be reactivated via BLOCKED→ACTIVE); M3 passwords limited to 72 UTF-8 bytes on create and login (`@MaxUtf8Bytes`); m5 secrets masked in `toString` of `AuthTokens`, `TokenResponse`, `UserDocument`, `RefreshTokenDocument`; m6 bootstrap admin fails with a clear message when phone/password are invalid.
  Follow-ups not fixed: M2 refresh token consumed before status check/issue (a failed issue forces re-login; block-then-refresh race; blocked user's access token valid ≤15 min by design); m1 timing/423 account enumeration; m2 concurrent burst can exceed lockout limit; m3 `login_attempts` has no TTL; m4 security 401/403 bodies are not ProblemDetail; m7 `IllegalArgumentException` messages returned verbatim. Mongo behaviour untested (no Testcontainers).
- **L11 (2026-12-20, user):** "this is not reactive code ... use reractive" → `AuthTokenSecurityAdapter` rewritten as composed pipelines (645a94c).
- **L12 (2026-12-20, user):** "why not use ReactiveMongoRepository instead of mongotemplate ? and jwt should use a secret key to validate :)" → refresh tokens and login attempts now use `ReactiveMongoRepository` with `@Query` + `@Update` (atomic single-use revoke via `revokeIfActive` count, `$inc` counter with insert-on-first-failure and DuplicateKey retry). `ReactiveMongoTemplate` remains only for index creation. JWT already validated with the HMAC secret key (`SecurityConfig` jwtDecoder `withSecretKey`, issuer validator, secret ≥ 32 bytes) — no change. Tests caught a `thenReturn` bug that would have accepted a used token; fixed. 58 tests green.
- **L13 (2026-12-25):** `ab53719` documented the flows in `docs/flows/`; `6e41799` made failed-login counting readable and documented its concurrency (m2 race kept as a known limitation).
- **L14 (2026-12-25, user):** "M2 we have to fix it before pushing. m2 is not probably, put into the backlog. m1 fix it before pushing. m3, debate and find alternatives. m4, fix it. m7 fix it. 2 update. And also, create a collection of historical login_attemps, where you can save metadata such as geografical position (lat and long coordinates), time if trhey are available)" → T5–T10 added; S2, S7 rewritten; S13–S16 added.
- **L15 (2026-12-25):** T5–T8 done, 65 tests green, `./gradlew check` passes. Backlog created in `docs/backlog/`. Next: confirm BUG-001, decide ADR 0001, then push.
- **L16 (2026-12-25, user):** "A" → ADR 0001 decision: option A (TTL counter + separate `login_history`). Open questions keep proposed defaults; next: user runs the adversarial review on the draft.
- **L17 (2026-12-25, user):** "delete for now the historical data, only the part of renewing expiry on every failure. we have to analyze it :) but for now we have to decide that bounded list :)" → Adversarial review on ADR 0001: findings 1–2 accepted (option A renews expiry per failure = inactivity timeout; stale/legacy rows still count). Draft rewritten: history removed (S16 deferred, T11), option D (bounded timestamp list, one atomic pipeline update, `@Update(pipeline)` supported in spring-data-mongodb 5.0.5) vs E (fixed window). Waiting for user decision.
- **L18 (2026-12-25, user):** "for the history, add the use of kafka or rabbit (an async) to store in another db or microservice the result of login_attemps. The main purpose of this is to evaluate in a future version with AI the ilegitimate attempts depending on a user :)" → ADR 0002 draft created (broker K/R, delivery P1/P2 outbox). Flags conflict with the 2026-12-20 "Kafka out of scope" decision.
- **L19 (2026-12-25, user):** "continue with decision d: )" → ADR 0001 accepted (renamed `0001-login-failure-window.md`, index `docs/decisions/README.md`). T10 implemented: `failures` bounded list + one `@Update(pipeline)` update, `security.login.failure-window: 15m`, TTL index on `login_attempts.expiresAt`, legacy `failedAttempts` dropped. RED: test compile errors; GREEN: `./gradlew test` 65/0. Throwaway MongoDB 7.0.31 container: 6/6 scenario checks pass (scratch test not committed, no Testcontainers). Next: commit T10.
