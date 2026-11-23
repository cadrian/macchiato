---
type: Rule
title: "Macchiato-gui — Solver Safety Rules"
description: "Safety rules for the constraint solver: keep iteration caps and monotonic constraints."
---


- Iteration caps (200) exist on all constraint-solver `while` loops by design — **do not remove them**.
- If touching solver loops, **preserve or extend** the cap + logging pattern.
- Monotonicity matters: constraints should only ever push positions up, never down. Non-monotone constraints (e.g. soft constraints with `allowShrink=true`) can cause oscillation and infinite loops.
