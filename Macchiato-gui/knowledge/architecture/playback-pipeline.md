---
type: Architecture
title: "Macchiato-gui — Playback Pipeline"
description: "How the model is converted into MIDI messages, routed through sequencers and devices, and reported back as playback highlights."
---

# Playback overview

Playback is model-driven: `ScorePlayer` reads the live `Score`, builds MIDI
messages with `ScorePlayerVisitor` and the score automation planners, and
plays them through Java Sound sequencers attached to configured MIDI output
devices. UI highlighting is carried in-band by UI trigger meta events on the
master sequence and queued back to the EDT.

```mermaid
flowchart TB
    subgraph STARTUP["Startup"]
        TRIGGER["PlayPauseButton / PlayPauseScoreAction"] --> START["Resolve start tick"]
        START --> COUNTDOWN["PlaybackCountdown.plan + CountdownController"]
        COUNTDOWN -.snapshots.-> OVERLAY["CountdownOverlay glass pane"]
        COUNTDOWN --> PLAYER_CREATE["ScorePlayer.getPlayer(context, listener, startTick)"]
        PLAYER_CREATE --> PORTS["MidiPortManager.acquirePlayback"]
    end

    subgraph BUILD["Build MIDI"]
        PLAYER_CREATE --> STAFF_TIMELINE["StaffPlaybackTimeline.of per staff"]
        STAFF_TIMELINE --> PLAN["ScoreAutomationPlanner.plan"]
        STAFF_TIMELINE --> VISIT["ScorePlayerVisitor.visitStaff"]
        PLAN --> MESSAGES["MidiMessages"]
        VISIT --> MESSAGES
        MESSAGES --> SETUP["PlaybackStartSetup.prepare"]
        SETUP --> SEQUENCES["PlayerSequencerMessageVisitor fills master + slave sequences"]
    end

    subgraph OUTPUT["Playback and UI"]
        SEQUENCES --> SEQUENCERS["MIDI sequencers + output devices"]
        SEQUENCERS -->|UI trigger meta events| LISTENER["Listener.onEvent(timestamp)"]
        LISTENER --> HIGHLIGHT["ScoreEditor.playingAt -> EDT dirty repaint and scroll"]
    end
```

# Start and port setup

`PlayPauseButton` owns the play/pause/stop state machine and lifecycle. Before
playing it asks `ScoreEditor.getPlaybackStartTick(playFrom)`, which resolves the
configured start mode through `PlaybackStartResolver`:

- `BEGINNING`: tick 0.
- `INSERTION_POINT`: the focused staff insertion position tick.
- measure-relative modes: the start tick of the current measure minus the
  configured number of measures back, clamped to the beginning.

After the optional countdown deadline passes, `PlayerSequencerImpl` asks
`MidiPortManager.acquirePlayback()` for the open output devices according to
`MidiPortUsage` (`ALWAYS`, `WHILE_ACTIVE`, `WHILE_PLAYING`, or never). The first acquired device is the master sequencer;
additional configured devices get slave sequencers. Each staff uses its
`StaffProperties` device index and MIDI channel. On missing devices the player
fails with a `PlayerException`; on stop/close ports are released under policy.

# Countdown

When `PlayStartCountdown` is greater than zero, `PlayPauseButton` resolves a
`PlaybackCountdown.CountdownPlan` from the score's first `Tempo` (default 60 BPM
quarter) and hands it to `CountdownController`. A dedicated daemon scheduler
owns the monotonic deadlines: tick boundaries and the final playback deadline
are independent of EDT paint delays. The controller publishes immutable
`CountdownSnapshot` values and coalesces at most one pending EDT update per
session, so a busy EDT skips stale frames instead of accumulating a backlog.
At the deadline the scheduler invokes playback start directly; UI-only hide/
update work is posted to the EDT.

`CountdownOverlay` is the non-interactive glass-pane presenter installed once
by `MainFrame` (`contains(...)` passes mouse events through). It draws a huge
theme-aware numeral with a cached glyph sprite: layered soft shadow/glow,
per-tick pop and gradual fade, optional expanding ring, and final fade-out.
`CountdownQuality` degrades RICH -> REDUCED -> MINIMAL when paint time exceeds
its budget or EDT updates are still pending; timing accuracy never depends on
quality or paint completion. When `PlayShowCountdown` is false, the controller
still honors the deadline but performs no overlay show/update/hide calls.
Cancellation (pause/stop/focus policy/error) invalidates the session token, so
a cancelled countdown can never start playback later.

# Message generation

```mermaid
flowchart TD
    STAFF["For each model Staff"] --> ST["StaffPlaybackTimeline.of(staff)"]
    ST --> PLAN["ScoreAutomationPlanner.plan(staff)"]
    PLAN --> DYN["DynamicAutomationPlanner"]
    PLAN --> TEMPO["TempoAutomationPlanner"]
    PLAN --> MPC["MpcAutomationPlanner"]
    DYN --> TIMELINE["AutomationTimeline + sample ticks"]
    TEMPO --> TIMELINE
    MPC --> TIMELINE
    ST --> VISIT["ScorePlayerVisitor.visitStaff(timeline)"]
    TIMELINE --> VISIT
    VISIT --> NOTES["Notes, chords, rests, graces, ties, slurs, articulations"]
    VISIT --> CONTROL["Tempo, dynamics, hairpins, sustain pedal, instrument changes, MPC"]
    VISIT --> PLUGIN["UserObject plugin play hook (nwcplay note/midi)"]
    PLUGIN --> MESSAGES
    NOTES --> MESSAGES["MidiMessages (device + timestamp + MIDI/UI message)"]
    CONTROL --> MESSAGES
```

## Score conversion

`PlayerSequencerImpl` iterates every staff, setting the channel and device and
emitting bank select and program change before visiting elements. For each
staff it resets the visitor timestamp and runs:

- `StaffPlaybackTimeline.of(staff)` provides a single-pass projection of the
  staff: per-element written start/end ticks (matching
  `PlaybackTiming.writtenDuration`) plus the clef, key signature, bar
  accidental snapshot, and bar length seen when visiting each element. It is
  the shared timing/context foundation for the playback planners and visitor:
  `DynamicAutomationPlanner`, `TempoAutomationPlanner`, and
  `MpcAutomationPlanner` consume its entries for element timing, and
  `ScorePlayerVisitor.visitStaff(timeline)` consumes its entry order, ticks,
  and context snapshots.

- `ScoreAutomationPlanner.plan(staff)` merges dynamic, tempo, and MPC curves
  into one `AutomationTimeline` plus sample ticks. Dynamic/hairpin planning can
  target note velocity and channel volume; tempo variance and MPC can target
  tempo, pitch bend, or arbitrary control-change controllers.
- `ScorePlayerVisitor.visitStaff(timeline)` walks timeline entries in order,
  restoring each entry's clef, key signature, bar accidental state, and bar
  length snapshot before dispatching the model element. It tracks grace-note
  delay, tie chains, sustain pedal state, and automation values, and emits
  `MidiMessages` for note on/off, control changes, program/bank changes, tempo
  changes, pitch bend, and UI-only messages. Entry ticks are reconciled with
  the visitor's existing muted-note, grace-delay, and multi-rest timestamp
  behaviour so MIDI output is unchanged. The existing bar-accidental
  approximation (octave-insensitive tracking) is preserved and remains a
  known issue separate from this refactoring.
- `ScorePlayerVisitor.visitUserObject` dispatches the plugin `play` hook through
  `PluginRuntime`/`PluginInstance` with a `PluginPlaybackContext` carrying the
  current timestamp, clef, key signature, bar length, base velocity, quarter
  tick unit, and a `PlaybackSink`. `nwcplay.note` emits note-on/off pairs and
  UI trigger messages; `nwcplay.midi` emits controller/program/etc. short
  messages on the current staff device/channel, bounded by `MAXSPPOFFSET` and
  contained per plugin event (errors/timeouts do not abort playback).
- `PlaybackStartSetup.prepare(messages, startTick)` restores MIDI state when
  starting mid-score: last tempo, bank/program, control changes, and notes that
  were already sounding at the start tick.

`DurationTiming.ticks` is the shared dotted + tuplet `time/notes` duration
translation used by both layout (`AbstractPositionedMusicalItem`) and playback
(`PlaybackTiming`), preserving legacy divisor-only ratios for old files while
supporting explicit 2-on-3 duplet and 3-on-2 triplet ratios. Note: 64th-note
2-on-3 is the only half-tick case at the current tick resolution and rounds
half-up consistently.

`ScorePlayerVisitor` treats muted sounding elements as silent time consumers:
muted notes/chords emit no MIDI note events but advance by their written
duration (chord min of `duration`/`duration2`), clear pending grace delay,
finalize/break tie chains at the muted boundary, and emit UI-only triggers at
start/end so playback highlight advances. Muted grace notes produce no sound and
contribute no grace delay; hidden items remain audible (visibility is not mute).

Pause-style tempo variances (`FERMATA`, `BREATH_MARK`, `CAESURA`) reserve
16th-note-unit pause ticks in `StaffPlaybackTimeline`; `ScorePlayerVisitor`
advances the timestamp across the pause and emits UI triggers at both ends.
`RINFORZANDO`/`SFORZANDO` dynamic variances apply one-note velocity accents
(1.25x/1.5x) at the next sounding element without creating ramps.

Tie chains merge by MIDI pitch; a tie flag whose next sounding element has no
matching pitch is treated as broken/orphan and finalized at the source end
rather than extending into an unrelated note. An explicit accidental on a tied
continuation still wins over the carried pitch.

Tied notes use shared `TiePitchTracker` pitch resolution in both
`StaffPlaybackTimeline` and `ScorePlayerVisitor`: when a notehead is tied from
the previous same-position notehead and has no explicit accidental, its
effective alteration carries across the barline/key change and the tie chain
continues correctly. An explicit accidental on a tied continuation still wins
and updates the bar accidental state normally. The carried tied alteration does
not leak into later untied notes in the new bar.

`PlayerSequencerMessageVisitor` writes messages into per-device sequences at
their timestamps and deduplicates UI trigger meta events (`META_UI_TRIGGER` =
`0x7F`, payload is the tick timestamp) on the master sequence. Tempo changes
are broadcast to every device sequence. Tempo timing math is centralized in
`TempoTiming` (quarter BPM, MPQN, and real nanoseconds per beat, including
base duration/dotted/tuplet conversion); `TempoAutomationPlanner` and
`PlayerSequencerMessageVisitor` share it instead of duplicating the formula.
`PlaybackCountdown.plan(score, tickCount)` resolves the earliest `Tempo` by
written start tick across all staves (staff/element order tie-break, defaulting
to 60 BPM quarter when absent) and returns a `CountdownPlan` with tick count,
nanoseconds per tick, and total nanoseconds (`0`/negative ticks yield
`CountdownPlan.NONE`). `ApplicationOptions` stores the configured countdown as
a non-negative tick count (`PlayStartCountdown`, no 60 cap) plus the global
`PlayShowCountdown` boolean (default true); `MidiOptionsPanel` exposes both in
the Play Options group. Internal playback helpers use named records for repeated
timing inputs: `DynamicAutomationPlanner.RampSpec` groups start/end/mark data,
and `ScorePlayerVisitor.NoteSpan` groups note pitch, timing window, tie
continuation, and velocity factor.

# Highlight and lifecycle

The master sequencer's meta listener converts each UI trigger into
`Listener.onEvent(timestamp)`, which calls `ScoreEditor.playingAt(time)`.
`ScoreEditor` delegates to `PlaybackHighlightController`: `playingAt` queues
timestamps and schedules one EDT flush; the flush calls
`StaffEditor.applyPlayingAt(time)`, unions dirty rectangles, optionally
auto-scrolls the viewport when playback reaches the jump zone, and repaints the
visible region. `stopPlaying` queues to the EDT when needed, unions
`StaffEditor.stopPlaying` dirty rectangles, and clears highlight state.
`onFinished` stops playback and clears highlights.

Pausing stops sequencers and remembers the tick position. Stopping resets to
the initial start tick and clears UI highlights. Closing releases sequencers
and MIDI ports. Under `WHILE_PLAYING` port policy, pausing closes the ports;
under `WHILE_ACTIVE`, focus loss stops playback through `stopFromPolicy()`.
