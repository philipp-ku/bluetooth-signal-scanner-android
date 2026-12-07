# CLAUDE.md

The project guidance for all coding agents lives in AGENTS.md:

@AGENTS.md

## Claude Code specifics
- Skills in `.claude/skills/` cover recurring tasks: `/add-language`, `/update-sig-db`, `/release`.
- `.claude/settings.json` pre-approves the build, test and read-only git commands of this project.
- In cloud sessions without an Android SDK, run `scripts/setup-android-sdk.sh` first
  (needs network access to dl.google.com).
