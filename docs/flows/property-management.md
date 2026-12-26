# Property management flow

Status: working (endpoints + MongoDB). Backlog feature 21 (`docs/backlog/features/021-property-management.md`).

A property admin creates, lists, reads, edits, deactivates and soft-deletes the properties they administer. The current user becomes the admin of every property they create.

## Endpoints

All require role `ADMIN`. Every operation on one property requires that the user administers it.

| Method | Path | Result |
|--------|------|--------|
| POST | `/api/v1/properties` | 201, `Location` points to the property |
| GET | `/api/v1/properties?search=&active=true&includeDeleted=false` | 200, my properties (see [property-search.md](property-search.md)) |
| GET | `/api/v1/properties/{propertyId}` | 200, also when soft-deleted (`deleted: true`) |
| PUT | `/api/v1/properties/{propertyId}` | 200, the edited property |
| POST | `/api/v1/properties/{propertyId}/deactivation` | 200, `active: false` |
| DELETE | `/api/v1/properties/{propertyId}` | 204, soft delete |

Request body for POST and PUT:

```json
{"name": "Tower", "address": "Main St 1", "description": "Downtown"}
```

Response:

```json
{"id": "…", "name": "Tower", "address": "Main St 1", "description": "Downtown", "adminId": "…", "active": true, "deleted": false}
```

## Delete a property

```mermaid
sequenceDiagram
    participant C as Client
    participant H as PropertyHandler
    participant UC as DeletePropertyUseCase
    participant AP as AdministeredPropertyFinder
    participant P as PropertyPort

    C->>H: DELETE /api/v1/properties/{id}
    H->>UC: execute(id)
    UC->>AP: find(id, current user)
    Note over AP: missing, another admin's, or already deleted: 404
    UC->>UC: property.delete(user, now)
    UC->>P: save(property with deletedAt, deletedBy)
    H-->>C: 204
```

Create, edit and deactivate follow the same path: find through `AdministeredPropertyFinder.find`, apply the domain method, then save. Reading uses `findReadable`, which also returns a soft-deleted property.

## Rules

- **Required:** a name and an address (`InvalidPropertyException`, 400). An edit validates everything before changing anything.
- **Ownership:** a missing property and another admin's property both answer 404 `Property not found`.
- **Deactivated:** the monthly run opens no new billing period for a bill whose property is inactive, deleted or missing (`StartNewBillingPeriodUseCaseImpl.executeForAllBills`). Periods already open are not touched.
- **Soft delete:** the document keeps every field, plus `deletedAt` and `deletedBy`. A deleted property:
  - leaves the default list;
  - stays readable by id;
  - answers 404 to edit, deactivate, a second delete and its bill templates (`/properties/{id}/bills`).
- Nothing the property owns (bills, periods, tenants) is deleted.

## Errors

| Status | When | `detail` |
|--------|------|----------|
| 400 | name or address missing | `The property name is required` / `The property address is required` |
| 400 | `active` or `includeDeleted` is not `true` or `false` | `Invalid request` |
| 401 | no or invalid token | `Authentication required` |
| 403 | role is not `ADMIN` | `Access denied` |
| 404 | property missing, not administered, or deleted (for changes) | `Property not found` |

## Out of scope

The photo (file storage, feature 17), the currency (feature 13), reactivation, read access for `PLATFORM_ADMIN` (feature 5) and transferring a property to another admin.
