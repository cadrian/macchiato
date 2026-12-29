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
