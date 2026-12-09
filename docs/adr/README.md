# Architecture Decision Records

Short records of architecturally significant decisions: the context, the decision and its consequences.
They explain *why* the code is the way it is, so that nobody (human or agent) reverts a decision by accident.

Format: [Michael Nygard](https://cognitect.com/blog/2011/11/15/documenting-architecture-decisions).
To change a decision, add a new ADR that supersedes the old one and set the old one's status to
"Superseded by ADR-NNNN"; never rewrite history.

| ADR | Decision | Status |
|---|---|---|
| [0001](0001-record-architecture-decisions.md) | Record architecture decisions | Accepted |
| [0002](0002-clean-architecture-with-gradle-modules.md) | Clean Architecture with Gradle modules | Accepted |
| [0003](0003-manual-dependency-injection.md) | Manual dependency injection | Accepted |
| [0004](0004-ui-built-in-code.md) | UI built in code with custom views | Accepted |
| [0005](0005-bundled-bluetooth-sig-database.md) | Bundled Bluetooth SIG database | Accepted |
| [0006](0006-scan-permission-without-neverforlocation.md) | Bluetooth scan permission without `neverForLocation` | Accepted |
| [0007](0007-english-default-language.md) | English as default language | Accepted |
| [0008](0008-offline-robolectric-runtime.md) | Robolectric runtime resolved by Gradle | Accepted |
| [0009](0009-import-based-layer-check.md) | Import-based layer check in architecture tests | Accepted |
| [0010](0010-dependency-license-check-with-licensee.md) | Dependency license check with Licensee | Accepted |
| [0011](0011-automated-pr-review-by-claude.md) | Automated pull request review by Claude | Accepted |
| [0012](0012-pull-based-ui-refresh-on-main-thread.md) | Pull-based UI refresh on the main thread | Accepted |
| [0013](0013-scan-only-while-visible.md) | Scan only while the screen is visible | Accepted |

The overall architecture (context, building blocks, runtime, concepts, risks) is described in
[docs/architecture](../architecture/README.md).

New ADR: copy [template.md](template.md) to `NNNN-short-title.md` and add it to this table.
