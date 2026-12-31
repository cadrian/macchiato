---
type: Log
title: "2026-12-31 — KeySignature.copy preserves the C accidental"
description: "Fixed playback key-signature copies dropping the C accidental, which made C# read as C natural."
---

**Status: DONE — 2026-12-31**

- `KeySignature.copy` omitted the `c` accidental, so timeline/visitor copies
  lost C# while retaining Tonic/Signature data. Added `c = copy.c` and a
  regression test.
