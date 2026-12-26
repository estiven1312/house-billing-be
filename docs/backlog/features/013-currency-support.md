# Feature 13 — currency-support

**As a** property admin, **I want** every amount of my bills to carry its currency, **so that** the dashboard shows the right symbol and totals are never mixed across currencies.

## Acceptance Criteria
- AC1: Given a property created with a currency (ISO 4217, e.g. PEN, USD), when I read it, then its currency is returned; when no currency is given, PEN is used.
- AC2: Given a bill template or billing period of that property, when it is created, then it takes the property's currency, and every amount in the API is returned as `{ "amount": "12.50", "currency": "PEN" }`.
- AC3: Given the property's currency is changed later, when I read existing billing periods, then they keep the currency they were created with.
- AC4: Given properties in different currencies, when the dashboard totals are requested, then they are grouped per currency and never summed together.
- AC5: Given an unknown currency code, when I create or update a property, then it is rejected with 400.
- AC6: Given an AI-extracted invoice whose currency differs from the property's, when the extraction returns, then the mismatch is flagged for the admin to confirm.

## Technical notes
- `domain/vo/Money(BigDecimal amount, Currency currency)` (static factory `Money.of`, scale by `Currency.getDefaultFractionDigits()`), or a `currency` field on `Property`, `Bill`, `BillMonthly` copied at creation; Decimal128 amounts stay as they are.
- Existing stored documents get `currency: "PEN"` through a Flamingock change (data migration).
- Front: formatting with `Intl.NumberFormat(locale, { style: "currency", currency })`; the API sends amounts as strings to keep exactness.

## Out of scope
Exchange rates and conversion between currencies.

## Definition of Done
Project-level Definition of Done applies (`definition-of-done.md`). Additional for this feature:
- [ ] ADR on `Money` vs currency field; flow docs show the amount format
