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

import javax.swing.SwingUtilities;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Chord;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.ClefType;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Dynamic;
import net.cadrian.macchiatogui.nwc.model.DynamicStyle;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;

/**
 * Geometry regressions: accidentals are drawn left of the element anchor, so
 * layout must reserve that left overhang before preceding rests/notes/text.
 */
public class TestPositionedElementSpacing {

	@Test
	public void restFollowedBySharpNoteReservesAccidentalOverhang() throws Exception {
		final Rest rest = rest();
		final Note note = note(6f, Accidental.SHARP);
		final ScoreEditor editor = build(staff(clef(), rest, note));
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor view = editor.getStaves().get(0);
			final PositionedMusicalElement restView = positioned(view, rest);
			final PositionedMusicalElement noteView = positioned(view, note);
			final double zoom = editor.getZoom();
			final double overhang = noteView.getLeftOverhang(false, zoom);
			Assert.assertTrue("sharp note should have a left overhang", overhang > 0);
			final double restRight = restView.getPosition() + restView.getPreferredWidth(false, zoom);
			Assert.assertTrue("rest and accidental overlap",
					noteView.getPosition() - overhang >= restRight - 1e-6);
		});
	}

	@Test
	public void accidentalChordClearsPrecedingElementInSameSlice() throws Exception {
		final Dynamic dynamic = dynamic();
		final Chord chord = chord(NoteDuration.QUARTER, new float[] { -3f, -2f, 0f }, Accidental.NATURAL,
				Accidental.SHARP, Accidental.NATURAL);
		final ScoreEditor editor = build(staff(clef(), dynamic, chord));
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor view = editor.getStaves().get(0);
			final MusicalElement dynamicView = view.findViewElement(dynamic);
			final PositionedMusicalElement chordView = positioned(view, chord);
			final double zoom = editor.getZoom();
			final double overhang = chordView.getLeftOverhang(false, zoom);
			Assert.assertTrue("chord accidentals should have a left overhang", overhang > 0);
			final double dynamicRight = dynamicView.getPosition() + dynamicView.getPreferredWidth(false, zoom);
			Assert.assertTrue("dynamic and chord accidentals overlap",
					chordView.getPosition() - overhang >= dynamicRight - 1e-6);
		});
	}

	@Test
	public void chordWithStackedAccidentalsClearsPreviousChord() throws Exception {
		final Chord previous = chord(NoteDuration.QUARTER, new float[] { 0f, 2f }, null, null);
		final Chord chord = chord(NoteDuration.QUARTER, new float[] { -3f, -2f, 0f }, Accidental.NATURAL,
				Accidental.SHARP, Accidental.NATURAL);
		final ScoreEditor editor = build(staff(clef(), previous, chord));
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor view = editor.getStaves().get(0);
			final PositionedMusicalElement previousView = positioned(view, previous);
			final PositionedMusicalElement chordView = positioned(view, chord);
			final double zoom = editor.getZoom();
			final double overhang = chordView.getLeftOverhang(false, zoom);
			Assert.assertTrue("stacked accidentals should have a left overhang", overhang > 0);
			final double previousRight = previousView.getPosition() + previousView.getPreferredWidth(false, zoom);
			Assert.assertTrue("previous chord and accidentals overlap",
					chordView.getPosition() - overhang >= previousRight - 1e-6);
		});
	}

	private static PositionedMusicalElement positioned(final StaffEditor staff, final VisibleElement model) {
		final MusicalElement element = staff.findViewElement(model);
		Assert.assertTrue(element instanceof PositionedMusicalElement);
		return (PositionedMusicalElement) element;
	}

	private static ScoreEditor build(final Staff staff) throws Exception {
		final Score score = new Score("test");
		score.addStaff(staff);
		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> holder[0] = new ScoreEditor("test", score, new ApplicationContext(), null,
				null, null));
		holder[0].awaitLayout();
		return holder[0];
	}

	private static Staff staff(final VisibleElement... elements) {
		final Staff result = new Staff();
		result.setName("S");
		for (final VisibleElement element : elements) {
			result.addElement(element);
		}
		return result;
	}

	private static Clef clef() {
		final Clef result = new Clef();
		result.setType(ClefType.TREBLE);
		return result;
	}

	private static Dynamic dynamic() {
		final Dynamic result = new Dynamic();
		result.setStyle(DynamicStyle.mf);
		result.setPosition(0, 7f);
		return result;
	}

	private static Rest rest() {
		final Rest result = new Rest();
		result.setDuration(duration());
		result.setPosition(0, 0f);
		return result;
	}

	private static Note note(final float position, final Accidental accidental) {
		final Note result = new Note();
		result.setDuration(duration());
		result.setPosition(0, position);
		result.setAccidental(0, accidental);
		return result;
	}

	private static Chord chord(final NoteDuration noteDuration, final float[] positions,
			final Accidental... accidentals) {
		final Chord result = new Chord();
		result.setDuration(duration(noteDuration));
		for (int i = 0; i < positions.length; i++) {
			result.addFirstNote(positions[i], accidentals[i]);
		}
		return result;
	}

	private static Duration duration() {
		return duration(NoteDuration.QUARTER);
	}

	private static Duration duration(final NoteDuration noteDuration) {
		final Duration result = new Duration();
		result.setDuration(noteDuration);
		return result;
	}

}
