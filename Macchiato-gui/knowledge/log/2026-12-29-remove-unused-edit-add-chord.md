---
type: Log
title: "Remove unused EditAddChord legacy placeholder"
description: "Status: DONE — 2026-12-29 (deleted dead edit class and doc references)"
---

**Status: DONE — 2026-12-29**

# What changed

- Deleted unused `EditAddChord` (no callers, TODO/no-op execute/undo).
- Removed it from the `architecture/package-map.md` edit-class inventory and
  from the `architecture/parsing-pipeline.md` rebuild-boundary matrix.
- No production feature or user-visible behavior change.

# Verification

- `mvn -pl Macchiato-gui test` -> 414 tests, 0 failures, 0 errors.
- `./bin/export_doc.sh` succeeded.
