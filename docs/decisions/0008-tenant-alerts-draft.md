# 0008 — Tenant alerts by email and WhatsApp behind feature flags

**Status:** Draft

**Date:** 2026-12-26

## Context

Tenant bills have no due date. This was decided by the user and relayed by the frontend session: "there is no, but communicate with be the possibility to send alerts through whatsapp or email. Consider feature flag for the implementation proposal".

Later user decisions, also relayed by the frontend session:

- "consider the three enable by feature flag :) only whatsapp link when the tenant has an associated number". The three channels are automatic email, a WhatsApp link the admin taps, and automatic WhatsApp.
- "also the sending is confdigurable. i mean, the admin of building can create an alert to repit from one day of the month to another, or a unique day, and can deactivate one :)"

The proposal builds on what already exists or is planned:

- Feature flags per property (ADR 0006 draft, backlog feature 20). The existing candidates are `EMAIL_SENDING` and `WHATSAPP_SENDING`.
- An email adapter and a `wa.me` link built by the backend (backlog feature 6, `CredentialsSenderPort`). Feature 6 leaves the WhatsApp Business API out of scope.
- A monthly scheduler with ShedLock locks (ADR 0005 draft).

## Proposal

### Flags

Flags are set per property:

| Flag | What it turns on |
|------|------------------|
| `TENANT_ALERTS` | the whole feature: alert definitions, sending, preferences |
| `EMAIL_SENDING` | the email channel (shared with feature 6) |
| `WHATSAPP_SENDING` | the `wa.me` link the admin taps (shared with feature 6) |
| `WHATSAPP_AUTOMATIC` | messages sent by the server through the WhatsApp Business Platform (new) |

A channel works only when `TENANT_ALERTS` and its own flag are both on.

Both WhatsApp channels need the tenant to have a phone number. A tenant without one has no WhatsApp channel: the API reports it, and no send is attempted. When both WhatsApp flags are on, the automatic channel sends and the link stays available as a manual extra, so a tenant never gets the same alert twice automatically.

### Alerts the admin configures

Each alert belongs to a property and has:

- **reason:** `READING_MISSING` or `BILL_NOT_FULLY_PAID`;
- **schedule:** either a range of days of the month (`fromDay`–`toDay`) repeated at a frequency, or a single day;
- **channels:** which channels the alert uses;
- **active:** whether it is on. The admin can deactivate an alert.

Event alerts have no schedule and go out once when the event happens. They are `AMOUNT_READY` (the split is done) and `READING_CORRECTED`, and can also be turned off.

### How sending works

- A daily job runs under a ShedLock lock (ADR 0005), in the property's time zone. It finds the alerts due that day and, for each, only the tenants who still need it: no reading yet, or a bill that is not fully paid (feature 3 AC4k). Alerts therefore stop by themselves once the tenant acts.
- **Idempotency:** a record keyed by (tenant, alert, scheduled date), written before sending under a unique index, makes a re-run send nothing twice.
- **Delivery log:** each record keeps the channel, the time, the result (sent, failed, skipped with a reason such as `NO_PHONE` or `OPTED_OUT`) and the provider's message id.
- **Failures:** a failed send is logged and never blocks a split, a reading or a payment.
- **Content:** the message has the property, the bill and the month, and a link to the app. Amounts and personal data are kept to a minimum.
- **Ports:**
  - `AlertSenderPort` has adapters for email (Spring Mail, shared with feature 6) and automatic WhatsApp (WhatsApp Cloud API over HTTP).
  - The `wa.me` link is built by the backend and returned to the admin, never sent.

### Sending can be delegated (user requirement, 2026-12-26)

User's words: "in the architecture to the alerts, keep it open to for example deletate it into a worker, a queue or another system :)".

Deciding what to send and sending it are separate steps, joined by a port:

1. **Decide (domain + use case).** The daily job and the event alerts work out which tenants need which alert. For each one they write an `AlertDelivery` request with status `PENDING` to the **outbox**: the idempotency record keyed by (tenant, alert, scheduled date), in the same write. They never call a channel.
2. **Dispatch (port).** `AlertDispatchPort.dispatch(AlertDelivery)` hands a pending delivery over. Only the dispatcher adapter knows how and where it is sent.
3. **Report back.** Whoever sends reports the outcome through `RecordDeliveryResultUseCase`: `SENT`, `FAILED` or `SKIPPED` with a reason, plus the provider's message id. That keeps one delivery log, whoever sent the message.

Dispatcher adapters, chosen by configuration. Each can replace the others without changing the domain or the use cases:

| Adapter | How | When |
|---------|-----|------|
| in-process (first) | a scheduled poller reads `PENDING` outbox entries and calls the `AlertSenderPort` channel adapters (email, WhatsApp) | first delivery, one instance |
| queue | publishes each delivery to RabbitMQ or Kafka (as ADR 0002 considers for login events); a worker consumes, sends and reports back | volume or retries outgrow the app |
| external system | posts the delivery to another service or a provider's API (e.g. a notification service, an aggregator as in option C), which calls back with the result | sending owned outside this app |

Rules every adapter keeps:
- **At-least-once.** The outbox entry stays `PENDING` until a result is recorded, and a crash re-dispatches it. The channel or worker must therefore not send twice for the same delivery id. The delivery id travels with the message as the idempotency key.
- **Versioned message.** The message is a stable, documented contract: delivery id, tenant id, channel, reason, property, bill and month, and the link. Nothing is tied to Spring or MongoDB types, so another system can consume it.
- **Retries and backoff** belong to the dispatcher, with a maximum number of attempts. After that the delivery becomes `FAILED`.
- **Isolation.** A dispatcher that is down only delays alerts. It never blocks a split, a reading or a payment.

### WhatsApp Business Platform requirements

Checked against Meta's documentation on 2026-12-26:

- **Opt-in:** "You must obtain user opt-in before sending message templates. Opt-in must clarify your business name and intent." The tenant's opt-in per channel therefore has to be stored, with its date ([About the platform](https://developers.facebook.com/documentation/business-messaging/whatsapp/about-the-platform)).
- **Templates:** messages that a business starts must use a template approved by Meta. Each template is categorized as authentication, marketing or utility. Reminders tied to the tenant's own bill fit **utility**. A template that Meta judges promotional is approved as marketing instead ([Template categorization](https://developers.facebook.com/documentation/business-messaging/whatsapp/templates/template-categorization)).
- **Cost:** since 2025-07-01, Meta charges per delivered template message. The rate depends on the category and the recipient's country code. Utility templates sent outside an open customer-service window are charged, and from 2026-10-01 they are also charged inside the window. Rates change quarterly ([Pricing](https://developers.facebook.com/documentation/business-messaging/whatsapp/pricing)).
- **Setup:** a Meta business account, a WhatsApp Business Account with a registered phone number, and an access token stored as a secret.

### API sketch

| Method | Path | Who |
|--------|------|-----|
| GET, POST | `/api/v1/properties/{propertyId}/alerts` | property admin |
| PATCH, DELETE | `/api/v1/properties/{propertyId}/alerts/{alertId}` | property admin (PATCH also deactivates) |
| GET | `/api/v1/billing-periods/{id}/alerts/deliveries` | property admin: what was sent |
| POST | `/api/v1/tenant-bills/{id}/reminders` | property admin: manual reminder; returns the `wa.me` link or the email result |
| GET, PUT | `/api/v1/me/alert-preferences` | tenant: opt-in or opt-out per channel |

The capabilities endpoint (`GET /api/v1/me/capabilities`, feature 20) also lists which channels are available per tenant, so the frontend hides a channel instead of failing.

## Options

### A. Email + WhatsApp link first, automatic WhatsApp later (recommended)

- Pros:
  - Reuses feature 6's adapters.
  - No Meta account, templates or per-message cost to start.
  - Automatic WhatsApp is added later as one more adapter behind `WHATSAPP_AUTOMATIC`.
- Cons:
  - WhatsApp reminders stay manual until the second stage.

### B. All three channels at once

- Pros:
  - The full feature in one delivery.
- Cons:
  - It blocks on Meta setup and template approval, which the code cannot speed up.
  - It adds a running cost per message from day one.
  - It is a larger, riskier first delivery.

### C. A messaging provider (e.g. an aggregator) instead of the Cloud API directly

- Pros:
  - One integration for WhatsApp and SMS.
  - Templates are managed in the provider's console.
- Cons:
  - Another vendor and its fees on top of Meta's.
  - Meta's opt-in and template rules still apply.

## Decision

Decided on 2026-12-26 by Claude on the user's instruction ("what happen here, let me know and decide now"). Stays a draft until the user has seen the adversarial review and accepts it.

**Option A:** automatic email and the WhatsApp link first, automatic WhatsApp later. The answers below were relayed by the frontend session, which reports that the user answered "yes" to them:

1. Option A is enough for the first delivery.
2. "A unique day" is that day of every month.
3. Repeat inside a range: every day, every 2 days or weekly.
4. `AMOUNT_READY` and `READING_CORRECTED` exist, and the admin can turn them off.
5. Email is on by default; WhatsApp only after the tenant accepts it.
6. The owner of the Meta account is decided later, with automatic WhatsApp.
7. Deactivated tenants still get reminders about unpaid bills.

Added here: the idempotency key also carries the **channel** and the **tenant bill**. With (tenant, alert, date) alone, the second channel or the second bill of the same day would be taken for a duplicate.

## Consequences

Expected work:
- feature 20 (flags) and feature 6 (email adapter) first;
- then alert definitions, the daily job, idempotency, the delivery log and preferences;
- then the automatic WhatsApp adapter.

The outbox and the `AlertDispatchPort` with the in-process adapter belong to the first delivery. A queue or external adapter comes later and only adds an adapter.

Rough size: 8 points with automatic WhatsApp, 5 without it. Split into two backlog features: alerts with email and link, and automatic WhatsApp.

## Open questions

1. Is a manual WhatsApp link enough for the first delivery (option A)?
2. Is "a unique day" one day of every month, or one calendar date only?
3. Which repeat frequencies are allowed inside a day range: every day, every 2 days, weekly?
4. Should `AMOUNT_READY` and `READING_CORRECTED` exist as event alerts, and can the admin turn them off?
5. Do tenants opt in or opt out by default per channel? WhatsApp requires an explicit opt-in.
6. Who pays for and owns the Meta business account: one for the platform, or one per property?
7. Can a deactivated tenant (feature 10) still receive alerts about unpaid closed bills?
