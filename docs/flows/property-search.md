# Property search flow

Status: working. Endpoint `GET /api/v1/properties?search=&active=&includeDeleted=` (see [property-management.md](property-management.md)).

```mermaid
sequenceDiagram
    participant UC as SearchPropertyUseCase
    participant CU as CurrentUserPort
    participant P as PropertyPort
    participant R as ReactivePropertyRepository

    UC->>CU: current user
    UC->>P: search(searchText, currentUserId, isActive, includeDeleted)
    P->>R: search or searchIncludingDeleted(Pattern.quote(searchText), adminId, active)
    R-->>UC: Flux of properties
```

- `SearchPropertyQuery` fills defaults: `searchText` → `""` (matches every name), `isActive` → `true`. `includeDeleted` is `false` unless asked: soft-deleted properties (`deletedAt` set) are left out.
- Only properties whose `adminId` is the current user are returned.
- Name matching is case-insensitive "contains" (`$regex` with option `i`). The adapter escapes the text with `Pattern.quote` (`\Q…\E`), so user input is matched literally and cannot inject regular-expression syntax. Index: `(adminId, active)` on `properties`.

Repository query (`properties` collection):

```json
{ "adminId": ?1, "active": ?2, "deletedAt": null, "name": { "$regex": ?0, "$options": "i" } }
```

`searchIncludingDeleted` is the same query without `deletedAt`. `deletedAt: null` also matches documents written before the field existed.
