---
type: Log
title: "2027-01-01 — GUI packaging phase 4: Windows NSIS cross-build"
description: "Added the Linux-hosted NSIS Windows installer build with a pinned Temurin 21 Windows x64 JRE, installer script, and manual Windows acceptance checklist."
---

**Status: DONE — 2027-01-01**

Plan: `plans/active/2027-01-01-gui-packaging.md` (Phase 4).

# Changes

- Added `packaging/windows/build-installer.sh`:
  - stages the application via `packaging/common/stage-app.sh`;
  - downloads and SHA-256 verifies pinned Temurin JRE
    `OpenJDK21U-jre_x64_windows_hotspot_21.0.13.1_2.zip` into
    `~/.cache/macchiato-packaging`;
  - extracts the JRE, locates the `bin/javaw.exe` root, and runs Linux
    `makensis` with defines for version, staged lib, JRE, icon, COPYING, and
    output file;
  - requires only Linux `nsis`, `unzip`, `curl`, `sha256sum`, JDK 21, Maven;
    no Wine, WiX, or Windows toolchain is invoked;
  - produces `Macchiato-gui/target/package/windows/Macchiato-<version>-windows-x64-setup.exe`.
- Added `packaging/windows/macchiato.nsi`:
  - installs per-machine to `$PROGRAMFILES64\Macchiato` with `lib/`,
    `runtime/`, `macchiato.ico`, `COPYING.txt`, and `uninstall.exe`;
  - creates Start Menu and Desktop shortcuts targeting
    `$INSTDIR\runtime\bin\javaw.exe` with wildcard classpath and Windows AWT
    options, avoiding a console window;
  - writes 64-bit uninstall registry entries under
    `Software\Microsoft\Windows\CurrentVersion\Uninstall\Macchiato`;
  - uninstall removes files, shortcuts, and registry keys.
- Added `packaging/windows/README.md` with build requirements and the manual
  Windows acceptance checklist.

# Verification

- Host lacks the `nsis` package and has no sudo; validation used Debian
  NSIS 3.11-1 binaries extracted to `/tmp/nsis-local` via `PATH` and
  `NSISDIR` (no repo changes). On CI, `apt-get install nsis` is required.
- Built `Macchiato-0.0.1-SNAPSHOT-windows-x64-setup.exe`: 60,039,124 bytes
  (about 58 MB), valid PE32 NSIS installer (`7z` type Nsis, NSIS-3 Unicode).
- `7z l` payload inspection confirms `macchiato.ico`, `COPYING.txt`, all 14
  application/lib jars, and `runtime/bin/javaw.exe` plus the JRE.
- Full `./ci.sh`: 4 (Macchiato) + 716 (Macchiato-gui) + 4 (Macchiato-doc),
  BUILD SUCCESS.
- Manual Windows install/launch/uninstall checklist remains to be performed on
  Windows before release.
- Note: staging runs Maven `clean package`, so each packaging script deletes
  other outputs under `Macchiato-gui/target/package/`; the release workflow
  must copy each finished artifact before building the next one.
