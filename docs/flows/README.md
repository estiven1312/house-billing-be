# Flows

How the main request flows of `house_bills_be` work, end to end. Keep these documents in sync with the code: when a flow changes, update its document in the same commit.

| Flow | Document |
|------|----------|
| Login, session refresh, logout, request authentication, lockout | [authentication.md](authentication.md) |
| Create user, block / unblock user, bootstrap admin | [user-management.md](user-management.md) |
| Property search | [property-search.md](property-search.md) |
| Monthly billing period creation | [billing-period.md](billing-period.md) |

## Layers in every flow

```
HTTP request
  -> infrastructure.input.web   (router -> handler: read + validate body, map to command)
  -> application.use_case       (orchestrates; business rules live in domain)
  -> domain / application ports (UserPort, AuthTokenPort, LoginAttemptPort, PasswordHasherPort, ...)
  -> infrastructure.output      (MongoDB repositories, JWT, BCrypt)
```

Errors raised anywhere in a handler are turned into RFC 9457 `application/problem+json` responses by `ErrorResponseMapper`:

| Error | Status |
|-------|--------|
| `RequestValidationException` (body constraints), `IllegalArgumentException` (generic detail `Invalid request`; the message is only logged at debug), malformed JSON | 400 |
| `InvalidCredentialsException`, `InvalidRefreshTokenException`, `AuthenticationException`, `AccountLockedException` (same body as invalid credentials) | 401 |
| `AccountBlockedException`, `ForbiddenOperationException`, `AccessDeniedException` | 403 |
| `UserNotFoundException` | 404 |
| `UserAlreadyExistsException` | 409 |
| `UnsupportedOperationException` (e.g. stub adapters) | 501 |
| anything else | 500 (logged) |

Requests rejected by Spring Security before reaching a handler use the same problem bodies through `SecurityProblemHandler`: missing or invalid token → 401 `Authentication required` (with `WWW-Authenticate: Bearer`), wrong role → 403 `Access denied`.
