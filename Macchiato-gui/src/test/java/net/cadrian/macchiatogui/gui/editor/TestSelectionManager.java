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

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestSelectionManager {

	@Test
	public void managerRangeMembership() {
		final SelectionManager manager = new SelectionManager();
		Assert.assertFalse(manager.hasSelection());
		Assert.assertFalse(manager.isSelected(0));

		manager.setRange(1, 3);
		manager.markApplied(1, 3);

		Assert.assertTrue(manager.hasSelection());
		Assert.assertEquals(1, manager.getAnchor());
		Assert.assertEquals(3, manager.getEnd());
		Assert.assertEquals(1, manager.getAppliedFrom());
		Assert.assertEquals(3, manager.getAppliedTo());
		Assert.assertTrue(manager.isSelected(1));
		Assert.assertTrue(manager.isSelected(2));
		Assert.assertTrue(manager.isSelected(3));
		Assert.assertFalse(manager.isSelected(0));
		Assert.assertFalse(manager.isSelected(4));

		manager.clear();
		Assert.assertFalse(manager.hasSelection());
		Assert.assertFalse(manager.isSelected(2));
	}

	@Test
	public void selectionMembershipDerivedFromRange() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			final boolean preserved = staff.tryPreserveSelectionByPosition(staff.getElement(1).getPosition(),
					staff.getElement(3).getPosition());
			Assert.assertTrue(preserved);
			Assert.assertTrue(staff.hasSelection());

			final int anchor = staff.getSelectionAnchor();
			final int end = staff.getSelectionEnd();
			final int from = Math.max(1, Math.min(anchor, end));
			final int to = Math.min(staff.getElementsCount() - 1, Math.max(anchor, end));

			for (int i = 0; i < staff.getElementsCount(); i++) {
				final boolean inRange = i >= from && i <= to;
				Assert.assertEquals("index " + i, inRange, staff.getElement(i).isSelected());
			}

			staff.clearSelection();
			Assert.assertFalse(staff.hasSelection());
			for (int i = 0; i < staff.getElementsCount(); i++) {
				Assert.assertFalse("index " + i, staff.getElement(i).isSelected());
			}
		});
	}

	@Test
	public void shiftRightExtendsSelection() throws Exception {
		final ApplicationContext context = new ApplicationContext();
		final ScoreEditor editor = build(context, "|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			final Cursor cursor = new Cursor(context, editor);
			cursor.setPosition(staff, staff.getElement(2).getPosition(), editor.getZoom());

			staff.selectRight(cursor, editor.getZoom());
			final int count1 = countSelected(staff);
			Assert.assertTrue(count1 > 0);

			staff.selectRight(cursor, editor.getZoom());
			final int count2 = countSelected(staff);
			Assert.assertTrue("selection did not extend", count2 >= count1);

			staff.clearSelection();
			Assert.assertEquals(0, countSelected(staff));
		});
	}

	@Test
	public void shiftRightTwiceThenShiftLeftShrinksSelection() throws Exception {
		final ApplicationContext context = new ApplicationContext();
		final ScoreEditor editor = build(context, "|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			final Cursor cursor = new Cursor(context, editor);
			cursor.setPosition(staff, staff.getElement(2).getPosition(), editor.getZoom());

			staff.selectRight(cursor, editor.getZoom());
			staff.selectRight(cursor, editor.getZoom());
			Assert.assertEquals(2, countSelected(staff));
			Assert.assertTrue(staff.getElement(2).isSelected());
			Assert.assertTrue(staff.getElement(3).isSelected());

			staff.selectLeft(cursor, editor.getZoom());
			Assert.assertEquals(1, countSelected(staff));
			Assert.assertTrue(staff.getElement(2).isSelected());
			Assert.assertFalse(staff.getElement(3).isSelected());

			staff.selectLeft(cursor, editor.getZoom());
			Assert.assertEquals(0, countSelected(staff));
		});
	}

	@Test
	public void shiftRightAndShiftLeftSelectTheElementOnTheirSide() throws Exception {
		final ApplicationContext context = new ApplicationContext();
		final ScoreEditor editor = build(context, "|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);

			final Cursor rightCursor = new Cursor(context, editor);
			rightCursor.setPosition(staff, staff.getElement(3).getPosition(), editor.getZoom());
			staff.selectRight(rightCursor, editor.getZoom());
			Assert.assertEquals(1, countSelected(staff));
			Assert.assertTrue(staff.getElement(3).isSelected());
			Assert.assertFalse(staff.getElement(2).isSelected());

			staff.clearSelection();

			final Cursor leftCursor = new Cursor(context, editor);
			leftCursor.setPosition(staff, staff.getElement(3).getPosition(), editor.getZoom());
			staff.selectLeft(leftCursor, editor.getZoom());
			Assert.assertEquals(1, countSelected(staff));
			Assert.assertTrue(staff.getElement(2).isSelected());
			Assert.assertFalse(staff.getElement(3).isSelected());
		});
	}

	@Test
	public void nextStaffPreservesSelectionByPosition() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"Upper\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n|AddStaff|Name:\"Lower\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n");
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor upper = editor.getStaves().get(0);
			final StaffEditor lower = editor.getStaves().get(1);
			editor.setFocusedStaff(upper);
			final boolean preserved = upper.tryPreserveSelectionByPosition(upper.getElement(1).getPosition(),
					upper.getElement(3).getPosition());
			Assert.assertTrue(preserved);
			Assert.assertTrue(upper.hasSelection());

			editor.nextStaff();

			Assert.assertFalse(upper.hasSelection());
			Assert.assertTrue(lower.isFocused());
			Assert.assertTrue(lower.hasSelection());
		});
	}

	private static int countSelected(final StaffEditor staff) {
		int count = 0;
		for (int i = 0; i < staff.getElementsCount(); i++) {
			if (staff.getElement(i).isSelected()) {
				count++;
			}
		}
		return count;
	}

	private static ScoreEditor build(final String body) throws Exception {
		return build(new ApplicationContext(), body);
	}

	private static ScoreEditor build(final ApplicationContext context, final String body) throws Exception {
		final Path file = Files.createTempFile("macchiato-selection", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n" + body + "!NoteWorthyComposer-End\n",
					StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ScoreEditor[] editor = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> editor[0] = new ScoreEditor("test", score, context, null, null, null));
		editor[0].awaitLayout();
		return editor[0];
	}
}