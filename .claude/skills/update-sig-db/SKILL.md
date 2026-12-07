---
name: update-sig-db
description: Update the bundled Bluetooth SIG Assigned Numbers database (companies, UUIDs, appearance values) and verify the result. Use when asked to refresh/update the SIG database, company identifiers or Bluetooth name resolution data.
---

# Update the Bluetooth SIG database

The tables in `data/src/main/assets/sig/` are generated from
https://bitbucket.org/bluetooth-SIG/public by the Gradle task `updateSigDatabase`
(`data/build.gradle.kts`). Never edit the TSV files by hand.

## Steps
1. Record the current state: `wc -l data/src/main/assets/sig/*.tsv`.
2. Run `./gradlew :data:updateSigDatabase`. Needs network access to `bitbucket.org`; if the host
   is blocked, stop and report it instead of downloading the data some other way.
3. Check the result:
   - `git diff --stat data/src/main/assets/sig/` – row counts should only grow slightly.
     A large drop means the YAML format changed: inspect the source, fix the parser in
     `data/build.gradle.kts`, and rerun.
   - Spot-check known entries: `grep -P '^004C\t' companies.tsv` (Apple), `grep -P '^FEED\t' member_uuids.tsv` (Tile),
     `grep -P '^00C2\t' appearance.tsv` (Smartwatch).
   - `SOURCE.txt` shows today's date.
4. Run `./gradlew :data:testDebugUnitTest :domain:test :app:testDebugUnitTest`.
5. Commit with a message like `Update Bluetooth SIG database (YYYY-MM-DD)` and the row count
   changes in the body; add an entry to `CHANGELOG.md` ("Unreleased").
