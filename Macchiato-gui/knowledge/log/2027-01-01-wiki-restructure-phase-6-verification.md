---
type: Log
title: "2027-01-01 — Wiki restructure phase 6: final verification and handoff"
description: "Verified the restructured wiki and HTML export end to end, fixed nested _index link mapping, and completed the wiki user guide plan."
---

**Status: DONE — 2027-01-01**

Plan: `plans/completed/2027-01-01-wiki-user-guides.md` (Phase 6).

# Verification

- Re-ran `bin/export_doc.sh` after all phases and after moving the plan to
  `plans/completed/`.
- Wiki coverage: 26 rendered wiki pages, all linked from `_Sidebar.md`;
  `Home.html` presents the two-tool landing; `_Sidebar.md`/`_Footer.md` are not
  exported or listed.
- Link checks: 204 wiki Markdown links resolve; 1864 generated HTML internal
  `href`/`src` targets resolve with no missing files; no raw frontmatter
  appeared in exported wiki pages.
- Final full `./ci.sh`: 4 (Macchiato) + 716 (Macchiato-gui) + 5
  (Macchiato-doc), BUILD SUCCESS.

# Fix found during final verification

- `DocExporter.collectFiles` mapped nested `_index.md` files such as
  `log/_index.md` to `log/_index.html` while `exportTree` writes them as
  `log/index.html`, causing a broken link in exported historical plans.
  Fixed the target mapping for any path ending `_index.md` and added a
  regression assertion to `TestDocExporter`.

# Handoff

- Owner should preview the wiki on GitHub and push the wiki repository
  (`private` / `public` remotes) and the main repository as appropriate.
- No commits or pushes made by the agent.
