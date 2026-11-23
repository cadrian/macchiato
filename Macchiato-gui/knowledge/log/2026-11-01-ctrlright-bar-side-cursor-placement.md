---
type: Log
title: "2026-11-01 - Ctrl+Right bar-side cursor placement"
description: "Ctrl+Right now uses the same bar-side visual anchor as Ctrl+Left, including at the closing bar. "
---


Ctrl+Right now uses the same bar-side visual anchor as Ctrl+Left, including at the closing bar. A subsequent Ctrl+Left therefore moves to the preceding bar rather than returning to the bar just reached. Consecutive Ctrl+Right jumps preserve the anchor and recognize consecutive bars. `TestCursorBar` verifies rendered placement and movement in both directions.
