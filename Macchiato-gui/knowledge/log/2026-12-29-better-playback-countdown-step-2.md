---
type: Log
title: "Playback countdown step 2: visibility option and unbounded ticks"
description: "Status: DONE — 2026-12-29 (PlayShowCountdown option, tick-based Start Countdown without a 60 cap)"
---

**Status: DONE — 2026-12-29**

# What changed

- `ApplicationOptions`:
  - removed the upper `60` clamp from `getPlayStartCountdown()` /
    `setPlayStartCountdown()` while still clamping negatives to `0`;
  - added persisted `PlayShowCountdown` (`PlayShowCountdown` key, default
    `true`) with `isPlayShowCountdown()` / `setPlayShowCountdown(boolean)`.
- `MidiOptionsPanel`:
  - Start Countdown spinner is now non-negative and unbounded above;
  - label/tooltip explain the value is a tick count at the first tempo (`0`
    disables the countdown);
  - added “Show countdown” checkbox loaded/saved with Play Options.
- Updated `TestApplicationOptions`: default show flag, round-trip with `999`
  and hidden countdown, invalid boolean fallback, no `60` clamp.
- Updated `context/gap-analysis.md` and `architecture/playback-pipeline.md`
  with the tick-based option semantics and visibility toggle.
- Added this log entry.

# Verification

- `TestApplicationOptions`: 5 tests, 0 failures.
- Full suite: `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 463 tests,
  0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded.

# Follow-up: options dialog text truncation

The fixed `600x470` `OptionsDialog` size clipped several labels under FlatLaf
metrics (`Start Countdown (ticks):`, `Play notes on entry`, `Play:`) and the
Folders path field. `OptionsDialog` now packs to the preferred size of all tabs
and the button bar, sets that packed size as its minimum size, and starts at
least `720x500` so content fits at default and larger font metrics without
sliding back under the old fixed width.

The Midi Play Options panel layout was also regrouped into aligned topic rows:
1. Start Countdown + tick unit + Show countdown;
2. Play + Play notes on entry;
3. Port Usage.
Labels are right-aligned, controls share a starting column, and both checkboxes
sit on the same aligned column. Verified with an offscreen FlatLaf render at
`736x500`: no clipped option labels, checkboxes aligned, and the full default
instrument path is visible; full suite remains 463 tests, 0 failures, 0 errors.
