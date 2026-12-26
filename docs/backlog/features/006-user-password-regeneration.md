# Feature 6 — user-password-regeneration

**As a** platform admin, **I want** to generate a new password for a user and share it by copy, email or WhatsApp, **so that** a user locked out can sign in again without me editing their account.

## Acceptance Criteria
- AC1: Given an existing user, when I regenerate their password, then a random password is returned once in the response, its hash replaces the old one, and the old password no longer signs in.
- AC2: Given I regenerated a password, when I read the user again, then the plain password is never returned.
- AC3: Given I choose "send by email" and the user has an email, when I send, then an email with the new password is sent to that address and the response says it was sent.
- AC4: Given I choose "send by WhatsApp", when I ask for it, then I receive a WhatsApp share link (`https://wa.me/<phone>?text=…`) for the user's phone; nothing is sent by the server.
- AC5: Given the user has no email (or no phone), when I ask to send by that channel, then it is rejected with 400 and the password stays as regenerated.
- AC6: Given I am not PLATFORM_ADMIN, when I regenerate a password, then it is rejected with 403 and nothing changes.
- AC7: Given a regenerated password, when it is issued, then the user's refresh tokens are revoked.

## Technical notes
- `POST /api/v1/users/{id}/password` (PLATFORM_ADMIN) → `{ "password": "…" }`; `POST /api/v1/users/{id}/password/send` body `{ "channel": "EMAIL" | "WHATSAPP" }`.
- Use case `RegeneratePasswordUseCase`; `PasswordGeneratorPort` (secure random); `CredentialsSenderPort` with an email adapter (Spring Mail, SMTP config); WhatsApp is a link built by the backend, no WhatsApp API.
- Assumption: sending is behind feature flags (ADR 0006) when that lands.

## Out of scope
Self-service "forgot password"; forcing a change at next sign-in; WhatsApp Business API.

## Definition of Done
Project-level Definition of Done applies (`definition-of-done.md`). Additional for this feature:
- [ ] `docs/flows/password-regeneration.md`
