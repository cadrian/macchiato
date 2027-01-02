---
type: Rule
title: "Macchiato-gui — Build Gotchas"
description: "Build, run, packaging, and release commands for Macchiato-gui, including Maven gotchas and artifact paths."
---

# Build and Run

## Build

```bash
# Build entire project
mvn clean install

# Build only Macchiato-gui
mvn -pl Macchiato-gui clean compile

# Run
mvn -pl Macchiato-gui exec:java -Dexec.mainClass="net.cadrian.macchiatogui.MacchiatoGui"
```

## Run Scripts

```bash
./bin/gui.sh        # Linux/Mac script to run the GUI
./bin/compile.sh    # Compile script
./bin/pkg.sh [ver]  # Core Macchiato Debian package (optional release version)
```

---

# Packaging

Requirements:

- Git submodules initialized: `git submodule update --init --recursive`
  (Bravura and SMuFL font resources are needed by `stage-app.sh`).
- JDK 21 and Maven. AppImage also needs JDK 21 `jlink`; the system default
  `java` may be newer, so the script locates a JDK 21 explicitly.
- Linux `nsis` (`makensis`), `unzip`, `curl`, `sha256sum` for the Windows
  installer.
- Debian packaging tools for `bin/pkg.sh`: `debhelper`, `devscripts`,
  `default-jdk`, `maven-debian-helper`, `maven-repo-helper`,
  `liblogback-java`, `libslf4j-java`, `junit4`.

## Shared staging

`packaging/common/stage-app.sh [output-dir]` runs a clean Maven `package` for
`Macchiato` and `Macchiato-gui` (tests skipped) and stages:

- `Macchiato-gui-<version>.jar`
- `Macchiato-<version>.jar`
- all runtime dependency jars

The default output is `Macchiato-gui/target/package/app/lib`. Both GUI
packagers call this script. Because it runs Maven `clean`, it deletes other
outputs under `Macchiato-gui/target/package/`; copy a finished artifact before
building the next package.

## Linux AppImage

```bash
./packaging/linux/build-appimage.sh [version]
```

- Output:
  `Macchiato-gui/target/package/appimage/Macchiato-<version>-x86_64.AppImage`.
- Version defaults to the staged GUI jar version; otherwise pass a version or
  set `VERSION`.
- Builds a minimal JDK 21 `jlink` runtime, assembles the AppDir with `AppRun`,
  desktop entry, icon, and `COPYING`, then runs pinned appimagetool 1.9.1
  (cached under `~/.cache/macchiato-packaging`) with
  `APPIMAGE_EXTRACT_AND_RUN=1 --no-appstream`.
- appimagetool needs network access the first time to download its
  continuous type2 runtime.
- If FUSE is unavailable, launch with `APPIMAGE_EXTRACT_AND_RUN=1`.

## Windows installer (cross-built on Linux)

```bash
./packaging/windows/build-installer.sh [version]
```

- Output:
  `Macchiato-gui/target/package/windows/Macchiato-<version>-windows-x64-setup.exe`.
- Downloads and SHA-256 verifies pinned Temurin 21 Windows x64 JRE into
  `~/.cache/macchiato-packaging`, then compiles `macchiato.nsi` with
  `makensis`.
- No Wine, WiX, Windows JDK, or Windows-native tool is required.
- Installer details and the manual Windows acceptance checklist are in
  `packaging/windows/README.md`.

## Core Debian package

```bash
./bin/pkg.sh [version]
```

- `bin/pkg.sh` preserves the existing Debian packaging for the core `Macchiato`
  MIDI filter (`Macchiato/pom-debian.xml`, `Macchiato/debian/`).
- With no version it behaves as before. With a version argument (or
  `DEB_VERSION` env), it rewrites only the staged `Macchiato.deb` copy's
  `pom-debian.xml` and `debian/changelog` to `<version>-1`; tracked source
  files are untouched.
- Outputs `macchiato_<version>-1_all.deb` and
  `libmacchiato-java_<version>-1_all.deb` in the repository root.

## Release workflow

`.github/workflows/release.yml` is manual-only (`workflow_dispatch`):

- Inputs: `version` (required) and `publish` (default `false`).
- `publish=false`: builds and verifies everything, writes `SHA256SUMS`, and
  reports real artifact paths/sizes without creating a tag or release.
- `publish=true`: validates no existing `v<version>` tag/release and no
  `-SNAPSHOT` suffix, then creates the tag/release at the selected commit with
  `gh release create --target "$GITHUB_SHA" --generate-notes`.
- GitHub-only job guard; keep the shared `ci.yml` and `pmd.yml` portable for
  Gitea.
- No tag-push trigger exists, so development tags do not publish releases.
