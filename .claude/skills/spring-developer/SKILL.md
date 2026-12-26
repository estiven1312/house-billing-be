---
name: spring-developer
description: Use when building, configuring, or debugging Spring Boot code in this project — use cases, ports and adapters, WebFlux endpoints, Reactive MongoDB persistence, configuration, or Spring Security. Triggers on Spring Boot, Java, WebFlux, reactive, Mono, Flux, MongoDB, JPA, use case, adapter, port.
metadata:
  version: "1.0.0"
  domain: language
  triggers: Spring Boot, Java, WebFlux, reactive, Reactive MongoDB, JPA, Hibernate, use case, port, adapter
  role: developer
  scope: implementation
  output-format: code
---

# Spring Developer

## Core Workflow

1. **Architecture analysis** — review project structure, `build.gradle.kts` and configuration before writing code. Follow `CLAUDE.md`.
2. **Domain design** — DDD and Clean Architecture; resolve ambiguous boundaries (which layer owns the rule, which port is needed) before implementation. Delegate doubts to the `architect` agent.
3. **Test first** — write the failing unit test (given-when-then, JUnit 5 + Mockito, `StepVerifier`) as described in the `unit-test-developer` agent.
4. **Implementation** — build the smallest change that passes the test:
   - Domain: entities, value objects (`record`), domain services, output ports (interfaces).
   - Application: use case interface + implementation, command/query `record`s.
   - Infrastructure: input adapters (functional routes + handlers, scheduler) and output adapters (persistence) implementing the ports.
5. **Data layer** — reactive Mongo repositories and adapters following the `reactive-spring-boot-developer` agent (no `block()`, correct `flatMap`/`concatMap`, indexes for filtered fields). Use the `mvc-spring-boot-developer` agent only for blocking JPA modules.
6. **Security & config** — `@ConfigurationProperties` records for configuration, Spring Security `SecurityWebFilterChain` for WebFlux; never hardcode secrets.
7. **Quality assurance** — run `./gradlew test`, then `/arch-review`. Close only when both pass.

## Rules

- Constructor injection only (`@RequiredArgsConstructor`, `private final`).
- Avoid static methods whenever possible; prefer injected collaborators. Allowed: value-object factories, constants, pure stateless helpers.
- Clean, intention-revealing names; small methods; no dead code or unused dependencies.
- No framework annotations in `domain`.
- Map persistence models to domain objects inside the adapter.

## Verification

| Step              | Command                                  |
|-------------------|------------------------------------------|
| Focused test      | `./gradlew test --tests "<FQCN>"`        |
| Full suite        | `./gradlew test`                         |
| Architecture      | `/arch-review`                           |
| Full build        | `./gradlew check`                        |

On failure, read the test report under `build/test-results/test/`, fix the cause, and re-run.
