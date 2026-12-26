---
description: Run the test suite (or a given test class) and summarize the results
argument-hint: "[test class or pattern]"
allowed-tools: Bash(./gradlew:*), Read, Grep, Glob
---

Run the tests of this project.

1. If `$ARGUMENTS` is empty, run `./gradlew test`. Otherwise run `./gradlew test --tests "$ARGUMENTS"`.
2. Keep output short: show only the summary and failing tests (use `--console=plain` and tail the output).
3. For each failure, read the report under `build/test-results/test/` and the related source, then report:
   - `TestClass#method — cause — likely fix (file:line)`
4. Do not change any code unless the user asks. End with: total, passed, failed, skipped.
