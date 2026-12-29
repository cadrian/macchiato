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
package net.cadrian.macchiatogui.gui.editor;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import javax.swing.SwingUtilities;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.StemDirection;

public class TestMutedNoteDisplay {

	@Test
	public void mutedAndUnmutedNotesPaintIdentically() throws Exception {
		final Note muted = note();
		muted.setMuted(true);
		final Note plain = note();
		final Staff staff = new Staff();
		staff.addElement(new Clef());
		staff.addElement(muted);
		staff.addElement(plain);
		final ScoreEditor editor = build(staff);
		final BufferedImage mutedImage = new BufferedImage(160, 160, BufferedImage.TYPE_INT_ARGB);
		final BufferedImage plainImage = new BufferedImage(160, 160, BufferedImage.TYPE_INT_ARGB);
		SwingUtilities.invokeAndWait(() -> {
			final PositionedMusicalElement mutedView = view(editor, muted);
			final PositionedMusicalElement plainView = view(editor, plain);
			paint(mutedView, mutedImage, editor.getZoom());
			paint(plainView, plainImage, editor.getZoom());
		});
		assertArrayEquals(mutedImage.getRGB(0, 0, 160, 160, null, 0, 160),
				plainImage.getRGB(0, 0, 160, 160, null, 0, 160));
	}

	@Test
	public void autoMuteStateSurvivesDurationAndStemEdits() throws Exception {
		final Note note = note();
		note.setMuted(true);
		final Staff staff = new Staff();
		staff.addElement(new Clef());
		staff.addElement(note);
		final ScoreEditor editor = build(staff);
		SwingUtilities.invokeAndWait(() -> {
			editor.getStaves().get(0).restoreSelection(2, 2);
			assertNotNull(editor.changeDurationOnSelection(NoteDuration.HALF));
			assertTrue(note.isMuted());
			editor.getStaves().get(0).restoreSelection(2, 2);
			assertNotNull(editor.toggleStemDirectionOnSelection(StemDirection.UP));
			assertTrue(note.isMuted());
			editor.undo();
			assertTrue(note.isMuted());
		});
	}

	private static void paint(final PositionedMusicalElement view, final BufferedImage image, final double zoom) {
		final Graphics2D g = image.createGraphics();
		try {
			view.draw(g, 40, 80, false, zoom, new ScoreDrawContext());
		} finally {
			g.dispose();
		}
	}

	private static PositionedMusicalElement view(final ScoreEditor editor, final Note note) {
		final MusicalElement found = editor.getStaves().get(0).findViewElement(note);
		assertTrue(found instanceof PositionedMusicalElement);
		return (PositionedMusicalElement) found;
	}

	private static ScoreEditor build(final Staff staff) throws Exception {
		final Score score = new Score("test");
		score.addStaff(staff);
		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(
				() -> holder[0] = new ScoreEditor("test", score, new ApplicationContext(), null, null, null));
		holder[0].awaitLayout();
		return holder[0];
	}

	private static Note note() {
		final Note note = new Note();
		final Duration duration = new Duration();
		duration.setDuration(NoteDuration.QUARTER);
		note.setDuration(duration);
		note.setPosition(0, 0f);
		return note;
	}

}
