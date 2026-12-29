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

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.SwingUtilities;
import javax.swing.undo.UndoableEdit;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.ClefElement;
import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.BarStyle;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.ClefOctaveShift;
import net.cadrian.macchiatogui.nwc.model.ClefType;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Dynamic;
import net.cadrian.macchiatogui.nwc.model.DynamicStyle;
import net.cadrian.macchiatogui.nwc.model.KeySignature;
import net.cadrian.macchiatogui.nwc.model.Mpc;
import net.cadrian.macchiatogui.nwc.model.MultiRestBar;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.SustainPedal;
import net.cadrian.macchiatogui.nwc.model.Tempo;
import net.cadrian.macchiatogui.nwc.model.TimeSignature;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;
import net.cadrian.macchiatogui.nwc.model.Visibility;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestElementInsertEdit {

	@Test
	public void insertRestAndBarUpdateModelViewAndUndo() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final Staff model = editor.getStaves().get(0).getModelStaff();
			final int before = model.getElementsCount();

			final Rest rest = new Rest();
			final Duration duration = new Duration();
			duration.setDuration(NoteDuration.HALF);
			rest.setDuration(duration);
			rest.setPosition(0, 2.0f);
			rest.setVisibility(Visibility.NEVER);
			final UndoableEdit restEdit = editor.insertRest(rest);

			Assert.assertNotNull(restEdit);
			Assert.assertEquals(before + 1, model.getElementsCount());
			Assert.assertSame(rest, model.getElement(0));
			Assert.assertTrue(hasViewElement(editor, rest));
			restEdit.undo();
			Assert.assertEquals(before, model.getElementsCount());

			restEdit.redo();
			final Bar bar = new Bar();
			bar.setStyle(BarStyle.DOUBLE);
			final UndoableEdit barEdit = editor.insertElement(bar);
			Assert.assertNotNull(barEdit);
			Assert.assertTrue(hasViewElement(editor, bar));
		});
	}

	@Test
	public void insertAllElementTypesCreatesLinkedViewElements() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n");
		SwingUtilities.invokeAndWait(() -> {
			final Clef clef = new Clef();
			clef.setType(ClefType.BASS);
			clef.setOctaveShift(ClefOctaveShift.OCTAVE_DOWN);
			final Dynamic dynamic = new Dynamic();
			dynamic.setStyle(DynamicStyle.pp);
			final Tempo tempo = new Tempo();
			tempo.setTempo(96);
			final KeySignature key = new KeySignature();
			key.setF(Accidental.SHARP);
			final TimeSignature timeSignature = new TimeSignature();
			timeSignature.setBeats(3);
			final MultiRestBar multiRestBar = new MultiRestBar();
			multiRestBar.setBarCount(3);
			final Note note = new Note();
			final Duration noteDuration = new Duration();
			noteDuration.setDuration(NoteDuration.QUARTER);
			note.setDuration(noteDuration);
			note.setPosition(0, 1.0f);
			final SustainPedal pedal = new SustainPedal();
			final Mpc mpc = new Mpc();

			for (final VisibleElement element : new VisibleElement[] { clef, dynamic, tempo, key, timeSignature,
					multiRestBar, note, pedal, mpc }) {
				Assert.assertNotNull(editor.insertElement(element));
				Assert.assertTrue(element.getClass().getSimpleName(), hasViewElement(editor, element));
			}
		});
	}

	@Test
	public void cursorMovesPastInsertedElement() throws Exception {
		final Score emptyScore = new Score("test");
		emptyScore.addStaff(new Staff());
		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> holder[0] = new ScoreEditor("test", emptyScore, new ApplicationContext(), null,
				null, null));
		final ScoreEditor editor = holder[0];
		editor.awaitLayout();
		SwingUtilities.invokeAndWait(() -> {
			final Clef clef = new Clef();
			clef.setType(ClefType.TREBLE);
			Assert.assertNotNull(editor.insertElement(clef));
		});
		editor.awaitLayout();
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			ClefElement inserted = null;
			for (int i = 0; i < staff.getElementsCount(); i++) {
				if (staff.getElement(i) instanceof final ClefElement clefElement) {
					inserted = clefElement;
					break;
				}
			}
			Assert.assertNotNull(inserted);
			final double cursorPosition = editor.getScoreCursor().getPosition();
			Assert.assertTrue("cursor should be past the inserted clef: cursor=" + cursorPosition + ", clef="
					+ inserted.getPosition(), cursorPosition > inserted.getPosition());
		});
	}

	@Test
	public void replaceElementReplacesModelAndUndoes() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			final Staff model = staff.getModelStaff();
			final ClefElement clefView = findClefElement(staff);
			final Clef oldClef = clefView.getClef();
			final int modelIndex = model.indexOf(oldClef);

			final Clef updated = new Clef();
			updated.setType(ClefType.BASS);
			updated.setOctaveShift(ClefOctaveShift.OCTAVE_UP);
			updated.setVisibility(Visibility.ALWAYS);
			updated.setColor("3");
			final UndoableEdit edit = editor.replaceElement(clefView, updated);

			Assert.assertNotNull(edit);
			Assert.assertSame(updated, model.getElement(modelIndex));
			Assert.assertSame(updated, findClefElement(editor.getStaves().get(0)).getModelElement());

			edit.undo();
			Assert.assertSame(oldClef, model.getElement(modelIndex));
			Assert.assertSame(oldClef, findClefElement(editor.getStaves().get(0)).getModelElement());
		});
	}

	private static boolean hasViewElement(final ScoreEditor editor, final VisibleElement model) {
		for (final StaffEditor staff : editor.getStaves()) {
			for (int i = 0; i < staff.getElementsCount(); i++) {
				if (staff.getElement(i).getModelElement() == model) {
					return true;
				}
			}
		}
		return false;
	}

	private static ClefElement findClefElement(final StaffEditor staff) {
		for (int i = 0; i < staff.getElementsCount(); i++) {
			if (staff.getElement(i) instanceof final ClefElement clef) {
				return clef;
			}
		}
		throw new AssertionError("no clef view element");
	}

	private static ScoreEditor build(final String body) throws Exception {
		final Path file = Files.createTempFile("macchiato-element-dialog", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n" + body + "!NoteWorthyComposer-End\n",
					StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ScoreEditor[] editor = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> editor[0] = new ScoreEditor("test", score, new ApplicationContext(), null,
				null, null));
		editor[0].awaitLayout();
		return editor[0];
	}

}
