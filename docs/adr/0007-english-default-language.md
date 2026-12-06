# 0007. English as default language

- Status: Accepted
- Date: 2026-12-06

## Context
The app was written with German texts in `res/values/`. Android uses the default resources for every
language without its own translation, so all non-German users would have seen German.

## Decision
English texts live in `res/values/` (default and fallback), German in `res/values-de/`. The languages
are declared in `locales_config.xml` (per-app language on Android 13+) and limited with
`resourceConfigurations`. Code, comments and documentation are English as well.

## Consequences
- Every translatable string must exist in all languages; `TranslationCompletenessTest` and lint enforce it.
- Adding a language is a documented routine (skill `/add-language`).
- Names from the Bluetooth SIG database remain English in every language.
