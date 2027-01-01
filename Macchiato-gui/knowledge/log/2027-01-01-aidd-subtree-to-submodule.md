---
type: Log
title: "2027-01-01 — Replace AIDD subtree with git submodule"
description: "Converted AIDD from a committed git subtree to a main-tracking git submodule and updated the update script and mandatory startup instructions."
---

**Status: DONE — 2027-01-01**

# Changes

- Removed the tracked `AIDD/` subtree (5,389 files) from the index/worktree
  and added `AIDD` as a git submodule of
  `https://github.com/ai-driven-dev/framework.git`, tracking `main`
  (initial gitlink: `5bf007dab3eba780be20ff72f477c26607398f53`,
  `aidd-context-v2.13.0`).
- `.gitmodules` now declares the `AIDD` submodule with `branch = main`.
- Rewrote `update_aidd.sh`:
  - `git submodule update --init --remote --recursive AIDD` pulls latest
    upstream `main` changes;
  - stages only the updated `AIDD` gitlink with `git add -- AIDD`;
  - prints a warning to stderr with `git submodule status AIDD` when staged
    changes exist, and never commits.
- Updated `AGENTS.md`, `Macchiato/AGENTS.md`, and `Macchiato-gui/AGENTS.md`
  with the submodule bootstrap prerequisite
  (`git submodule update --init --recursive`) before reading
  `AIDD/AGENTS.md`; mandatory AIDD instructions otherwise unchanged.
- CI workflows already use `submodules: recursive` where needed
  (`ci.yml`, `release.yml`); `pmd.yml` does not need AIDD.

# Verification

- `git submodule status` shows `AIDD` at the expected upstream commit and the
  two existing font submodules.
- Local `AIDD/AGENTS.md` is present after initialization.
- `update_aidd.sh` runs successfully, stages the gitlink, and warns that staged
  changes are ready for the owner to commit.
- Existing subtree history remains in `.git`; no history rewrite was performed.
- No commit made by the agent.
