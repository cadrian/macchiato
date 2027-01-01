---
type: Log
title: "2027-01-01 — GUI packaging phase 2: resource trimming and staging"
description: "Filtered Macchiato-gui resources to referenced fonts and assets, added packaging icon assets, and introduced the shared jar/lib staging script."
---

**Status: DONE — 2027-01-01**

Plan: `plans/active/2027-01-01-gui-packaging.md` (Phase 2).

# Changes

- `Macchiato-gui/pom.xml`: explicit `src/main/resources` includes for
  `application.properties`, `instruments/**`, Bravura OTF files/metadata/OFL
  files, SMuFL `metadata/glyphnames.json`, and `fonts/text/**` (including
  font licenses). This removes unused SMuFL repository docs/media from the
  application jar.
- `Macchiato-gui/pom.xml`: added `maven-dependency-plugin`
  `copy-runtime-dependencies` bound to `package`, copying runtime-scope
  dependencies to `target/dist/lib`.
- Added `packaging/common/stage-app.sh`: checks font submodules, runs a clean
  `package` for `Macchiato` and `Macchiato-gui` with tests skipped, then stages
  the GUI jar, core jar, and all runtime dependency jars into
  `Macchiato-gui/target/package/app/lib` (or an explicit output directory).
  The clean step is required because stale `target/classes` resources
  otherwise remain in the jar.
- Added `packaging/icon/` assets: GPL-compatible `macchiato.svg`, 512x512
  `macchiato.png`, and multi-size `macchiato.ico` for future AppImage and
  Windows installer use.

# Verification

- `packaging/common/stage-app.sh`: staged 14 jars in
  `Macchiato-gui/target/package/app/lib`, total 11 MB; GUI jar dropped from
  27 MB to 4.2 MB and contains only the listed resource assets plus classes
  and Maven metadata.
- Full `./ci.sh`: 4 (Macchiato) + 716 (Macchiato-gui) + 4 (Macchiato-doc),
  BUILD SUCCESS.
- Tests cover font loading, instrument tree, and PDF export after resource
  filtering.
