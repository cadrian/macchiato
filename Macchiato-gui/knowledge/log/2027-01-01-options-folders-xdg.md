---
type: Log
title: "2027-01-01 — Options Folders XDG directory entries"
description: "Expanded Tools > Options > Folders with the NWC directory set, XDG defaults, and Song Files dialog wiring."
---

**Status: DONE — 2027-01-01**

Plan: `plans/completed/2027-01-01-gui-options-directories.md`.

# Changes

- Added `ApplicationDirectories` resolving XDG config, data, and state
  directories with Windows `%APPDATA%`/`%LOCALAPPDATA%` fallbacks.
- Extended `ApplicationOptions` with Song Files, Midi Files, Templates,
  Backup Files, Config Files, and Auto Save/Recovery folder keys, defaults,
  getters/setters, and invalid-path fallback; kept existing Instrument Trees
  and Object Plugins compatibility.
- Reworked `FoldersOptionsPanel` to show all eight NWC directory entries in
  order with Browse buttons.
- Initialized `ApplicationContext.currentDirectory` from the configured Song
  Files folder when it exists, falling back to `user.home`.
- Updated the Options OK handler so changing Song Files applies immediately to
  the next Open/Save dialog.
- Updated the public wiki Options page with the directory list and XDG paths.

# Verification

- `TestApplicationDirectories`: 4 tests, 0 failures.
- `TestApplicationOptions`: 11 tests, 0 failures.
- Full `./ci.sh`: BUILD SUCCESS.
