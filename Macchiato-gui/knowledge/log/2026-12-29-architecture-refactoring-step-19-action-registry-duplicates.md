---
type: Log
title: "Architecture refactoring step 19: make ActionRegistry duplicate handling explicit"
description: "Status: DONE — 2026-12-29 (register rejects duplicates; overrideStub explicitly replaces initializer stubs in place)"
---

**Status: DONE — 2026-12-29**

# What changed

- `ActionRegistry.register(...)` now rejects duplicate action IDs instead of
  silently replacing an existing entry.
- Added `ActionRegistry.overrideStub(...)`: requires the registered entry to be
  a `StubAction`, replaces it with the real action, and preserves the original
  `LinkedHashMap` insertion/order slot.
- Updated `MainFrame.initActions()` to explicitly call `overrideStub(...)` for
  the 12 stateful actions that complete initializer note/toolbar stubs:
  slur, tie, stem up/down, dot/double dot, staccato, tenuto, accent, grace,
  crescendo, diminuendo.
- Effective registered action map, menu order, shortcuts, enablement, and
  action availability are unchanged.
- Added `ActionRegistry` tests for duplicate rejection, explicit stub override
  preserving order, and rejecting overrides of missing/real actions.
- Updated `architecture/action-system.md` registration and binding notes.

# Verification

- `mvn -pl Macchiato-gui -Dmacchiato.test=true -Dtest=TestActionRegistry,TestEnterNoteAction test` -> 14 tests, 0 failures.
- `mvn -pl Macchiato-gui -Dmacchiato.test=true test` -> 432 tests, 0 failures,
  0 errors on rerun (initial run hit the existing transient EDT/layout focus
  race in `TestZoomLevels.noteLayoutIsRecomputedAfterZoomChange`).
- `./bin/export_doc.sh` succeeded.
