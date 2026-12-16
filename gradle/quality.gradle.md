# Quality gate (`gradle/quality.gradle`)

`gradle/quality.gradle` defines the repository's local pre-push quality gate. It is applied from `build.gradle`, adds the Checkstyle and PMD plugins, and registers tasks that run compilation, tests, lint, static analysis, duplication checks, document checks, change-scope checks, and protected-test checks. Every failure prints an actionable `[quality:<area>]` message with file and line locations where available.

## Entry points

- `gradlew qualityGate` runs all checks and is also invoked by the tracked pre-push hook.
- `gradlew installGitHooks` sets `core.hooksPath` to `.githooks` so the hook is active for this clone.
- Individual verification tasks (`verifyLint`, `verifyPmd`, `verifyDuplication`, `verifyDocBudgets`, `verifyDocDuplicates`, `verifyChangeScope`, `verifyProtectedTests`) can be run on their own while iterating.

## Configuration ownership

Tool configuration lives under `quality/`:

- `checkstyle.xml` and `pmd-ruleset.xml` own lint and static-analysis rules.
- `pmd-baseline.json` grandfathers existing PMD findings; the gate fails on any new finding and only warns about stale entries. Do not add entries to hide new violations.
- `duplication.json` sets the CPD token threshold and scanned directories.
- `doc-budgets.json` sets the default Markdown word ceiling, per-file overrides, duplicate-paragraph detection limits, and cross-file exemptions.
- `change-scope.json` defines the diff base, path allowlist, and changed-file/changed-line budgets.
- `protected-tests.json` lists regression tests that must not be deleted or lose `@Test` methods.

The diff base for scope and protected-test checks resolves in this order: `-Pquality.baseRef`, the `QUALITY_BASE_REF` environment variable, `change-scope.json` `baseRef`, then `fallbackBaseRefs`. A resolved base is compared against `HEAD` via its merge-base.

## Contracts and boundaries

- The script reads configuration through the Gradle project directory and never writes source files; reports go to `build/reports/`.
- Checkstyle, PMD, and CPD tasks are configured with `ignoreFailures = true`, while the `verify*` wrappers inspect their reports and fail with normalized paths and messages. This keeps output concise and consistent.
- `test` logging emits only failures with full stack traces and causes.
- `verifyDocBudgets` and `verifyDocDuplicates` inspect tracked Markdown files only, so new documents must be committed before these checks see them.

## Change notes

The gate was introduced together with `quality/` configuration files and cleanup of existing Checkstyle and PMD findings across the source tree. Keep configuration changes small and justified in review; prefer paying down the PMD baseline over expanding it.
