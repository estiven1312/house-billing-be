# Tenant reading flow

Status: working (endpoint + MongoDB). Backlog feature 1 (`docs/backlog/features/001-tenant-current-reading.md`) with the fix of BUG-002 (`docs/backlog/bugs/BUG-002.md`).

A tenant sends or corrects the meter reading of their own bill while its billing period is open, even after the calendar month ended. The next month's period of the same bill takes that reading as its previous reading.

## Send a reading

`PUT /api/v1/me/bills/{tenantBillMonthlyId}/reading` (role `TENANT`), body `{"reading": "4186"}`. The reading is a string so its exact decimals survive JSON.

```mermaid
sequenceDiagram
    participant C as Client
    participant H as ReadingHandler
    participant UC as RegisterReadingUseCase
    participant O as OwnedTenantBillFinder
    participant BM as BillMonthlyPort
    participant TB as TenantBillMonthlyPort

    C->>H: PUT .../reading {"reading": "4186"}
    H->>H: validate: non-negative number, else 400
    H->>UC: RegisterReadingCommand(id, reading)
    UC->>O: find(id, current user)
    Note over O: missing bill or another tenant's bill: 404
    UC->>BM: findById(bill.billMonthlyId)
    Note over UC: period COMPLETED: 409, nothing saved
    UC->>UC: bill.registerCurrentMonthMeasure(reading), below previous: 400
    UC->>TB: save(bill)
    UC->>BM: findByBillIdAndBillingPeriod(bill, period + 1 month)
    opt next period exists and is not COMPLETED
        UC->>TB: findByBillMonthlyId(next) and keep this tenant's row
        opt its previousReadingSource is PREVIOUS_PERIOD and the value differs
            UC->>TB: save(next row with previous reading = this reading)
        end
    end
    UC-->>H: saved bill
    H-->>C: 200 reading response
```

Response:

```json
{
  "tenantBillMonthlyId": "tbm-1",
  "previousReading": "4000",
  "previousReadingSource": "PREVIOUS_PERIOD",
  "currentReading": "4186",
  "consumption": "186",
  "status": "SENT"
}
```

`status` is `MISSING` (no reading yet), `SENT`, or `INCONSISTENT`: the previous reading followed later is above the current reading already sent. An inconsistent reading must be corrected before the split (feature 23).

## Rules

- **Own bills only:** the tenant comes from the logged-in user (`Tenant.userId`); another tenant's bill answers 404, the same as a missing one. `OwnedTenantBillFinder` is shared with the payment flow.
- **Open periods only:** a period is closed only when it is `COMPLETED` (after the split). Tenants and admins cannot change a closed period: 409.
- **Value:** the reading must be a non-negative number and not lower than the previous reading. A new reading replaces the previous one while the period is open.
- **Previous reading source (BUG-002):** `PREVIOUS_PERIOD` follows the previous period's reading when it is sent or corrected; `OPENING` (first period of a tenant) and `MANUAL` (admin correction, feature 18) never change by themselves. A `COMPLETED` next period is never changed.
- Stored tenant bills without `previousReadingSource` read back as `PREVIOUS_PERIOD`.

## Errors

| Status | When | `detail` |
|--------|------|----------|
| 400 | reading missing or not a non-negative number | `errors.reading` |
| 400 | reading below the previous reading | `The reading cannot be lower than the previous reading (4000)` |
| 401 | no or invalid token | `Authentication required` |
| 403 | role is not `TENANT` | `Access denied` |
| 404 | bill missing or not the tenant's | `Tenant bill not found` |
| 409 | the bill's period is `COMPLETED` | `The billing period is closed` |

## Known limitations

- The reading and the next period's previous reading are saved one after the other, without a transaction. If the second save fails, the next period keeps its old previous reading until the reading is sent again.
- Reading verification by the admin, the meter photo and the admin's reading entry are feature 16; correcting the previous reading by hand is feature 18.
