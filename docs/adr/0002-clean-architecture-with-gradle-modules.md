# 0002. Clean Architecture with Gradle modules

- Status: Accepted
- Date: 2026-12-06

## Context
The first version kept scanning, business rules and drawing in a few large classes. The business
rules (smoothing, distance estimation, identification, filters) should be testable without Android,
and the Bluetooth APIs should be replaceable by fakes in tests.

## Decision
We split the code into three Gradle modules with dependencies pointing inwards:
`:domain` (pure Kotlin: models, rules, use cases, ports), `:data` (Android adapters implementing the
ports) and `:app` (presentation, UI and composition root). The `:konsist-test` module enforces the
dependency rule on the source code.

## Consequences
- Domain logic runs in fast plain JUnit tests; Android dependencies cannot creep into it (the domain
  module does not even have the Android SDK on its classpath).
- Adding a feature usually touches several modules (model, use case, adapter, presentation).
- Mapping between Android types and domain models is explicit code in `:data`.
