---
type: Log
title: "2026-11-01 - Cursor placement after preceding elements"
description: "The cursor still identifies the insertion slot by the following element, but its marker is drawn immediately after the preceding element. "
---


The cursor still identifies the insertion slot by the following element, but its marker is drawn immediately after the preceding element. Note and rest extents exclude duration spacing, while barlines and other symbols use their glyph widths. Mouse clicks select the nearest displayed insertion slot. Ctrl+Left recognizes a cursor already displayed after a bar regardless of how it reached that slot, and Ctrl+Right handles a cursor immediately before a bar. Cursor tests cover rendering, mouse selection and insertion, as well as bar navigation. `mvn -pl Macchiato-gui -am test`: 211 tests passed.
