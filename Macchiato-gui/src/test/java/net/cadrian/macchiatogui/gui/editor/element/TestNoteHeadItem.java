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

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;

public class TestNoteHeadItem {

	private NoteHeadItem newItem(final int position, final Accidental accidental) {
		final Duration duration = new Duration();
		duration.setDuration(NoteDuration.QUARTER);
		return new NoteHeadItem(new ApplicationContext().getMusicFont(), position, duration, accidental, false,
				NoteHeadItem.StemPosition.LEFT, null);
	}

	@Test
	public void testNoteheadWithoutAccidental() {
		final NoteHeadItem item = newItem(2, null);
		item.setPosition(0);
		item.setAccidentalOffset(0);
		// With no accidental, notehead position == 0.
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

	@Test
	public void testDoubleDottedUsesSingleDotGlyph() {
		final ApplicationContext context = new ApplicationContext();
		final Duration dotted = new Duration();
		dotted.setDuration(NoteDuration.QUARTER);
		dotted.setDotted(1);
		final NoteHeadItem single = new NoteHeadItem(context.getMusicFont(), 2, dotted, null, false,
				NoteHeadItem.StemPosition.LEFT, null);
		final Duration doubleDotted = new Duration();
		doubleDotted.setDuration(NoteDuration.QUARTER);
		doubleDotted.setDotted(2);
		final NoteHeadItem dbl = new NoteHeadItem(context.getMusicFont(), 2, doubleDotted, null, false,
				NoteHeadItem.StemPosition.LEFT, null);
		Assert.assertEquals(1, single.extraGlyphs.length());
		Assert.assertEquals(1, dbl.extraGlyphs.length());
	}

	@Test
	public void testGraceNoteheadScaledDown() {
		final ApplicationContext context = new ApplicationContext();
		final Duration duration = new Duration();
		duration.setDuration(NoteDuration.QUARTER);
		final NoteHeadItem normal = new NoteHeadItem(context.getMusicFont(), 2, duration, null, false, NoteHeadItem.StemPosition.LEFT,
				null);
		final NoteHeadItem grace = new NoteHeadItem(context.getMusicFont(), 2, duration, null, false, NoteHeadItem.StemPosition.LEFT,
				null, true);
		final double zoom = 1.0;
		Assert.assertTrue(grace.isGrace());
		Assert.assertTrue(grace.getNoteheadWidth(zoom) < normal.getNoteheadWidth(zoom));
		Assert.assertEquals(normal.getNoteheadWidth(zoom) * NoteHeadItem.GRACE_SCALE, grace.getNoteheadWidth(zoom),
				0.001);
	}
}
