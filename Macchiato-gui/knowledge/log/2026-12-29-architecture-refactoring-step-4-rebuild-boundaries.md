---
type: Log
title: "Architecture refactoring step 4: rebuild boundary matrix"
description: "Status: DONE — 2026-12-29 (complete Edit* classification documented)"
---

**Status: DONE — 2026-12-29**

# What changed

- Audited every `Edit*` class in `gui.editor` and added a complete
  rebuild-boundary matrix to `architecture/parsing-pipeline.md`.
- Matrix classifies all edit classes as incremental, targeted update, full
  rebuild, editor-level apply, or unused legacy no-op (`EditAddChord`).
- No production code or behavior changed.

# Verification

- `./bin/export_doc.sh` succeeded; no test code changed.
