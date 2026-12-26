# Implemented Features

## Feature List

| # | Change name | Priority | Schema Change | Effort | Area | Details |
| - | ------------ | -------- | -------------- | ------ | ---- | -------------------- |
| 1 | `tenant-current-reading` | P1 | Yes | 3 | Backend | [brief](features/001-tenant-current-reading.md) · archived 2026-12-26 |
| 7 | `bill-template-api` | P1 | Yes | 3 | Backend | [brief](features/007-bill-template-api.md) · archived 2026-12-26 |
| 21 | `property-management` | P1 | No | 3 | Backend | [brief](features/021-property-management.md) · archived 2026-12-26 |
| 24 | `username-login` | P1 | Yes | 3 | Backend | [brief](features/024-username-login.md) · archived 2026-12-26 |
| 22 | `tenant-registration` | P1 | Yes | 3 | Backend | [brief](features/022-tenant-registration.md) · archived 2026-12-26 |

## Dependencies (Historical)

### Implementation notes

**Feature 22 → Feature 24** (prerequisite already implemented)

`tenant-registration` creates a new account on every registration, with the username `username-login` generates; it needs emails that are no longer unique.

## Deployment (migration) dependencies (applied)

| Migration | Feature |
| ---------- | --------- |
| Flamingock `unique-usernames` (`_0004__UniqueUsernames`) | 24 `username-login` |
| Flamingock `unique-active-tenant-document` (`_0005__UniqueActiveTenantDocument`) | 22 `tenant-registration` |
