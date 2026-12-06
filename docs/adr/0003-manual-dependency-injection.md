# 0003. Manual dependency injection

- Status: Accepted
- Date: 2026-12-06

## Context
The app has one screen and about a dozen objects to wire. DI frameworks (Hilt, Koin) add build
time, generated code and concepts to learn.

## Decision
We inject all dependencies through constructors and wire them by hand in `di/AppContainer`,
the composition root, owned by `BtSignalApplication`.

## Consequences
The object graph is plain, readable Kotlin and easy to replace in tests. If the app grows to many
screens with different lifecycles, a framework should be reconsidered in a new ADR.
