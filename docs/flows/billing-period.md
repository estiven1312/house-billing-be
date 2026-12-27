# Monthly billing period flow

Status: working: use case, scheduler and MongoDB adapters. Tenants are registered through the API ([tenant-registration.md](tenant-registration.md)); a period gets a row for every active tenant stored when it opens.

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
    UC->>B: findAllNotDeleted()
    Note over UC: bills of an inactive or deleted property are skipped
    loop each bill (one at a time, concatMap)
        UC->>BM: findByBillIdAndBillingPeriod(bill, period)
        alt period already exists
            UC->>UC: reuse it (idempotent), tenant rows are not checked
        else not yet opened
            UC->>BM: find previous period (period - 1 month)
            UC->>TB: previous tenant readings, by tenant
            UC->>BM: save BillMonthly.create(bill, period)
            UC->>T: findByPropertyId(bill.propertyId), active only
            loop each active tenant
                UC->>TB: save TenantBillMonthly (previous reading = previous current reading [PREVIOUS_PERIOD], or 0 [OPENING])
            end
        end
    end
    Note over UC: a failure on one bill is logged and skipped; the others continue
    UC-->>S: Flux of opened or existing periods (count is logged)
```

A single bill can also be opened with `execute(new StartNewBillingPeriodCommand(billId))`; an unknown or deleted bill gives `IllegalArgumentException("Bill not found")`.

## Rules

- **Deleted templates and closed properties:** no period is opened for a soft-deleted bill template, nor for a bill of an inactive or deleted property. Periods already open do not change.
- **Idempotent:** running twice in the same month returns the existing period instead of creating a duplicate. The unique index on `(billId, billingPeriod)` (Flamingock change `_0003__CreateBillingIndexes`) stops concurrent runs too: the losing save fails with `BillingPeriodAlreadyExistsException`, and that bill is logged and skipped.
- **One row per tenant:** the unique index on `(billMonthlyId, tenantId)` rejects a second `TenantBillMonthly` for the same tenant and period (`TenantBillAlreadyExistsException`).
- **Previous reading:** copied from the previous period's current reading (`currentMonthMeasure`) with `previousReadingSource = PREVIOUS_PERIOD`. On the 1st that reading is usually not sent yet, so the copy is often 0; it keeps following the previous period when the tenant sends or corrects it (BUG-002, see [tenant-reading.md](tenant-reading.md)). New tenants or a first period start at 0 with `previousReadingSource = OPENING`, which never follows another period.

## Known limitations

- **Partial creation is never repaired.** The `BillMonthly` is saved first and the tenant rows after it, without a transaction. If a tenant save fails (or the process stops) in between, the period exists with missing `TenantBillMonthly` rows; the next run finds the period, returns it as already open, and never creates them.
- A tenant registered after the period was opened gets no `TenantBillMonthly` for that month; nobody is added automatically. The registration response lists the open periods as `openPeriodsWithoutTenant`, so the admin can add the tenant (backlog feature 15).
- If a month was skipped, the previous reading is not found and tenants restart at 0.
- The scheduler runs on every instance; several instances need a distributed lock (backlog feature 4 `billing-run-partitions`, ADR 0005 draft).

## Storage

| Collection | Document | Notes |
|------------|----------|-------|
| `bills` | `BillDocument` | type and items embedded; index `propertyId` |
| `monthly_bills` | `BillMonthlyDocument` | `billingPeriod` stored as `"yyyy-MM"` (sorts by month); unique `(billId, billingPeriod)`, index `billingPeriod` |
| `tenants` | `TenantDocument` | indexes `propertyId`, `userId` |
| `tenant_monthly_bills` | `TenantBillMonthlyDocument` | fee items embedded; unique `(billMonthlyId, tenantId)`, index `tenantId` |

Amounts and readings are stored as Decimal128 (`spring.data.mongodb.representation.big-decimal: decimal128`), so `2.50` keeps its scale.
