# Feature 24 — username-login

**As a** tenant who shares an email with family members, **I want** to have my own account and log in with a username, **so that** several tenants can use the same email without giving up their privacy.

## Acceptance Criteria
- AC1: Given an account is created, when the system saves it, then its username is generated in the app from the first name, the last name and letters of the property id (for example `jperez-ab12`); if that username is already taken, a number is added (for example `jperez-ab12-2`); the username is unique.
- AC7: Given an admin account is created (no property yet), when the system saves it, then its username is the first name, the last name and 4 random letters (for example `mlopez-qx7k`), with the same collision rule; the bootstrap admin keeps the username set in configuration (user decision 2026-12-26).
- AC2: Given two accounts with the same email, when both are created, then both are accepted: the email is no longer unique.
- AC3: Given a username and its password, when I log in, then I get a token; login takes `username` and `password`, and the email is no longer used to log in.
- AC4: Given a wrong username or password, when I log in, then the answer is 401 with the same message as today, and the lockout counts attempts per username.
- AC5: Given the accounts that already exist, when the migration runs, then each one keeps a unique username; a missing or duplicated username is filled in by the AC1 rule; the bootstrap admin gets a username from configuration.
- AC6: Given the response that creates an account, when it is returned, then it includes the generated username, so the admin can give it to the tenant.

## Technical notes
- User decision (2026-12-26): "i think the user should can admit SAME EMAIL FOR PRIVACY QUESTIONS. generate the user in runtime taking name last name and id property  letters :)", confirmed as: several tenants can share one email, they log in with the generated username, and each registration creates a new account.
- A Flamingock migration drops the unique index on `users.email` (from `_0001__CreateUserIndexes`), fills in missing or duplicated usernames, and adds a unique index on `users.userName`.
- `UserPort.findByUserName` replaces `findByEmail` for login; `CreateUserUseCaseImpl` stops rejecting an existing email.
- `LoginRequest` changes from `email` to `username`. This breaks the login contract: the OpenAPI spec and `docs/flows/authentication.md` change, and the frontend must update.
- Risk items 1 (stored data and its indexes), 2 (authentication) and 3 (a contract others consume): an independent verifier runs at the end.

**Open decision (postponed by the user, 2026-12-26: "later this :) but document in backlog"):** with a new account per registration, a person who rents in several properties gets one username and one login per property. Accept that, or link or merge their accounts? Decide before feature 24 is built.

## Out of scope
The tenant's password and how it reaches them (feature 22 or 6); changing a username.

## Definition of Done
Project-level Definition of Done applies (`definition-of-done.md`). Additional for this feature:
- [ ] `docs/flows/authentication.md` and the OpenAPI login operation describe login by username; the frontend session is told before the merge.
