---
type: Plan
title: "Clef/key lookup cache (StaffEditor.currentClefKeyAt)"
description: "Goal: Replace the linear scan in StaffEditor.currentClefKeyAt(double viewX) with a sorted snapshot array and Arrays.binarySearch, so sticky-clef/key reminder paint and play auto-scroll stay O(log k) in the number of clef/key changes."
---


# 1. Context

**Goal:** Replace the linear scan in `StaffEditor.currentClefKeyAt(double viewX)` with a sorted snapshot array and `Arrays.binarySearch`, so sticky-clef/key reminder paint and play auto-scroll stay O(log k) in the number of clef/key changes instead of O(n) in all staff elements.

**Why:** `currentClefKeyAt` walks every element (and `getElementsToDraw()`) on every call. Callers on the hot path:

- `StaffEditor.reminderWidthAt` ← `ScoreEditor.maxReminderWidth` ← `flushPlaying` (play auto-scroll)
- `StaffEditor.drawReminderOverlay` ← `ScoreEditor.paintComponent` (every repaint / scroll)

Reminder overlay already exists (design.md 2026-08-31). This is a perf-only change; visible behaviour must stay identical.

**Out of scope (do not do):**

- Time-signature reminders (`notes.org` idea; not in `currentClefKeyAt` today)
- Caching reminder pixel widths (zoom- and glyph-dependent)
- Changing `drawContent` clip culling
- `peon-plan/plan-request.md` (`extraNoteSpace`) is leftover from another task — ignore

**AGENTS.md order for the impl agent:** design.md already records reminder overlay; after tests pass, append a dated design.md section and notify the user. Do not implement until this plan is confirmed.

---

# 2. Design decisions

**Snapshot array + `Arrays.binarySearch(double[], double)`, not `TreeMap`.**
User asked for a sorted list of `CurrentClefKey` per position and `Arrays.binarySearch`. `TreeMap.floorEntry` is the same complexity and more idiomatic, but rejected to match the request.

**Parallel arrays, not a Comparable wrapper on lookup.**
Store:

- `double[] clefKeyPositions` — strictly increasing staff-local X of each change
- `CurrentClefKey[] clefKeyStates` — running (clef, key) *after* that change

Lookup allocates nothing (`Arrays.binarySearch` on `double[]`). `CurrentClefKey` record stays `(ClefElement, KeySignatureElement)` — no position field on the public/package return type.

**One snapshot per distinct position.** If a clef and a key share the same X (common: adjacent in the same time slice), walk encounter order (same as today), then *replace* the snapshot at that X so the entry holds both updates. Duplicate keys would make `binarySearch` pick either equal — merging avoids that.

**Semantics must match the current scan** (`StaffEditor.java` ~177–191):

- Staff-local X = `viewX - staff.x` (cache keys are element `getPosition()`, already staff-local)
- Independent last-clef / last-key: a later clef does not clear the key, and vice versa
- Qualify with `position <= staffLocalViewX` (exact match included)
- Before any snapshot, or empty cache → `(null, null)`
- Walk `element.getElementsToDraw()`, not only the top-level element (matches today; `MultiBarRestStartElement` is the only override and does not contain clefs/keys, but keep the walk)

**Lazy rebuild + dirty flag.**

- `clefKeyCacheDirty` starts `true`
- Rebuild on first `currentClefKeyAt` while dirty, then `dirty = false`
- Invalidate (set dirty, drop arrays to `null`) on:
  1. `addElement` / `removeElement` (structure)
  2. End of layout, when positions are written — `ScoreLayout.solve()` after the solver, **or** `ScoreLayout.setSizes()` (already iterates staves). Prefer **`setSizes`**, which runs after `solve()` in `ScoreEditor.computePreferredSize` (`ScoreEditor.java` ~380–383). Positions are final there.
- Do **not** invalidate on `setX`/`setY`/`setWidth`/`setHeight` of the staff: cache is in staff-local element coordinates; `viewX - x` is applied at lookup.
- Do **not** invalidate on `setProperties` (clef/key list and positions unchanged).

**No extra type file.** Keep builder + lookup as package-private statics on `StaffEditor` so `TestStaffReminder` (same package) can test them without constructing `ScoreEditor`/`MainMenuBar`.

**EDT only.** Same as today’s paint/layout; no concurrent structure.

**Sort defensively after build.** Element list order is left-to-right after layout, but `Arrays.sort` on the `double[]` (with a matching permutation of states) — or collect via `TreeMap<Double, CurrentClefKey>` then dump to arrays — guarantees binarySearch preconditions. Prefer collect-then-dump from a `TreeMap` for unique keys, then `toArray`. That is build-only; lookup still uses `Arrays.binarySearch`. If two different positions were visited out of order, TreeMap orders them; last write at a key wins (encounter order for equal X if we iterate in list order and TreeMap keeps last put). **Use `LinkedHashMap`/`ArrayList` merge-by-last-equal-X then sort** if we want last-encounter at equal X without TreeMap last-put on equal keys… Equal X is the only collision; merge adjacent during the scan, then if positions are unsorted, sort by position. If two non-adjacent events share X (should not happen), last after sort is undefined among equals — merge all equal X in encounter order first: `TreeMap` last-put is correct if we iterate in list order (later event at same X overwrites). **Build with `TreeMap<Double, CurrentClefKey>` then copy to arrays.**

---

# 3. Architecture

```
paint / flushPlaying
  → currentClefKeyAt(viewX)
       → staffLocal = viewX - x
       → if dirty: rebuild from elements (TreeMap → arrays)
       → i = Arrays.binarySearch(clefKeyPositions, staffLocal)
       → if i >= 0: states[i]
         else insertion = -i-1; if insertion==0: (null,null) else states[insertion-1]
```

**Rebuild (staff-local positions):**

```
lastClef = null, lastKey = null
TreeMap<Double, CurrentClefKey> map
for element in elements:
  for event in element.getElementsToDraw():
    if ClefElement c: lastClef = c; map.put(c.getPosition(), new CurrentClefKey(lastClef, lastKey))
    else if KeySignatureElement k: lastKey = k; map.put(k.getPosition(), new CurrentClefKey(lastClef, lastKey))
copy map keys → double[], values → CurrentClefKey[]
```

Data flow unchanged outside `StaffEditor` + one invalidate call from `ScoreLayout.setSizes`.

**Do not** hook `AbstractMusicalElement.setPosition` — too chatty during the solver.

---

# 4. Affected files

| Path | Change |
|------|--------|
| `Macchiato-gui/src/main/java/net/cadrian/macchiatogui/gui/editor/StaffEditor.java` | Cache fields; dirty flag; `invalidateClefKeyCache()`; package-private `buildClefKeyCache` + `lookupClefKey`; `currentClefKeyAt` uses them; dirty on add/remove |
| `Macchiato-gui/src/main/java/net/cadrian/macchiatogui/gui/editor/layout/ScoreLayout.java` | After staff geometry/positions are applied in `setSizes`, call `staff.invalidateClefKeyCache()` per staff (or once at end of loop). Cache rebuild is lazy on next lookup. |
| `Macchiato-gui/src/test/java/net/cadrian/macchiatogui/gui/editor/TestStaffReminder.java` | New tests for build/lookup (same package, existing reminder test class) |
| `Macchiato-gui/design.md` | Dated section **after** tests pass (impl agent; not during this plan) |

**Unchanged:** `ScoreEditor.java` (callers stay the same), `PlayHighlight.java`, `ClefElement`, `KeySignatureElement`, `reminderWidthAt` / `drawReminderOverlay` bodies except they keep calling `currentClefKeyAt`.

---

# 5. Rules & constraints

- Java 21, existing style: imports over FQCN, no fully qualified names, match surrounding code.
- `currentClefKeyAt` package-private signature **unchanged**: `CurrentClefKey currentClefKeyAt(double viewX)`.
- `CurrentClefKey` record **unchanged**.
- Lookup must treat `position <= x` (not `<`). Exact binarySearch hit uses that entry.
- Empty / before-first → `(null, null)`, not NPE.
- `null` arrays when dirty; rebuild must tolerate empty `elements`.
- No exploit/test payloads; no new dependencies.
- Do not introduce zoom into the cache (positions are already zoomed layout coordinates; layout invalidates).
- Iteration cap / solver code: do not touch.

**Lookup implementation (copy this):**

```java
static CurrentClefKey lookupClefKey(final double[] positions, final CurrentClefKey[] states,
        final double staffLocalX) {
    if (positions == null || positions.length == 0) {
        return new CurrentClefKey(null, null);
    }
    final int i = Arrays.binarySearch(positions, staffLocalX);
    if (i >= 0) {
        return states[i];
    }
    final int insertion = -i - 1;
    if (insertion == 0) {
        return new CurrentClefKey(null, null);
    }
    return states[insertion - 1];
}
```

Need `import java.util.Arrays;` and `import java.util.TreeMap;` in `StaffEditor`.

**Invalidate:**

```java
void invalidateClefKeyCache() {
    clefKeyCacheDirty = true;
    clefKeyPositions = null;
    clefKeyStates = null;
}
```

Package-private so `ScoreLayout` can call it.

---

# 6. BDD acceptance

All tests in `TestStaffReminder` (package `net.cadrian.macchiatogui.gui.editor`). Use real `ClefElement` / `KeySignatureElement` (`new ApplicationContext()`, `new Clef()`, `new KeySignature()`, `setPosition`). Static helpers only — **do not** construct `ScoreEditor`.

## Happy

| Scenario | Test name | GIVEN / WHEN / THEN |
|----------|-----------|---------------------|
| Empty | `clefKeyCacheEmptyIsNullNull` | GIVEN no events WHEN lookup any X THEN `(null, null)` |
| After clef | `clefKeyCacheFindsClefAfterItsPosition` | GIVEN clef at 10 WHEN lookup 10 and 50 THEN that clef, key null |
| Clef then key | `clefKeyCacheKeepsClefWhenKeyAppears` | GIVEN clef@10, key@20 WHEN lookup 15 THEN (clef, null); WHEN 20 THEN (clef, key) |
| Clef change keeps key | `clefKeyCacheClefChangeKeepsPreviousKey` | GIVEN clefA@10, key@20, clefB@100 WHEN lookup 50 THEN (A, key); WHEN 100 THEN (B, key) |
| Exact match | `clefKeyCacheExactPositionHitsSnapshot` | GIVEN snapshot at 42 WHEN lookup 42 THEN that state (`binarySearch` hit path) |
| Between snapshots | `clefKeyCacheBetweenPositionsUsesFloor` | GIVEN 10 and 30 WHEN lookup 20 THEN state from 10 (insertion-point path) |
| After last | `clefKeyCacheAfterLastUsesLastSnapshot` | GIVEN last change at 100 WHEN lookup 1e9 THEN last state |
| Same X merged | `clefKeyCacheSamePositionMergesClefAndKey` | GIVEN clef then key both at 10 WHEN lookup 10 THEN both non-null |

## Edge

| Scenario | Test name | GIVEN / WHEN / THEN |
|----------|-----------|---------------------|
| Before first | `clefKeyCacheBeforeFirstIsNullNull` | GIVEN clef at 10 WHEN lookup 9.999 THEN (null, null) |
| Key without clef | `clefKeyCacheKeyOnly` | GIVEN only key at 5 WHEN lookup 5 THEN (null, key) |
| Two keys | `clefKeyCacheLaterKeyReplaces` | GIVEN keyA@10, keyB@40 WHEN lookup 40 THEN keyB |

## Failure / rebuild

| Scenario | Test name | GIVEN / WHEN / THEN |
|----------|-----------|---------------------|
| Rebuild after position change | `clefKeyCacheRebuildSeesNewPositions` | GIVEN cache built at pos 10, then `setPosition(80)` and rebuild WHEN lookup 10 THEN (null,null); WHEN 80 THEN the clef |

Parity: for a small list, `lookupClefKey(build(...), x)` equals a reference linear scan for x in `{pos-1, pos, pos+1}` at each change (`clefKeyCacheMatchesLinearScanAtBoundaries`). Keep the linear scan **in the test**, not production.

---

# 7. Test strategy

- **No new test class** unless `TestStaffReminder` becomes unwieldy; prefer that file (already reminder-related, same package).
- Unit tests only (no GUI, no `eclipseRunTests` plugin mode).
- `ApplicationContext` construction already proven in `TestNoteHeadItem` / `TestChordLayout`.
- Do not move existing `PlayHighlight` tests.
- Timeouts: none special (pure CPU, tiny lists).
- After implementation: `eclipseRunTests` project `Macchiato-gui`, class `net.cadrian.macchiatogui.gui.editor.TestStaffReminder`. Also run the full project tests once.
- Manual GUI not required for “done”; overlay behaviour is unchanged if lookup matches the linear scan.

**Testability:** package-private

```java
static final class ClefKeyCache { // or just two arrays returned via a tiny package record
    final double[] positions;
    final CurrentClefKey[] states;
}
static ClefKeyCache buildClefKeyCache(List<MusicalElement> elements);
static CurrentClefKey lookupClefKey(ClefKeyCache cache, double staffLocalX);
```

Inner `ClefKeyCache` is fine; do not make it public. `currentClefKeyAt` rebuilds into fields of the same shape.

If an inner record is used, keep it package-private for tests.

---

# 8. Implementation steps (impl agent)

1. Read `design.md` sticky-reminder section (already at top) and this plan.
2. `StaffEditor.java`: fields, `invalidateClefKeyCache`, `buildClefKeyCache`, `lookupClefKey`, switch `currentClefKeyAt`, dirty on add/remove. Preserve `staffLocalViewX = viewX - x`.
3. `ScoreLayout.setSizes`: after the staff loop (positions already set by `solve` before `setSizes` is called — still invalidate here because this is the layout completion hook next to staff mutation). Call `invalidateClefKeyCache()` for every staff in `staves` (including empty). **Must not skip** staves with `ne == 0`.
4. Tests in `TestStaffReminder`.
5. Run tests; if green, append dated `design.md` section (2026-09-01 — Clef/key lookup cache); notify user that design.md changed.

**Note:** `solve()` writes positions; `setSizes` does not. Invalidating in `setSizes` is still correct (always runs after `solve` in the only production caller). If a future caller runs `solve` without `setSizes`, cache would stay dirty from the previous invalidate or become stale. **Safer extra:** also invalidate at the **start** of `solve()`, or at the end of `solve()`. Prefer **end of `solve()`** as well as add/remove — `setSizes` then is optional. **Pick end of `ScoreLayout.solve()` only** (single hook after positions exist). `computePreferredSize` always `solve` then `setSizes`; paint is after both. Impl: call `invalidateClefKeyCache()` on each staff at the **end of `solve()`**, including the `nt == 0` early return path.

---

# 9. Open questions

None. Invalidation hook = end of `ScoreLayout.solve()` (including empty early return). Lookup = floor via `Arrays.binarySearch` on `double[]`. Build = `TreeMap` then arrays.

---

# 10. Consulting notes (not extra work)

- `TreeMap.floorEntry` at lookup would drop the parallel arrays; user asked for `binarySearch` — do not switch.
- Extracting `ClefKeyCache` to its own file is unnecessary at this size.
- `drawContent` still scans all on-screen elements; unrelated.
