---
type: Rule
title: "CI — GitHub and Gitea"
description: "How the shared GitHub/Gitea workflows, runner prerequisites, PMD job, and CI test constraints work in this repository."
---

# Files

- `.github/workflows/ci.yml` — test workflow, used by both public GitHub and
  private Gitea. Gitea reads `.github/workflows` directly; do not add a
  `.gitea/workflows` copy. `ubuntu-latest` exists on both runners.
- `.github/workflows/pmd.yml` — PMD report workflow, same portability rules.
- `.github/workflows/release.yml` — manual-only GitHub release workflow.
  GitHub-only exception: job is guarded with
  `if: github.server_url == 'https://github.com'`, so Gitea reads but skips
  it. Do not use `permissions:` or GitHub-only artifact actions in the shared
  `ci.yml`/`pmd.yml`.
- `bin/ci.sh` — single test entry point used by `ci.yml`: `mvn -B -ntp verify`,
  wrapped in `xvfb-run -a` when `DISPLAY` is unset. Requires `xvfb-run` on
  headless machines.

# Test workflow (`ci.yml`)

- Checkout uses `submodules: recursive` for the `bravura` and `smufl` fonts;
  the Gitea runner needs egress to `github.com`.
- JDK: Temurin 21 via `actions/setup-java@v4` with Maven cache.
- The runner images lack Maven, X11 runtime libs, fonts and `fontTools`. The
  workflow always apt-installs (with `sudo` if present):
  `maven xvfb libxext6 libxi6 libxrandr2 libxrender1 libxtst6 fontconfig
  fonts-dejavu-core python3-fonttools`.
  - Missing X11 libs => AWT `NoClassDefFound ... Could not initialize class`
    for hundreds of GUI tests.
  - Missing `python3-fonttools` => `TestPdfExporter` font conversion exit 1.
- Keep steps to the portable subset: no `permissions:`, no SARIF/artifact
  actions. Gitea act rejects `upload-artifact@v4` (`GHESNotSupportedError`).

# PMD workflow (`pmd.yml`)

- Report-only, matching the parent POM ruleset (`resources/ruleset.xml`).
- `pmd-github-action@v2` fails on Gitea because it uploads artifacts; do not
  reintroduce it. Run Maven directly:
  `mvn -B -ntp -pl Macchiato,Macchiato-gui -am -DskipTests package pmd:pmd`
- `-am ... package` is required so the sibling `Macchiato` artifact exists
  before `Macchiato-gui` resolves it; bare `pmd:pmd` fails with
  `Could not find artifact net.cadrian.macchiato:Macchiato`.
- `pmd.yml` also installs `maven` when missing (runner images lack it).
- Reports land in each module's `target/pmd.xml`; SARIF upload is dropped.

# Release workflow (`release.yml`)

- Trigger: `workflow_dispatch` only; no tag-push trigger. Inputs are `version`
  (required) and `publish` (boolean, default `false`).
- Runs on `ubuntu-22.04` (older glibc for AppImage compatibility) with JDK 21
  via `actions/setup-java@v4`, Maven cache, and apt packages for tests plus
  packaging: X11/fonts/fontTools, `nsis`, Debian packaging toolchain and Java
  libraries, `unzip`, `curl`.
- Validation rejects invalid version syntax, `-SNAPSHOT` when `publish=true`,
  and existing `v<version>` tags/releases.
- Stages the version with `mvn versions:set -DnewVersion=<version>` in the
  workspace (no commit), runs `./bin/ci.sh`, then builds AppImage, Windows NSIS
  installer, and core Debian packages via `bin/pkg.sh <version>`.
- Copies each artifact to `$RUNNER_TEMP/release-assets` before the next build
  because `stage-app.sh` runs Maven `clean`; then writes and verifies
  `SHA256SUMS`.
- `publish=true` creates tag `v<version>` and the GitHub Release at
  `$GITHUB_SHA` with `gh release create --generate-notes` and all assets.
  `publish=false` stops after the checksum verification and artifact listing.
- Needs `permissions: contents: write` for release creation; this is
  intentionally absent from shared workflows.
- Actual workflow dispatch must be run on GitHub by the owner after pushing
  the workflow; local verification covers YAML parsing, version staging,
  versioned Debian builds, and simulated artifact collection/checksums.

# Portability constraints

- `Macchiato-gui` PDF dependencies are normal Maven Central coordinates
  (`pdfbox` 3.0.8 with transitive `fontbox`, `graphics2d` 3.0.5,
  `commons-logging` 1.4.0), not Debian `/usr/share/java` system-scope jars.
  Do not reintroduce system scope.

# Test logging

- `Macchiato-gui/src/test/resources/logback-test.xml` pins root level `warn`
  (same as the `Macchiato` module). Without it, a full run emits ~11 MB of
  DEBUG log; Gitea's SQLite log storage choked on that (run hung after tests,
  marked red after ~18 min). With `warn`, full `./bin/ci.sh` log is ~63 KB.
- Keep test logging quiet in CI; it is infrastructure, not just noise.

# Test timing and layout concurrency

Layout runs asynchronously on `macchiato-layout` and mutates element positions.
Tests must not assume it is finished unless they wait for it:

- Tests that assert positions or cursor placement after an edit must call
  `editor.awaitLayout()` outside the EDT lambda; an `invokeLater` layout
  callback cannot run before the current EDT event returns.
- `StaffEditor.isSelected` maps elements by `elements.indexOf(element)`, never
  by layout position (new elements sit at position 0 until layout applies).
- `ScoreEditor` initializes the cursor with `cursor.restorePosition(..., 0,
  ...)` before `computePreferredSize()`; snapping to element positions while
  the worker is mutating them raced the layout.
- `macchiato.test=true` activates test seams (isolated options, silent MIDI).
  Do not make layout synchronous under it: existing tests depend on async
  timing (cursor/mouse/pointer visibility).
- 9 tests skip on CI by design: Wine-installed NWC plugins and local benchmark
  fixtures are absent there.

# Local checks

- Full test suite: `./bin/ci.sh`.
- PMD: `mvn -B -ntp -pl Macchiato,Macchiato-gui -am -DskipTests package pmd:pmd`.
- Packaging commands and requirements: `rules/build-gotchas.md`.
- Knowledge export after edits: `./bin/export_doc.sh`.

# Gitea server notes

- The private Gitea runs in Docker Compose (`server` service = `gitea`),
  act_runner job network `gitea-net`, label `ubuntu-latest`.
- It uses SQLite; large logs or concurrent load can produce
  `SQLITE_BUSY`/500s. Migrate to PostgreSQL if it recurs.
- History: `log/2027-01-01-ci-automatic-tests.md`,
  `log/2027-01-01-ci-headless-and-selection-fixes.md`,
  `log/2027-01-01-gui-packaging-phase-5-release-workflow.md`, and
  `plans/completed/2027-01-01-ci-automatic-tests.md`.
