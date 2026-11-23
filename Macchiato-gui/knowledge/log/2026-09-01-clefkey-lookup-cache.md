---
type: Log
title: "2026-09-01 — Clef/key lookup cache"
description: "StaffEditor.currentClefKeyAt() linearly walked every staff element and drawable child for every sticky-reminder paint and playback auto-scroll lookup."
---


# Problem
`StaffEditor.currentClefKeyAt()` linearly walked every staff element and drawable child for every sticky-reminder paint and playback auto-scroll lookup.

# Fix
- Added a lazy, staff-local cache of sorted `double[]` change positions and matching running `CurrentClefKey[]` snapshots.
- Builds snapshots in original encounter order (including `getElementsToDraw()`), using a `TreeMap` only to publish sorted unique positions; a later event at the same X replaces that snapshot after preserving both running clef and key state.
- Uses `Arrays.binarySearch()` to return the exact or preceding snapshot; empty and before-first lookups return `(null, null)`.
- Invalidates on staff element add/remove and at every `ScoreLayout.solve()` completion path, including the empty layout path, so position changes rebuild lazily.
- `invalidateClefKeyCache()` is public rather than package-private because `ScoreLayout` is in the distinct `gui.editor.layout` package; Java subpackages do not share package-private access.

# Verification
`TestStaffReminder` passes (32 tests), including empty, boundary, floor, duplicate-position merge, independent clef/key persistence, rebuild, and linear-scan parity cases. Full project tests pass (127 tests). Project build passes with the two pre-existing unused-local warnings in `MusicFont.java`.

---
