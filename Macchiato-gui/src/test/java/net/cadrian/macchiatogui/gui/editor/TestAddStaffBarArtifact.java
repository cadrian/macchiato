/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.gui.editor;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.SwingUtilities;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.BarElement;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestAddStaffBarArtifact {

	@Test
	public void addingEmptyStaffDoesNotMovePreviousStaffStartBar() throws Exception {
		final Path file = Files.createTempFile("macchiato-add-staff", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
					+ "|Note|Dur:4th|Pos:0\n!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(
				() -> holder[0] = new ScoreEditor("test", score, new ApplicationContext(), null, null, null));
		final ScoreEditor editor = holder[0];
		editor.awaitLayout();
		final double before = startBarPosition(editor);
		final double clefBefore = editor.getStaves().get(0).getElement(1).getPosition();
		SwingUtilities.invokeAndWait(editor::appendStaff);
		editor.awaitLayout();
		final double after = startBarPosition(editor);
		Assert.assertEquals(before, after, 0.001);
		Assert.assertEquals(clefBefore, editor.getStaves().get(0).getElement(1).getPosition(), 0.001);
	}

	private static double startBarPosition(final ScoreEditor editor) {
		final StaffEditor staff = editor.getStaves().get(0);
		final BarElement start = (BarElement) staff.getElement(0);
		Assert.assertTrue(start.isSyntheticStart());
		return start.getPosition();
	}
}
