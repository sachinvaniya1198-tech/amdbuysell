# Contributing to AmdBuySell

## Workflow
1. Open or pick an issue; comment that you are working on it.
2. Branch from `main`: `feature/<short-name>`, `fix/<short-name>`, `docs/<short-name>`.
3. Use [Conventional Commits](https://www.conventionalcommits.org): `feat: add price alerts`, `fix: crash on empty chat`.
4. Keep PRs small. Fill in the PR template. CI (build + unit tests) must pass.
5. One approval from a CODEOWNER is required to merge (squash merge).

## Code standards
- Kotlin official style, 120 columns (`.editorconfig`). UI state flows down, events flow up (unidirectional).
- ViewModels never touch Android `Context`; repositories return `Result<T>` or `Flow<T>`.
- Business rules go into `core/` as pure functions with unit tests.
- No secrets in git. Use `local.properties` / GitHub Actions secrets.
- Accessibility: every icon has a `contentDescription`; touch targets ≥ 48dp.

## Tests
`./gradlew testDebugUnitTest` must pass. New logic needs tests; new screens need an entry in `docs/TEST_PLAN.md`.

## Adding a locality or category
Edit `core/Constants.kt`, add/adjust a test if behaviour changes, update `docs/DATA_MODEL.md` if a new field is needed.
