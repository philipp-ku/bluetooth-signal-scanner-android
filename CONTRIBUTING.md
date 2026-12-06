# Contributing

Thanks for helping! This project is developed by humans and AI coding agents alike; both follow
the same rules in [AGENTS.md](AGENTS.md) (commands, architecture, conventions, pitfalls).

## Workflow
1. Open an issue with the bug or feature template; describe the goal and acceptance criteria.
2. Create a branch from `main`, implement the change with tests, run `./gradlew ktlintFormat`.
3. Run the full check: `./gradlew assembleDebug test lintDebug ktlintCheck detekt`.
4. Open a pull request; the template contains the checklist. CI must be green before merging.

Design decisions are documented in [docs/adr/](docs/adr/); user-visible changes go into
[CHANGELOG.md](CHANGELOG.md).

## Setup
- JDK 17+ and the Android SDK (Android Studio, or `scripts/setup-android-sdk.sh` on Linux).
- Open the project folder in Android Studio, or use the Gradle wrapper (`./gradlew`).

## Working with Claude
- **Claude Code** (local or cloud) reads `CLAUDE.md` / `AGENTS.md` automatically. Recurring tasks
  are available as skills: `/add-language`, `/update-sig-db`, `/release`.
- **On GitHub**: mention `@claude` in an issue or pull request comment. Claude answers, or implements
  the request on a branch and opens a pull request. One-time setup by a repository admin:
  1. Install the [Claude GitHub App](https://github.com/apps/claude) on this repository.
  2. Add the repository secret `CLAUDE_CODE_OAUTH_TOKEN` (create it with `claude setup-token`;
     uses a Claude subscription) or `ANTHROPIC_API_KEY` (API billing):
     *Settings → Secrets and variables → Actions → New repository secret*.

  Running `/install-github-app` in Claude Code does both steps interactively.

## Dependencies
Versions are managed centrally in `gradle/libs.versions.toml`. Dependabot opens weekly update
pull requests; merge them when CI is green.
