# property-management (backlog feature 21)

Objective: property admins create, list, read, edit, deactivate and soft-delete their own properties. Branch `feature/property-management` from `develop` (Gitflow). Delivery: one PR into `develop`. Runner: `./gradlew check` (JUnit 5, Mockito).

## Specs

- **S1** (AC1): Given I am a property admin, when I create a property with name, address, description and optional photo, then it is saved with me as its admin and returned with its id. The photo is out of scope until file storage (feature 17).
- **S2** (AC2): Given my properties, when I list them with an optional search text and active filter, then I get only mine, matching the name case-insensitively. Deleted ones are left out unless `includeDeleted=true`.
- **S3** (AC3): Given a property of mine, when I edit it or deactivate it, then the change is saved; deactivated properties open no new billing periods.
- **S4** (AC4): Given a property of mine, when I delete it, then it is soft-deleted (feature 14) and its history stays readable.
- **S5** (AC5): Given a missing name or address, when I create or edit, then it is rejected with 400.
- **S6** (AC6): Given a property I do not administer, when I read, edit or delete it, then it is rejected (404).
- **S7** (DoD): `docs/flows/property-management.md`; `docs/flows/property-search.md` updated; OpenAPI operations implemented.

Assumptions:
- A deleted property can still be read with `GET /properties/{id}`, which shows `deleted: true`.
- Editing, deactivating or deleting a deleted property answers 404. So do its bill templates.
- The deletion stores `deletedAt` and `deletedBy`.
- `currency` (feature 13) and the PLATFORM_ADMIN read of every property (feature 5) are out of scope.

## Tasks

| ID | Specs | Route | Status | Commit |
|----|-------|-------|--------|--------|
| T1 | S3, S4, S5 | inline | ✅ | 8f56222 |
| T2 | S1-S6 | inline | ✅ | 82abe72 |
| T3 | S1-S7 | inline | ✅ | 7100d4b |

- T1: domain rules for `Property` (update, deactivate, delete, InvalidPropertyException) and persistence (`deletedAt`, `deletedBy`, the search with `includeDeleted`), plus the monthly run skipping inactive or deleted properties.
- T2: use cases for create, list, get, update, deactivate and delete.
- T3: routes and handler, ErrorResponseMapper, API tests, OpenAPI, flow docs.

Risk: item 2 (ownership guard) and item 1 (persisted format, new optional fields). An independent verifier runs at the end.

## Log

- **L1 (2026-12-26):** "start with all features, follow fitflwo, you have access and permission for everything". Created `develop` from `main` (Gitflow integration branch). Feature 21 comes first: it unblocks the frontend's properties screen.
- **L2 (2026-12-26):** T1-T3 done, `./gradlew check` green. Found and fixed: `CreatePropertyUseCaseImpl` and `SearchPropertyUseCaseImpl` had no `@Service`, so they were never beans. `CreatePropertyCommand` lost its unused `adminId` and `photoId`. Next: independent verifier (Risk items 1 and 2).
- **L3 (2026-12-26):** Independent verifier: S1-S7 and AC1-AC6 PASS, no blockers, 236 tests. Its probes became regression tests: `DeletedPropertyRegressionTest` and `PropertySecurityRegressionTest` (a tenant gets 403 on every property route). Not verified live: `deletedAt: null` matching a missing field in a real MongoDB (no Mongo here). The `active=true` default predates this feature.
