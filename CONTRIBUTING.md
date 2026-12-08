# Contributing

Thanks for helping! This project is developed by humans and AI coding agents alike; both follow
the same rules in [AGENTS.md](AGENTS.md) (commands, architecture, conventions, pitfalls).

## Workflow
1. Open an issue with the bug or feature template; describe the goal and acceptance criteria.
2. Create a branch from `main`, implement the change with tests, run `./gradlew ktlintFormat`.
3. Run the full check: `./gradlew assembleDebug test lintDebug ktlintCheck detekt`.
   The license check of the runtime dependencies (Licensee) runs as part of `assembleDebug`; run it alone with
   `./gradlew :app:licenseeAndroidRelease`.
4. Open a pull request; the template contains the checklist. CI must be green before merging.

Design decisions are documented in [docs/adr/](docs/adr/); user-visible changes go into
[CHANGELOG.md](CHANGELOG.md).

## License of contributions
This project is licensed under the [Apache License 2.0](LICENSE). By submitting a contribution you agree
that it is licensed under the same terms (inbound = outbound), as described in section 5 of the license.
Do not contribute files under other licenses; the Bluetooth SIG data in `data/src/main/assets/sig/` is
the only third-party exception (see [NOTICE](NOTICE)).

## Setup
- JDK 17+ and the Android SDK (Android Studio, or `scripts/setup-android-sdk.sh` on Linux).
- Open the project folder in Android Studio, or use the Gradle wrapper (`./gradlew`).

## Working with Claude
- **Claude Code** (local or cloud) reads `CLAUDE.md` / `AGENTS.md` automatically. Recurring tasks
  are available as skills: `/add-language`, `/update-sig-db`, `/release`.
- **On GitHub**: mention `@claude` in an issue or pull request comment. Claude answers, or implements
  the request on a branch and opens the pull request itself (configured in `.github/workflows/claude.yml`),
  so CI checks it right away; merging stays with you. One-time setup by a repository admin:
  1. Install the [Claude GitHub App](https://github.com/apps/claude) on this repository
     (check under <https://github.com/settings/installations> whether it already is).
  2. Add a repository secret under *Settings → Secrets and variables → Actions → New repository secret*:
     - `CLAUDE_CODE_OAUTH_TOKEN` – uses a Claude subscription; create the token with `claude setup-token`
       in the Claude Code CLI (`npm install -g @anthropic-ai/claude-code`), or
     - `ANTHROPIC_API_KEY` – an API key from console.anthropic.com (usage-based billing).

  Alternatively, `/install-github-app` in the Claude Code **CLI** (terminal) does both steps
  interactively; it is not available in the desktop app, on the web or in cloud sessions.

### Automatic pull request review
Every non-draft pull request from this repository (human, Claude or Dependabot) is reviewed by Claude
when it is opened, reopened or marked ready for review (`.github/workflows/claude-review.yml`, rules in
`.github/prompts/pr-review.md`, ADR 0011). Fork pull requests and drafts are skipped. Claude posts one
summary comment (updated on re-review), inline comments for concrete findings and a label:

| Label | Meaning |
|---|---|
| `review: approve` | ✅ Approval recommended: no blocking findings, tests present, CI green |
| `review: minor-changes` | 💬 Approval recommended after minor changes (🟡/🔵 findings only) |
| `review: changes-needed` | ❌ Changes needed: a 🔴 blocking finding or CI red |

This is a recommendation only; a human approves and merges. Re-review on demand: comment `@claude review`.
Dependabot runs cannot see normal repository secrets: store `CLAUDE_CODE_OAUTH_TOKEN` additionally under
*Settings → Secrets and variables → Dependabot*; without it, Dependabot pull requests are skipped.
A pull request that changes `claude-review.yml` is not reviewed by the workflow itself.

## Dependencies
Versions are managed centrally in `gradle/libs.versions.toml`. Dependabot opens weekly update
pull requests; merge them when CI is green.
