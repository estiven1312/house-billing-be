# Feature 3 — tenant-payment-proof

**As a** tenant of a property, **I want** to mark my billing month as paid and, if I want, attach the payment proof (screenshot, photo or PDF), **so that** the admin knows I paid and can check it.

## Acceptance Criteria
- AC1: Given my monthly bill is not paid, when I mark it as paid with a JPEG, PNG or PDF proof, then the file is stored, linked to my monthly bill, and the month shows as paid by me with the date.
- AC1b: Given my monthly bill is not paid, when I mark it as paid without any file, then it is accepted and the month shows as paid by me with the date and "no proof" (the proof is optional; user: "confirmation uploading is not compulsory").
- AC1c: Given I marked a month as paid without a proof, when I upload a proof later, then it is linked to that payment.
- AC2: Given an unsupported file type or a file over the size limit, when I submit, then it is rejected with 400 and nothing changes.
- AC3: Given the monthly bill of another tenant, when I submit, then it is rejected (404) and nothing is stored.
- AC4: Given I already marked the month as paid, when I upload a new proof, then it replaces the previous proof and the date is updated.
- AC4b: Given a month with several bills (e.g. electricity and internet), when I mark only one of them as paid, then only that bill shows as paid; the others stay unpaid (user: "partial payemnts (for example a tenant pays only electircyt but no internet)"). Already supported: payment is per tenant bill (one per tenant, bill and period).
- AC4c: Given a bill whose amount is still estimated (before the split), when I mark it as paid, then it is accepted (user: "yes" to paying an estimated bill such as electricity before the split). Already supported: payment has no period-status guard.
- AC4d: Given I mark a bill as paid, when it is saved, then the amount paid (`paidAmount`) is stored: by default the bill's amount at that moment, or the amount I edited (user, 2026-12-26: agreed).
- AC4e: Given a bill paid while estimated whose amount changes at the split, when the split runs, then the bill stays paid and both the tenant and the admin see the paid amount, the final amount and the difference, e.g. "paid S/ 67.30 · final S/ 68.10 · owes S/ 0.80", or a credit when the final amount is lower.
- AC4f: Given the flag `PAYMENT_OCR` is on for the property, when I attach a payment proof, then the amount is read from the proof in the background and pre-fills the amount, which stays editable; if it cannot be read, the bill's amount stays as the default and the payment never fails because of recognition (user: "the poayment also ahve an ocr to idenify the amount but the user cann edit"). With the flag off, no recognition is called.
- AC4g: Given several of my bills of the month (e.g. electricity and water), when I mark them paid together with one proof, then the file is stored once and linked to each of those bills, each with its own `paidAmount`; if any bill is not mine or not found, it is rejected (404) and nothing is saved (user, 2026-12-26: "one proof could vcover several bills paid").
- AC4h: Given I marked a bill as paid, when it is saved, then it shows as "paid, to verify" until the property admin verifies it (user: "this is super improtant").
- AC4i: Given a bill paid and not verified, when the property admin of the tenant's property verifies the payment, then it becomes verified, with who verified it and when, and the tenant sees it as verified.
- AC4j: Given a payment of a tenant of a property I do not administer, when I verify it, then it is rejected (404); a tenant cannot verify payments (403).
- AC4k: Given a verified payment, when its bill's final amount is known, then the bill shows its balance (final − paid), e.g. "verified · owes S/ 0.80" or a credit; a bill is fully paid only when it is verified and its balance is 0 or less.
- AC5: Given a tenant marked a month as paid, when the admin of the property or that tenant requests the proof, then the file is returned; anyone else is rejected.

## Technical notes
- `POST /api/v1/me/bills/{tenantBillMonthlyId}/payment` (role TENANT, multipart with an optional `file`); `GET /api/v1/tenant-bills/{id}/payment-proof` (ADMIN of the property, or the owning tenant).
- Domain: per-tenant payment state on `TenantBillMonthly` (e.g. `paymentStatus` NOT_PAID / PAID, `paidAt`); `paymentBillFileId` already exists. Today `PaymentStatus` lives only on `BillMonthly`.
- File storage through an application port, shared with bill-extraction (ADR 0003, F1 GridFS proposed). Size limit proposed 10 MB.

## Implementation status
AC1–AC5 implemented on `feature/tenant-payment-proof` (not merged). AC4d–AC4j were added afterwards (2026-12-26) and are pending (AC4h–AC4j: `PaymentStatus` gains a verified state, today `NOT_PAYED` / `PAYED`; `paymentVerifiedBy`, `paymentVerifiedAt` on `TenantBillMonthly`; `POST /api/v1/tenant-bills/{id}/payment/verification` (ADMIN of the property)) (AC4g: `POST /api/v1/me/payments`, multipart with `tenantBillMonthlyIds[]`, optional `amounts[]` and one optional `file`; the single-bill endpoint stays): `paidAmount` on `TenantBillMonthly` and an optional `amount` in the payment request; AC4f reuses the recognition port and engine chosen for features 9 and 19 (ADR 0003 / feature 19 ADR) and the feature flags of ADR 0006.

## Open (pending user decision)
- Paying part of one bill's amount (e.g. half the electricity): assumed out of scope; linked to the open payment fields (amount, date, method, reference).
- Payment verification details (to confirm with the user; proposed to mirror readings): after verification the tenant cannot change the amount or proof (409) and the admin can still correct it; the admin can reject a payment (back to unpaid, with a reason); the monthly summary counts as "paid" only verified payments; a later split difference (owes / credit) needs no new verification of the original payment.
- Summary per tenant and month: paid / partially paid / unpaid (for the tenant and admin views).

## Out of scope
Admin confirming or rejecting a payment; online payments.

## Definition of Done
Project-level Definition of Done applies (`definition-of-done.md`). Additional for this feature:
- [ ] `docs/flows/tenant-payment.md`
