---
name: release
description: Prepare and publish a new app release (version bump, changelog, signed APK, git tag, GitHub release). Use when asked to release, publish or ship a new version.
disable-model-invocation: true
---

# Release a new version

Argument: the new version (`major.minor.patch`), or `major`/`minor`/`patch` to derive it from the
current `versionName` in `app/build.gradle.kts` (semantic versioning: `patch` for fixes, `minor`
for features, `major` for breaking changes).

## Preconditions
- Working tree clean, on an up-to-date `main` (`git status`, `git pull --ff-only`).
- `CHANGELOG.md` has entries under "Unreleased". If empty, ask whether to release anyway.

## Steps
1. In `app/build.gradle.kts`: set `versionName` to the new version and increase `versionCode` by 1.
2. In `CHANGELOG.md`: rename "Unreleased" to `## [<version>] - <YYYY-MM-DD>` and add a new empty
   "Unreleased" section above it.
3. Run the full check: `./gradlew assembleDebug test lintDebug ktlintCheck detekt`.
4. Build the release APK: `./gradlew assembleRelease`
   → `app/build/outputs/apk/release/app-release.apk`. Note: release builds are currently signed with
   the debug key (sideloading only); a Play Store release needs a real signing key first.
5. Open a pull request "Release <version>" with steps 1–2; after it is merged, tag the merge commit:
   `git tag -a v<version> -m "Release <version>"` and `git push origin v<version>`.
6. Create the GitHub release with the changelog section as notes and attach the APK as
   `bt-signal-meter-<version>.apk`:
   - `gh api repos/{owner}/{repo}/releases -f tag_name=v<version> -f name=<version> -F body=@notes.md`
   - upload the APK to the returned `upload_url` (`?name=bt-signal-meter-<version>.apk`,
     `Content-Type: application/vnd.android.package-archive`).
7. Report the release URL.
