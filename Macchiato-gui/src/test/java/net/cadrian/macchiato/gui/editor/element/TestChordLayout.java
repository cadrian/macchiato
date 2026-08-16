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
}
