---
type: Log
title: "2026-11-01 - Mouse cursor placement"
description: "An unmodified left click in edit mode selects the staff under the pointer and snaps the cursor to the nearest insertion position and staff pitch. "
---


An unmodified left click in edit mode selects the staff under the pointer and snaps the cursor to the nearest insertion position and staff pitch. Layered staff overlap keeps the focused staff when possible; clicks outside staff bounds leave the cursor unchanged. The cursor uses staff-local horizontal positions and displays at the corresponding component coordinate. Mouse positioning clears any bar anchor, makes the cursor visible, and avoids keyboard-style viewport jumps. `TestCursorMouse` covers staff selection, snapping, pitch, note insertion, ignored clicks, viewport stability and bar-anchor clearing. `mvn -pl Macchiato-gui -am test`: 209 tests passed.
