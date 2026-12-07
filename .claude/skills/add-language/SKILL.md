---
name: add-language
description: Add a new UI language (translation) to the app. Use when asked to translate the app, add or support a language, or localize it for a country.
---

# Add a UI language

The app uses Android's standard resources: English in `app/src/main/res/values/` (default and
fallback), each translation in `values-<code>/`. Argument: the language, e.g. `fr` or "French".

## Steps
1. Determine the language code (ISO 639-1, e.g. `fr`; with region only if needed, e.g. `pt-rBR`
   as folder `values-pt-rBR`, `pt-BR` in the locale config).
2. Create `app/src/main/res/values-<code>/strings.xml`:
   - Translate **every** `<string>` and `<plurals>` of `values/strings.xml` **without**
     `translatable="false"`; do not copy untranslatable ones.
   - Keep names, placeholders (`%1$d`, `%1$s`, `%1$.1f`) and their order of meaning; reorder with
     positional placeholders if the grammar requires it.
   - Provide all plural quantities the language needs (e.g. `one`, `few`, `many`, `other`).
   - Keep the double quotes around strings with leading spaces (e.g. `" · %1$d …"`).
   - Escape apostrophes (`\'`), and `<`/`>` as `&lt;`/`&gt;`.
   - Bluetooth product names (AirDrop, Fast Pair, …) stay untranslated.
3. Add `<locale android:name="<code>" />` to `app/src/main/res/xml/locales_config.xml`.
4. Add the code to `resourceConfigurations` in `app/build.gradle.kts`.
5. Add a test like the German ones in `DeviceTextFormatterTest` (`@Config(qualifiers = "<code>")`):
   one description and the plural forms.
6. Add a screenshot test method in `ScreenshotTest` with qualifiers `<code>-w360dp-h780dp-xxhdpi`.
7. Run `./gradlew ktlintFormat` and `./gradlew assembleDebug test lintDebug ktlintCheck detekt`.
   `TranslationCompletenessTest` and lint (`MissingTranslation`) fail on missing strings.
8. Look at `app/build/screenshots/<code>_*.png`: check for truncated or overlapping text.
9. Add the language to the "Languages" table in `README.md` and to `CHANGELOG.md` ("Unreleased").

If unsure about a translation, prefer the wording Android itself uses for that language
(e.g. for "Nearby devices" permission names) and mention open questions in the pull request.
