# Feature 5 — platform-admin-permissions

**As a** platform admin, **I want** to see every account, property and bill without being able to change them, **so that** I can support users without risking their data.

## Acceptance Criteria
- AC1: Given I am signed in as PLATFORM_ADMIN, when I read users, properties, bills or billing periods of any property, then I get the data.
- AC2: Given I am signed in as PLATFORM_ADMIN, when I call any create, update, delete, upload or status-change endpoint, then it is rejected with 403 and nothing changes.
- AC3: Given I am signed in as ADMIN (property admin), when I read or change data of a property I do not administer, then it is rejected (404) and nothing changes.
- AC4: Given I am signed in as TENANT, when I call an admin or platform-admin endpoint, then it is rejected with 403.
- AC5: Given a JWT with a role that no longer exists, when I call any endpoint, then it is rejected with 401.

## Technical notes
- New `Role.PLATFORM_ADMIN`; `ADMIN` stays the property admin (rename optional, out of scope).
- `@EnableReactiveMethodSecurity`; `@PreAuthorize` on application services with a permission bean (`@access.managesProperty(#command.propertyId())`), per ADR 0007 option P3; URL rules in `SecurityConfig` only for authenticated / public paths.
- Permissions per role as in ADR 0007 (`user:read`, `property:read`, `bill:read`, `user:password-reset`, `credentials:send` for PLATFORM_ADMIN).
- Ties to `odd/tasks/web-app-and-access-control.md` S5, S8, T1.

## Out of scope
Feature flags (ADR 0006); renaming `ADMIN` to `PROPERTY_ADMIN`.

## Definition of Done
Project-level Definition of Done applies (`definition-of-done.md`). Additional for this feature:
- [ ] ADR 0007 accepted before implementation
- [ ] `docs/flows/access-control.md` with the permission matrix per role
