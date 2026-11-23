---
type: Log
title: "2026-11-01 - Note insertion: position→tick and measure anchoring"
description: "StaffEditor.insertNewNote was a rough stub: it mapped the cursor's x position to an element index and then derived the note's tick with broken formulas (tick = next element's tick, or a hard-coded 0 for mid-score insertions). "
---


`StaffEditor.insertNewNote` was a rough stub: it mapped the cursor's x position to an element *index* and then derived the note's tick with broken formulas (`tick = next element's tick`, or a hard-coded `0` for mid-score insertions). It also shifted the staff header when a note was inserted at the left, so the "left-most bar" moved and notes could be placed before it.

The insertion now maps the cursor x to the start time of the element at that slot (position→tick), and shifts only the elements downstream of the insertion point. The header — the leading timeless elements (synthetic start bar, initial clef, key signature and time signature), all at tick 0 — is anchored on the left: it is never shifted and a note can never precede it. Later time signatures and barlines are measure markers, not part of the header, and shift together with the notes of their measure, which is what "insert a bar" will need too. Appending at the end uses `getEndTick()`.

`TestNoteInsert` covers inserting at the left (note after the header, start bar unmoved), the initial time signature staying anchored, a mid-score time signature change shifting with its measure, and inserting between two notes. `mvn -pl Macchiato-gui test`: 193 tests passed.
