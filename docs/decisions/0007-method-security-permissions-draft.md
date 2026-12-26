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

Pending.

## Consequences

To fill once decided.
