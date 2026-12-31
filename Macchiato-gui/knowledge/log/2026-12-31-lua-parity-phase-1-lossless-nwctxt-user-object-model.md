---
type: Log
title: "2026-12-31 — Lua parity Phase 1: lossless nwctxt and User model"
description: "Added ordered lossless nwctxt parsing/writing, a mutable line-level nwctxt DOM with selection extraction, and the UserObject model plus .mgz persistence and editor placeholder."
---

**Status: DONE — 2026-12-31**

Phase 1 of `plans/completed/2026-12-31-lua-scripting-nwc-parity.md`.

- `NwcTextElement` now preserves property insertion order; `NwcText` keeps the
  footer; `NwcTextParser` accepts `Reader`/string input with BOM stripping.
- Added `NwctxtWriter` for the typed nwctxt AST and line-level DOM, including
  string quoting/escaping and nested fields.
- Added mutable line-level nwctxt DOM (`NwctxtDocument`, `NwctxtLine`,
  `NwctxtValue`, `NwctxtSelection`): preserves unknown element lines, User tags,
  Ordered fields, quoted separators, mutable root/nested property values
  (`Opts`, `Dur`, `Pos` fields), staff selection state/clip extraction.
- Added `UserObject`/`UserObjectClass` model, `visitUserObject` visitor hook,
  `NwcModelBuilder.parseUser()` for `Class`/common fields/ordered unknown
  properties, and `.mgz` `userObject` codec with `formatVersion = 1`.
- Added `UserObjectElement` editor placeholder; `NoteEditorBuider` builds it and
  `ScorePlayerVisitor` has a no-op hook pending the Lua runtime.
- Added fixtures `xyAnalyzer.demo.nwctxt`, `user-objects.nwctxt`, and tests
  `TestNwctxtDocument`, `TestUserObjectParsing`, `TestUserObjectMgz`.

Verification: `mvn -pl Macchiato-gui test` — 667 tests, 0 failures/errors.
