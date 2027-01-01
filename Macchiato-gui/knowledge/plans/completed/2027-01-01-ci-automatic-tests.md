---
type: Plan
title: "CI: Automatic Tests on GitHub and Gitea"
description: "Completed plan running the full Maven test suite on every push and pull request on both public GitHub and private Gitea."
---

# Goal

Run the existing Maven test suite automatically on push and pull request on
both forges: public GitHub (`cadrian/macchiato`) and private Gitea
(`home.cadrian.net/cadrian/macchiato`). Same tests, same outcome, one set of
commands to maintain.

# Verified facts

- Local baseline `mvn -B -pl Macchiato,Macchiato-gui,Macchiato-doc -am test`
  passes: 4 (Macchiato) + 716 (Macchiato-gui) + 4 (Macchiato-doc) tests, ~15 s.
- `.github/workflows/maven.yml` runs `mvn -B package` without submodules and
  without an X display; it fails on a clean runner for two reasons below.
- `Macchiato-gui/pom.xml` declares four `system`-scope dependencies pointing
  at Debian jars (`/usr/share/java/pdfbox2.jar`, `fontbox2.jar`,
  `pdfbox-graphics2d.jar`, `commons-logging.jar`). These paths do not exist on
  standard CI runners.
- The `bravura` and `smufl` fonts are git submodules (pinned `02e8ed2`,
  `ea87abd`); font-dependent tests such as `TestNwcSymbolTranslation` fail
  without them.
- Headless (`DISPLAY` unset): 711 GUI tests pass, 5 `HeadlessException`
  errors in `TestDialogPanels` (dialog construction requires a display).
- Gitea reads `.github/workflows` directly (existing `maven.yml` and `pmd.yml`
  are listed in its Actions tab); no `.gitea/workflows/` copy is needed.
- `public` remote is behind `private`; CI changes activate on GitHub only after
  pushing them to `public`.
- Private Gitea runs on a local Docker Compose server with act_runner
  (two docker runners registered, job network `gitea-net`). `config.yaml`
  only sets `container.network: gitea-net`; labels come from registration.
- Job containers have egress: `git ls-remote` to GitHub and HEAD to Maven
  Central both succeed from a container on `gitea-net`. Actions is enabled
  (defaults, no `[actions]` section in `app.ini`).

# Plan

## 1. Make the build runner-portable

- `Macchiato-gui/pom.xml`: replace the four `system`-scope dependencies with
  normal Maven Central coordinates, same versions:
  - `org.apache.pdfbox:pdfbox:2.0.29`
  - `org.apache.pdfbox:fontbox:2.0.29`
  - `de.rototor.pdfbox:graphics2d:0.43`
  - `commons-logging:commons-logging:1.3.0`

  Remove the `${*.jar.path}` properties and the `additionalClasspathElements`
  in the `exec-maven-plugin` configuration.
  - Tradeoff: loses the "offline, no Maven Central fetch" Debian setup. The
    local `~/.m2/repository` already holds pdfbox 2.0.29 and graphics2d 0.43,
    so local builds stay offline. Add a `debian` profile only if needed.
- CI checkout must initialize the font submodules recursively. Requires the
  private Gitea runner to reach `github.com`; if egress is blocked, mirror or
  vendor the two font repos.

## 2. Single test entry point

- Add `ci.sh` at the repository root: runs `mvn -B -ntp verify`, wrapped in
  `xvfb-run -a` when `DISPLAY` is unset.
- Both forge workflows call `./ci.sh`; commands live in one place.
- Keep `TestDialogPanels` unchanged: Xvfb preserves coverage instead of
  refactoring `ElementDialog` away from `JDialog` or skipping 5 tests.
- Keep the existing GitHub `pmd.yml` as-is; PMD is report-only and outside
  this plan.

## 3. One shared workflow

- `.github/workflows/ci.yml` serves both forges. Triggers `push` and
  `pull_request` on `master`; `actions/checkout@v4` with
  `submodules: recursive`; `actions/setup-java@v4` (Temurin 21, Maven cache);
  install `xvfb`; run `./ci.sh`. Replace `.github/workflows/maven.yml` to avoid
  duplicate builds.
- Stay within the portable subset: no `permissions:`, no SARIF upload, no
  GitHub-only actions. `runs-on:` must match a label advertised by the
  registered Gitea runners (read it from Site Administration -> Actions ->
  Runners before writing the file); the GitHub job uses `ubuntu-latest`. If
  the Gitea label differs, add a job-level `runs-on` strategy matrix or a
  second thin workflow only for the label difference.
- Job containers run on `gitea-net` with verified egress to GitHub and Maven
  Central, so action downloads, font submodules and Maven dependencies all
  work.

## 4. Rollout

- Implement on `master` locally; the owner commits and pushes to `private`
  and `public`. Do not commit or push without explicit instruction.

# Outcome (2027-01-01)

Implemented: `Macchiato-gui/pom.xml` Central deps, root `ci.sh`,
`.github/workflows/ci.yml` replacing `maven.yml`. Gitea exposes
`ubuntu-latest`; the shared workflow runs on both forges. See
`log/2027-01-01-ci-automatic-tests.md`.

# Acceptance

- A push or pull request on either forge runs all three modules' tests and
  reports pass/fail on the commit.
- Local `mvn -B verify` still passes offline with the cached dependencies.
- One workflow file and one `ci.sh`; no forge-specific test logic.
