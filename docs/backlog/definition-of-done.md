# Definition of Done

Applies to every feature.

- [ ] Every rule has a unit test written first (RED observed), given/when/then; every use case and domain service is tested
- [ ] `./gradlew check` passes
- [ ] Architecture rules hold (`/arch-review`): dependencies point inward, no Spring in the domain
- [ ] Endpoints use functional routes, require the right role, and check data ownership
- [ ] Errors are RFC 9457 ProblemDetail through `ErrorResponseMapper`
- [ ] The request flow is documented in `docs/flows/` in the same commit and listed in `docs/flows/README.md`
- [ ] Architecture decisions are recorded in `docs/decisions/`
- [ ] The ODD feature document `odd/tasks/<feature>.md` is updated, with commits as evidence
- [ ] Commits follow Conventional Commits, with no AI attribution
