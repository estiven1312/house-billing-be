# 0007. Permissions with Spring Security method security

**Status:** Draft
**Date:** 2026-12-25
**Related:** `odd/tasks/web-app-and-access-control.md` (S5, S6, S8), ADR 0006, `SecurityConfig`

## Context

- User (2026-12-25): "start with permission using spring secutiry permission in method @ to personalize".
- Today: roles `ADMIN` (property admin) and `TENANT`; authorization is URL rules in `SecurityConfig` (`/api/v1/users/**` → ADMIN). URL rules cannot say "admin **of this property**" or "tenant **of this bill**"; ownership checks live in use cases only where someone remembered them.
- New role needed: "Admin (of the page) should see the information but cannot edit. Only can regenerate password and copy or send thorugh email or whatsapp." → `PLATFORM_ADMIN`.
- Stack: WebFlux, so method security is `@EnableReactiveMethodSecurity`; guarded methods must return `Mono`/`Flux`.

## Options

| Option | Where the check lives | Pros | Cons |
|---|---|---|---|
| **P1. URL rules only** (today) | `SecurityConfig` | one place | role-level only; no ownership; grows into a long list |
| **P2. `@PreAuthorize` on handlers** | input adapters (`*Handler`) | Spring stays out of the application layer | handlers take `ServerRequest`, so SpEL cannot see the property id; checks duplicated per entry point (web, scheduler, future Flutter-only endpoints share them, but a scheduler bypasses them) |
| **P3. `@PreAuthorize` on application services** with a permission bean | use case implementations, e.g. `@PreAuthorize("hasAuthority('bill:create') and @access.managesProperty(#command.propertyId())")` | checks next to the use case, every entry point covered, readable per method, testable with `@WithMockUser`-style tests; permissions (authorities) mapped from roles | the application layer depends on `spring-security` annotations (ArchUnit rule to adjust); a bean returning `Mono<Boolean>` inside SpEL needs verifying on Spring Security 7 |
| **P4. Explicit authorization port** | use cases call `AccessPolicy.requireManages(propertyId)` | no framework in the application layer, plain unit tests | not the annotations the user asked for; easy to forget a call |

## Proposal (pending user decision)

**P3**, keeping URL rules only for "must be logged in" / public paths:

- Permissions as authorities, mapped from the role at login (kept out of the JWT as a list, or added as a claim — open question 1):
  - `PLATFORM_ADMIN`: `user:read`, `property:read`, `bill:read`, `user:password-reset`, `credentials:send`.
  - `ADMIN`: `property:manage`, `bill:create`, `bill:upload`, `tenant:manage`, `period:read`.
  - `TENANT`: `reading:register`, `payment:register`, `history:read`.
- An `@access` bean (infrastructure) for ownership: `managesProperty(propertyId)`, `ownsTenantBill(tenantBillId)`, returning `Mono<Boolean>`.
- Keep the role name `ADMIN` for the property admin (no data migration of stored users); add `PLATFORM_ADMIN`.
- One test per rule: allowed role, denied role, other property / other tenant.
- ArchUnit: allow `org.springframework.security.access.prepost` in `application`, nothing else from security.

## Open questions

1. Permissions computed from the role on each request, or stored in the JWT?
2. Does `PLATFORM_ADMIN` also manage feature flags (ADR 0006)?
3. Bootstrap: the first `PLATFORM_ADMIN` from configuration, like the bootstrap admin?
4. `PLATFORM_ADMIN` "cannot edit", yet it is now the only role that creates admins (decision below): add a `user:create-admin` permission to it, or give that power to another role?

## Decided so far (2026-12-26)

- **Only a platform admin creates admins.** Today `SecurityConfig` lets every `ADMIN` call `POST /api/v1/users` with role `ADMIN`, so a property admin can create other admins. User decision, accepting the proposal "only a platform admin can create admins": "i agree with all". Until `PLATFORM_ADMIN` exists, that gap stays open.
- **A property admin creates only tenant accounts**, through tenant registration (feature 22), never through `POST /api/v1/users`.
- **One role per user** stays: an `ADMIN` account cannot also be a tenant.

## Decision

Decided on 2026-12-26 by Claude on the user's instruction ("what happen here, let me know and decide now"). Stays a draft until the user has seen the adversarial review and accepts it.

**P3: `@PreAuthorize` on the application services with an `@access` permission bean**; URL rules only separate public from authenticated paths.

1. Permissions are computed from the role on each request, not stored in the JWT, so a change of permissions applies without a new login.
2. `PLATFORM_ADMIN` reads every account, property and bill. It changes nothing except: creating admins (`user:create-admin`), resetting passwords (`user:password-reset`, `credentials:send`) and setting feature flags (`feature-flag:manage`). These are the only exceptions to feature 5 AC2.
3. The first `PLATFORM_ADMIN` comes from configuration, like the bootstrap admin.
4. `ADMIN` stays the name of the property admin's role.
5. Someone else's data keeps answering 404, not 403, so ids cannot be probed. The ownership check therefore stays able to answer "not found"; `@PreAuthorize` alone would answer 403.

To verify before building: an `@access` bean returning `Mono<Boolean>` inside `@PreAuthorize` on Spring Security 7. If it does not work, ownership stays in the finder components and `@PreAuthorize` only checks authorities.

Rejected: P1 (cannot express ownership), P2 (handlers only see `ServerRequest`), P4 (not the annotations the user asked for).

## Consequences

- The application layer depends on `org.springframework.security.access.prepost` only; the ArchUnit rule allows exactly that package.
- A property admin can no longer create admins, which closes the gap described above.
- The scheduler has no logged-in user, so the use cases it calls must not require a permission.
