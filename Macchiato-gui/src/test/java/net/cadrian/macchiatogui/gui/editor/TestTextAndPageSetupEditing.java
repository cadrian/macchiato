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

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.SwingUtilities;
import javax.swing.undo.UndoableEdit;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.TextElement;
import net.cadrian.macchiatogui.nwc.model.FontStyle;
import net.cadrian.macchiatogui.nwc.model.PageSetup;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.Text;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestTextAndPageSetupEditing {

	@Test
	public void insertedTextIsRenderedAndUndoable() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final Text text = new Text();
			text.setText("dolce");
			text.setFont(FontStyle.STAFF_ITALIC.getKey());
			text.setScale(100f);
			text.setPosition(0, 4f);
			text.setWide(true);
			final UndoableEdit edit = editor.insertText(text);
			assertNotNull(edit);
			final StaffEditor staff = editor.getStaves().get(0);
			TextElement view = null;
			for (int i = 0; i < staff.getElementsCount(); i++) {
				if (staff.getElement(i) instanceof final TextElement te && te.getModelElement() == text) {
					view = te;
				}
			}
			assertNotNull(view);
			final double width = view.getPreferredWidth(false, editor.getZoom());
			assertTrue(width > 0);
			text.setWide(false);
			final TextElement anchorView = new TextElement(0, new ApplicationContext().getMusicFont(),
					wrap(text));
			assertTrue(anchorView.getPreferredWidth(false, editor.getZoom()) < width);
			edit.undo();
			Assert.assertEquals(-1, staff.getModelStaff().indexOf(text));
			edit.redo();
			assertTrue(staff.getModelStaff().indexOf(text) >= 0);
		});
	}

	private static Text wrap(final Text source) {
		final Text copy = new Text();
		copy.setText(source.getText());
		copy.setFont(source.getFont());
		copy.setScale(source.getScale());
		copy.setWide(source.isWide());
		copy.setPosition(0, source.getPosition(0));
		return copy;
	}

	@Test
	public void editPageSetupUpdatesBaseZoomAndFontsAndUndoes() throws Exception {
		final ScoreEditor editor = build("|PgSetup|StaffSize:26|AllowLayering:N\n|AddStaff|Name:\"S\"\n"
				+ "|StaffProperties|Visible:Y\n|Clef|Type:Treble\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final PageSetup previous = editor.getPageSetup().copy();
			final double previousZoom = editor.getZoom();
			final PageSetup updated = previous.copy();
			updated.setStaffSize(13f);
			updated.setAllowLayering(true);
			updated.getFonts().getFont(FontStyle.STAFF_BOLD).setTypeface("EB Garamond");
			final UndoableEdit edit = editor.editPageSetup(updated, new boolean[] { false });
			assertNotNull(edit);
			assertTrue(editor.getPageSetup().isAllowLayering());
			assertTrue(editor.getZoom() < previousZoom);
			assertFalse(editor.getScore().getStaff(0).getProperties().isVisible());
			assertTrue(editor.getScoreFonts().getFont(FontStyle.STAFF_BOLD, 1.0, editor.getZoom()).getFamily()
					.startsWith("EB Garamond"));
			edit.undo();
			assertFalse(editor.getPageSetup().isAllowLayering());
			assertTrue(editor.getScore().getStaff(0).getProperties().isVisible());
			Assert.assertEquals(previousZoom, editor.getZoom(), 0.001);
		});
	}

	private static ScoreEditor build(final String body) throws Exception {
		final Path file = Files.createTempFile("macchiato-text-edit", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n" + body + "!NoteWorthyComposer-End\n",
					StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ScoreEditor[] editor = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(
				() -> editor[0] = new ScoreEditor("test", score, new ApplicationContext(), null, null, null));
		editor[0].awaitLayout();
		return editor[0];
	}

}
