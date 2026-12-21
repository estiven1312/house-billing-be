# house_bills_be

Backend for managing house bills (properties, tenants, monthly billing periods).

## Stack

- Java 26, Spring Boot 4, Gradle (Kotlin DSL) — use `./gradlew`, never Maven.
- Spring WebFlux + Reactive MongoDB. Lombok.
- Base package: `pe.com.peruapps.house_bills_be`.

## Commands

- Build: `./gradlew build`
- Tests: `./gradlew test` (single class: `./gradlew test --tests "<FQCN>"`)
- Full check: `./gradlew check`

## Layout (Hexagonal / Clean Architecture)

```
domain/          entity, vo, enums, service, port   -> pure Java, no Spring, no infrastructure
application/     use_case (interfaces), service (impls), command, query
infrastructure/  input (functional routes + handlers, scheduler), output (persistence), config
boot/            application bootstrap
```

Dependencies point inward only: `infrastructure -> application -> domain`.
See the `architect` agent for the full rules.

## General Rules

- **Clean names**: intention-revealing, no abbreviations (`tenant`, not `tnt`), no type suffixes in variables (`bills`, not `billList`). Classes are nouns, methods are verbs.
- **Small units**: one responsibility per class and method. Prefer early returns over deep nesting.
- **Avoid static methods** whenever possible: prefer injected collaborators and instance methods so behavior is replaceable and testable. Acceptable exceptions: static factory methods on value objects (`Money.of(...)`), constants, and pure stateless helpers with no dependencies.
- **Immutability first**: prefer `record`s for commands, queries and value objects; `final` fields; no setters on domain entities unless a business operation requires state change.
- **Constructor injection only** (`@RequiredArgsConstructor` + `private final`). No field injection.
- **No dead code**: remove unused imports, fields and injected dependencies.
- **Business rules live in the domain or use case**, never in handlers or adapters.
- **Web layer uses functional routes** (`RouterFunction` + handler classes), never `@RestController`.
- **Fail explicitly**: domain-specific exceptions, no swallowed errors, no `null` returns (use `Optional` / `Mono.empty()`).
- Code, comments, commits and docs in English. Conventional Commits.

## Documentation

- Request flows are documented in `docs/flows/` (sequence diagrams, errors, configuration). **When you change a flow, update its document in the same commit**; add a new document for a new flow and list it in `docs/flows/README.md`.

## Testing

- Every use case and domain service gets unit tests. See the `unit-test-developer` agent.
- Architecture rules are enforced with ArchUnit: run `/arch-review`.

## Agents, commands and skills

| Type    | Name                            | Use for                                              |
|---------|---------------------------------|------------------------------------------------------|
| agent   | `architect`                     | Layer boundaries, ports/adapters, domain design      |
| agent   | `reactive-spring-boot-developer`| WebFlux, Reactive Mongo, Mono/Flux, schedulers       |
| agent   | `mvc-spring-boot-developer`     | Blocking Spring MVC + JPA code                       |
| agent   | `unit-test-developer`           | JUnit 5 + Mockito unit tests                         |
| agent   | `code-reviewer`                 | Review of pending changes                            |
| command | `/test`                         | Run the test suite and summarize failures            |
| command | `/arch-review`                  | Verify architecture rules with ArchUnit              |
| skill   | `spring-developer`              | Spring Boot implementation workflow                  |
