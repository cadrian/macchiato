---
type: Log
title: "2026-08-29 — Key-signature cancel naturals fix"
description: "KeySignatureElement.recomputeSignature() emitted a natural for every letter that was not accidental in the previous key, ignoring the new key entirely. "
---


# Root cause
`KeySignatureElement.recomputeSignature()` emitted a natural for every letter that was **not** accidental in the previous key, ignoring the new key entirely. C min (Bb/Eb/Ab) → Bb maj (Bb/Eb) produced 11 naturals + 2 flats instead of 1 natural + 2 flats.

# Fix
Extracted `computeSignatureGlyphs(current, previous, clefType)` as a pure static method. Cancel logic: natural only if previous had FLAT/SHARP **and** current does not have that same accidental. New-signature loops unchanged. `getPreferredWidth` returns 0 for empty list.

# Files changed
- `KeySignatureElement.java` — new static method, updated `recomputeSignature()`, empty-list width guard
- `TestKeySignatureElement.java` (new) — 10 tests covering all cases

# Verification
All 36 tests pass. Manual: sol-score bar 41 Right Hand → one Ab natural then Bb+Eb flats (was 11 naturals + 2 flats).

---
