# Feature 25 — tenant-alerts

**As a** property admin, **I want** to set up alerts that remind my tenants by email or a WhatsApp link when a reading is missing or a bill is not fully paid, **so that** tenants act on time without me chasing each one.

## Acceptance Criteria
- AC1: Given the flag `TENANT_ALERTS` is on for my property, when I create an alert with a reason (`READING_MISSING` or `BILL_NOT_FULLY_PAID`), a schedule (a range of days of the month, or a single day) and its channels, then it is saved as active.
- AC2: Given an alert of my property, when I edit or deactivate it, then the change is saved and a deactivated alert sends nothing.
- AC3: Given an active alert due today, when the daily job runs, then only the tenants who still need it get it (no reading yet, or a bill not fully paid), through each channel whose flag is on.
- AC4: Given a tenant without a phone number, when an alert with a WhatsApp channel is due, then no WhatsApp send is attempted and the delivery log records it as skipped with `NO_PHONE`.
- AC5: Given the job already ran for an alert on a day, when it runs again, then nothing is sent twice (one record per tenant, alert and scheduled date).
- AC6: Given a send fails, when it is logged, then it never blocks a split, a reading or a payment.
- AC7: Given a property I do not administer, when I create, list, edit or deactivate its alerts, then it is rejected (404); a tenant cannot manage alerts (403).

## Technical notes
- Design: ADR 0008 draft (`docs/decisions/0008-tenant-alerts-draft.md`). Alerts are recorded in an outbox and delivered through `AlertDispatchPort`, so sending can later move to a worker, a queue or another system.
- Flags per property (feature 20, ADR 0006): `TENANT_ALERTS`, `EMAIL_SENDING`, `WHATSAPP_SENDING`; a channel works only when `TENANT_ALERTS` and its own flag are on. Email and the `wa.me` link reuse feature 6's senders.
- The daily job runs under a ShedLock lock (ADR 0005) in the property's time zone; the unique index on (tenant, alert, scheduled date) gives idempotency.
- Decided by the user (relayed by the frontend session): three channels, each behind a flag; WhatsApp only when the tenant has a phone; the admin sets a day range or a single day and can turn an alert off; build it later but document it in the backlog.
- **Proposed order, not confirmed by the user:** email and the WhatsApp link first, automatic WhatsApp (`WHATSAPP_AUTOMATIC`, WhatsApp Business Platform) later. The other open points of ADR 0008 stay open.
- Frontend counterparts: its features 24 alert-management and 25 tenant-alerts.

## Out of scope
Automatic WhatsApp through the WhatsApp Business Platform (proposed for a later feature); event alerts (`AMOUNT_READY`, `READING_CORRECTED`) until ADR 0008 is decided.

## Definition of Done
Project-level Definition of Done applies (`definition-of-done.md`). Additional for this feature:
- [ ] ADR 0008 accepted before implementation starts; `docs/flows/tenant-alerts.md`.
