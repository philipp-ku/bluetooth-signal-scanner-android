# 0001. Record architecture decisions

- Status: Accepted
- Date: 2026-12-06

## Context
The project is developed with AI coding agents that start each session without memory of earlier
discussions. Decisions that are not written down get rediscovered or accidentally reverted.

## Decision
We record architecturally significant decisions as ADRs in `docs/adr/`, one file per decision.

## Consequences
Agents and contributors can look up the reasons for a design before changing it (referenced from
`AGENTS.md`). Writing an ADR costs a few minutes per decision.
