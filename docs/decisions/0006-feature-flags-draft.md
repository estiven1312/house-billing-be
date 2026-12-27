# 0006. Feature flags as the product differential

**Status:** Draft
**Date:** 2026-12-25
**Related:** `odd/tasks/web-app-and-access-control.md` (S7), ADR 0003 (AI extraction), ADR 0007 (permissions)

## Context

- User (2026-12-25): "add feature_flag (for example model, downloads, whatsapp sending or email sending, ai analysis and so ) i think the differential should be used with feature:flag."
- Candidate flags: `AI_EXTRACTION` (the model reading bills), `HISTORY_DOWNLOAD`, `WHATSAPP_SENDING`, `EMAIL_SENDING`, `AI_ANALYSIS` (e.g. login-attempt or consumption analysis, ADR 0002).
- "Differential" means some properties (or admins) get a feature and others do not, so a flag must be evaluated **for a context** (property, admin, user), not only globally.
- The web front and a future Flutter app must read the same flags; the backend must enforce them (a hidden button is not a guard).

## Options

| Option | How | Pros | Cons |
|---|---|---|---|
| **F1. Configuration properties** | `features.ai-extraction.enabled: true` in `application.yaml` | trivial, no storage | global only (no per-property differential); a change needs a redeploy |
| **F2. Flags in MongoDB behind a port** | domain `Feature` enum + `FeatureFlagPort.isEnabled(Feature, FeatureContext)`; collection `feature_flags` (`{ _id: feature, enabledByDefault, enabledFor: { propertyIds, adminIds } }`), cached a short time; created by a Flamingock change | per-property / per-admin differential; change at runtime; same stack and patterns; testable through the port | own code (small); an admin screen or script to change flags |
| **F3. OpenFeature API + a provider** | OpenFeature Java SDK in the adapter; provider flagd / Unleash / own Mongo provider | standard API, swap providers later; targeting rules | more moving parts; a flag server (flagd, Unleash) is new infrastructure |
| **F4. Flag library (Togglz, FF4j)** | library with its own store and console | ready-made console | Spring Boot 4 support to verify; ties the code to the library's API |

## Proposal (pending user decision)

**F2**, with the port shaped so F3 can replace the adapter later:

- `domain/enums/Feature`, `domain/vo/FeatureContext(propertyId, userId)`, `domain/port/FeatureFlagPort`.
- Use cases check the flag and fail with a domain `FeatureDisabledException` (→ 403 with a ProblemDetail `type` the front can recognise).
- `GET /api/v1/me/capabilities` returns roles, permissions and the enabled features for the current user, read by web and Flutter.
- Writing flags: `PLATFORM_ADMIN` only? (open question 2).

## Open questions

1. Default when a flag is missing: off (safe) — proposed.
2. Who changes flags: only `PLATFORM_ADMIN` through an endpoint, or a Flamingock change / script for now?
3. Plans (sets of flags: "basic", "pro") now, or flags per property only?

## Decision

Decided on 2026-12-26 by Claude on the user's instruction ("what happen here, let me know and decide now"). Stays a draft until the user has seen the adversarial review and accepts it.

**F2: flags in MongoDB behind `FeatureFlagPort`**, one value per flag and property.

1. A flag without a value uses its global default, and every default is off.
2. `PLATFORM_ADMIN` changes flags through the API; each change records who and when.
3. No plans ("basic", "pro") for now, only flags per property.
4. A call to a disabled feature answers **404** and does not run it. Feature 20 AC3 says so and is newer than the 403 of the proposal above.
5. `GET /api/v1/me/capabilities` returns the active flags per property. A short in-memory cache keeps reads cheap, so a change can take that long to reach every instance.

Rejected: F1 (global only, needs a redeploy), F3 (a flag server is new infrastructure; the port allows it later), F4 (ties the code to a library).

## Consequences

- The backend enforces flags; hiding a button is not a guard.
- An admin screen to change flags is not part of this decision.
- Needs the `PLATFORM_ADMIN` role of ADR 0007 first.
