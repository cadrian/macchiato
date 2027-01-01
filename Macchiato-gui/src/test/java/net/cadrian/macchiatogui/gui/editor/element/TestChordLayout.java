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
package net.cadrian.macchiatogui.gui.editor.element;

import java.util.ArrayList;
import java.util.List;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.constraint.PositionedMusicalElementConstraintsSolver;
import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;

public class TestChordLayout {

	private static final double NOTEHEAD_W = 10.0;
	private static final double ZOOM = 1.0;

	private NoteHeadItem newItem(final int position, final Accidental accidental) {
		return newItem(position, accidental, NoteDuration.QUARTER);
	}

	private NoteHeadItem newItem(final int position, final Accidental accidental, final NoteDuration noteDuration) {
		return newItem(position, accidental, noteDuration, NoteHeadItem.StemPosition.LEFT);
	}

	private NoteHeadItem newItem(final int position, final Accidental accidental, final NoteDuration noteDuration,
			final NoteHeadItem.StemPosition stemPosition) {
		final Duration duration = new Duration();
		duration.setDuration(noteDuration);
		return new NoteHeadItem(new ApplicationContext().getMusicFont(),
				NoteHeadSpec.builder().position(position).duration(duration)
						.accidental(AccidentalMark.of(accidental, false)).stemPosition(stemPosition).build());
	}

	@Test
	public void testSingleNoteNoAccidental() {
		final List<NoteHeadItem> items = new ArrayList<>();
		items.add(newItem(2, null));
		final ChordLayout layout = new ChordLayout(items, NOTEHEAD_W, ZOOM, false);
		final double stemX = layout.getStemX();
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
		new ChordLayout(items, NOTEHEAD_W, ZOOM, true);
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
		new ChordLayout(items, NOTEHEAD_W, ZOOM, false);
		// Lower (pos 2) at -NOTEHEAD_W (opposite stem, left), upper (pos 3) at 0 (stem side).
		final NoteHeadItem lower = items.get(0);
		final NoteHeadItem upper = items.get(1);
		Assert.assertEquals(-NOTEHEAD_W, lower.getPositionX(), 0.001);
		Assert.assertEquals(0, upper.getPositionX(), 0.001);
	}

	@Test
	public void testThirdIntervalNoVoicing() {
		// positions 2 and 4 (a third) — no offset, both at 0.
		final List<NoteHeadItem> items = new ArrayList<>();
		items.add(newItem(2, null));
		items.add(newItem(4, null));
		new ChordLayout(items, NOTEHEAD_W, ZOOM, true);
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
		new ChordLayout(items, NOTEHEAD_W, ZOOM, true);
		// Both positions must be equal (both get sideAccSpace).
		Assert.assertEquals(withAcc.getPositionX(), noAcc.getPositionX(), 0.001);
	}

	@Test
	public void testExtraAccidentalSpaceMovesAccidentalLeft() {
		final List<NoteHeadItem> plain = new ArrayList<>();
		plain.add(newItem(2, Accidental.SHARP));
		new ChordLayout(plain, NOTEHEAD_W, ZOOM, true);
		final List<NoteHeadItem> extra = new ArrayList<>();
		extra.add(newItem(2, Accidental.SHARP));
		new ChordLayout(extra, NOTEHEAD_W, ZOOM, true, 4.0);
		Assert.assertEquals(plain.get(0).getAccidentalOffset() - 4.0, extra.get(0).getAccidentalOffset(), 0.001);
	}

	@Test
	public void testAccidentalStacking() {
		// positions 2 (sharp) and 3 (sharp), a second apart — collide → column 1,0.
		final List<NoteHeadItem> items = new ArrayList<>();
		final NoteHeadItem lower = newItem(2, Accidental.SHARP);
		final NoteHeadItem upper = newItem(3, Accidental.SHARP);
		items.add(lower);
		items.add(upper);
		new ChordLayout(items, NOTEHEAD_W, ZOOM, true);
		// Lower accidental (column 1) must be further left than upper (column 0).
		Assert.assertTrue("lower accidental should be left of upper",
				lower.getAccidentalOffset() < upper.getAccidentalOffset());
	}

	@Test
	public void testStemXFromAllItemsStemUp() {
		// positions 2 and 3 (second, stem up): upper at NOTEHEAD_W.
		// stemUpX = max(position + NOTEHEAD_W) = NOTEHEAD_W + NOTEHEAD_W.
		final List<NoteHeadItem> items = new ArrayList<>();
		items.add(newItem(2, null));
		items.add(newItem(3, null));
		final double stemX = new ChordLayout(items, NOTEHEAD_W, ZOOM, true).getStemX();
		Assert.assertEquals(NOTEHEAD_W, stemX, 0.001);
	}

	@Test
	public void testMixedWholeAndQuarter_opticalCentersAlign() {
		final NoteHeadItem quarter = newItem(2, null, NoteDuration.QUARTER);
		final NoteHeadItem whole = newItem(6, null, NoteDuration.WHOLE);
		final double qW = quarter.getNoteheadWidth(ZOOM);
		final double wW = whole.getNoteheadWidth(ZOOM);
		final double referenceWidth = quarter.getReferenceNoteheadWidth(ZOOM);
		Assert.assertTrue("whole must be wider than black or optical tests no-op", wW > qW);
		final List<NoteHeadItem> items = new ArrayList<>();
		items.add(quarter);
		items.add(whole);
		new ChordLayout(items, referenceWidth, ZOOM, false);
		Assert.assertEquals(0, quarter.getPositionX(), 0.001);
		Assert.assertEquals((qW - wW) / 2, whole.getPositionX(), 0.001);
		Assert.assertEquals(quarter.getPositionX() + qW / 2, whole.getPositionX() + wW / 2, 0.001);
	}

	@Test
	public void testSingleWhole_offsetByHalfWidthDelta() {
		final NoteHeadItem whole = newItem(2, null, NoteDuration.WHOLE);
		final double wW = whole.getNoteheadWidth(ZOOM);
		final double referenceWidth = whole.getReferenceNoteheadWidth(ZOOM);
		final List<NoteHeadItem> items = new ArrayList<>();
		items.add(whole);
		new ChordLayout(items, referenceWidth, ZOOM, false);
		Assert.assertEquals((referenceWidth - wW) / 2, whole.getPositionX(), 0.001);
		Assert.assertNotEquals(0, whole.getPositionX(), 0.001);
	}

	@Test
	public void testWholeSecondStemUp_voicingThenSameOpticalShift() {
		final NoteHeadItem lower = newItem(2, null, NoteDuration.WHOLE);
		final NoteHeadItem upper = newItem(3, null, NoteDuration.WHOLE);
		final double wW = lower.getNoteheadWidth(ZOOM);
		final double referenceWidth = lower.getReferenceNoteheadWidth(ZOOM);
		final List<NoteHeadItem> items = new ArrayList<>();
		items.add(lower);
		items.add(upper);
		new ChordLayout(items, referenceWidth, ZOOM, true);
		final double delta = (referenceWidth - wW) / 2;
		Assert.assertEquals(delta, lower.getPositionX(), 0.001);
		Assert.assertEquals(referenceWidth + delta, upper.getPositionX(), 0.001);
		Assert.assertEquals(referenceWidth, upper.getPositionX() - lower.getPositionX(), 0.001);
	}

	@Test
	public void testWholeVersusQuarter_sameEventOrigin_centersAlign() {
		final NoteHeadItem quarter = newItem(2, null, NoteDuration.QUARTER);
		final NoteHeadItem whole = newItem(2, null, NoteDuration.WHOLE);
		final double qW = quarter.getNoteheadWidth(ZOOM);
		final double wW = whole.getNoteheadWidth(ZOOM);
		final double referenceWidth = quarter.getReferenceNoteheadWidth(ZOOM);
		new ChordLayout(List.of(quarter), referenceWidth, ZOOM, false);
		new ChordLayout(List.of(whole), referenceWidth, ZOOM, false);
		Assert.assertEquals(0 + qW / 2, whole.getPositionX() + wW / 2, 0.001);
	}

	@Test
	public void testMixedSecond_onlyWholeGetsOpticalShift() {
		final NoteHeadItem quarter = newItem(2, null, NoteDuration.QUARTER);
		final NoteHeadItem whole = newItem(3, null, NoteDuration.WHOLE);
		final double wW = whole.getNoteheadWidth(ZOOM);
		final double referenceWidth = quarter.getReferenceNoteheadWidth(ZOOM);
		final List<NoteHeadItem> items = new ArrayList<>();
		items.add(quarter);
		items.add(whole);
		new ChordLayout(items, referenceWidth, ZOOM, true);
		Assert.assertEquals(0, quarter.getPositionX(), 0.001);
		Assert.assertEquals(referenceWidth + (referenceWidth - wW) / 2, whole.getPositionX(), 0.001);
	}

	@Test
	public void testWholeAccidental_staysOnColumnNotOnShiftedOval() {
		final NoteHeadItem whole = newItem(2, Accidental.SHARP, NoteDuration.WHOLE);
		final NoteHeadItem quarter = newItem(6, null, NoteDuration.QUARTER);
		final double wW = whole.getNoteheadWidth(ZOOM);
		final double referenceWidth = quarter.getReferenceNoteheadWidth(ZOOM);
		final List<NoteHeadItem> items = new ArrayList<>();
		items.add(whole);
		items.add(quarter);
		new ChordLayout(items, referenceWidth, ZOOM, true);
		final double sideAccSpace = quarter.getPositionX();
		Assert.assertEquals(sideAccSpace + (referenceWidth - wW) / 2, whole.getPositionX(), 0.001);

		final NoteHeadItem controlAcc = newItem(2, Accidental.SHARP, NoteDuration.QUARTER);
		final NoteHeadItem controlPlain = newItem(6, null, NoteDuration.QUARTER);
		new ChordLayout(List.of(controlAcc, controlPlain), referenceWidth, ZOOM, true);
		Assert.assertEquals(controlAcc.getAccidentalOffset(), whole.getAccidentalOffset(), 0.001);
		Assert.assertEquals(controlPlain.getPositionX(), quarter.getPositionX(), 0.001);
	}

	@Test
	public void testStemX_ignoresStemlessWhole() {
		final NoteHeadItem quarter = newItem(2, null, NoteDuration.QUARTER);
		final NoteHeadItem whole = newItem(3, null, NoteDuration.WHOLE);
		final double wW = whole.getNoteheadWidth(ZOOM);
		final double referenceWidth = quarter.getReferenceNoteheadWidth(ZOOM);
		final List<NoteHeadItem> items = new ArrayList<>();
		items.add(quarter);
		items.add(whole);
		final double stemX = new ChordLayout(items, referenceWidth, ZOOM, true).getStemX();
		Assert.assertEquals(referenceWidth, stemX, 0.001);
		Assert.assertNotEquals(whole.getPositionX() + wW, stemX, 0.001);
	}

	@Test
	public void testSolver_offsetsOppositeStemsOnSecond() {
		final NoteHeadItem up = newItem(0, null, NoteDuration.QUARTER, NoteHeadItem.StemPosition.RIGHT);
		final NoteHeadItem down = newItem(1, null, NoteDuration.QUARTER, NoteHeadItem.StemPosition.LEFT);
		final List<PositionedMusicalItem> items = new ArrayList<>();
		items.add(up);
		items.add(down);
		final PositionedMusicalElementConstraintsSolver solver = new PositionedMusicalElementConstraintsSolver(
				new PositionedMusicalElementConstraintsSolver.Config(items, ZOOM, 0f),
				PositionedMusicalElementConstraintsSolver.Sinks.NOOP);
		final double noteheadWidth = up.getReferenceNoteheadWidth(ZOOM);
		Assert.assertEquals(0, up.getPositionX(), 0.001);
		Assert.assertEquals(noteheadWidth, down.getPositionX(), 0.001);
		Assert.assertEquals(solver.getStemUpX(), solver.getStemDownX(), 0.001);
	}

	@Test
	public void testSolver_wholeOnly_stillLaidOut() {
		final NoteHeadItem whole = newItem(2, null, NoteDuration.WHOLE, null);
		final List<PositionedMusicalItem> items = new ArrayList<>();
		items.add(whole);
		new PositionedMusicalElementConstraintsSolver(
				new PositionedMusicalElementConstraintsSolver.Config(items, ZOOM, 0f),
				PositionedMusicalElementConstraintsSolver.Sinks.NOOP);
		Assert.assertTrue(Double.isFinite(whole.getPositionX()));
	}

	@Test
	public void testNoteheadWidth_usesReferenceNotFirstWhole() {
		final NoteHeadItem whole = newItem(3, null, NoteDuration.WHOLE, NoteHeadItem.StemPosition.RIGHT);
		final NoteHeadItem quarter = newItem(2, null, NoteDuration.QUARTER, NoteHeadItem.StemPosition.RIGHT);
		final double wW = whole.getNoteheadWidth(ZOOM);
		final double referenceWidth = quarter.getReferenceNoteheadWidth(ZOOM);
		final List<PositionedMusicalItem> items = new ArrayList<>();
		items.add(whole);
		items.add(quarter);
		new PositionedMusicalElementConstraintsSolver(
				new PositionedMusicalElementConstraintsSolver.Config(items, ZOOM, 0f),
				PositionedMusicalElementConstraintsSolver.Sinks.NOOP);
		Assert.assertEquals(0, quarter.getPositionX(), 0.001);
		Assert.assertEquals(referenceWidth + (referenceWidth - wW) / 2, whole.getPositionX(), 0.001);
	}
}
