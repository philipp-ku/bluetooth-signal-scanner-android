# 0004. UI built in code with custom views

- Status: Accepted
- Date: 2026-12-04

## Context
The screen is dominated by a live chart, a radar and a list that are redrawn twice per second.
Chart libraries add size and limit the design; Jetpack Compose would add a large dependency set.

## Decision
We build the layout in Kotlin code (`ui/ScanScreen`) and draw chart, radar and list rows as custom
views on a `Canvas`. AndroidX is only used for ViewModel, LiveData and activity results.

## Consequences
- Small APK, full control over drawing and performance, no XML layouts to keep in sync.
- Layout sizes are numbers in drawing code; detekt's `MagicNumber` rule is therefore disabled for `ui/`.
- Accessibility features (content descriptions, font scaling of custom drawings) need explicit work.
