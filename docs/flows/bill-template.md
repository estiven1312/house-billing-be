# Bill template flow

Status: working (endpoints + MongoDB). Backlog feature 7 (`docs/backlog/features/007-bill-template-api.md`).

A property admin creates, lists, reads, edits and deletes the bill templates of the properties they administer. A template has a type (what is measured and its unit) and items that say how each part of the invoice is split among tenants. Every billing period copies the template's items when it opens.

## Endpoints

All require role `ADMIN` and a property the user administers.

| Method | Path | Result |
|--------|------|--------|
| POST | `/api/v1/properties/{propertyId}/bills` | 201, `Location` points to the template |
| GET | `/api/v1/properties/{propertyId}/bills` | 200, the property's templates; deleted ones only with `?includeDeleted=true` |
| GET | `/api/v1/properties/{propertyId}/bills/{billId}` | 200, one template, also when deleted (`deleted: true`) |
| PUT | `/api/v1/properties/{propertyId}/bills/{billId}` | 200, the edited template and `updatedPeriods` |
| DELETE | `/api/v1/properties/{propertyId}/bills/{billId}` | 204, the template is soft-deleted (feature 14) |

Request body:

```json
{
  "name": "Light", "description": "Monthly light",
  "type": {"label": "Electricity", "description": "Power", "unit": "kWh"},
  "items": [
    {"label": "Energy", "chargeType": "PER_CONSUME", "feeMode": "FIXED", "feeAmount": "0.85"},
    {"id": "item-9", "label": "Common lighting", "chargeType": "PER_TENANT", "feeMode": "VARIABLE"}
  ],
  "applyToOpenPeriods": true
}
```

`applyToOpenPeriods` is read only by the edit.

## Edit a template

```mermaid
sequenceDiagram
    participant C as Client
    participant H as BillTemplateHandler
    participant UC as UpdateBillUseCase
    participant AP as AdministeredPropertyFinder
    participant B as BillPort
    participant BM as BillMonthlyPort
    participant TB as TenantBillMonthlyPort

    C->>H: PUT .../bills/{billId}
    H->>H: structure and fee amount format, else 400
    H->>UC: UpdateBillCommand
    UC->>AP: find(propertyId, current user)
    Note over AP: missing or another admin's property: 404
    UC->>B: findById(billId), must belong to the property, else 404
    UC->>UC: bill.update(...), a rule violation: 400, nothing saved
    UC->>B: save(bill)
    opt applyToOpenPeriods
        UC->>BM: findByBillId(billId)
        loop each period that is not COMPLETED
            UC->>UC: period.replaceItems(template items)
            UC->>BM: save(period)
            UC->>TB: findByBillMonthlyId, then replaceFeeItems and save each
        end
    end
    UC-->>H: template + updated periods
    H-->>C: 200
```

## Delete a template

```mermaid
sequenceDiagram
    participant C as Client
    participant H as BillTemplateHandler
    participant UC as DeleteBillUseCase
    participant AP as AdministeredPropertyFinder
    participant B as BillPort

    C->>H: DELETE .../bills/{billId}
    H->>UC: execute(propertyId, billId)
    UC->>AP: find(propertyId, current user), else 404
    UC->>B: findById(billId), must belong to the property, else 404
    UC->>UC: bill.delete(by, at), already deleted: 404
    UC->>B: save(bill)
    H-->>C: 204
```

## Rules

- **Delete:** the template is kept with who deleted it and when. It leaves the default list, stays readable by id, and cannot be edited or deleted again (404). Its billing periods do not change: open ones stay open until they are split, and no new period is opened.
- **Queries that include deleted templates:** read by id, the list with `includeDeleted=true`, and the open periods reported when a tenant is registered. The default list, edits, deletes and the monthly run leave them out.
- **Fee amount:** a FIXED item needs an amount greater than 0. A VARIABLE item accepts 0 or no amount (stored as 0), meaning pending: the amount comes from each month's invoice (features 8 and 9).
- **Pending items block the split:** `CalculatorTeenantBillService` rejects a period whose VARIABLE items are still at 0 with `PendingVariableItemsException`, naming them, before anything is calculated. The split endpoint is feature 23.
- **Required:** name, description, type label, type description, type unit, and at least one item with a label, a charge type and a fee mode.
- **Edits:** periods opened afterwards always use the new content. A COMPLETED period never changes. With `applyToOpenPeriods`, the bill's periods that are not COMPLETED take the new items; a VARIABLE amount already completed in such a period is kept while the item stays VARIABLE; each tenant's fee items are rebuilt (not charged until the split).
- **Item ids:** send an existing item with its `id` to keep it. An item without an id, or with an id that is not in this template, gets a new id. The same id twice answers 400 `Each item of a bill must have a different id`.
- **Ownership:** a missing property and another admin's property both answer 404 `Property not found`; a template of another property answers 404 `Bill not found`.
- **Charge types:** `GENERAL`, `PER_CONSUME`, `PROPORTIONAL`, `PER_TENANT`. Stored items written with the old spelling `PER_TEENANT` read back as `PER_TENANT`.

## Errors

| Status | When | `detail` |
|--------|------|----------|
| 400 | a rule is broken | e.g. `A FIXED fee amount must be greater than 0`, `A bill needs at least one item`, `The bill type unit is required` |
| 400 | fee amount not a non-negative number | `errors['items[0].feeAmount']` |
| 401 | no or invalid token | `Authentication required` |
| 403 | role is not `ADMIN` | `Access denied` |
| 404 | property missing or not administered | `Property not found` |
| 400 | `includeDeleted` is not `true` or `false` | `Invalid request` |
| 404 | template missing, of another property, or already deleted (edit and delete) | `Bill not found` |

## Known limitations

- Applying an edit saves the template, then each open period and its tenant bills one after another, without a transaction. If a save fails midway, some open periods keep the old items; repeating the edit with `applyToOpenPeriods` completes it.
- An edit and a delete sent at the same moment are last-write-wins, so the edit can bring the template back; delete it again.
