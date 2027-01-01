---
type: Log
title: "2027-01-01 — GUI packaging phase 6: documentation and knowledge export"
description: "Updated build, CI, printing, locations, README, and plan outcome documentation for the completed packaging workflow, and exported the knowledge HTML."
---

**Status: DONE — 2027-01-01**

Plan: `plans/completed/2027-01-01-gui-packaging.md` (Phase 6).

# Changes

- `rules/build-gotchas.md`: added packaging prerequisites and commands for
  shared staging, Linux AppImage, Windows NSIS cross-build, core Debian
  package versioning, and the manual release workflow.
- `rules/ci.md`: documented `.github/workflows/release.yml` (manual dispatch,
  inputs, validation, `ubuntu-22.04`, artifact collection, checksums,
  published-only tag/release, GitHub-only guard exception), updated local
  checks, and added the release log to Gitea history.
- `architecture/printing-and-page-layout.md`: noted that the GUI jar ships
  only referenced font resources and licenses, and packaged Linux/Windows
  builds bundle that jar with a Java 21 runtime.
- `reference/file-locations.md`: added packaging scripts, icon assets,
  release workflow, core Debian packaging, and packaging docs paths.
- `README.md`: fixed CI badge to `ci.yml`, added download/release section and
  packaging docs link.
- Added outcome section to the plan and moved
  `plans/active/2027-01-01-gui-packaging.md` to `plans/completed/`.

# Verification

- `./bin/export_doc.sh` succeeded and regenerated `docs/html`.
- Reviewed generated active/completed plan listings and updated HTML pages.
