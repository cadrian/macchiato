/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.gui.editor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;

import javax.swing.SwingUtilities;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.UserObjectElement;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.UserObject;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;
import net.cadrian.macchiatogui.nwc.parser.NwctxtValue;

public class TestPluginObjectIntegration {

	@Test
	public void pluginUserObjectAuditsMeasuresDrawsAndSpins() throws Exception {
		final Path dir = Files.createTempDirectory("macchiato-plugin-object");
		try {
			Files.writeString(dir.resolve("Test.Text.nwcuser.lua"), """
					local userType = ...
					local spec = {
					  {id='Text', label='Text', type='text', default='Hi'},
					  {id='Size', label='Size', type='int', default=12, min=1, max=40},
					}
					local function draw(t)
					  nwcdraw.setFontClass('StaffBold')
					  local w = nwcdraw.calcTextSize(t.Text)
					  if not nwcdraw.isDrawing() then return w end
					  nwcdraw.alignText('baseline', 'left')
					  nwcdraw.moveTo(0, 0)
					  nwcdraw.text(t.Text)
					  nwcdraw.setPen('solid', 200)
					  nwcdraw.line(0, -1, w * 0.8, -1)
					end
					return {
					  spec = spec,
					  create = function(t) t.Text = 'Hello' end,
					  spin = function(t, d) t.Size = t.Size + d; t.Size = t.Size end,
					  audit = function(t) t.Text = t.Text .. '!' end,
					  width = draw,
					  draw = draw,
					}
					""", StandardCharsets.UTF_8);
			final Path file = Files.createTempFile("macchiato-user-object", ".nwctxt");
			final Score score;
			try {
				Files.writeString(file, "!NoteWorthyComposer(2.751)\n"
						+ "|AddStaff|Name:\"S\"\n"
						+ "|Clef|Type:Treble\n"
						+ "|User|Test.Text|Text:\"Start\"|Size:12|Pos:0\n"
						+ "|Note|Dur:4th|Pos:0\n"
						+ "|Bar\n"
						+ "!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
				score = new NwcModelBuilder(file.toString()).read();
			} finally {
				Files.deleteIfExists(file);
			}
			final ApplicationContext context = new ApplicationContext();
			context.getOptions().setPluginFolders(List.of(dir));
			context.getPluginCatalog().refresh();
			final ScoreEditor[] holder = new ScoreEditor[1];
			SwingUtilities.invokeAndWait(
					() -> holder[0] = new ScoreEditor("test", score, context, null, null, null));
			final ScoreEditor editor = holder[0];
			editor.awaitLayout();
			SwingUtilities.invokeAndWait(() -> {
				final UserObject user = (UserObject) score.getStaff(0).getElement(1);
				assertEquals("Start!", user.getProperty("Text") == null ? null
						: NwctxtValue.parse(user.getProperty("Text"))
								.getScalarText());
				final StaffEditor staff = editor.getStaves().get(0);
				UserObjectElement element = null;
				for (int i = 0; i < staff.getElementsCount(); i++) {
					if (staff.getElement(i) instanceof final UserObjectElement candidate) {
						element = candidate;
					}
				}
				assertNotNull(element);
				assertTrue(element.getPreferredWidth(false, editor.getZoom()) > 0);
				assertTrue(paintInk(element, editor.getZoom()) > 0);
				final int modelIndex = score.getStaff(0).indexOf(user);
				assertTrue(context.getPluginRuntime().spin(user, score.getStaff(0), modelIndex, 2));
				assertEquals("14", user.getProperty("Size"));
			});
		} finally {
			deleteRecursively(dir);
		}
	}

	private static int paintInk(final UserObjectElement element, final double zoom) {
		final BufferedImage image = new BufferedImage(300, 200, BufferedImage.TYPE_INT_RGB);
		final Graphics2D g2 = image.createGraphics();
		try {
			g2.setColor(Color.WHITE);
			g2.fillRect(0, 0, 300, 200);
			element.draw(g2, 50, 100, false, zoom, new ScoreDrawContext());
		} finally {
			g2.dispose();
		}
		int ink = 0;
		for (int y = 0; y < 200; y++) {
			for (int x = 0; x < 300; x++) {
				if (image.getRGB(x, y) != Color.WHITE.getRGB()) {
					ink++;
				}
			}
		}
		return ink;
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
