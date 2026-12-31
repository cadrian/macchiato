/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.gui.editor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;

import javax.swing.SwingUtilities;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.Text;
import net.cadrian.macchiatogui.script.tool.UserToolDescriptor;
import net.cadrian.macchiatogui.script.tool.UserToolPromptHandler;
import net.cadrian.macchiatogui.script.tool.UserToolResult;

public class TestUserToolEditorIntegration {

	@Test
	public void runsToolOnSelectionAndUndoRestoresModel() throws Exception {
		final Path dir = Files.createTempDirectory("macchiato-user-tool-editor");
		try {
			final Path script = dir.resolve("colorize.nwcut.lua");
			Files.writeString(script, """
					local score = nwcut.loadFile()
					local function filterProc(item)
					  if item:IsFake() then return end
					  if (item:GetNum('Color') or 0) == 0 then item:Set('Color', 4) end
					end
					score:forSelection(filterProc):save()
					""", StandardCharsets.UTF_8);
			final Score score = new Score("NoteWorthyComposer(2.751)");
			final Staff staff = new Staff();
			staff.setName("S");
			staff.addElement(new Clef());
			final Text text = new Text();
			text.setText("Chord C");
			text.setPosition(0, 0);
			staff.addElement(text);
			final Note note = new Note();
			final Duration duration = new Duration();
			duration.setDuration(NoteDuration.QUARTER);
			note.setDuration(duration);
			note.setPosition(0, 0);
			staff.addElement(note);
			staff.addElement(new Bar());
			score.addStaff(staff);

			final ApplicationContext context = new ApplicationContext();
			final ScoreEditor[] holder = new ScoreEditor[1];
			SwingUtilities.invokeAndWait(() -> holder[0] = new ScoreEditor("test", score, context, null, null, null));
			final ScoreEditor editor = holder[0];
			editor.awaitLayout();
			final UserToolDescriptor descriptor = new UserToolDescriptor(UserToolDescriptor.Kind.STANDALONE, script,
					"colorize", "colorize", "Clip", "colorize");
			final UserToolResult[] resultHolder = new UserToolResult[1];
			SwingUtilities.invokeAndWait(() -> {
				final StaffEditor viewStaff = editor.getStaves().get(0);
				viewStaff.restoreSelection(1, viewStaff.getElementsCount() - 1);
				resultHolder[0] = editor.runUserTool(descriptor, UserToolPromptHandler.DEFAULT);
			});
			assertEquals(resultHolder[0].getError() + " " + resultHolder[0].getWarnings(),
					UserToolResult.Status.SUCCESS, resultHolder[0].getStatus());
			assertTrue("status=" + resultHolder[0].getStatus() + " out=" + resultHolder[0].getOutput() + " warn="
					+ resultHolder[0].getWarnings() + " err=" + resultHolder[0].getError(),
					"4".equals(score.getStaff(0).getElement(1).getColor()));
			assertTrue("out=" + resultHolder[0].getOutput(),
					"4".equals(score.getStaff(0).getElement(2).getColor()));
			assertTrue(editor.canUndo());
			SwingUtilities.invokeAndWait(() -> {
				editor.undo();
				assertEquals(null, score.getStaff(0).getElement(1).getColor());
				assertEquals(null, score.getStaff(0).getElement(2).getColor());
			});
		} finally {
			deleteRecursively(dir);
		}
	}

	private static void deleteRecursively(final Path path) throws Exception {
		if (!Files.exists(path)) {
			return;
		}
		try (var stream = Files.walk(path)) {
			stream.sorted(Comparator.reverseOrder()).forEach(p -> {
				try {
					Files.deleteIfExists(p);
				} catch (final Exception e) {
					throw new RuntimeException(e);
				}
			});
		}
	}
}
