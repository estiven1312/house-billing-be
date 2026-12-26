# Tenant history download flow

Status: working (endpoint + MongoDB). Backlog feature 2 (`docs/backlog/features/002-tenant-history-download.md`).

A tenant downloads their own monthly bills as a CSV file: readings, consumption, fee and payment, one row per month and bill.

## Download

`GET /api/v1/me/bills/history?from=YYYY-MM&to=YYYY-MM` (role `TENANT`). `from` and `to` are optional and inclusive. The response is `text/csv` with `Content-Disposition: attachment; filename="history-<from>-<to>.csv"` (`history-all.csv` without a range; a missing side is written as `all`).

```mermaid
sequenceDiagram
    participant C as Client
    participant H as HistoryHandler
    participant UC as DownloadTenantHistoryUseCase
    participant T as TenantPort
    participant TB as TenantBillMonthlyPort
    participant BM as BillMonthlyPort
    participant W as TenantHistoryCsvWriter

    C->>H: GET /api/v1/me/bills/history?from=2026-01&to=2026-12
    H->>H: Accept must allow text/csv, else 406
    H->>H: parse from and to, from after to or bad month: 400
    H->>UC: DownloadTenantHistoryQuery(from, to)
    UC->>T: findByUserId(current user)
    loop every tenancy of the user
        UC->>TB: findByTenantId(tenant)
        UC->>BM: findById(bill.billMonthlyId), keep months in range
    end
    UC-->>H: entries ordered by billing month, then bill name
    H->>W: write(entries) as Flux of DataBuffer
    W-->>C: 200 header row, then one row per entry
```

## CSV example

```
billingMonth,billName,lastReading,currentReading,consumption,finalFee,amountStatus,paymentStatus,paidDate
2026-11,Bill Electricity - NOVEMBER - 2026,3900,4000,100,67.30,FINAL,PAID,2026-11-28T15:10:00Z
2026-12,Bill Gas - DECEMBER - 2026,50,80,30,25.00,ESTIMATED,NOT_PAID,
2026-12,"Bill Water, main - DECEMBER - 2026",120,,,,,NOT_PAID,
```

## Rules

- **Own data only:** the tenants come from the logged-in user (`CurrentUserPort` -> `Tenant.userId`). The bills of every tenancy of the user are included (one user can rent in several properties); another tenant's bills are never read. There is no id in the request, so there is nothing to probe.
- **Range:** `from` and `to` are `YYYY-MM`, inclusive; without them the whole history is included. A month in the range is selected by its billing period.
- **Order:** by billing month, then bill name.
- **Missing values** are empty cells: a reading not sent (and so the consumption), a fee not calculated yet, the paid date of an unpaid month.
- **Fee:** the final fee of the tenant bill, else its calculated fee when not zero. `amountStatus` is `FINAL` once the billing period is `COMPLETED` and `ESTIMATED` before; it is empty when there is no fee.
- **CSV format:** RFC 4180, UTF-8, CRLF line ends, header row. A field with a comma, a quote or a newline is quoted and its quotes are doubled. A bill name starting with `=`, `+`, `-`, `@`, a tab or a carriage return gets a leading `'` to stop spreadsheets from running it as a formula; monthly names start with `Bill `, so this is only a safeguard.
- **Streaming:** the CSV is written row by row as `Flux<DataBuffer>` in the web layer (`TenantHistoryCsvWriter`); the use case returns domain-level entries and knows nothing about CSV. Errors are raised before the first byte (range and `Accept` checks).

## Errors

| Status | When | `detail` |
|--------|------|----------|
| 400 | `from` or `to` is not `YYYY-MM` | `'from' must be a month like 2026-12` |
| 400 | `from` is after `to` | `'from' must not be after 'to'` |
| 401 | no or invalid token | `Authentication required` |
| 403 | role is not `TENANT` | `Access denied` |
| 406 | `Accept` is present and does not allow `text/csv` | `Only text/csv is available` |

## Known limitations and next steps

- Only `text/csv` is served. The JSON, paged representation of the same path is feature 11.
- The `DOWNLOADS` feature flag is not checked: feature flags are feature 20.
- No property column: with several tenancies the rows are told apart by the bill name only.
- The history is read tenancy by tenancy and period by period, and the whole list is sorted in memory before streaming; fine for a tenant's own months, to revisit if histories grow large.
