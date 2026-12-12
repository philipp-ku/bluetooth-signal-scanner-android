# CLAUDE.md

The project guidance for all coding agents lives in AGENTS.md:

@AGENTS.md

## Claude Code specifics
- Skills in `.claude/skills/` cover recurring tasks: `/add-language`, `/update-sig-db`, `/release`.
- `.claude/settings.json` pre-approves the build, test and read-only git commands of this project.
- Branch names follow the convention in AGENTS.md (`<type>/<topic>`), also in cloud sessions: if the
  session was given a generated branch name (e.g. `claude/zen-goldberg-petf4q`), create and push a
  descriptive branch instead. If pushing is restricted to `claude/` branches, use `claude/<type>-<topic>`.
- In cloud sessions without an Android SDK, run `scripts/setup-android-sdk.sh` first
  (needs network access to dl.google.com).
