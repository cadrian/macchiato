# Chord Notehead & Accidental Placement Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Fix four chord-rendering bugs (overlapping seconds, misaligned noteheads with accidentals, colliding accidentals, wrong stem-X for split noteheads) plus ledger-line size/alignment, by replacing the per-notehead accidental constraint with a single deterministic chord-layout pass.

**Architecture:** A new `ChordLayout` class computes, for all noteheads on each stem side, their horizontal X offset (`position`), their accidental X (`accidentalOffset`), and the element's stem-X values in one non-iterative pass. `NoteHeadItem`'s two existing fields are redefined to mean "absolute notehead X" and "absolute accidental X". Ledger lines move from per-item glyph drawing to per-element filled rectangles.

**Tech Stack:** Java 21, Swing/AWT, Maven (multi-module: `Macchiato` core + `Macchiato-gui`), JUnit 4.13.2, SMuFL Bravura font.

## Global Constraints

- **Working agreement:** design-first; this plan implements the approved design in `Macchiato-gui/design.md` ("2026-07-12 — Chord notehead & accidental placement"). Do not deviate from the approved design without surfacing it first.
- **Reference for "correct":** standard engraving (Gould-style), NOT NWC parity.
- **Priority:** usable over pixel-perfect. Tunable constants left as named defaults; do not pixel-tune against screenshots.
- **Single-note preservation:** the `visitNote` (N=1) path must render identically to before — verify with the proof in the design.
- **Java 21**, `maven.compiler.source/target = 21`.
- **No new dependencies.** All work uses existing AWT/Swing/JUnit infra.
- **Run all GUI-module tests after each task:** `mvn -pl Macchiato-gui test -q` (the core `Macchiato` module is unaffected).
- **Package for new file:** `net.cadrian.macchiato.gui.editor.element` (where `NoteHeadItem`, `PositionedMusicalElement`, `AbstractPositionedMusicalItem` live).
- **GPL header:** every new/modified Java file preserves the existing GPL header block (copy from any file in the same package — do not remove).
- **Bravura glyph advance widths:** `NoteHeadItem` already exposes `getAccidentalWidth(zoom)` and notehead width via `EditorUtils.getWidth(glyphs, musicFont, zoom)`. Use these — do not hardcode pixel widths.

## File Structure

| File | Action | Responsibility |
|---|---|---|
| `Macchiato-gui/src/main/java/net/cadrian/macchiato/gui/editor/element/NoteHeadItem.java` | Modify | Redefine `position`/`accidentalOffset` semantics; update `draw`, `getWidth`, `getStemPositionX`, `getNotePositionX`; remove per-item ledger loop. |
| `Macchiato-gui/src/main/java/net/cadrian/macchiato/gui/editor/element/AbstractPositionedMusicalItem.java` | Modify | Remove `ledgerLineGlyphs` field + its constructor initialization (no longer drawn per-item). |
| `Macchiato-gui/src/main/java/net/cadrian/macchiato/gui/editor/element/ChordLayout.java` | **Create** | The deterministic layout algorithm. Pure function over partitioned notehead lists. |
| `Macchiato-gui/src/main/java/net/cadrian/macchiato/gui/editor/constraint/PositionedMusicalElementConstraintsSolver.java` | Modify | Keep stem-direction partitioning; call `ChordLayout` after partition; compute stem-X from all items; `solve()` returns `false`. |
| `Macchiato-gui/src/main/java/net/cadrian/macchiato/gui/editor/constraint/PositionedMusicalElementConstraintAccidental.java` | **Delete** | Superseded by `ChordLayout`. |
| `Macchiato-gui/src/main/java/net/cadrian/macchiato/gui/editor/element/PositionedMusicalElement.java` | Modify | Add element-level ledger-rectangle drawing pass. |
| `Macchiato-gui/src/test/java/net/cadrian/macchiato/gui/editor/element/TestChordLayout.java` | **Create** | JUnit tests for `ChordLayout`. |

**Task dependency order:** Task 1 (NoteHeadItem semantics) → Task 2 (ChordLayout, tested in isolation) → Task 3 (wire into solver + delete old constraint) → Task 4 (ledger rectangles + remove per-item ledgers) → Task 5 (full build + visual-ready verification).

---

### Task 1: Redefine `NoteHeadItem` field semantics

This task changes what `position` and `accidentalOffset` *mean*, updates all formulas in `NoteHeadItem` accordingly, but does NOT yet change who sets them (still the old constraint for now — the build stays green because the old constraint sets `accidentalOffset` to the same single-note value the new formula produces). `ChordLayout` in Task 2 will then set them correctly for chords.

**Files:**
- Modify: `Macchiato-gui/src/main/java/net/cadrian/macchiato/gui/editor/element/NoteHeadItem.java`
- Test: `Macchiato-gui/src/test/java/net/cadrian/macchiato/gui/editor/element/TestNoteHeadItem.java` (create)

**Interfaces:**
- Consumes: nothing new (same constructor signature).
- Produces: `NoteHeadItem` where `position` = absolute notehead X from element origin; `accidentalOffset` = absolute accidental X from element origin. Public getters `getPosition()` (already exists as `setPosition`/`position` via `getPositionX()` on the interface) and `getAccidentalOffset()` (exists) are the read API. `setPosition(double)` and `setAccidentalOffset(double)` (both exist) are the write API `ChordLayout` will use.

- [ ] **Step 1: Write the failing test for single-notehead semantics**

Create `Macchiato-gui/src/test/java/net/cadrian/macchiato/gui/editor/element/TestNoteHeadItem.java`:

```java
/*
 * (GPL header — copy from NoteHeadItem.java)
 */
package net.cadrian.macchiato.gui.editor.element;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiato.context.ApplicationContext;
import net.cadrian.macchiato.nwc.model.Accidental;
import net.cadrian.macchiato.nwc.model.Duration;
import net.cadrian.macchiato.nwc.model.NoteDuration;

public class TestNoteHeadItem {

	private NoteHeadItem newItem(final int position, final Accidental accidental) {
		final Duration duration = new Duration();
		duration.setDuration(NoteDuration.QUARTER);
		return new NoteHeadItem(new ApplicationContext(), position, duration, accidental, false,
				NoteHeadItem.StemPosition.LEFT, null);
	}

	@Test
	public void testNoteheadWithoutAccidental() {
		final NoteHeadItem item = newItem(2, null);
		item.setPosition(0);
		item.setAccidentalOffset(0);
		// With no accidental, notehead position == 0; stem-X = notehead width.
		Assert.assertEquals(0, item.getPositionX(), 0.001);
	}

	@Test
	public void testNoteheadWithAccidentalAbsoluteOffsets() {
		final NoteHeadItem item = newItem(2, Accidental.SHARP);
		final double zoom = 1.0;
		final double accW = item.getAccidentalWidth(zoom);
		// Simulate ChordLayout setting absolute positions: accidental at X=0,
		// notehead right after it.
		item.setAccidentalOffset(0);
		item.setPosition(accW + zoom / 10);
		Assert.assertEquals(accW + zoom / 10, item.getPositionX(), 0.001);
		Assert.assertEquals(0, item.getAccidentalOffset(), 0.001);
	}
}
```

- [ ] **Step 2: Run test to verify it compiles/fails appropriately**

Run: `mvn -pl Macchiato-gui test -q -Dtest=TestNoteHeadItem`
Expected: PASS (the setters/getters already exist; this test pins the semantics before the formula change). If it fails because `getPositionX()` doesn't reflect `setPosition`, that's the bug this task fixes — continue.

- [ ] **Step 3: Update `NoteHeadItem.draw()` to the new absolute semantics**

In `NoteHeadItem.java`, replace the `draw()` method body (the section that draws accidental + notehead, currently lines ~124-138) with logic using absolute offsets. The accidental is drawn at `x + accidentalOffset`; the notehead at `x + position`. Remove the conditional shift.

Replace this block in `draw()`:
```java
		if (accidentalGlyphs != null) {
			final GlyphVector gvAccidental = musicFont.getFont(zoom).createGlyphVector(g2.getFontRenderContext(),
					accidentalGlyphs);
			final Shape accidentalShape = gvAccidental.getOutline((float) (posx + position), (float) posy);
			g2.fill(accidentalShape);

			final GlyphVector gvNotehead = musicFont.getFont(zoom).createGlyphVector(g2.getFontRenderContext(), glyphs);
			final Shape noteHeadShape = gvNotehead.getOutline((float) (posx + position + accidentalOffset),
					(float) posy);
			g2.fill(noteHeadShape);
		} else {
			final GlyphVector gvNotehead = musicFont.getFont(zoom).createGlyphVector(g2.getFontRenderContext(), glyphs);
			final Shape noteHeadShape = gvNotehead.getOutline((float) (posx + position), (float) posy);
			g2.fill(noteHeadShape);
		}
```
with:
```java
		if (accidentalGlyphs != null) {
			final GlyphVector gvAccidental = musicFont.getFont(zoom).createGlyphVector(g2.getFontRenderContext(),
					accidentalGlyphs);
			final Shape accidentalShape = gvAccidental.getOutline((float) (posx + accidentalOffset), (float) posy);
			g2.fill(accidentalShape);
		}

		final GlyphVector gvNotehead = musicFont.getFont(zoom).createGlyphVector(g2.getFontRenderContext(), glyphs);
		final Shape noteHeadShape = gvNotehead.getOutline((float) (posx + position), (float) posy);
		g2.fill(noteHeadShape);
```

Note: `posx = x` stays (the element origin). The ledger-line loop earlier in `draw()` (lines ~106-122) still uses `posx` — **leave it untouched in this task**; Task 4 moves it. The `posx` it uses will be `x + 0` for a single note (correct today); for chords Task 4 replaces this code entirely.

- [ ] **Step 4: Update `getWidth()`, `getStemPositionX()`, `getNotePositionX()`**

In `NoteHeadItem.java`, replace:
```java
	@Override
	public double getWidth(final double zoom) {
		return accidentalOffset + EditorUtils.getWidth(glyphs, musicFont, zoom)
				+ (extraGlyphs == null ? 0
						: itemDuration.getDotted() * (EditorUtils.getWidth(extraGlyphs, musicFont, zoom) + zoom / 10))
				+ EditorUtils.getDurationWidth(duration, zoom);
	}

	@Override
	public double getStemPositionX(final double zoom) {
		// TODO will change with chords, when stems can be on the other side
		return accidentalOffset + EditorUtils.getWidth(glyphs, musicFont, zoom);
	}

	@Override
	public double getNotePositionX(final double zoom) {
		return accidentalOffset;
	}
```
with:
```java
	@Override
	public double getWidth(final double zoom) {
		return position + EditorUtils.getWidth(glyphs, musicFont, zoom)
				+ (extraGlyphs == null ? 0
						: itemDuration.getDotted() * (EditorUtils.getWidth(extraGlyphs, musicFont, zoom) + zoom / 10))
				+ EditorUtils.getDurationWidth(duration, zoom);
	}

	@Override
	public double getStemPositionX(final double zoom) {
		return position + EditorUtils.getWidth(glyphs, musicFont, zoom);
	}

	@Override
	public double getNotePositionX(final double zoom) {
		return position;
	}
```

Rationale: under absolute semantics, the notehead occupies `[position, position + noteheadW]`. Stem-up X = right edge of notehead = `position + noteheadW`. Stem-down X = left edge = `position`. Width spans from the leftmost drawn glyph (which is now `position` for the notehead; the accidental at `accidentalOffset` is to its left and `accidentalOffset + accidentalWidth <= position` by invariant, so the notehead's `position` is the right edge of the accidental region) — `position + noteheadW` covers it.

- [ ] **Step 5: Run tests**

Run: `mvn -pl Macchiato-gui test -q -Dtest=TestNoteHeadItem`
Expected: PASS.

Run: `mvn -pl Macchiato-gui test-compile -q`
Expected: clean compile (the old `PositionedMusicalElementConstraintAccidental` still calls `setAccidentalOffset`, which still exists — green).

- [ ] **Step 6: Commit**

```bash
git add Macchiato-gui/src/main/java/net/cadrian/macchiato/gui/editor/element/NoteHeadItem.java \
        Macchiato-gui/src/test/java/net/cadrian/macchiato/gui/editor/element/TestNoteHeadItem.java
git commit -m "Redefine NoteHeadItem position/accidentalOffset as absolute X offsets"
```

---

### Task 2: Create `ChordLayout` (tested in isolation)

Pure algorithm. Inputs: a list of `NoteHeadItem` on one stem side, the `zoom`, the notehead width, the stem side (`up` or `down`). Outputs: sets `position` and `accidentalOffset` on each item; returns `stemX` for that side. No AWT, no drawing — fully unit-testable.

**Files:**
- Create: `Macchiato-gui/src/main/java/net/cadrian/macchiato/gui/editor/element/ChordLayout.java`
- Test: `Macchiato-gui/src/test/java/net/cadrian/macchiato/gui/editor/element/TestChordLayout.java`

**Interfaces:**
- Consumes: `NoteHeadItem` (its `getPositionY()` returns the staff position as a double — that's the pitch; `hasAccidental()`, `getAccidentalWidth(zoom)`, `setPosition(double)`, `setAccidentalOffset(double)`). `EditorUtils.getWidth(noteheadGlyphs, musicFont, zoom)` for notehead width — but to keep `ChordLayout` testable without constructing font-dependent widths, the notehead width is **passed in** as a parameter.
- Produces: `ChordLayout.layout(List<NoteHeadItem> items, double noteheadWidth, double zoom, boolean up)` returning `double stemX`. Sets `position`/`accidentalOffset` on every item as a side effect.

**Algorithm (from design, per stem side):**

1. **Sort by pitch** ascending (`getPositionY()`). Record original items.
2. **Voicing (seconds):** scan the sorted list; group consecutive items where `|ΔPos| == 1`. Within a group, alternate offsets starting from "opposite the stem": stem-up → pattern `0, noteheadW, 0, noteheadW, ...` (lowest at 0); stem-down → pattern `noteheadW, 0, noteheadW, 0, ...` (lowest at noteheadW, i.e. opposite the stem which is on the left). Isolated notes get offset 0.
3. **Accidental stacking:** of items with accidentals, sorted ascending by pitch, walk upward; if within `≤ ACCIDENTAL_COLLIDE_THRESHOLD` (default 2) position-steps of the previous, increment column; else reset column to 0. Track `maxCol`.
4. **Column width** = `max(accidentalWidth among side's accidentals) + zoom/10` (or 0 if no accidentals).
5. **sideAccSpace** = `(maxCol + 1) * colWidth` if any accidentals, else 0.
6. **Per item:** `position = voicingOffset + sideAccSpace`. For items with accidentals: `rightEdge = position - zoom/10 - column * colWidth`; `accidentalOffset = rightEdge - thisAccidentalWidth`. For items without accidentals: `accidentalOffset` = irrelevant (set to 0 for cleanliness; `draw()` won't use it).
7. **stemX:** `up` → `max(position + noteheadWidth)`; `down` → `min(position)`.

- [ ] **Step 1: Write failing tests**

Create `Macchiato-gui/src/test/java/net/cadrian/macchiato/gui/editor/element/TestChordLayout.java`:

```java
/*
 * (GPL header — copy from NoteHeadItem.java)
 */
package net.cadrian.macchiato.gui.editor.element;

import java.util.ArrayList;
import java.util.List;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiato.context.ApplicationContext;
import net.cadrian.macchiato.nwc.model.Accidental;
import net.cadrian.macchiato.nwc.model.Duration;
import net.cadrian.macchiato.nwc.model.NoteDuration;

public class TestChordLayout {

	private static final double NOTEHEAD_W = 10.0;
	private static final double ZOOM = 1.0;

	private NoteHeadItem newItem(final int position, final Accidental accidental) {
		final Duration duration = new Duration();
		duration.setDuration(NoteDuration.QUARTER);
		return new NoteHeadItem(new ApplicationContext(), position, duration, accidental, false,
				NoteHeadItem.StemPosition.LEFT, null);
	}

	@Test
	public void testSingleNoteNoAccidental() {
		final List<NoteHeadItem> items = new ArrayList<>();
		items.add(newItem(2, null));
		final double stemX = ChordLayout.layout(items, NOTEHEAD_W, ZOOM, false);
		// down stem: stemX = min(position) = 0
		Assert.assertEquals(0, items.get(0).getPositionX(), 0.001);
		Assert.assertEquals(0, stemX, 0.001);
	}

	@Test
	public void testSecondIntervalStemUp() {
		// positions 2 and 3 (a second), stem up.
		final List<NoteHeadItem> items = new ArrayList<>();
		items.add(newItem(2, null));
		items.add(newItem(3, null));
		ChordLayout.layout(items, NOTEHEAD_W, ZOOM, true);
		// Lower (pos 2) at offset 0, upper (pos 3) at NOTEHEAD_W.
		final NoteHeadItem lower = items.get(0);
		final NoteHeadItem upper = items.get(1);
		Assert.assertEquals(0, lower.getPositionX(), 0.001);
		Assert.assertEquals(NOTEHEAD_W, upper.getPositionX(), 0.001);
	}

	@Test
	public void testSecondIntervalStemDown() {
		// positions 2 and 3 (a second), stem down.
		final List<NoteHeadItem> items = new ArrayList<>();
		items.add(newItem(2, null));
		items.add(newItem(3, null));
		ChordLayout.layout(items, NOTEHEAD_W, ZOOM, false);
		// Lower (pos 2) at NOTEHEAD_W (opposite stem), upper (pos 3) at 0 (stem side).
		final NoteHeadItem lower = items.get(0);
		final NoteHeadItem upper = items.get(1);
		Assert.assertEquals(NOTEHEAD_W, lower.getPositionX(), 0.001);
		Assert.assertEquals(0, upper.getPositionX(), 0.001);
	}

	@Test
	public void testThirdIntervalNoVoicing() {
		// positions 2 and 4 (a third) — no offset, both at 0.
		final List<NoteHeadItem> items = new ArrayList<>();
		items.add(newItem(2, null));
		items.add(newItem(4, null));
		ChordLayout.layout(items, NOTEHEAD_W, ZOOM, true);
		Assert.assertEquals(0, items.get(0).getPositionX(), 0.001);
		Assert.assertEquals(0, items.get(1).getPositionX(), 0.001);
	}

	@Test
	public void testAccidentalAlignment() {
		// positions 2 (sharp) and 6 (no accidental), a fourth apart — no collision.
		// Both noteheads must align: same sideAccSpace added to both.
		final List<NoteHeadItem> items = new ArrayList<>();
		final NoteHeadItem withAcc = newItem(2, Accidental.SHARP);
		final NoteHeadItem noAcc = newItem(6, null);
		items.add(withAcc);
		items.add(noAcc);
		ChordLayout.layout(items, NOTEHEAD_W, ZOOM, true);
		// Both positions must be equal (both get sideAccSpace).
		Assert.assertEquals(withAcc.getPositionX(), noAcc.getPositionX(), 0.001);
	}

	@Test
	public void testAccidentalStacking() {
		// positions 2 (sharp) and 3 (sharp), a second apart — collide → column 0,1.
		final List<NoteHeadItem> items = new ArrayList<>();
		final NoteHeadItem lower = newItem(2, Accidental.SHARP);
		final NoteHeadItem upper = newItem(3, Accidental.SHARP);
		items.add(lower);
		items.add(upper);
		ChordLayout.layout(items, NOTEHEAD_W, ZOOM, true);
		// Upper accidental (column 1) must be further left than lower (column 0).
		Assert.assertTrue("upper accidental should be left of lower",
				upper.getAccidentalOffset() < lower.getAccidentalOffset());
	}

	@Test
	public void testStemXFromAllItemsStemUp() {
		// positions 2 and 3 (second, stem up): upper at NOTEHEAD_W.
		// stemUpX = max(position + NOTEHEAD_W) = NOTEHEAD_W + NOTEHEAD_W.
		final List<NoteHeadItem> items = new ArrayList<>();
		items.add(newItem(2, null));
		items.add(newItem(3, null));
		final double stemX = ChordLayout.layout(items, NOTEHEAD_W, ZOOM, true);
		Assert.assertEquals(2 * NOTEHEAD_W, stemX, 0.001);
	}
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `mvn -pl Macchiato-gui test -q -Dtest=TestChordLayout`
Expected: compile failure (`ChordLayout` does not exist).

- [ ] **Step 3: Create `ChordLayout.java`**

Create `Macchiato-gui/src/main/java/net/cadrian/macchiato/gui/editor/element/ChordLayout.java`:

```java
/*
 * This file is part of Macchiato.
 *
 * Macchiato is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3 of the License.
 *
 * Macchiato is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with Macchiato.  If not, see <http://www.gnu.org/licenses/>.
 */
package net.cadrian.macchiato.gui.editor.element;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Deterministic, one-shot layout of noteheads on one stem side of a chord
 * (or single note). Computes each notehead's absolute X offset
 * ({@link NoteHeadItem#getPositionX()}) and each accidental's absolute X
 * offset ({@link NoteHeadItem#getAccidentalOffset()}), plus the stem-X for
 * the side. Replaces the former per-item iterative accidental constraint.
 *
 * <p>Reference: standard engraving (Gould). Priority: usable over
 * pixel-perfect.
 */
public final class ChordLayout {

	/** Position-step threshold: |ΔPos| == this means a second (voicing applies). */
	private static final int VOICING_SECOND_THRESHOLD = 1;
	/** Position-step threshold at or below which two accidentals collide (a third or less). */
	private static final int ACCIDENTAL_COLLIDE_THRESHOLD = 2;

	private ChordLayout() {
		// no instances
	}

	/**
	 * Lay out one stem side. Sets {@code position} and {@code accidentalOffset}
	 * on every item as a side effect.
	 *
	 * @param items         noteheads on this side (unsorted; will be sorted by pitch)
	 * @param noteheadWidth width of a notehead glyph at this zoom
	 * @param zoom          current zoom
	 * @param up            true if this is the stem-up side, false for stem-down
	 * @return the stem-X for this side (rightmost right edge if up, leftmost left edge if down)
	 */
	public static double layout(final List<NoteHeadItem> items, final double noteheadWidth, final double zoom,
			final boolean up) {
		if (items.isEmpty()) {
			return 0;
		}

		// Sort ascending by pitch (getPositionY returns the staff position).
		final List<NoteHeadItem> sorted = new ArrayList<>(items);
		sorted.sort(Comparator.comparingDouble(NoteHeadItem::getPositionY));

		// Step 1: voicing offsets (seconds).
		final double[] voicing = computeVoicing(sorted, noteheadWidth, up);

		// Steps 2-3: accidental stacking.
		final double[] columns = computeAccidentalColumns(sorted);
		double maxAccidentalWidth = 0;
		for (final NoteHeadItem item : sorted) {
			if (item.hasAccidental()) {
				maxAccidentalWidth = Math.max(maxAccidentalWidth, item.getAccidentalWidth(zoom));
			}
		}
		final double colWidth = maxAccidentalWidth > 0 ? maxAccidentalWidth + zoom / 10 : 0;
		int maxCol = 0;
		for (int i = 0; i < sorted.size(); i++) {
			if (sorted.get(i).hasAccidental()) {
				maxCol = Math.max(maxCol, (int) columns[i]);
			}
		}
		final double sideAccSpace = maxAccidentalWidth > 0 ? (maxCol + 1) * colWidth : 0;

		// Step 4: assign positions and accidental offsets.
		double stemX = up ? -Double.MAX_VALUE : Double.MAX_VALUE;
		for (int i = 0; i < sorted.size(); i++) {
			final NoteHeadItem item = sorted.get(i);
			final double position = voicing[i] + sideAccSpace;
			item.setPosition(position);
			if (item.hasAccidental()) {
				final double thisAccW = item.getAccidentalWidth(zoom);
				final int col = (int) columns[i];
				final double rightEdge = position - zoom / 10 - col * colWidth;
				item.setAccidentalOffset(rightEdge - thisAccW);
			} else {
				item.setAccidentalOffset(0);
			}
			if (up) {
				stemX = Math.max(stemX, position + noteheadWidth);
			} else {
				stemX = Math.min(stemX, position);
			}
		}
		return stemX;
	}

	/**
	 * Alternating offset for runs of seconds. Stem-up: lowest at 0, then
	 * NOTEHEAD_W, 0, ... Stem-down: lowest at NOTEHEAD_W, then 0, NOTEHEAD_W, ...
	 */
	private static double[] computeVoicing(final List<NoteHeadItem> sorted, final double noteheadWidth,
			final boolean up) {
		final double[] voicing = new double[sorted.size()];
		int runStart = -1;
		for (int i = 0; i < sorted.size(); i++) {
			final boolean continuesRun = i > 0
					&& Math.abs(sorted.get(i).getPositionY() - sorted.get(i - 1).getPositionY()) <= VOICING_SECOND_THRESHOLD;
			if (continuesRun) {
				if (runStart == -1) {
					runStart = i - 1;
				}
			} else {
				if (runStart != -1) {
					assignRun(voicing, runStart, i - 1, noteheadWidth, up);
					runStart = -1;
				}
			}
		}
		if (runStart != -1) {
			assignRun(voicing, runStart, sorted.size() - 1, noteheadWidth, up);
		}
		return voicing;
	}

	private static void assignRun(final double[] voicing, final int start, final int end, final double noteheadWidth,
			final boolean up) {
		for (int i = start; i <= end; i++) {
			final int indexInRun = i - start;
			final boolean oppositeStem = (indexInRun % 2 == 0); // lowest is opposite stem
			if (up) {
				voicing[i] = oppositeStem ? 0 : noteheadWidth;
			} else {
				voicing[i] = oppositeStem ? noteheadWidth : 0;
			}
		}
	}

	/**
	 * Column index per item (0 = rightmost accidental column). Colliding
	 * accidentals (≤ ACCIDENTAL_COLLIDE_THRESHOLD steps apart) step left.
	 */
	private static double[] computeAccidentalColumns(final List<NoteHeadItem> sorted) {
		final double[] columns = new double[sorted.size()];
		double prevPitch = Double.NaN;
		int col = 0;
		for (int i = 0; i < sorted.size(); i++) {
			if (!sorted.get(i).hasAccidental()) {
				continue;
			}
			final double pitch = sorted.get(i).getPositionY();
			if (!Double.isNaN(prevPitch) && Math.abs(pitch - prevPitch) <= ACCIDENTAL_COLLIDE_THRESHOLD) {
				col++;
			} else {
				col = 0;
			}
			columns[i] = col;
			prevPitch = pitch;
		}
		return columns;
	}
}
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `mvn -pl Macchiato-gui test -q -Dtest=TestChordLayout`
Expected: all 7 tests PASS.

- [ ] **Step 5: Commit**

```bash
git add Macchiato-gui/src/main/java/net/cadrian/macchiato/gui/editor/element/ChordLayout.java \
        Macchiato-gui/src/test/java/net/cadrian/macchiato/gui/editor/element/TestChordLayout.java
git commit -m "Add ChordLayout: deterministic chord notehead/accidental placement"
```

---

### Task 3: Wire `ChordLayout` into the solver; delete the old accidental constraint

**Files:**
- Modify: `Macchiato-gui/src/main/java/net/cadrian/macchiato/gui/editor/constraint/PositionedMusicalElementConstraintsSolver.java`
- Delete: `Macchiato-gui/src/main/java/net/cadrian/macchiato/gui/editor/constraint/PositionedMusicalElementConstraintAccidental.java`
- Test: `Macchiato-gui/src/test/java/net/cadrian/macchiato/gui/editor/constraint/TestPositionedMusicalElementConstraintsSolver.java` (create)

**Interfaces:**
- Consumes: `ChordLayout.layout(...)` (from Task 2). `NoteHeadItem` (Task 1).
- Produces: `PositionedMusicalElementConstraintsSolver` whose constructor runs partitioning + `ChordLayout` and whose `solve()` returns `false`; `getStemUpX()`/`getStemDownX()` reflect all items.

- [ ] **Step 1: Write a failing test for the solver end-to-end**

Create `Macchiato-gui/src/test/java/net/cadrian/macchiato/gui/editor/constraint/TestPositionedMusicalElementConstraintsSolver.java`:

```java
/*
 * (GPL header)
 */
package net.cadrian.macchiato.gui.editor.constraint;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiato.context.ApplicationContext;
import net.cadrian.macchiato.gui.editor.element.NoteHeadItem;
import net.cadrian.macchiato.gui.editor.element.PositionedMusicalItem;
import net.cadrian.macchiato.nwc.model.Accidental;
import net.cadrian.macchiato.nwc.model.Duration;
import net.cadrian.macchiato.nwc.model.NoteDuration;
import net.cadrian.macchiato.nwc.model.StemDirection;

public class TestPositionedMusicalElementConstraintsSolver {

	private NoteHeadItem newItem(final int position, final Accidental accidental, final boolean stemUp) {
		final Duration duration = new Duration();
		duration.setDuration(NoteDuration.QUARTER);
		return new NoteHeadItem(new ApplicationContext(), position, duration, accidental, false,
				stemUp ? NoteHeadItem.StemPosition.RIGHT : NoteHeadItem.StemPosition.LEFT, StemDirection.AUTO);
	}

	@Test
	public void testStemUpSecondSplitsNoteheads() {
		// positions 2,3 stem up (both RIGHT → itemsUp).
		final List<PositionedMusicalItem> items = new ArrayList<>();
		items.add(newItem(2, null, true));
		items.add(newItem(3, null, true));

		final List<PositionedMusicalItem> up = new ArrayList<>();
		final List<PositionedMusicalItem> down = new ArrayList<>();
		final double zoom = 1.0;
		final PositionedMusicalElementConstraintsSolver solver = new PositionedMusicalElementConstraintsSolver(items,
				zoom, up::add, d -> {
				}, down::add, d -> {
				}, i -> {
				}, d -> {
				});
		// Drive solve (should be a no-op returning false) and read stem X.
		Assert.assertFalse(solver.solve());
		Assert.assertFalse(solver.solve()); // idempotent
		// Both items landed on the up side.
		Assert.assertEquals(2, up.size());
		// stemUpX must account for the upper notehead (which sits at +noteheadW).
		Assert.assertTrue("stemUpX must reflect split noteheads", solver.getStemUpX() > 0);
	}
}
```

- [ ] **Step 2: Run the test to verify it fails**

Run: `mvn -pl Macchiato-gui test -q -Dtest=TestPositionedMusicalElementConstraintsSolver`
Expected: FAIL — `solve()` currently returns `true` (the old accidental constraint changes things), and/or `getStemUpX()` reads only `items.get(0)`.

- [ ] **Step 3: Add `getNoteheadWidth` to `NoteHeadItem`**

`ChordLayout` needs the notehead glyph width to compute voicing offsets and stem-X. Add this method to `NoteHeadItem.java` (near `getAccidentalWidth`):

```java
	/** Width of the notehead glyph alone (no accidental, no dots), at this zoom. */
	public double getNoteheadWidth(final double zoom) {
		return EditorUtils.getWidth(glyphs, musicFont, zoom);
	}
```

- [ ] **Step 4: Rewrite the solver constructor + `solve()`**

In `PositionedMusicalElementConstraintsSolver.java`, replace the constructor body's third block (the per-item accidental constraint creation, currently):

```java
		for (final PositionedMusicalItem item : items) {
			final ConstraintNode<PositionedMusicalItem> node = new ConstraintNode<>(item);
			nodes.put(item, node);
			node.addConstraint(new PositionedMusicalElementConstraintAccidental(item, zoom));
		}

		stemUpX = items.get(0).getStemPositionX(zoom);
		stemDownX = items.get(0).getNotePositionX(zoom);
```

with deterministic `ChordLayout` calls. The constructor keeps its existing signature and its `StemDirectionDetector`/`StemDirectionDispatcher` partitioning (unchanged). After the dispatch loop, collect noteheads into per-side lists and call `ChordLayout`. Add two fields:

```java
	private final List<NoteHeadItem> upNotes = new ArrayList<>();
	private final List<NoteHeadItem> downNotes = new ArrayList<>();
```

The replacement block (placed after the dispatch loop, where the old `nodes` loop was):

```java
		// Deterministic chord layout replaces the per-item accidental constraint.
		// Collect noteheads per side based on the StemPosition the dispatcher used
		// (RIGHT = up, LEFT = down). For WHOLE notes (StemPosition null), fall back
		// to the auto-detected direction; if none, default to the up side.
		for (final PositionedMusicalItem item : items) {
			if (item instanceof final NoteHeadItem nhi) {
				if (nhi.getStemPosition() == NoteHeadItem.StemPosition.RIGHT) {
					upNotes.add(nhi);
				} else if (nhi.getStemPosition() == NoteHeadItem.StemPosition.LEFT) {
					downNotes.add(nhi);
				} else if (auto == up) {
					upNotes.add(nhi);
				} else if (auto == down) {
					downNotes.add(nhi);
				} else {
					// WHOLE note with no stem — still needs notehead placement.
					upNotes.add(nhi);
				}
			}
		}

		final double noteheadWidth = noteheadWidthOf(items, zoom);
		stemUpX = ChordLayout.layout(upNotes, noteheadWidth, zoom, true);
		stemDownX = ChordLayout.layout(downNotes, noteheadWidth, zoom, false);
```

Add the helper:

```java
	private static double noteheadWidthOf(final List<PositionedMusicalItem> items, final double zoom) {
		for (final PositionedMusicalItem item : items) {
			if (item instanceof final NoteHeadItem nhi) {
				return nhi.getNoteheadWidth(zoom);
			}
		}
		return 0;
	}
```

Replace `solve()` (remove the `nodes` iteration entirely):

```java
	@Override
	public boolean solve() {
		return false; // layout is deterministic, done in the constructor
	}
```

**Cleanup:** remove the `nodes` field (`private final Map<PositionedMusicalItem, ConstraintNode<PositionedMusicalItem>> nodes = new HashMap<>();`), the `ConstraintNode` import, and the `PositionedMusicalElementConstraintAccidental` import. Add `import net.cadrian.macchiato.gui.editor.element.ChordLayout;` and `import net.cadrian.macchiato.gui.editor.element.NoteHeadItem;` (the latter likely already present). Remove now-unused imports (`java.util.HashMap`, `java.util.Map`) if nothing else uses them.

- [ ] **Step 5: Delete the old accidental constraint**

```bash
git rm Macchiato-gui/src/main/java/net/cadrian/macchiato/gui/editor/constraint/PositionedMusicalElementConstraintAccidental.java
```

- [ ] **Step 6: Run tests + compile**

Run: `mvn -pl Macchiato-gui test -q -Dtest=TestPositionedMusicalElementConstraintsSolver`
Expected: PASS.

Run: `mvn -pl Macchiato-gui test-compile -q`
Expected: clean (no references to the deleted class).

Run: `mvn -pl Macchiato-gui test -q`
Expected: all tests PASS.

- [ ] **Step 7: Commit**

```bash
git add -A Macchiato-gui/src
git commit -m "Wire ChordLayout into solver; remove per-item accidental constraint"
```

---

### Task 4: Move ledger lines to element-level rectangles

Ledgers must track the new per-notehead `position` (Task 1), span the union of split-notehead X's, and size to the notehead (not the glyph). Move from `NoteHeadItem` to `PositionedMusicalElement`, drawn as filled rectangles using the `legerLineThickness` engraving default.

**Files:**
- Modify: `Macchiato-gui/src/main/java/net/cadrian/macchiato/gui/editor/element/NoteHeadItem.java` (remove ledger loop)
- Modify: `Macchiato-gui/src/main/java/net/cadrian/macchiato/gui/editor/element/AbstractPositionedMusicalItem.java` (remove `ledgerLineGlyphs`)
- Modify: `Macchiato-gui/src/main/java/net/cadrian/macchiato/gui/editor/element/RestItem.java` (it reads `ledgerLineGlyphs` — switch to its own local field or keep rest ledgers as-is)
- Modify: `Macchiato-gui/src/main/java/net/cadrian/macchiato/gui/editor/element/PositionedMusicalElement.java` (add ledger rectangle pass)

**Interfaces:**
- Consumes: `NoteHeadItem.getPositionX()` (notehead left edge), `getNoteheadWidth(zoom)`, `getPositionY()` (pitch). `EditorUtils.getPosition`, `getPixelsPerStaffSpace`. `musicFont.getEngravingDefault("legerLineThickness", 0.16)`.
- Produces: `PositionedMusicalElement.draw()` draws ledgers for the whole chord.

- [ ] **Step 1: Remove the ledger loop from `NoteHeadItem.draw()`**

In `NoteHeadItem.java`, delete the block (currently the `if (itemPosition < -4) {...} else if (itemPosition > 4) {...}` ledger loop, lines ~106-122). `draw()` now only draws the accidental + notehead + extra glyphs.

- [ ] **Step 2: Remove `ledgerLineGlyphs` from `AbstractPositionedMusicalItem`**

In `AbstractPositionedMusicalItem.java`:
- Delete the `protected final String ledgerLineGlyphs;` field declaration.
- Delete the constructor block that sets it:
```java
		if (itemPosition < -4 || itemPosition > 4) {
			ledgerLineGlyphs = Character.toString(musicFont.getGlyph("legerLine").getCharacter());
		} else {
			ledgerLineGlyphs = null;
		}
```

- [ ] **Step 3: Give `RestItem` its own ledger glyph field (decouple)**

`RestItem.draw()` (lines ~79-84) uses `ledgerLineGlyphs` for whole/half rests above/below the staff. Since the shared field is removed, give `RestItem` a private field. In `RestItem.java`:

Add field:
```java
	private final String ledgerLineGlyphs;
```
Set it in the constructor (find the constructor; add):
```java
		ledgerLineGlyphs = Character.toString(musicFont.getGlyph("legerLine").getCharacter());
```
(Rest ledgers are drawn per-rest at `posx = x`; rest X doesn't change with chord layout, so the glyph approach stays fine for rests. Only notehead ledgers move to rectangles.)

- [ ] **Step 4: Add the ledger-rectangle pass to `PositionedMusicalElement.draw()`**

In `PositionedMusicalElement.draw()`, after the `refreshLayout(zoom)` call but before drawing items, add a call to a new private method. Insert after the color-setup block, before the `for (itemUp : itemsUp)` loop:

```java
		drawLedgers(g2, x, y, zoom);
```

Add the method (place it near `drawStem`):

```java
	/**
	 * Draws ledger lines for the whole chord as filled rectangles, one per
	 * ledger Y, spanning the union of all laid-out notehead X's plus a
	 * half-notehead extension on each side. Replaces the former per-notehead
	 * glyph approach, which broke under chord voicing offsets.
	 */
	private void drawLedgers(final Graphics2D g2, final double x, final double y, final double zoom) {
		// Gather all noteheads (both sides + treat them uniformly for ledger Y).
		final List<PositionedMusicalItem> notes = new ArrayList<>();
		notes.addAll(itemsUp);
		notes.addAll(itemsDown);

		// Collect the set of ledger Y positions needed (even positions only).
		// Below the staff: positions -6,-8,...  Above: 6,8,...
		final java.util.TreeSet<Integer> ledgerPositions = new java.util.TreeSet<>();
		for (final PositionedMusicalItem item : notes) {
			final int pos = (int) item.getPositionY();
			if (pos < -4) {
				for (int p = -6; p >= pos; p -= 2) {
					ledgerPositions.add(p);
				}
			} else if (pos > 4) {
				for (int p = 6; p <= pos; p += 2) {
					ledgerPositions.add(p);
				}
			}
		}
		if (ledgerPositions.isEmpty()) {
			return;
		}

		// Compute X span: union of notehead [position, position+W] across all notes
		// that have any ledger at all (only notes contributing to ledgerPositions
		// should widen the span — but in practice all chord notes with |pos|>4 do;
		// a note inside the staff doesn't extend the ledger, so filter).
		double xMin = Double.MAX_VALUE;
		double xMax = -Double.MAX_VALUE;
		double noteheadW = 0;
		for (final PositionedMusicalItem item : notes) {
			final int pos = (int) item.getPositionY();
			if (pos >= -4 && pos <= 4) {
				continue; // inside the staff, no ledger contribution
			}
			if (item instanceof final NoteHeadItem nhi) {
				final double left = nhi.getPositionX();
				final double w = nhi.getNoteheadWidth(zoom);
				xMin = Math.min(xMin, left);
				xMax = Math.max(xMax, left + w);
				noteheadW = w;
			}
		}
		if (noteheadW == 0) {
			return; // no noteheads above/below — nothing to draw
		}

		final double extension = noteheadW / 2;
		final double x0 = x + xMin - extension;
		final double x1 = x + xMax + extension;

		final double thickness = musicFont.getEngravingDefault("legerLineThickness", 0.16)
				* EditorUtils.getPixelsPerStaffSpace(musicFont, zoom);
		final double halfThickness = thickness / 2;

		for (final int pos : ledgerPositions) {
			// Y for this ledger position. Below the staff: pos is -6,-8,...
			// The existing per-item formula used (pos + 3) for below, (pos + 5) for above.
			final double posLedgery;
			if (pos < 0) {
				posLedgery = y - EditorUtils.getPosition(pos + 3, musicFont, zoom);
			} else {
				posLedgery = y - EditorUtils.getPosition(pos + 5, musicFont, zoom);
			}
			final Rectangle2D ledger = new Rectangle2D.Double(x0, posLedgery - halfThickness, x1 - x0, thickness);
			g2.fill(ledger);
		}
	}
```

- [ ] **Step 5: Compile + run all tests**

Run: `mvn -pl Macchiato-gui test -q`
Expected: all tests PASS, clean compile.

- [ ] **Step 6: Commit**

```bash
git add Macchiato-gui/src
git commit -m "Draw chord ledger lines as element-level rectangles; size to notehead"
```

---

### Task 5: Full build + visual readiness verification

**Files:** none (verification only).

- [ ] **Step 1: Full clean build of the GUI module**

Run: `mvn -pl Macchiato-gui clean test -q`
Expected: BUILD SUCCESS, all tests pass.

- [ ] **Step 2: Verify the whole repo builds**

Run: `mvn clean install -q -DskipTests`
Expected: BUILD SUCCESS (both modules).

- [ ] **Step 3: Confirm no stray references to removed code**

Run: `grep -rn "PositionedMusicalElementConstraintAccidental\|ledgerLineGlyphs" Macchiato-gui/src/main`
Expected: no matches (the only `ledgerLineGlyphs` left is the new private one in `RestItem.java`, which is in `src/main` — so exclude it: `grep -rn "PositionedMusicalElementConstraintAccidental" Macchiato-gui/src/main` should be empty; `ledgerLineGlyphs` should appear only in `RestItem.java`).

- [ ] **Step 4: Update `design.md` with the implementation record**

Append to the "2026-07-12 — Chord notehead & accidental placement" section in `Macchiato-gui/design.md`:

```markdown
### Implemented (plan: docs/superpowers/plans/2026-07-12-chord-placement.md)
All four scope items + ledger lines, per the design above. Files touched:
`NoteHeadItem.java` (field semantics, `getNoteheadWidth`, ledger loop
removed), `AbstractPositionedMusicalItem.java` (`ledgerLineGlyphs`
removed), `ChordLayout.java` (new), `PositionedMusicalElementConstraintsSolver.java`
(deterministic layout, `solve()` no-op, stem-X from all items),
`PositionedMusicalElementConstraintAccidental.java` (deleted),
`PositionedMusicalElement.java` (element-level ledger rectangles),
`RestItem.java` (own `ledgerLineGlyphs` field). New tests:
`TestNoteHeadItem`, `TestChordLayout`,
`TestPositionedMusicalElementConstraintsSolver`.

Awaiting visual confirmation against a chord-containing test file before
closing.
```

- [ ] **Step 5: Commit**

```bash
git add Macchiato-gui/design.md
git commit -m "design.md: record chord placement implementation"
```

---

## Verification Checklist (self-review)

**Spec coverage** — each design section maps to a task:
- Data model change (`position`/`accidentalOffset` semantics) → Task 1 ✓
- `ChordLayout` algorithm (voicing, stacking, stem-X) → Task 2 ✓
- Wire into solver, delete old constraint → Task 3 ✓
- Ledger lines (size, alignment, span) → Task 4 ✓
- Single-note preservation → Task 1 Step 1 test + Task 2 `testSingleNoteNoAccidental` ✓
- Tunable constants (`VOICING_SECOND_THRESHOLD`, `ACCIDENTAL_COLLIDE_THRESHOLD`) → Task 2 code ✓

**Placeholder scan:** none — every step has concrete code or an exact command.

**Type consistency:** `ChordLayout.layout(List<NoteHeadItem>, double, double, boolean)` is used identically in Test (Task 2) and Solver (Task 3). `NoteHeadItem.getNoteheadWidth(zoom)` defined in Task 3 Step 4, used in Task 3 Step 3 and Task 4 Step 4 — consistent.

**Known risk:** Task 3's partition-collection logic (the `StemPosition`/`auto` fallback) is the one nuanced spot — the test `testStemUpSecondSplitsNoteheads` covers it. If a chord with mixed WHOLE + non-WHOLE notes exposes a partition gap, that test will need extension; the design's "out of scope" (two-voice chords) means WHOLE-chord + beamed-chord mixes aren't exercised.
