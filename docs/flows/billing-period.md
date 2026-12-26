# Monthly billing period flow

Status: use case and scheduler exist; the persistence adapters for bills, billing periods and tenants are still stubs, so the job fails at runtime until they are implemented.

Every month a new billing period (`BillMonthly`) is opened for each bill, with one `TenantBillMonthly` per active tenant of the bill's property. The rule "which month and when" lives in `StartNewBillingPeriodUseCase`; the entity receives the period as a parameter and never reads the clock.

## Trigger

`MonthlyBillingPeriodScheduler` calls `executeForAllBills()`:

| Property | Default | Meaning |
|---|---|---|
| `billing.monthly-period.cron` | `0 5 0 1 * *` | 1st of every month at 00:05 |
| `billing.zone` | `America/Lima` | business time zone; decides which month is "now" (`Clock` bean) |

## Flow

```mermaid
sequenceDiagram
    participant S as MonthlyBillingPeriodScheduler
    participant UC as StartNewBillingPeriodUseCase
    participant B as BillPort
    participant BM as BillMonthlyPort
    participant TB as TenantBillMonthlyPort
    participant T as TenantPort

    S->>UC: executeForAllBills()
    UC->>UC: period = YearMonth.now(clock) — once for the whole run
    UC->>B: findAll()
    loop each bill (one at a time, concatMap)
        UC->>BM: findByBillIdAndBillingPeriod(bill, period)
        alt period already exists
            UC-->>S: existing period (idempotent)
        else not yet opened
            UC->>BM: find previous period (period - 1 month)
            UC->>TB: previous tenant readings, by tenant
            UC->>BM: save BillMonthly.create(bill, period)
            UC->>T: findByPropertyId(bill.propertyId), active only
            loop each active tenant
                UC->>TB: save TenantBillMonthly (opening reading = previous closing reading, or 0)
            end
        end
    end
    Note over UC: a failure on one bill is logged and skipped; the others continue
```

A single bill can also be opened with `execute(new StartNewBillingPeriodCommand(billId))`; an unknown bill gives `IllegalArgumentException("Bill not found")`.

## Rules

- **Idempotent:** running twice in the same month returns the existing period instead of creating a duplicate. `BillMonthlyPort` requires a unique index on `(billId, billingPeriod)` so concurrent runs cannot duplicate it either.
- **Opening reading:** taken from the previous period's closing reading (`currentMonthMeasure`); new tenants or a first period start at 0.

## Known limitations

- If a month was skipped, the previous reading is not found and tenants restart at 0.
- The scheduler runs on every instance; several instances need a distributed lock.
