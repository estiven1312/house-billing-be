# User management flows

Roles today: `ADMIN` and `TENANT`. All endpoints under `/api/v1/users` require an `ADMIN` access token (see [authentication.md](authentication.md)). There is no public sign-up.

## Account status

```mermaid
stateDiagram-v2
    [*] --> ACTIVE: create user
    ACTIVE --> BLOCKED: admin blocks (revokes all sessions)
    BLOCKED --> ACTIVE: admin unblocks
    DISABLED --> DISABLED: cannot be blocked or unblocked
```

Only `ACTIVE` users can log in or refresh a session. `DISABLED` cannot be set through the API, and a disabled user cannot be reactivated by blocking and then unblocking.

## Create user — `POST /api/v1/users` (ADMIN)

```json
{
  "name": "Ana", "lastName": "Perez", "email": "ana@mail.com",
  "phoneNumber": "+51987654321", "password": "secret-password", "role": "TENANT"
}
```

```mermaid
sequenceDiagram
    participant C as Admin client
    participant H as UserHandler
    participant UC as CreateUserUseCase
    participant U as UserPort (users)
    participant PH as PasswordHasherPort

    C->>H: POST /api/v1/users
    H->>H: validate body (password ≥ 8 chars and ≤ 72 bytes)
    H->>UC: CreateUserCommand
    UC->>UC: Email (trimmed, lower case); it may belong to another account
    UC->>PH: hash(password) — BCrypt on boundedElastic
    UC->>U: existsByUserName(candidate), until one is free (UsernameAssigner)
    UC->>U: save (unique userName index)
    alt a concurrent registration took the username
        UC->>U: generate again and save (at most 3 retries, then 409)
    end
    H-->>C: 201 Location: /api/v1/users/{id}, body with the generated userName
```

**Usernames (backlog feature 24).** A `userName` in the request is ignored. The username is generated as the first letter of the first name, the last name, a dash and 4 letters, lowercase, with accents and symbols removed, e.g. `mlopez-qx7k`. A taken one gets a number: `mlopez-qx7k-2`.
- An account created here (an admin, or a tenant without a property) gets 4 random letters.
- Tenant registration (feature 22) will use letters of the property id instead.
- The bootstrap admin keeps the username set in `security.bootstrap-admin.user-name`.
- `CreateUserCommand.propertyId` takes the 4 letters from a property id instead of random ones; only the tenant registration sets it ([tenant-registration.md](tenant-registration.md)). `POST /api/v1/users` and the bootstrap admin leave it empty.

**Migration of existing users.** The Flamingock change `unique-usernames` does the following:
- it lowercases every stored username;
- the first user by id keeps a duplicated username;
- a later duplicate, or a missing username, gets the generated form with 4 letters of the user id;
- it then swaps the unique index from `email` to `userName`.

The response never contains the password hash. Passwords are limited to 72 **bytes** because BCrypt ignores everything after that.

## Block / unblock — `PATCH /api/v1/users/{id}/status` (ADMIN)

```json
{ "status": "BLOCKED" }   // or "ACTIVE"
```

```mermaid
sequenceDiagram
    participant C as Admin client
    participant UC as ChangeUserStatusUseCase
    participant CU as CurrentUserPort
    participant U as UserPort
    participant T as AuthTokenPort

    C->>UC: userId, status
    UC->>CU: current user
    alt target is the current user
        UC-->>C: 403 Users cannot change their own status
    end
    UC->>U: findById(userId)
    alt not found
        UC-->>C: 404
    end
    alt status = BLOCKED
        UC->>UC: user.block() (only from ACTIVE, else 403)
        UC->>U: save
        UC->>T: revokeAll(userId) — every refresh token
    else status = ACTIVE
        UC->>UC: user.unblock() (only from BLOCKED, else 403)
        UC->>U: save
    else any other status
        UC-->>C: 403
    end
    UC-->>C: 204
```

## Bootstrap admin (startup)

`BootstrapAdminRunner` runs once when the application starts:

1. If `BOOTSTRAP_ADMIN_EMAIL` is empty → skip.
2. Validate the configuration: password 8 characters to 72 bytes, phone number present. Invalid → the application fails to start with a clear message.
3. If any `ADMIN` already exists → do nothing.
4. Otherwise create the admin through `CreateUserUseCase` (same validation and hashing as the API).

| Variable | Default |
|---|---|
| `BOOTSTRAP_ADMIN_EMAIL` | empty (disabled) |
| `BOOTSTRAP_ADMIN_PASSWORD` | — |
| `BOOTSTRAP_ADMIN_PHONE_NUMBER` | — |
| `BOOTSTRAP_ADMIN_NAME` / `_LAST_NAME` / `_USER_NAME` | `Admin` / `Admin` / `admin` |

## MongoDB collection

| Collection | Content | Indexes |
|---|---|---|
| `users` | `name`, `lastName`, `email` (lower case, may repeat), `userName` (lower case), `phoneNumber`, `passwordHash`, `role`, `status` | unique `userName`, plain `email` (Flamingock change `unique-usernames`) |
