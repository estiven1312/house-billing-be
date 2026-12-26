---
description: Verify Clean/Hexagonal architecture rules with ArchUnit and report violations
allowed-tools: Bash(./gradlew:*), Read, Grep, Glob, Edit, Write
---

Review the architecture of this project with ArchUnit.

1. Check that `com.tngtech.archunit:archunit-junit5` is a `testImplementation` dependency in `build.gradle.kts`. If it is missing, show the exact line to add and ask before modifying the build.
2. Ensure `src/test/java/pe/com/peruapps/house_bills_be/architecture/ArchitectureTest.java` exists. If not, create it with `@AnalyzeClasses(packages = "pe.com.peruapps.house_bills_be", importOptions = ImportOption.DoNotIncludeTests.class)` and these `@ArchTest` rules:
   - `layeredArchitecture().consideringOnlyDependenciesInLayers()` with layers Domain (`..domain..`), Application (`..application..`), Infrastructure (`..infrastructure..`), Boot (`..boot..`):
     - Domain may only be accessed by Application, Infrastructure, Boot
     - Application may only be accessed by Infrastructure, Boot
     - Infrastructure may only be accessed by Boot
   - `domain` must not depend on `org.springframework..`, `org.springframework.data..`, `com.fasterxml..`.
   - `..infrastructure.input..` and `..infrastructure.output..` must not depend on each other.
   - Each sub-package of `..infrastructure.output..` (e.g. `persistence`) must not depend on the other output sub-packages.
   - Classes in `..persistence.model..` must only be accessed from `..infrastructure.output.persistence..`.
   - Classes in `..domain.port..` must be interfaces.
   - `slices().matching("pe.com.peruapps.house_bills_be.(*)..").should().beFreeOfCycles()`.
3. Run `./gradlew test --tests "*ArchitectureTest"`.
4. Report each violation as `rule — offending class -> dependency — suggested fix`, grouped by rule. Do not fix production code unless the user asks.
