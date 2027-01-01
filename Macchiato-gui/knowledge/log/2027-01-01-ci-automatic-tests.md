---
type: Log
title: "2027-01-01 — CI automatic tests on GitHub and Gitea"
description: "Added a shared ci.sh and one portable workflow running the full Maven test suite on GitHub and Gitea, and made the build runner-portable."
---

**Status: DONE — 2027-01-01**

Plan: `plans/completed/2027-01-01-ci-automatic-tests.md`.

# Changes

- `Macchiato-gui/pom.xml`: replaced the four `system`-scope PDFBox/fontbox/
  PDFBox-Graphics2D/commons-logging dependencies with Maven Central
  coordinates of the same versions; removed the Debian jar path properties and
  `exec-maven-plugin` `additionalClasspathElements`.
- Added root `ci.sh`: runs `mvn -B -ntp verify`, wrapped in `xvfb-run -a` when
  `DISPLAY` is unset, so the 5 `TestDialogPanels` dialog tests pass on headless
  runners.
- Added `.github/workflows/ci.yml` (replaces `maven.yml`): push and pull
  request on `master`, recursive submodule checkout for the bravura/smufl
  fonts, Temurin 21, Maven cache, installs `xvfb`/`maven` when missing, runs
  `./ci.sh`. Gitea reads `.github/workflows` directly, so one workflow serves
  both forges; `ubuntu-latest` is available on both.
- Verified egress from the private Gitea runner container network
  (`gitea-net`): GitHub reachable for font submodules, Maven Central returns
  200.

# Verification

- `./ci.sh` locally: 4 + 716 + 4 tests, BUILD SUCCESS.
