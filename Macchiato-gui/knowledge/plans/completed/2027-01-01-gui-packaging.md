---
type: Plan
title: "Macchiato-gui Packaging: Dependency Refresh, AppImage, Windows Cross-Build, GitHub Releases"
description: "Plan to refresh GUI dependencies including PDFBox 3, package the GUI as a Linux AppImage and a cross-built Windows installer while keeping the core Debian package, and publish all artifacts through a manually triggered GitHub workflow."
---

# Goal

Package `Macchiato-gui` for end users on Linux and Windows, refresh its
dependencies to current releases including Apache PDFBox 3, keep the existing
Debian packaging for the core `Macchiato` MIDI filter, and build and publish
versioned artifacts through a manually triggered GitHub workflow.

Requirements:

- Linux GUI: single-file AppImage with a bundled Java runtime.
- Core `Macchiato`: keep the existing Debian package build (`pkg.sh`,
  `Macchiato/pom-debian.xml`, `Macchiato/debian/`).
- Windows: build the package from a Linux machine. No native Windows
  toolchain, no Wine, no WiX requirement on the developer machine.
- GitHub: automated build and distribution started manually from the Actions
  UI. No automatic release on tag push, to avoid creating a stream of tags
  during development.

# Decisions

- **Windows format**: NSIS setup `.exe` built on Linux with `makensis`,
  bundling a pinned Temurin 21 Windows x64 JRE. WiX/MSI cannot be built
  natively on Linux; producing an MSI requires a Windows runner or
  Wine/.NET tooling and breaks the Linux-box build requirement. Revisit MSI
  later only if enterprise deployment explicitly requires it.
- **Release publishing**: manual workflow dispatch only. The workflow does
  not trigger on tag push. It accepts a `version` input and a `publish`
  boolean (default `false`); a build-only run validates packaging, while
  `publish=true` creates the `v<version>` tag and GitHub Release at the
  selected commit.

# Implementation phases

Each phase ends with its verification step. The agent must NEVER commit:
leave each phase's changes in the working tree and report a suggested
one-line commit message for the human owner. Suggested messages are one-line
imperative subjects.

## Phase 1: Dependency refresh and PDFBox 3 migration

- Update parent and GUI POM dependency versions, pin lifecycle plugins,
  migrate `TestPdfExporter` to `Loader.loadPDF`, remove explicit `fontbox`,
  update `gui.sh` exec plugin version, and fix PDFBox 3 documentation
  references.
- Verification: `./ci.sh`; PMD report command.
- Suggested commit message (owner commits): `Update dependencies and migrate PDF export to PDFBox 3`

## Phase 2: Packaging preparation and jar trimming

- Add explicit GUI resource includes, create the `packaging/` directory and
  icon assets, and establish the shared jar/lib staging layout. Verify fonts,
  instrument library, and PDF export still work after resource filtering.
- Verification: `./ci.sh`; inspect packaged jar contents and size.
- Suggested commit message (owner commits): `Prepare packaging layout and trim GUI jar resources`

## Phase 3: Linux AppImage

- Add `packaging/linux/build-appimage.sh`: build jars and runtime deps,
  create the JDK 21 `jlink` runtime, assemble the AppDir with `AppRun`, desktop
  entry, and icon, run pinned `appimagetool`, and produce the versioned
  AppImage.
- Verification: build locally; launch under Xvfb without system Java, load
  fonts, and export a PDF.
- Suggested commit message (owner commits): `Add Linux AppImage build for Macchiato-gui`

## Phase 4: Windows NSIS cross-build

- Add `packaging/windows/macchiato.nsi` and `build-installer.sh`: stage jars,
  download and checksum-verify the pinned Temurin 21 Windows x64 JRE, build
  the setup `.exe` with Linux `makensis`, and define the manual Windows
  acceptance checklist.
- Verification: build on Linux with no Wine/WiX/Windows tools; inspect
  payload and installer output. Manual Windows check follows before release.
- Suggested commit message (owner commits): `Add Linux-hosted Windows NSIS installer build`

## Phase 5: Manual GitHub release workflow

- Add `.github/workflows/release.yml` with `workflow_dispatch` inputs
  `version` and `publish` (default `false`), guard for GitHub-only execution,
  version staging, tests, AppImage/Windows/Debian builds, checksums, and
  `gh release create` only when `publish=true`. Preserve the core Debian
  package build and verify its release-version handling.
- Verification: workflow YAML review; local package commands; run a
  `publish=false` dispatch and confirm no tag/release is created.
- Suggested commit message (owner commits): `Add manual GitHub release workflow for packaged artifacts`

## Phase 6: Documentation and knowledge export

- Update `rules/build-gotchas.md`, `rules/ci.md`,
  `architecture/printing-and-page-layout.md`, `reference/file-locations.md`,
  and `README.md`. Append the dated implementation log, update its `_index.md`,
  and run `bin/export_doc.sh`.
- Verification: export succeeds; review generated HTML links and content.
- Suggested commit message (owner commits): `Document packaging and release workflow`

# Verified facts

- Current dependencies:
  - Parent POM: `slf4j-api 2.0.17`, `logback-classic 1.5.18`, `junit 4.13.2`,
    PMD `7.13.0`, `maven-pmd-plugin 3.26.0`.
  - `Macchiato-gui/pom.xml`: PDFBox `2.0.29`, `fontbox 2.0.29`,
    `graphics2d 0.43`, `commons-logging 1.3.0`, FlatLaf `3.7.1`,
    Gson `2.13.1`, LuaJ `3.0.1`, `exec-maven-plugin 3.5.0`.
  - `Macchiato-doc`: Flexmark `0.64.8` (already latest).
- Lifecycle plugins are unpinned: effective POM resolves
  `maven-surefire-plugin 2.17`, `maven-jar-plugin 3.1.2`,
  `maven-resources-plugin 3.3.1`, `maven-compiler-plugin 3.13.0`.
- Latest Maven Central versions verified during analysis:
  - PDFBox `3.0.8`, `fontbox 3.0.8` transitive through PDFBox,
    `graphics2d 3.0.5`, `commons-logging 1.4.0`.
  - FlatLaf `3.8.1`, Gson `2.15.0`, LuaJ `3.0.1` (unchanged).
  - SLF4J `2.0.20`, Logback `1.6.10`, JUnit `4.13.2` (unchanged).
  - PMD `7.31.0`, `maven-pmd-plugin 3.28.0`, `exec-maven-plugin 3.8.0`,
    `maven-dependency-plugin 3.11.0`, `maven-surefire-plugin 3.7.0`.
- PDFBox 3 API impact:
  - `PDDocument.load(File)` is removed; only `TestPdfExporter` uses it
    (3 calls). Replace with `org.apache.pdfbox.Loader.loadPDF(File)`.
  - `PdfExporter` uses `new PDDocument()`, `PDType0Font.load(...)`,
    `PDDocument.save(File)`, metadata setters, and `PdfBoxGraphics2D` APIs
    that still exist in PDFBox 3 and graphics2d 3.0.5.
  - `fontbox` becomes transitive; remove the explicit dependency.
  - `commons-logging` is still required by PDFBox 3.0.8.
- Resource size:
  - `Macchiato-gui/target/Macchiato-gui-0.0.1-SNAPSHOT.jar` is 27 MB.
  - `Macchiato-gui/src/main/resources` is 132 MB, mostly unused SMuFL
    repository docs/media from the `smufl` submodule.
  - Referenced font resources total about 5.2 MB.
- No application icon asset exists in the repository.
- Existing Debian packaging only covers the core `Macchiato` module.
- Existing workflows: `.github/workflows/ci.yml` and `pmd.yml`. Gitea reads
  `.github/workflows` directly, so shared workflows must avoid GitHub-only
  features such as `permissions:` and `upload-artifact@v4`.
- README still badges the removed `maven.yml` workflow.

# Dependency refresh and PDFBox 3 migration

Update versions:

| Dependency | Current | Target |
|---|---|---|
| `org.apache.pdfbox:pdfbox` | `2.0.29` | `3.0.8` |
| `org.apache.pdfbox:fontbox` | `2.0.29` | remove (transitive) |
| `de.rototor.pdfbox:graphics2d` | `0.43` | `3.0.5` |
| `commons-logging:commons-logging` | `1.3.0` | `1.4.0` (or drop explicit pin) |
| `com.formdev:flatlaf` | `3.7.1` | `3.8.1` |
| `com.google.code.gson:gson` | `2.13.1` | `2.15.0` |
| `org.luaj:luaj-jse` | `3.0.1` | `3.0.1` (already latest) |
| `org.slf4j:slf4j-api` | `2.0.17` | `2.0.20` |
| `ch.qos.logback:logback-classic` | `1.5.18` | `1.6.10` |
| `junit:junit` | `4.13.2` | `4.13.2` (already latest) |
| `net.sourceforge.pmd:pmd-*` | `7.13.0` | `7.31.0` |
| `maven-pmd-plugin` | `3.26.0` | `3.28.0` |
| `exec-maven-plugin` | `3.5.0` | `3.8.0` |

Tasks:

- Update `pom.xml` and `Macchiato-gui/pom.xml`.
- Pin lifecycle plugins in the parent POM using latest stable releases
  (avoid `4.0.0-beta-*`): at minimum surefire `3.7.0`, plus compiler, jar,
  resources, and dependency plugin versions.
- Update hardcoded `exec-maven-plugin:3.5.0` in `gui.sh` to `3.8.0`.
- Replace `PDDocument.load(...)` with `Loader.loadPDF(...)` in
  `TestPdfExporter`.
- Update stale documentation that mentions Debian jars, PDFBox 2.0.29, and
  graphics2d 0.43:
  - `architecture/printing-and-page-layout.md`
  - `reference/file-locations.md`
  - `rules/ci.md`
  - `PdfExporter` class Javadoc
- Run `./ci.sh` and verify PDF export tests, especially metadata, embedded
  fonts, no image XObjects, landscape/mirrored page numbers, and visible-stave
  filtering.
- Run the PMD report command to check plugin and ruleset compatibility.

# Packaging preparation

## Shrink the GUI jar

Add explicit `<resources>` includes in `Macchiato-gui/pom.xml` so the jar keeps
only runtime assets:

- `application.properties`
- `instruments/general-midi.nwcitree`
- `fonts/bravura/redist/otf/*.otf`
- `fonts/bravura/redist/bravura_metadata.json`
- Bravura license files
- `fonts/smufl/metadata/glyphnames.json`
- `fonts/text/**` including font licenses

Verify all unit tests still pass after resource filtering. The jar should drop
well below 10 MB while keeping all fonts referenced by `MusicFont`,
`ScoreFonts`, and `PdfExporter`.

## Shared packaging layout

Add a `packaging/` directory at the repository root:

```text
packaging/
  icon/
    macchiato.svg
    macchiato.png
    macchiato.ico
  linux/
    build-appimage.sh
  windows/
    macchiato.nsi
    build-installer.sh
```

Use a thin-jar layout rather than shading: stage `Macchiato-gui` jar,
`Macchiato` jar, and runtime dependency jars into a shared `lib/` directory.
Shading would duplicate resources and risk service-file conflicts.

Use Maven `dependency:copy-dependencies` with runtime scope (or a
`maven-dependency-plugin` execution) to collect runtime jars deterministically.
Scripts must run from the repository root and fail fast on missing font
submodules or a non-JDK-21 runtime.

## Application icon

Create a minimal Macchiato icon (simple music-note motif) under
`packaging/icon/` as SVG source, 512x512 PNG for AppImage, and ICO for the
Windows installer/shortcut. Keep the icon license-compatible with GPL and
bundled OFL fonts; do not copy a font glyph into the icon unless its OFL
attribution is included.

# Linux AppImage

`packaging/linux/build-appimage.sh`:

1. Build the application jars and copy runtime dependencies into a staging
   directory.
2. Build a minimal Java runtime with `jlink` from JDK 21:
   - Start with `java.base,java.desktop,java.logging,java.prefs,java.xml`
     (verify exact module set with `jdeps --print-module-deps` and runtime
     launch).
   - Add `jdk.unsupported` only if dependency inspection shows it is needed.
   - Strip debug info, headers, and man pages; compress the runtime image.
   - Use JDK 21 explicitly. The local machine currently has Java 25 as default
     `java`, so the script must locate a JDK 21 via `JAVA_HOME` or explicit
     configuration rather than relying on `PATH`.
3. Assemble `Macchiato.AppDir`:

```text
Macchiato.AppDir/
  AppRun
  macchiato.desktop
  macchiato.png
  .DirIcon
  usr/lib/macchiato/
    Macchiato-gui-<version>.jar
    Macchiato-<version>.jar
    lib/*.jar
    runtime/
```

4. `AppRun` launches the bundled runtime with a wildcard classpath and the
   Linux AWT flags currently used by `gui.sh`; it must set the app directory
   from its own location, not the caller's working directory.
5. Desktop entry: `Name=Macchiato`, `Exec=Macchiato`, `Icon=macchiato`,
   `Categories=AudioVideo;Audio;Music;`, with a meaningful comment.
6. Run pinned `appimagetool` with `ARCH=x86_64` and
   `--appimage-extract-and-run` so FUSE is not required on build machines or
   CI. Generate `Macchiato-<version>-x86_64.AppImage`.
7. Smoke test under `xvfb-run`: verify the AppImage launches, loads bundled
   fonts, and can export a PDF; verify the runtime works without a system Java
   on `PATH` (test with a temporarily empty `PATH` or explicit script check).

Tradeoff: AppImage bundles Java but still relies on desktop system libraries
(X11/Wayland compatibility, GTK, fontconfig, glibc). Build on an older runner
such as `ubuntu-22.04` for compatible glibc. `python3-fonttools` and `lp`
(CUPS) remain optional system tools; PDF export still falls back to vector
outlines when Python font conversion is unavailable.

# Windows cross-build

`packaging/windows/build-installer.sh` and `packaging/windows/macchiato.nsi`:

1. Build the same application jar/lib staging as Linux.
2. Download a pinned Temurin 21 Windows x64 JRE zip from Adoptium, verify its
   SHA-256 checksum, cache it under `target/package-cache`, and extract it
   into the staging directory.
3. Run `makensis` from the Linux `nsis` package. No Wine, no Windows JDK, no
   WiX, no MSI tooling:
   - Install application jars/lib and the bundled JRE.
   - Create Start Menu and optional Desktop shortcuts pointing to
     `javaw.exe` with the wildcard classpath and main class
     `net.cadrian.macchiatogui.MacchiatoGui`.
   - Add uninstaller and Windows Add/Remove Programs registry entries.
   - Use the ICO icon for installer and shortcuts.
   - Produce `Macchiato-<version>-windows-x64-setup.exe`.
4. Build validation on Linux: `makensis` succeeds, payload contains the
   expected jars/JRE, installer size is plausible, and no Windows binary is
   executed.
5. Manual Windows acceptance checklist: install, launch from Start Menu,
   open a score, verify fonts render, save, export PDF, uninstall.

Tradeoffs: NSIS is not MSI, so enterprise GPO/MSI deployment is not covered.
The installer is unsigned unless a code-signing certificate is added later;
Windows SmartScreen may warn. If MSI becomes mandatory, add a separate
`windows-latest` GitHub Actions job with `jpackage`/WiX, accepting that it
cannot run on the Linux developer box.

# Core Debian packaging

Keep `pkg.sh`, `Macchiato/pom-debian.xml`, `Macchiato/debian/`, and the core
launcher script behavior intact. The Debian packages remain
`libmacchiato-java` and `macchiato` for the MIDI filter only.

For release builds, parameterize the Debian version from the release version
without committing temporary edits, or document that the Debian package keeps
its own `0.0.1-SNAPSHOT-1` version until Debian packaging is versioned
separately. Preferred: release script stages the Debian build in a temporary
copy and updates `pom-debian.xml` and `debian/changelog` there.

# GitHub release automation

Add `.github/workflows/release.yml`:

- Trigger: `workflow_dispatch` only. Do not trigger on tag push; tags are
  created only when a manual release is published.
- Inputs:
  - `version` (required string, for example `0.1.0`): used for Maven project
    version, package filenames, tag `v<version>`, and GitHub Release title.
  - `publish` (boolean, default `false`): build and verify packages only when
    false; create tag/release when true.
- GitHub-only workflow; guard with
  `if: github.server_url == 'https://github.com'` and document this exception
  in `rules/ci.md`. Keep `ci.yml` and `pmd.yml` portable for Gitea.
- Single `ubuntu-latest` or `ubuntu-22.04` job to avoid cross-job artifact
  actions that break Gitea compatibility:
  1. Checkout with `submodules: recursive`.
  2. Set up Temurin JDK 21 with Maven cache.
  3. Install CI and packaging packages: `xvfb`, X11 runtime libs, fonts,
     `python3-fonttools`, `debhelper`, `maven-debian-helper`,
     `maven-repo-helper`, `liblogback-java`, `libslf4j-java`, `junit4`,
     `nsis`, and any `appimagetool` prerequisites.
  4. Validate the `version` input and fail early if `v<version>` already
     exists on the remote when `publish=true`; refuse to overwrite an
     existing tag or release.
  5. Set the Maven project version in the build workspace before packaging
     (`mvn versions:set -DnewVersion=<version> -DgenerateBackupPoms=false`),
     without committing.
  6. Run `./ci.sh`.
  7. Build the Linux AppImage, core Debian packages via `pkg.sh`, and Windows
     NSIS installer.
  8. Generate `SHA256SUMS` over all release assets.
  9. When `publish=true`, create the `v<version>` tag and publish the GitHub
     Release in one step with `gh release create "v<version>" --target
     "$GITHUB_SHA" --generate-notes`, uploading the AppImage, Debian
     packages, Windows installer, and checksums. When `publish=false`, stop
     after verification and report built artifact paths/sizes; do not create
     tags or releases.
- Workflow needs `permissions: contents: write` for tag/release creation;
  this is intentionally not part of the shared Gitea workflows.
- Update README badge from `maven.yml` to `ci.yml` and add a short
  download/install section linking to GitHub Releases.

# Documentation and knowledge updates

Update after implementation:

- `rules/build-gotchas.md`: packaging commands for AppImage, Windows
  installer, Debian core, and release dry-run.
- `rules/ci.md`: release workflow, GitHub-only exception, packaging package
  prerequisites, build-once release layout.
- `architecture/printing-and-page-layout.md` and
  `reference/file-locations.md`: PDFBox 3 and packaging paths.
- `README.md`: CI badge and release/download information.
- Append a dated `log/2027-01-01-gui-packaging.md` entry after implementation
  and update `log/_index.md`.
- Keep `_index.md` links current if packaging docs are added as new knowledge
  pages.

# Verification and acceptance

- `./ci.sh` passes all modules with PDFBox 3.
- `TestPdfExporter` passes; manual PDF export produces vector PDF with
  embedded fonts and no raster fallback for EB Garamond.
- Packaged GUI jar is reduced from 27 MB to a small thin jar (unused SMuFL
  docs removed) and still resolves every runtime font.
- `packaging/linux/build-appimage.sh` succeeds locally on Linux with JDK 21
  and produces `Macchiato-<version>-x86_64.AppImage`.
- AppImage launches under Xvfb without system Java, shows the application,
  loads fonts, and exports a PDF.
- `packaging/windows/build-installer.sh` succeeds locally on Linux using only
  `makensis` and a downloaded JRE zip; produces
  `Macchiato-<version>-windows-x64-setup.exe`.
- Manual Windows check: installer installs, Start Menu shortcut launches
  without a console window, app opens and saves a score, PDF export works,
  uninstaller removes files and shortcuts.
- `pkg.sh` still builds the core `libmacchiato-java` and `macchiato` `.deb`
  packages with unchanged scope.
- A manual workflow dispatch with `publish=false` builds and verifies all
  packages without creating tags or releases.
- A manual workflow dispatch with `publish=true` and a version creates the
  `v<version>` tag and a GitHub Release on the selected commit containing
  AppImage, Debian packages, Windows installer, and `SHA256SUMS`. Existing
  tags or releases are never overwritten.
- Pushing ordinary development tags or commits does not trigger publication.
- No Windows-native build dependency is introduced: no Wine, no WiX, no
  Windows JDK on the Linux build path.

# Outcome (2027-01-01)

All six phases implemented and logged:

- Dependencies refreshed (PDFBox 3.0.8, graphics2d 3.0.5, current GUI libraries
  and Maven plugins) with PDFBox 3 migration.
- GUI jar trimmed from 27 MB to 4.2 MB; shared staging script and icon assets
  added.
- Linux AppImage built with JDK 21 `jlink` runtime and pinned appimagetool
  1.9.1; verified launch without system Java and headless PDF export.
- Windows NSIS installer cross-built on Linux from a pinned Temurin 21 JRE;
  payload statically inspected, manual Windows checklist documented.
- Core Debian packaging preserved and extended with optional release-version
  rewriting in `pkg.sh`; versioned build verified locally.
- Manual-only GitHub release workflow added with `publish=false` dry-run path,
  artifact collection, `SHA256SUMS`, and guarded `publish=true` release.

Logs: `log/2027-01-01-gui-packaging-phase-1-dependencies-pdfbox3.md`,
`log/2027-01-01-gui-packaging-phase-2-resources-staging.md`,
`log/2027-01-01-gui-packaging-phase-3-appimage.md`,
`log/2027-01-01-gui-packaging-phase-4-windows-nsis.md`,
`log/2027-01-01-gui-packaging-phase-5-release-workflow.md`,
`log/2027-01-01-gui-packaging-phase-6-docs.md`.

Remaining owner checks before first release: commit/push workflow, run a
GitHub `publish=false` dispatch, perform the manual Windows installer check.

# Risks and tradeoffs

- PDFBox 3 may change PDF rendering or text extraction behavior in tests;
  resolve with targeted migration fixes, not version pinning back to 2.x.
- Logback 1.6 and Gson 2.15 are newer minor lines; if a regression appears,
  fall back to the latest patch of the compatible line and record the reason
  in the log.
- Shrinking jar resources could hide a resource loaded dynamically; the
  verification step must test fonts, instrument tree, and PDF export, not just
  compilation.
- AppImage glibc compatibility depends on the runner image; pin the release
  runner rather than using the newest `ubuntu-latest` blindly.
- Windows installer is unsigned and not MSI; document both limits.
- Bundling a JRE adds package size and third-party notices; include the
  OpenJDK license/notice files and existing font OFL licenses in packages.
- Manual publishing still needs disciplined version input; the workflow
  rejects existing tags/releases so a retry requires a new version or explicit
  manual cleanup, never a silent overwrite.
