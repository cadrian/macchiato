---
type: Log
title: "2026-12-28 — MIDI play options, cursor start point, port policy"
description: "Added NWC-style Play Options to the Midi options tab and wired start location, countdown, note-entry preview, and MIDI port lifecycle into playback."
---


**Status: DONE — 2026-12-28**

# Options

- New `PlayFrom` enum with NWC labels: `from beginning`, `from insertion point`,
  `from current measure`, `from 1 measure back`, `from 2 measures back`,
  `from 3 measures back`. Default `from insertion point`.
- New `MidiPortUsage` enum: `While Active`, `While Playing`, `Always`. Default
  `Always`.
- `ApplicationOptions` typed getters/setters persisted in `application.properties`:
  `PlayStartCountdown` (default 1, clamped 0..60), `PlayNotesOnEntry` (default
  true), `PlayFrom`, `MidiPortUsage`.
- `MidiOptionsPanel` now shows NWC's Play Options group: Start Countdown spinner,
  Play notes on entry checkbox, Play combo, Port Usage combo. Selecting
  `While Playing` unchecks/disables Play notes on entry (NWC port-usage rule).

# Playback start and lifecycle

- `PlaybackStartResolver` maps the configured mode to a tick using the focused
  staff's cursor insertion tick and measure-start ticks (closing bar excluded).
- `ScoreEditor.getPlaybackStartTick(PlayFrom)` exposes cursor/measure resolution;
  `StaffEditor` gained `getInsertionStartTime` and `getMeasureStartTicks`.
- `ScorePlayer.getPlayer(..., startTick)` and `PlayerSequencerImpl` begin at the
  resolved tick. `PlaybackStartSetup` restores bank/program, control changes,
  current tempo, and active sounding notes at non-zero start ticks;
  `PlayerSequencerMessageVisitor` filters earlier events. Pause/resume preserves
  the tick.
- `PlayPauseButton` supports Start Countdown (zero disables; pause/stop cancels),
  resume without countdown, and pause/resume at saved tick even when ports are
  released under `While Playing`.
- `MidiPortManager` owned by `ApplicationContext` controls ports:
  - `Always`: kept open for app lifetime.
  - `While Active`: open while main window is active; focus loss stops playback
    and releases ports.
  - `While Playing`: open only during playback; released on pause/stop/finish.
- `MidiNotePreview` plays a short note/chord preview on keyboard note entry using
  the focused staff's configured device, channel, current dynamic velocity, and
  active clef/key signature; disabled for `While Playing` and when the option is
  unchecked.

# Tests

- `TestApplicationOptions`: defaults, round trip, clamping/invalid values, NWC
  labels, port-usage entry rule.
- `TestPlaybackStartResolver`: all six start choices and clamping.
- `TestPlaybackStartSetup`: state/active-note injection order, no overwrite of
  state already at start tick, pre-start event filtering.
- `TestStaffPlaybackStart`: insertion ticks and measure-start ticks.
- `TestMidiPortManager`: Always/While Active/While Playing lifecycle, preview
  option, strict playback failure for missing device.

Verification: `mvn -pl Macchiato-gui -am test` → `Tests run: 336, Failures: 0, Errors: 0`.

# Follow-up: F5 after closing Options dialog

Root cause: `MidiOptionsPanel` built its device lists by calling
`context.getMidiDriver().listOutputPorts()`. `JavaxMidiDriver.listPorts()` used
try-with-resources on every probed `MidiDevice`, closing devices already held
open by `MidiPortManager` (default `Always`). With playback starting at a
non-zero cursor tick, the sequencer then emitted no UI events and the score
never highlighted. Now already-open devices are preserved; only devices that
were closed when probed are closed. Also fixed `ColorOptionsPanel` ARGB parsing
(use `ThemeColor.parseColor`, preserving the alpha byte). Added
`TestJavaxMidiDriver` and `TestThemeColor`.

Verification: `mvn -pl Macchiato-gui -am test` → `Tests run: 339, Failures: 0, Errors: 0`.
