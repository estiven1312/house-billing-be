# Tenant payment flow

Status: working (endpoints + MongoDB). Backlog feature 3 (`docs/backlog/features/003-tenant-payment-proof.md`).

A tenant marks their own month as paid. The payment proof (screenshot, photo or PDF) is optional and can be sent later. The proof is shown only to that tenant and to the admin of the tenant's property.

## Mark a month as paid

`POST /api/v1/me/bills/{tenantBillMonthlyId}/payment` (role `TENANT`). The body is optional: no body, or `multipart/form-data` with an optional `file` part.

```mermaid
sequenceDiagram
    participant C as Client
    participant H as PaymentHandler
    participant UC as RegisterPaymentUseCase
    participant CU as CurrentUserPort
    participant TB as TenantBillMonthlyPort
    participant T as TenantPort
    participant FS as FileStoragePort

    C->>H: POST .../payment [file]
    H->>H: read "file" part (max 10 MB), PaymentProof.of (type from bytes)
    H->>UC: RegisterPaymentCommand(id, optional proof)
    UC->>CU: current user
    UC->>TB: findById(id)
    UC->>T: findById(bill.tenantId)
    Note over UC: tenant.userId must be the current user, else 404
    opt proof sent
        UC->>FS: store(file, property + uploader)
        FS-->>UC: fileId
    end
    UC->>UC: bill.markAsPaid(now, fileId or none)
    UC->>TB: save(bill)
    opt a previous proof was replaced
        UC->>FS: markDeleted(old fileId)
    end
    H-->>C: 200 {tenantBillMonthlyId, paid, paidAt, hasProof}
```

Rules:

- The proof must be a PDF, PNG or JPEG, detected from the first bytes of the file (`%PDF`, `\x89PNG`, `\xFF\xD8\xFF`), never from its name or declared type, and at most 10 MB. An empty file, another type or a larger file → 400, nothing is stored and the use case is not called.
- A multipart body without a `file` part, or no body at all, marks the month paid without a proof.
- Marking again with a new proof links the new file and updates `paidAt`. Marking again without a file updates `paidAt` and keeps the linked proof. A replaced file is never erased: once the payment is saved, the old one is marked deleted with who replaced it and when. A proof stored before `stored_files` existed is kept too, without that mark.
- A tenant bill that does not exist, or that belongs to another user, answers the same 404 `Tenant bill not found`, so ids of other tenants cannot be probed. Ownership is checked before the file is stored.
- There is no restriction by billing period status: tenants pay after the split is calculated, often after the period is completed.

## Read the proof

`GET /api/v1/tenant-bills/{tenantBillMonthlyId}/payment-proof` (any authenticated user; the use case decides).

```mermaid
sequenceDiagram
    participant C as Client
    participant H as PaymentHandler
    participant UC as GetPaymentProofUseCase
    participant TB as TenantBillMonthlyPort
    participant T as TenantPort
    participant P as PropertyPort
    participant FS as FileStoragePort

    C->>H: GET .../payment-proof
    H->>UC: execute(id)
    UC->>TB: findById(id)
    UC->>T: findById(bill.tenantId)
    alt current user is the tenant's user
        Note over UC: allowed
    else
        UC->>P: findById(tenant.propertyId)
        Note over UC: allowed only if property.adminId is the current user, else 404
    end
    UC->>FS: read(bill.paymentBillFileId)
    H-->>C: 200 file bytes, Content-Type from upload, Content-Disposition inline
```

- No access → 404 `Tenant bill not found`. Paid without a proof, or the file is missing from storage → 404 `Payment proof not found`.
- The response carries the content type detected at upload, `Content-Disposition: inline` with the file name (also as `filename*` for non-ASCII names), and Spring Security's `X-Content-Type-Options: nosniff` and `Cache-Control: no-store`.

## Storage

- `tenant_monthly_bills` gains `paymentStatus` (`NOT_PAYED` / `PAYED`, stored by name), `paidAt` (date) and the existing `paymentBillFileId`. Documents stored before this change have no payment fields and read back as not paid; no migration is needed.
- Files go through `FileStoragePort`: metadata in `stored_files`, bytes in GridFS or an S3-compatible bucket. See [file-storage.md](file-storage.md).
- Multipart limits (`spring.webflux.multipart`): `max-disk-usage-per-part: 11MB`, `max-parts: 4`; a request over them → 400 `The request is too large`.

## Errors

| Case | Status | Detail |
|------|--------|--------|
| File empty, not PDF/PNG/JPEG, or over 10 MB; `file` part that is not a file | 400 | message of `InvalidPaymentProofException` |
| Multipart over the configured limits | 400 | `The request is too large` |
| No or invalid token | 401 | `Authentication required` |
| `POST .../me/...` with a role other than `TENANT` | 403 | `Access denied` |
| Bill missing or not visible to the current user | 404 | `Tenant bill not found` |
| No proof linked, or file missing in storage | 404 | `Payment proof not found` |

## Limitations

- If saving the bill fails after the file was stored, the file stays in storage without a link (no cleanup yet).
- Access is checked in the use cases; method-level permissions (ADR 0007) are not implemented yet.
