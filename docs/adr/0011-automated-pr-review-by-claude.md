# 0011. Automated pull request review by Claude

- Status: Accepted
- Date: 2026-12-07

## Context
Pull requests come from humans, Claude and Dependabot. A first quality check against the rules in
`AGENTS.md` (architecture, tests, translations, licenses, security) saves time, but a model must not
decide what gets merged.

## Decision
The workflow `.github/workflows/claude-review.yml` runs `anthropics/claude-code-action` on
`pull_request` (`opened`, `reopened`, `ready_for_review`; not on every push, to limit cost; later
re-reviews via `@claude review`, see `claude.yml`). It posts one summary comment (updated on re-runs),
optional inline comments and a label: `review: approve`, `review: minor-changes`,
`review: changes-needed`. The review is a **recommendation only**: the tool allow list excludes
`gh pr merge` and `gh pr review`, so a human approves and merges.
The instructions live in `.github/prompts/pr-review.md`, read from the base branch so a pull request
cannot alter its own review rules. Drafts and fork pull requests are skipped (no secrets, and no
`pull_request_target`). Dependabot pull requests are reviewed if the token is also a Dependabot
secret; otherwise the job skips cleanly.

## Consequences
Every non-draft pull request gets a consistent first review and a visible label. The review can be wrong;
CI and the human reviewer remain authoritative. It uses subscription/API quota per pull request. The action
rejects a changed workflow file, so a pull request changing `claude-review.yml` is not reviewed by it.
Bot authors (`claude[bot]`, `dependabot[bot]`) cannot be confirmed to have write access, so the workflow sets
`restrict_untrusted_prs: "false"`; this is safe because fork pull requests are skipped by the job's `if:`
condition, so only branches pushed to this repository are reviewed.
