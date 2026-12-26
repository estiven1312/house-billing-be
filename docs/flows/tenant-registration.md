# Tenant registration flow

Status: working (endpoints + MongoDB). Backlog feature 22 (`docs/backlog/features/022-tenant-registration.md`).

A property admin registers, lists, reads and edits the tenants of a property they administer. Every registration creates a new `TENANT` account (one account per property, never linked or merged) with a generated username and a generated password, shown once in the response. Deactivation and removal of tenants are feature 10.

## Endpoints

All require role `ADMIN`, and the property must be administered by the current user.

| Method | Path | Result |
|--------|------|--------|
| POST | `/api/v1/properties/{propertyId}/tenants` | 201, `Location` points to the tenant |
| GET | `/api/v1/properties/{propertyId}/tenants` | 200, every tenant, inactive ones included |
| GET | `/api/v1/properties/{propertyId}/tenants/{tenantId}` | 200 |
| PUT | `/api/v1/properties/{propertyId}/tenants/{tenantId}` | 200, the edited tenant |

Registration body. There is no role, user id, username or password: any of them sent is ignored.

```json
{"name": "Ana", "lastName": "Perez", "email": "ana@mail.com", "phoneNumber": "+51987654321",
 "documentType": "NATIONAL_ID", "documentNumber": "12345678", "moveInDate": "2026-12-01", "moveOutDate": null}
```

Registration response (the only one with `initialPassword`):

```json
{"id": "…", "propertyId": "…", "userId": "…", "userName": "aperez-ab12", "initialPassword": "Kp7mWx3QzR9tNb4H2cXs",
 "name": "Ana", "lastName": "Perez", "email": "ana@mail.com", "phoneNumber": "+51987654321",
 "documentType": "NATIONAL_ID", "documentNumber": "12345678", "moveInDate": "2026-12-01", "moveOutDate": null,
 "active": true,
 "openPeriodsWithoutTenant": [{"billingPeriodId": "…", "billName": "Electricity", "billingPeriod": "2026-12"}]}
```

List and read answer the same fields, including `userName`, `name`, `lastName`, `email` and `phoneNumber` joined from the tenant's account, without `initialPassword` and `openPeriodsWithoutTenant`. PUT body: `documentType`, `documentNumber`, `moveInDate` and optional `moveOutDate`.

## Register a tenant

```mermaid
sequenceDiagram
    participant C as Client
    participant H as TenantHandler
    participant UC as RegisterTenantUseCase
    participant AP as AdministeredPropertyFinder
    participant TP as TenantPort
    participant OP as OpenPeriodsFinder
    participant CU as CreateUserUseCase
    participant U as UserPort

    C->>H: POST /api/v1/properties/{id}/tenants
    H->>H: validate body (400)
    H->>UC: RegisterTenantCommand
    UC->>AP: find(property, current user)
    Note over AP: missing, another admin's or deleted: 404
    UC->>UC: validate name, email, phone, document, dates (400)
    UC->>TP: findActiveByPropertyIdAndDocument
    Note over TP: an active tenant has it: 409, no account created
    UC->>OP: open periods of the property's bills
    UC->>CU: CreateUserCommand(role TENANT, propertyId, generated password)
    CU->>U: save (username letters from the property id)
    UC->>TP: save(tenant)
    alt the tenant cannot be saved
        UC->>U: deleteById(new account)
        Note over UC: the original error is propagated
    end
    H-->>C: 201 with userName, initialPassword (once), openPeriodsWithoutTenant
```

## Rules

- **Validate first:** ownership (404), fields (400) and the duplicate document (409) are checked before the account is created, so a rejected registration leaves nothing behind. The open periods are read before it too.
- **One account per registration:** emails may be shared (feature 24). The same person in two properties has two accounts, usernames and logins.
- **Username:** `CreateUserUseCase` is reused with `CreateUserCommand.propertyId`: the 4 letters come from the property id (`aperez-ab12`), a taken name gets a number (`aperez-ab12-2`). `POST /api/v1/users` and the bootstrap admin still use random letters or the configured name.
- **Password:** `PasswordGeneratorPort` (`SecureRandomPasswordAdapter`) generates 20 characters from a readable alphabet (no `0 O 1 l I`), well under the 72 bytes BCrypt uses. `CreateUserUseCaseImpl` hashes it; the plain text exists only in the response. It is never logged, stored, or part of any `toString` (`RegisteredTenant`, `RegisterTenantResponse`, `CreateUserCommand`). The response cannot be retrieved again.
- **Compensation (no MongoDB transactions):** if the tenant cannot be saved after the account was created, the account is deleted (`UserPort.deleteById`) and the original error is returned. If that deletion fails too, it is logged and the original error still wins; the orphan account needs a manual clean-up.
- **Document:** the same type and number may be an active tenant of a property only once (trimmed). Another property, or an inactive tenant, does not conflict.
- **Unique index (race):** the Flamingock change `unique-active-tenant-document` (`_0005__UniqueActiveTenantDocument`) creates a unique index on `(propertyId, identifierDocumentType, identifierDocumentNumber)` that only covers tenants with `active: true`. Two concurrent registrations of one document can both pass the query, but only one tenant is saved: the other save fails with `DuplicateKeyException`, which `TenantPersistenceAdapter.save` maps to `TenantAlreadyRegisteredException`. The registration then answers 409 and the compensation deletes the account it created. A PUT that creates a duplicate answers 409 the same way. If active duplicates already exist, the change fails with a message naming one of them and changes nothing; fix them by hand and run it again.
- **Cancellation:** if the client disconnects (the subscription is cancelled) after the account was created and before the tenant is saved, the account is deleted too. The cleanup is logged without the password.
- **Dates:** the move-in date is required; a move-out date before it is rejected.
- **Open periods:** `openPeriodsWithoutTenant` lists every period of the property's bills that is not `COMPLETED`. Nobody is added automatically (feature 15 decides).

## Edit

`PUT` finds the property (not deleted) and the tenant of that property, validates the new document and dates, rejects a document that another active tenant of the property has (409), then saves. A tenant of another property answers 404 `Tenant not found`. Listing and reading also work on a soft-deleted property of mine.

## Errors

| Status | When | `detail` |
|--------|------|----------|
| 400 | body field missing or blank | per-field `errors` |
| 400 | an unknown `documentType` or a malformed date | `Failed to read HTTP message` |
| 400 | invalid email or phone | `Invalid request` |
| 400 | rule violation | `The tenant name is required`, `The tenant last name is required`, `The tenant document type is required`, `The tenant document number is required`, `The move-in date is required`, `The move-out date cannot be before the move-in date` |
| 401 | no or invalid token | `Authentication required` |
| 403 | role is not `ADMIN` | `Access denied` |
| 404 | property missing, not administered (or deleted, for changes) | `Property not found` |
| 404 | tenant missing or of another property | `Tenant not found` |
| 409 | the document is an active tenant of the property | `This document is already an active tenant of the property` |

## Data

| Collection | Fields |
|------------|--------|
| `tenants` | `propertyId`, `userId`, `active`, `moveInDate`, `moveOutDate`, `identifierDocumentType`, `identifierDocumentNumber` |
| `users` | the new TENANT account (see [user-management.md](user-management.md)) |

The duplicate document check is a query backed by the partial unique index described above, so concurrent duplicates cannot both be saved.

## Out of scope

Sending the password by email or WhatsApp (feature 6), deactivation, reactivation and removal (feature 10), adding the tenant to an open period (feature 15), tenant self sign-up.
