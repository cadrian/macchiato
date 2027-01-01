---
type: Log
title: "2027-01-01 — GUI packaging phase 3: Linux AppImage"
description: "Added the Linux AppImage build with a bundling JDK 21 jlink runtime, AppRun/desktop entry, icon, and pinned appimagetool."
---

**Status: DONE — 2027-01-01**

Plan: `plans/active/2027-01-01-gui-packaging.md` (Phase 3).

# Changes

- Added `packaging/linux/build-appimage.sh`:
  - locates JDK 21 via `JAVA_HOME` or `/usr/lib/jvm/*21*` (system default
    Java is 25 on this machine);
  - stages the application via `packaging/common/stage-app.sh`;
  - builds a `jlink` runtime with `java.base`, `java.desktop`, `java.logging`,
    `java.naming`, `java.prefs`, `java.scripting`, `java.sql`, `java.xml`,
    stripped debug/headers/man pages and compressed with `zip-6`;
  - assembles the AppDir with jars, runtime, `AppRun`, desktop entry, icon,
    and `COPYING`;
  - downloads appimagetool 1.9.1 with pinned SHA-256 into
    `~/.cache/macchiato-packaging` and runs it with
    `APPIMAGE_EXTRACT_AND_RUN=1 --no-appstream`;
  - produces `Macchiato-gui/target/package/appimage/Macchiato-<version>-x86_64.AppImage`
    (version argument or `VERSION` env, defaulting to the staged jar version).
- Added `packaging/linux/AppRun` and `packaging/linux/macchiato.desktop`.

# Verification

- Built `Macchiato-0.0.1-SNAPSHOT-x86_64.AppImage`: 46,258,680 bytes
  (about 45 MB), valid x86-64 ELF AppImage.
- AppDir contains 14 application/lib jars, the JDK 21 runtime (including
  `legal/`), `AppRun`, desktop entry, icon, and `COPYING`.
- Launched the AppImage with `PATH=/nonexistent` and isolated
  `HOME`/`XDG_*` directories, using the host XWayland display and
  `APPIMAGE_EXTRACT_AND_RUN=1`: process stayed alive until the 8s timeout,
  logged MIDI devices and loaded `general-midi.nwcitree`; fonts were already
  initialized in `ApplicationContext` before those logs. (`xvfb-run` is not
  installed on this machine.)
- Headless PDF smoke test compiled against AppDir libs and run with the
  bundled runtime (`PATH=/nonexistent`, `-Djava.awt.headless=true`) exported
  a valid PDF 1.6 (`SMOKE_OK pages=1`); without `python3` on PATH the expected
  outline fallback path was exercised.
- Full `./ci.sh`: 4 (Macchiato) + 716 (Macchiato-gui) + 4 (Macchiato-doc),
  BUILD SUCCESS.
