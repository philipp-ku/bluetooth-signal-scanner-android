## What and why
<!-- What does this change do, and why? Link the issue: "Closes #123". -->

## How it was verified
<!-- Tests added or changed; screenshots (app/build/screenshots/) for UI changes. -->

## Checklist
- [ ] `./gradlew assembleDebug test lintDebug ktlintCheck detekt` passes
- [ ] New or changed behavior is covered by tests
- [ ] User-visible texts are in `values/strings.xml` **and** `values-de/strings.xml`
- [ ] Public declarations have KDoc
- [ ] `CHANGELOG.md` updated (section "Unreleased") for user-visible changes
- [ ] ADR added in `docs/adr/` for architecturally significant decisions
- [ ] New/changed runtime dependencies: license check passes, allowlist unchanged (or justified)
