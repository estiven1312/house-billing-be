# Property search flow

Status: use case and repository query exist; the persistence adapter (`PropertyPersistenceAdapter.search`) is still a stub and there is no HTTP endpoint yet.

```mermaid
sequenceDiagram
    participant UC as SearchPropertyUseCase
    participant CU as CurrentUserPort
    participant P as PropertyPort
    participant R as ReactivePropertyRepository

    UC->>CU: current user
    UC->>P: search(searchText, currentUserId, isActive)
    P->>R: search(Pattern.quote(searchText), adminId, active)
    R-->>UC: Flux of properties
```

- `SearchPropertyQuery` fills defaults: `searchText` → `""` (matches every name), `isActive` → `true`.
- Only properties whose `adminId` is the current user are returned.
- Name matching is case-insensitive "contains" (`$regex` with option `i`). The adapter must escape the text with `Pattern.quote` so user input is matched literally and cannot inject regular-expression syntax.

Repository query (`properties` collection):

```json
{ "adminId": ?1, "active": ?2, "name": { "$regex": ?0, "$options": "i" } }
```
