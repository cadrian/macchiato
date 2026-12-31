package net.cadrian.macchiatogui.script;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import javax.swing.SwingUtilities;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.gui.editor.ScoreEditor;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.gui.editor.element.UserObjectElement;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.UserObject;
import net.cadrian.macchiatogui.nwc.model.VisibleElement;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;
import net.cadrian.macchiatogui.nwc.parser.NwctxtDocument;
import net.cadrian.macchiatogui.script.tool.UserToolDescriptor;
import net.cadrian.macchiatogui.script.tool.UserToolPromptHandler;
import net.cadrian.macchiatogui.script.tool.UserToolResult;

public class TestSampleScriptingEndToEnd {

	@Test
	public void samplePluginAndUserToolRunEndToEnd() throws Exception {
		final Path plugin = Path.of(TestSampleScriptingEndToEnd.class
				.getResource("/nwc/scripting/SampleBadge.nwcuser.lua").toURI());
		final Path tool = Path.of(TestSampleScriptingEndToEnd.class
				.getResource("/nwc/scripting/SampleColorize.nwcut.lua").toURI());
		final Path scoreFile = Path.of(TestSampleScriptingEndToEnd.class
				.getResource("/nwc/scripting/sample-scripting.nwctxt").toURI());

		final ApplicationContext context = new ApplicationContext();
		context.getOptions().setPluginFolders(List.of(plugin.getParent()));
		context.getPluginCatalog().refresh();
		assertNotNull(context.getPluginCatalog().getDescriptor("SampleBadge"));
		assertTrue("sample plugin must pass the NWC 2.75a API audit",
				context.getPluginCatalog().getDescriptor("SampleBadge").isApiCompatible());

		final Score score = new NwcModelBuilder(scoreFile.toString()).read();
		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> holder[0] = new ScoreEditor("sample", score, context, null, null, null));
		final ScoreEditor editor = holder[0];
		editor.awaitLayout();

		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			UserObjectElement element = null;
			for (int i = 0; i < staff.getElementsCount(); i++) {
				if (staff.getElement(i) instanceof final UserObjectElement candidate) {
					element = candidate;
					break;
				}
			}
			assertNotNull("sample plugin must render a User object element", element);
			assertTrue("sample plugin width must be cached", element.getPreferredWidth(false, editor.getZoom()) > 0);
			final BufferedImage image = new BufferedImage(400, 300, BufferedImage.TYPE_INT_RGB);
			final Graphics2D g2 = image.createGraphics();
			try {
				g2.setColor(Color.WHITE);
				g2.fillRect(0, 0, 400, 300);
				element.draw(g2, 100, 180, false, editor.getZoom(), new ScoreDrawContext());
			} finally {
				g2.dispose();
			}
			int ink = 0;
			for (int y = 0; y < 300; y++) {
				for (int x = 0; x < 400; x++) {
					if (image.getRGB(x, y) != Color.WHITE.getRGB()) {
						ink++;
					}
				}
			}
			assertTrue("sample plugin must draw ink", ink > 0);

			final UserObject user = findElement(score, UserObject.class);
			final int modelIndex = score.getStaff(0).indexOf(user);
			assertTrue(context.getPluginRuntime().spin(user, score.getStaff(0), modelIndex, 1));
			assertEquals("3", user.getProperty("Size"));
		});

		// Standalone user tool: preserve the unknown field while editing Color.
		final String raw = Files.readString(scoreFile, StandardCharsets.UTF_8);
		final UserToolResult direct = context.getUserToolRuntime().runStandalone(tool, raw, false,
				UserToolPromptHandler.DEFAULT);
		assertEquals(direct.getError() + " " + direct.getWarnings(), UserToolResult.Status.SUCCESS,
				direct.getStatus());
		assertTrue(direct.getOutput(), direct.getOutput().contains("FutureField:\"keep me\""));
		assertTrue(direct.getOutput(), direct.getOutput().contains("|Color:2"));
		assertNotNull(NwctxtDocument.parse(direct.getOutput()));

		// Apply the same tool through the editor as one undoable edit.
		final UserToolDescriptor descriptor = new UserToolDescriptor(UserToolDescriptor.Kind.STANDALONE, tool,
				"SampleColorize", "SampleColorize", "Clip", "SampleColorize");
		final UserToolResult[] applied = new UserToolResult[1];
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			staff.restoreSelection(1, staff.getElementsCount() - 1);
			applied[0] = editor.runUserTool(descriptor, UserToolPromptHandler.DEFAULT);
		});
		assertEquals(applied[0].getError() + " " + applied[0].getWarnings(), UserToolResult.Status.SUCCESS,
				applied[0].getStatus());
		final Note note = findElement(score, Note.class);
		assertNotNull(note);
		assertEquals("2", note.getColor());
		SwingUtilities.invokeAndWait(() -> {
			assertTrue(editor.canUndo());
			editor.undo();
			assertEquals(null, findElement(score, Note.class).getColor());
		});
	}

	private static <T extends VisibleElement> T findElement(final Score score, final Class<T> type) {
		final var staff = score.getStaff(0);
		for (int i = 0; i < staff.getElementsCount(); i++) {
			final VisibleElement element = staff.getElement(i);
			if (type.isInstance(element)) {
				return type.cast(element);
			}
		}
		return null;
	}

}
