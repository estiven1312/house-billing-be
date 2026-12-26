# Feature 22 — tenant-registration

**As a** property admin, **I want** to register the tenants of my property, **so that** they can be billed, sign contracts and use the tenant pages.

## Acceptance Criteria
- AC1: Given a property of mine, when I register a tenant with an existing user or with the data of a new user (role TENANT), document type and number, and move-in date, then the tenant is created linked to the property and the user, and returned with its id.
- AC2: Given an open billing period of the property, when the tenant is registered, then the response lists `openPeriodsWithoutTenant` so the admin can add them (feature 15 popup); nobody is added automatically.
- AC3: Given my property, when I list its tenants, then I get each tenant with name, document, move-in and move-out dates and active status.
- AC4: Given a tenant of my property, when I edit their document or dates, then the change is saved.
- AC5: Given a user already registered as an active tenant of the same property, or missing required data, when I register them, then it is rejected (409 / 400).
- AC6: Given a property I do not administer, when I register, list or edit its tenants, then it is rejected (404).

## Technical notes
- `GET/POST /api/v1/properties/{propertyId}/tenants`, `GET/PUT …/tenants/{tenantId}`; reuse `CreateUserUseCase` for a new user and `Tenant.createTenant`; `TenantPort` adapter exists.
- Deactivation and removal stay in feature 10; one user can be a tenant of several properties.

## Out of scope
Tenant self sign-up; invitations by email or WhatsApp (feature 6 sending).

## Definition of Done
Project-level Definition of Done applies (`definition-of-done.md`). Additional for this feature:
- [ ] `docs/flows/tenant-registration.md`; `docs/flows/billing-period.md` no longer says tenants cannot be created
