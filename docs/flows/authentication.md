# Authentication flows

Login is handled by this API. It issues a short-lived **access token** (JWT) and a long-lived **refresh token** (opaque random string). Tokens and brute-force protection are technical concerns: they live behind application ports (`AuthTokenPort`, `LoginAttemptPort`, `PasswordHasherPort`), not in the domain.

## Tokens

| | Access token | Refresh token |
|---|---|---|
| Format | JWT signed with HMAC-SHA256 (`JWT_SECRET`, ≥ 32 bytes) | 32 random bytes, Base64url |
| Claims / content | `sub` = user id, `role`, `iss` = `house-bills-be`, `iat`, `exp` | none (opaque) |
| Validity | `security.jwt.access-token-validity` (15m) | `security.jwt.refresh-token-validity` (7d) |
| Stored server side | no (stateless) | yes, **only its SHA-256 digest**, in `refresh_tokens` |
| Revocable | no — expires on its own | yes — logout, rotation, user blocked |

**Why a digest?** If the database leaks, stored digests cannot be used to log in, because a digest cannot be turned back into the token. SHA-256 (not BCrypt) is enough because the token is 256 random bits, impossible to guess, and the digest must be deterministic so it can be looked up directly (`findByTokenDigest`, unique index).

## Login — `POST /api/v1/auth/login`

```json
{ "username": "aperez-qx7k", "password": "secret-password" }
```

Since backlog feature 24, accounts may share an email, so login uses the **username**. It is generated when the account is created (see [user-management.md](user-management.md)) and matched in lowercase; ` APerez-QX7K ` finds `aperez-qx7k`. The 401 text is unchanged.

```text
```

```mermaid
sequenceDiagram
    participant C as Client
    participant H as AuthHandler
    participant UC as LoginUseCase
    participant U as UserPort (users)
    participant LA as LoginAttemptPort (login_attempts)
    participant PH as PasswordHasherPort (BCrypt)
    participant T as AuthTokenPort

    C->>H: POST /api/v1/auth/login
    H->>H: validate body (username, password ≤ 72 bytes)
    H->>UC: LoginCommand
    UC->>U: findByUserName (trimmed, lower case)
    alt unknown or blank username
        UC->>PH: compareWithDecoy(password) [boundedElastic]
        UC-->>C: 401 Invalid email or password
    end
    UC->>PH: matches(password, hash) [boundedElastic]
    UC->>LA: ensureNotLocked(userId)
    alt locked
        UC-->>C: 401 Invalid email or password
    end
    alt wrong password
        UC->>LA: registerFailure (one atomic update: window, lock at limit)
        UC-->>C: 401 Invalid email or password
    else correct password
        UC->>UC: user.ensureIsActive()
        alt BLOCKED or DISABLED
            UC-->>C: 403 Account is not active
        end
        UC->>LA: reset(userId)
        UC->>T: issue(user)
        T->>T: sign JWT + generate refresh token
        T->>T: insert refresh_tokens {digest, userId, expiresAt}
        H-->>C: 200 tokens, Cache-Control: no-store
    end
```

Response:

```json
{
  "accessToken": "eyJ...",
  "tokenType": "Bearer",
  "accessTokenExpiresAt": "2026-12-20T10:15:00Z",
  "refreshToken": "pQ3x...",
  "refreshTokenExpiresAt": "2026-12-27T10:00:00Z"
}
```

**No account enumeration:** every attempt costs exactly one BCrypt comparison (against a decoy hash when the username is unknown or blank), and unknown username, wrong password and locked account all answer the same `401` body. A locked account is still rejected even with the correct password. The account status is checked only **after** a correct password, so a wrong guess never reveals that an account is blocked.

## Lockout

Configured in `security.login` (not a business rule):

| Property | Default | Meaning |
|---|---|---|
| `max-failed-attempts` | 5 | failures within the window that lock the account |
| `lock-duration` | 15m | how long the lock lasts |
| `failure-window` | 15m | how far back failures count ([ADR 0001](../decisions/0001-login-failure-window.md)) |

**Rule:** the account is locked when `max-failed-attempts` failures happened within `failure-window`. Failures spread out over a longer time never lock it (e.g. failures at minutes 0, 14, 28, 42 and 56 do not).

`LoginAttemptSecurityAdapter` keeps one document per user in `login_attempts` (`_id` = user id): `{failures: [server times], lockedUntil, expiresAt}`. Each failure runs **one** atomic pipeline update (`ReactiveLoginAttemptRepository.recordFailure`):

1. Keep the failures newer than `now - failure-window`, add `now`, keep the last `max-failed-attempts`. Old failures stop counting here, whether or not MongoDB has deleted the document yet.
2. If `max-failed-attempts` failures remain, set `lockedUntil = now + lock-duration` and empty the list, so counting starts over after the lock.
3. Set `expiresAt` to the later of `now + failure-window` and `lockedUntil`. A TTL index on `expiresAt` deletes idle documents; this is cleanup only, never part of the lock decision. Drop the `failedAttempts` counter left by earlier versions (an active `lockedUntil` from them is kept).

If no document exists (first failure) the adapter inserts `{failures: [now]}` (already locked when the limit is 1); if a concurrent first failure inserted it first, the duplicate `_id` is caught and the update retried. A successful login deletes the document.

### Concurrent failures of the same user

| Case | What happens | Result |
|---|---|---|
| Document exists | each request runs the pipeline update; MongoDB applies updates to one document one at a time | nothing lost; exactly one update reaches the limit and sets the lock |
| First failure, no document | both updates match nothing; both insert; the unique `_id` accepts one, the other gets `DuplicateKeyException` and runs the update instead | 2 failures recorded, correct |

Not covered: the lock is checked before the failure is recorded, so a burst of simultaneous requests sent just before the limit can all be checked before the lock is written.

## Refresh — `POST /api/v1/auth/refresh`

```json
{ "refreshToken": "pQ3x..." }
```

```mermaid
sequenceDiagram
    participant C as Client
    participant UC as RefreshSessionUseCase
    participant T as AuthTokenPort (refresh_tokens)
    participant U as UserPort

    C->>UC: refresh token
    UC->>T: resolve(token)
    T->>T: findActiveByTokenDigest(sha256(token), now) — read only
    alt unknown, already used, revoked or expired
        T-->>C: 401
    end
    UC->>U: findById(userId)
    alt user deleted
        UC-->>C: 401
    end
    UC->>UC: user.ensureIsActive()
    alt BLOCKED or DISABLED
        UC-->>C: 403 (refresh token left untouched)
    end
    UC->>T: consume(token)
    T->>T: revokeIfActive(digest, now) — atomic, returns 1 or 0
    alt used by a concurrent request
        T-->>C: 401
    end
    UC->>T: issue(user) — new access + new refresh token
    UC->>U: findById(userId) — second status check
    alt blocked meanwhile
        UC->>T: revoke(new refresh token)
        UC-->>C: 403
    end
    UC-->>C: 200 tokens
```

**Rotation:** every refresh revokes the old refresh token and returns a new one. The conditional update `{tokenDigest, revoked: false, expiresAt > now} → revoked: true` lets exactly one of two concurrent requests win, so a refresh token works only once.

**Blocking during a refresh:** blocking saves the status and then revokes every refresh token of the user. The second status check runs after the new refresh token is stored, so either it sees the block (and revokes the new token itself) or the block's revocation runs later and covers the new token. A blocked user never keeps a usable refresh token.

## Logout — `POST /api/v1/auth/logout`

Body `{ "refreshToken": "..." }` → revokes that refresh token by digest → `204`. Idempotent: an unknown token also returns `204`. The access token is not revoked; it expires within 15 minutes.

## Authenticating a request

```mermaid
sequenceDiagram
    participant C as Client
    participant S as SecurityWebFilterChain
    participant D as ReactiveJwtDecoder
    participant H as Handler
    participant CU as CurrentUserPort

    C->>S: Authorization: Bearer <access token>
    S->>D: decode
    D->>D: verify HS256 signature with JWT_SECRET, iss, exp
    alt missing / invalid / expired
        S-->>C: 401
    end
    S->>S: role claim -> ROLE_ADMIN / ROLE_TENANT, apply path rules
    alt role not allowed
        S-->>C: 403
    end
    S->>H: request (no server session)
    H->>CU: getFromContext() — loads user by token subject
```

Path rules (`SecurityConfig`):

| Path | Access |
|---|---|
| `POST /api/v1/auth/login`, `/refresh`, `/logout` | public |
| `/api/v1/users/**` | `ADMIN` |
| everything else | any valid access token |

## Configuration

| Variable | Required | Purpose |
|---|---|---|
| `JWT_SECRET` | yes (≥ 32 bytes) | signs and verifies access tokens; the app does not start without it |
| `security.jwt.*`, `security.login.*` | no | validity and lockout limits (see `application.yaml`) |

## MongoDB collections

| Collection | Content | Indexes |
|---|---|---|
| `refresh_tokens` | `userId`, `tokenDigest`, `expiresAt`, `revoked` | unique `tokenDigest`; `userId`; TTL on `expiresAt` (expired tokens are deleted automatically) |
| `login_attempts` | `_id` = user id, `failures`, `lockedUntil`, `expiresAt` | `_id`; TTL on `expiresAt` (idle documents are deleted automatically) |

## Known limitations

- A blocked user's access token stays valid until it expires (≤ 15 min).
- If issuing new tokens fails after the old refresh token was used up, the user must log in again.
- The lockout rule has no MongoDB integration test in the suite (no Testcontainers yet); the pipeline update was checked by hand against MongoDB 7.
