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
import java.util.List;

import javax.swing.SwingUtilities;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.EndingElement;
import net.cadrian.macchiatogui.nwc.model.Ending;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestEndingElement {

	@Test
	public void endingIsBuiltInStaff() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n|Bar\n"
				+ "|Ending|Endings:1,D\n|Note|Dur:4th|Pos:0\n|Bar\n");

		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			Assert.assertTrue(containsEndingElement(staff));
			final EndingElement ending = findEndingElement(staff);
			Assert.assertTrue(ending.getSelectionMaxX(false, editor.getZoom()) < ending.getDrawMaxX(false, editor.getZoom()));
		});
	}

	@Test
	public void editSpecialEndingReplacesModelEnding() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n|Bar\n"
				+ "|Ending|Endings:1|ClosedBracket:Y\n|Note|Dur:4th|Pos:0\n|Bar\n");

		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			final Staff model = staff.getModelStaff();
			final Ending oldEnding = findEnding(model);
			final int modelIndex = model.indexOf(oldEnding);

			final Ending updated = new Ending();
			updated.setEndings(List.of("2"));
			updated.setClosedBracket(true);
			updated.setBracketHeight(7);
			updated.setVerticalOffset(2);

			final EditSpecialEnding edit = new EditSpecialEnding(staff, modelIndex, oldEnding, updated, false);
			edit.execute();
			Assert.assertSame(updated, editor.getStaves().get(0).getModelStaff().getElement(modelIndex));

			edit.undo();
			Assert.assertSame(oldEnding, editor.getStaves().get(0).getModelStaff().getElement(modelIndex));
		});
	}

	@Test
	public void insertSpecialEndingAddsModelEnding() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n|Bar\n|Note|Dur:4th|Pos:0\n|Bar\n");

		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			final Staff model = staff.getModelStaff();
			final int modelIndex = model.getElementsCount();

			final Ending inserted = new Ending();
			inserted.setEndings(List.of("3"));
			final EditSpecialEnding edit = new EditSpecialEnding(staff, modelIndex, null, inserted, true);
			edit.execute();
			Assert.assertSame(inserted, editor.getStaves().get(0).getModelStaff().getElement(modelIndex));
		});
	}

	private static Ending findEnding(final Staff model) {
		for (int i = 0; i < model.getElementsCount(); i++) {
			if (model.getElement(i) instanceof final Ending ending) {
				return ending;
			}
		}
		throw new AssertionError("no ending element");
	}

	private static EndingElement findEndingElement(final StaffEditor staff) {
		for (int i = 0; i < staff.getElementsCount(); i++) {
			if (staff.getElement(i) instanceof final EndingElement ending) {
				return ending;
			}
		}
		throw new AssertionError("no ending element");
	}

	private static boolean containsEndingElement(final StaffEditor staff) {
		for (int i = 0; i < staff.getElementsCount(); i++) {
			if (staff.getElement(i) instanceof EndingElement) {
				return true;
			}
		}
		return false;
	}

	private static ScoreEditor build(final String body) throws Exception {
		final Path file = Files.createTempFile("macchiato-ending", ".nwctxt");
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