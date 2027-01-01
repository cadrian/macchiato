---
type: Log
title: "2027-01-01 — GUI packaging phase 5: manual GitHub release workflow"
description: "Added the manual-only GitHub release workflow, versioned core Debian packaging, artifact collection with checksums, and guarded publish flow."
---

**Status: DONE — 2027-01-01**

Plan: `plans/active/2027-01-01-gui-packaging.md` (Phase 5).

# Changes

- Added `.github/workflows/release.yml`:
  - trigger: `workflow_dispatch` only (no tag-push trigger);
  - inputs: required `version`, boolean `publish` default `false`;
  - GitHub-only job guard `github.server_url == 'https://github.com'` and
    `permissions: contents: write`; shared `ci.yml`/`pmd.yml` remain portable;
  - runner `ubuntu-22.04` for older-glibc AppImage compatibility;
  - installs CI/packaging packages: xvfb/X11/fonts/fontTools plus `nsis`,
    `debhelper`, `devscripts`, `default-jdk`, `maven-debian-helper`,
    `maven-repo-helper`, `liblogback-java`, `libslf4j-java`, `junit4`,
    `unzip`, `curl`;
  - validates version format, rejects `-SNAPSHOT` when publishing, and rejects
    existing `v<version>` tags or releases when `publish=true`;
  - stages Maven version with `mvn versions:set -DnewVersion=<version>`,
    runs `./ci.sh`, then builds AppImage, Windows NSIS installer, and core
    Debian packages via `pkg.sh <version>`;
  - copies each artifact to `$RUNNER_TEMP/release-assets` before the next
    package build because `stage-app.sh` runs Maven `clean`;
  - generates `SHA256SUMS`, verifies checksums, and reports artifact sizes;
  - publishes with `gh release create "v<version>" --target "$GITHUB_SHA"
    --generate-notes` only when `publish=true`.
- Updated `pkg.sh` to accept an optional release version argument (or
  `DEB_VERSION` env). The version is validated and applied only to the staged
  `Macchiato.deb` copy: rewrites `pom-debian.xml` project version and
  `debian.originalVersion`, and sets `debian/changelog` first line to
  `<version>-1`. Tracked source files are untouched; no-argument behavior is
  unchanged.

# Verification

- `.github/workflows/release.yml` parsed with PyYAML BaseLoader: only
  `workflow_dispatch` trigger, inputs `version`/`publish` with default `false`,
  8 steps, job guard present.
- `mvn versions:set -DnewVersion=1.2.3 -DgenerateBackupPoms=false` tested in
  a temporary git worktree: root, module parents, and GUI dependency on
  `Macchiato` all updated to `1.2.3`.
- Versioned Debian build `./pkg.sh 9.9.9-test` succeeded; `dpkg-deb -f`
  confirms both `macchiato` and `libmacchiato-java` packages are version
  `9.9.9-test-1`; invalid version `bad;version` is rejected before building.
- Simulated the workflow artifact collection locally with
  `VERSION=9.9.9-test`: built AppImage, Windows setup, and both Debian
  packages, copied to a release-assets directory, generated `SHA256SUMS`, and
  verified all four checksums.
- Actual GitHub `workflow_dispatch` could not be run locally: `gh` is not
  installed in this environment and the workflow must be pushed by the owner.
  Owner should push the workflow and run a `publish=false` dispatch before the
  first `publish=true` release.
