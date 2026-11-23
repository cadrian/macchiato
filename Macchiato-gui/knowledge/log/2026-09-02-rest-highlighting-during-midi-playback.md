---
type: Log
title: "2026-09-02 — Rest highlighting during MIDI playback"
description: "During playback, rests (and multi-bar rests) were never highlighted. "
---


# Problem

During playback, rests (and multi-bar rests) were never highlighted. The sequencer-based player drives GUI refresh via `META_UI_TRIGGER` meta events on the master track, but those were only emitted as a side-effect of real MIDI messages (`PlayerSequencerMessageVisitor.visitPlayerMidiMessage`): a timestamp got a UI trigger only if a note-on/off/program-change existed there. `ScorePlayerVisitor.visitRest` emits nothing, so no trigger fired during a rest (and a stale highlight could persist when nothing follows at the same tick).

# Root cause confirmed

UI-refresh triggers were coupled to MIDI event presence; rests produce no MIDI events.

# Fix applied

Decoupled UI triggers from MIDI messages:

- New `PlayerUiMessage` (UI-only, no MIDI event) with `PlayerMessageVisitor.visitPlayerUiMessage`.
- `PlayerSequencerMessageVisitor`: trigger emission refactored into `addUiTrigger(timestamp)` (keeps the one-trigger-per-timestamp `lastTimestamp` dedup); called for both MIDI and UI messages. `MidiMessages.accept` iterates in timestamp order (TreeMap), so dedup stays correct.
- `MidiMessages.addUiMessage(timestamp)`.
- `ScorePlayerVisitor.visitRest`: UI message at rest start and rest end (end clears the highlight when nothing follows).
- `ScorePlayerVisitor.visitMultiRestBar`: one UI message per bar boundary (`start + k*barLength`), plus the end — groundwork for the future viewer-mode per-bar multi-rest display (out of scope here).

No behavior change for notes; UI messages only add meta events on the master (UI-only) track, never sent to MIDI devices.

Files: `midi/player/PlayerUiMessage.java` (new), `PlayerMessageVisitor.java`, `PlayerSequencerMessageVisitor.java`, `MidiMessages.java`, `ScorePlayerVisitor.java`; tests in `midi/player/TestScorePlayerVisitor.java` (2 new: rest triggers, per-bar multi-rest triggers; existing tests updated to render UI messages).

Verified: `mvn test` => 141 tests, 0 failures.

---
