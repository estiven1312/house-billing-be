# Flows

How the main request flows of `house_bills_be` work, end to end. Keep these documents in sync with the code: when a flow changes, update its document in the same commit.

| Flow | Document | Status |
|------|----------|--------|
| Login, session refresh, logout, request authentication, lockout | [authentication.md](authentication.md) | working (endpoints + MongoDB) |
| Create user, block / unblock user, bootstrap admin | [user-management.md](user-management.md) | working (endpoints + MongoDB) |
| Property search | [property-search.md](property-search.md) | working (`GET /api/v1/properties`) |
| Monthly billing period creation | [billing-period.md](billing-period.md) | working (scheduler + MongoDB) |
| Tenant marks a month paid (optional proof), payment proof download | [tenant-payment.md](tenant-payment.md) | working (endpoints + MongoDB GridFS) |
| Tenant sends the meter reading of an open period; the next period follows it (BUG-002) | [tenant-reading.md](tenant-reading.md) | working (endpoint + MongoDB) |
| Tenant downloads their own monthly bills as CSV | [tenant-history.md](tenant-history.md) | working (endpoint + MongoDB) |
| Uploaded files: metadata in MongoDB, bytes in GridFS or an S3-compatible bucket (Cloudflare R2) | [file-storage.md](file-storage.md) | working |
| Admin creates, lists, reads, edits and soft-deletes bill templates; edits optionally applied to open periods | [bill-template.md](bill-template.md) | working (endpoints + MongoDB) |
| Admin registers, lists, reads and edits the tenants of a property; each registration creates a TENANT account with a one-time password | [tenant-registration.md](tenant-registration.md) | working (endpoints + MongoDB) |
| Admin creates, lists, reads, edits, deactivates and soft-deletes properties | [property-management.md](property-management.md) | working (endpoints + MongoDB) |
| Bill upload and data extraction | — | planned: `odd/tasks/bill-extraction.md`, ADR 0003 (draft) |

The HTTP contract for the frontend, implemented and planned endpoints, is `docs/api/openapi.yaml` (OpenAPI 3.1; each operation has `x-status` and `x-backlog`). Update it with every endpoint change.

Every output port has a reactive MongoDB adapter (`infrastructure/output/persistence`); indexes are Flamingock changes in `persistence/migration` (ADR 0004).

## Layers in every flow

```
HTTP request
  -> infrastructure.input.web   (router -> handler: read + validate body, map to command)
  -> application.use_case       (orchestrates; business rules live in domain)
  -> domain / application ports (UserPort, AuthTokenPort, LoginAttemptPort, PasswordHasherPort, ...)
  -> infrastructure.output      (MongoDB repositories, GridFS files, JWT, BCrypt)
```

Errors raised anywhere in a handler are turned into RFC 9457 `application/problem+json` responses by `ErrorResponseMapper`:

| Error | Status |
|-------|--------|
| `InvalidPaymentProofException`, `InvalidHistoryRangeException`, `InvalidTenantException`, `DataBufferLimitException` (multipart too large) | 400 |
| `RequestValidationException` (body constraints), `IllegalArgumentException` (generic detail `Invalid request`; the message is only logged at debug), malformed JSON | 400 |
| `InvalidCredentialsException`, `InvalidRefreshTokenException`, `AuthenticationException`, `AccountLockedException` (same body as invalid credentials) | 401 |
| `AccountBlockedException`, `ForbiddenOperationException`, `AccessDeniedException` | 403 |
| `UserNotFoundException`, `TenantNotFoundException`, `TenantBillNotFoundException`, `PaymentProofNotFoundException` | 404 |
| `UserAlreadyExistsException`, `TenantAlreadyRegisteredException` | 409 |
| `UnsupportedOperationException` | 501 |
| anything else | 500 (logged) |

Requests rejected by Spring Security before reaching a handler use the same problem bodies through `SecurityProblemHandler`: missing or invalid token → 401 `Authentication required` (with `WWW-Authenticate: Bearer`), wrong role → 403 `Access denied`.
