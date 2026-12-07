# 0009. Import-based layer check in architecture tests

- Status: Accepted
- Date: 2026-12-06

## Context
The architecture tests use Konsist. Its layer assertion (`assertArchitecture`) did not report
deliberately introduced violations in this project (presentation → ui, domain → presentation),
so it gave false confidence.

## Decision
The dependency rule is checked by our own test on the imports of each file
(`LayerDependencyTest.layers only depend inwards`); Konsist is still used to read the source code
and for the other rules. Every rule was verified by introducing a violation and seeing the test fail.

## Consequences
The check is simple and transparent, and also reports unused imports across layers. Fully qualified
references without import are not detected (rare; reviews and the module boundaries cover them).
When upgrading Konsist, `assertArchitecture` can be re-evaluated with the same mutation check.
