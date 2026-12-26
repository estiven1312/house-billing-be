# username-login (backlog feature 24)

Objective: several accounts may share an email; usernames are generated and unique, and login uses them. Branch `feature/username-login` from `develop` (Gitflow). Delivery: one PR into `develop`, merged together with the frontend login change (its feature 26). Runner: `./gradlew check`.

## Specs

- **S1** (AC1): "Given an account is created, when the system saves it, then its username is generated in the app from the first name, the last name and letters of the property id (for example `jperez-ab12`); if that username is already taken, a number is added (for example `jperez-ab12-2`); the username is unique."
- **S2** (AC2): "Given two accounts with the same email, when both are created, then both are accepted: the email is no longer unique."
- **S3** (AC3): "Given a username and its password, when I log in, then I get a token; login takes `username` and `password`, and the email is no longer used to log in."
- **S4** (AC4): "Given a wrong username or password, when I log in, then the answer is 401 with the same message as today, and the lockout counts attempts per username."
- **S5** (AC5): "Given the accounts that already exist, when the migration runs, then each one keeps a unique username; a missing or duplicated username is filled in by the AC1 rule; the bootstrap admin gets a username from configuration."
- **S6** (AC6): "Given the response that creates an account, when it is returned, then it includes the generated username, so the admin can give it to the tenant."
- **S7** (AC7): "Given an admin account is created (no property yet), when the system saves it, then its username is the first name, the last name and 4 random letters (for example `mlopez-qx7k`), with the same collision rule; the bootstrap admin keeps the username set in configuration."
- **S8** (DoD): `docs/flows/authentication.md`, `docs/flows/user-management.md` and the OpenAPI operations describe login by username. The frontend session gets the contract before the merge.

Assumptions:
- **Username form:** the first letter of the first name, then the last name, a dash and 4 letters, lowercase. Accents are removed, and only `a-z` and `0-9` are kept. For example, María López with property `ab12…` gives `mlopez-ab12`.
- **Accounts without a property** (`POST /api/v1/users` today) use 4 random letters, as S7 says. Tenant registration (feature 22) will pass the property id.
- **Login is case-insensitive:** usernames are stored lowercase and the typed username is lowercased.
- **Migration of existing users:**
  - Every stored username is lowercased.
  - A missing username, or one taken by an earlier user (ordered by id), gets the S7 form. Its 4 letters are derived from the user id so the migration is repeatable.
  - The migration then drops the unique email index and adds a unique username index.
- **`POST /api/v1/users`** no longer takes `userName`. This is a contract change requested by S1.
- **Lockout:** it already counts per account, which is one username.

## Tasks

| ID | Specs | Route | Status | Commit |
|----|-------|-------|--------|--------|
| T1 | S1, S7 | inline | ✅ | e74b50f |
| T2 | S5 | inline | ✅ | bc2e3ac |
| T3 | S2, S3, S4, S6, S7 | inline | ✅ | cac3663 |
| T4 | S3, S6, S8 | inline | ✅ | cac3663, 1a77161 |

- T1: username rules in the domain, a random-letters port, and assigning a free username (collision suffix, retry on a concurrent duplicate).
- T2: Flamingock change `_0004`, which backfills usernames and swaps the unique index from email to username.
- T3: user creation without the email check and with a generated username; login by username; the bootstrap admin keeps its configured username.
- T4: web requests and responses, ErrorResponseMapper, API tests, OpenAPI, flow docs.

Risk: item 1 (stored users and indexes), item 2 (authentication), item 3 (the login and user creation contracts) and item 4 (concurrent username assignment). An independent verifier runs at the end.

## Log

- **L1 (2026-12-26):** "start with all features, follow fitflwo, you have access and permission for everything". The decisions behind feature 24 come from the user's messages of 2026-12-26: "i think the user should can admit SAME EMAIL FOR PRIVACY QUESTIONS. generate the user in runtime taking name last name and id property  letters :)", plus "yes :)" to the confirmation and "yes" to the admin username rule.
- **L2 (2026-12-26):** T1-T4 done, `./gradlew check` green. The migration was run against a throwaway MongoDB 7 container seeded with `ADiaz`/`adiaz` (two users) and a user with no username. Result: `adiaz` kept by `aa11`, `adiaz-zz99`, `mlopez-ab12`; indexes `userName_1` unique and `email_1` plain. The 401 text stays `Invalid email or password` as S4 asks ("the same message as today"). T3 and T4 code went in one commit because the command signature change crosses both layers. Next: independent verifier (Risk items 1-4), then send the frontend the login contract before the merge.
- **L3 (2026-12-26):** Independent verifier: S1-S8 all PASS, no blockers. It ran on a copy, with a migration of 11 edge-case users on its own mongo:7. A differential check of refresh, logout, status, password limits and 403s matched the baseline. Its probe that a generated name never takes a kept one became the regression test `aGeneratedUsernameNeverTakesOneAnotherUserKeeps`; the retry probe was already covered. Non-blocking: rollback cannot recreate a unique email index once emails are shared (documented); a name with no letters gives a prefix-less username. Scratch removed.
