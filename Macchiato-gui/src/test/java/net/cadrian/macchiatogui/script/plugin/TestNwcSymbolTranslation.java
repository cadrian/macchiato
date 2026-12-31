/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.script.plugin;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import javax.swing.SwingUtilities;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.gui.editor.ScoreEditor;
import net.cadrian.macchiatogui.gui.editor.ScoreFonts;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.gui.editor.element.UserObjectElement;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestNwcSymbolTranslation {

	@Test
	public void translatesLegacySymbolsToSMuFL() {
		assertEquals("\uE567", NwcSymbolMap.translate("&"));
		assertEquals("\uE650", NwcSymbolMap.translate("u"));
		assertEquals("\uE655", NwcSymbolMap.translate("v"));
		assertEquals("\uE650\uE655", NwcSymbolMap.translate("\uF075\uF076"));
		assertEquals("\uE1D3\uE1D5\uE1D7", NwcSymbolMap.translate("FGH"));
		assertEquals("\uE0CA\uE0CB\uE0CC\uE0CD", NwcSymbolMap.translate("\uF092\uF093\uF09E\uF09F"));
		assertEquals("  ", NwcSymbolMap.translate("  "));
		assertTrue(NwcSymbolMap.isSymbolFontClass("StaffSymbols"));
		assertTrue(NwcSymbolMap.isSymbolFontClass("StaffCueSymbols"));
		assertFalse(NwcSymbolMap.isSymbolFontClass("StaffBold"));
	}

	@Test
	public void staffSymbolsResolveToBundledBravuraWithCueSize() {
		final ScoreFonts fonts = new ScoreFonts(new Score("x").getProperties().getPageSetup());
		final Font symbols = fonts.getFont("StaffSymbols", 1.0, 35.0);
		final Font cue = fonts.getFont("StaffCueSymbols", 1.0, 35.0);
		assertTrue("Ped glyph must be available in Bravura", symbols.canDisplay('\uE650'));
		assertTrue("Pedal release glyph must be available in Bravura", symbols.canDisplay('\uE655'));
		assertTrue("whole-notehead glyph must be available in Bravura", symbols.canDisplay('\uE0A2'));
		assertTrue("noteHalfUp glyph must be available in Bravura", symbols.canDisplay('\uE1D3'));
		assertTrue("StaffCueSymbols must be smaller than StaffSymbols", cue.getSize2D() < symbols.getSize2D());
	}

	@Test
	public void nwcCompatiblePluginSymbolsRenderTranslatedOnlyWhenCompatible() throws Exception {
		final Path dir = Files.createTempDirectory("macchiato-nwc-symbol-plugin");
		final Path plugin = dir.resolve("PedTest.nw.nwcuser.lua");
		final Path scoreFile = Files.createTempFile("macchiato-nwc-symbol-score", ".nwctxt");
		try {
			Files.writeString(plugin, "local userObjTypeName = ...\n"
					+ "local function draw(t)\n"
					+ "  nwcdraw.setFontClass('StaffSymbols')\n"
					+ "  local w = nwcdraw.calcTextSize('\uF075')\n"
					+ "  if not nwcdraw.isDrawing() then return w end\n"
					+ "  nwcdraw.alignText('bottom','left')\n"
					+ "  nwcdraw.text('\uF075')\n"
					+ "  return\n"
					+ "end\n"
					+ "return { spec = {}, width = draw, draw = draw }\n", StandardCharsets.UTF_8);
			Files.writeString(scoreFile, "!NoteWorthyComposer(2.751)\n"
					+ "|AddStaff|Name:\"S\"\n"
					+ "|StaffProperties|EndingBar:Section Close|Visible:Y|BoundaryTop:20|BoundaryBottom:40|Lines:5\n"
					+ "|Clef|Type:Treble\n"
					+ "|User|PedTest.nw|Pos:-8\n"
					+ "|Note|Dur:4th|Pos:0\n"
					+ "|Bar\n"
					+ "!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			final Score score = new NwcModelBuilder(scoreFile.toString()).read();
			final ApplicationContext context = new ApplicationContext();
			context.getOptions().setPluginFolders(List.of(dir));
			context.getPluginCatalog().refresh();
			final ScoreEditor[] holder = new ScoreEditor[1];
			SwingUtilities.invokeAndWait(
					() -> holder[0] = new ScoreEditor("symbols", score, context, null, null, null));
			final ScoreEditor editor = holder[0];
			editor.awaitLayout();
			final BufferedImage translated = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
			final BufferedImage untranslated = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
			SwingUtilities.invokeAndWait(() -> {
				final StaffEditor staff = editor.getStaves().get(0);
				UserObjectElement element = null;
				for (int i = 0; i < staff.getElementsCount(); i++) {
					if (staff.getElement(i) instanceof final UserObjectElement candidate) {
						element = candidate;
						break;
					}
				}
				assertTrue("expected a user object element", element != null);
				render(element, editor, translated);
				context.getPluginCatalog().setNwc275Compatible("PedTest.nw", false);
				render(element, editor, untranslated);
			});
			assertTrue("translated Ped glyph should draw ink", ink(translated) > 0);
			assertNotEquals("incompatible plugins must not get symbol translation",
					Arrays.hashCode(pixels(translated)), Arrays.hashCode(pixels(untranslated)));
		} finally {
			Files.deleteIfExists(plugin);
			Files.deleteIfExists(scoreFile);
			Files.deleteIfExists(dir);
		}
	}

	private static void render(final UserObjectElement element, final ScoreEditor editor,
			final BufferedImage image) {
		final Graphics2D g2 = image.createGraphics();
		try {
			g2.setColor(Color.WHITE);
			g2.fillRect(0, 0, image.getWidth(), image.getHeight());
			element.draw(g2, 50, 100, false, editor.getZoom(), new ScoreDrawContext());
		} finally {
			g2.dispose();
		}
	}

	private static int[] pixels(final BufferedImage image) {
		return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
	}

	private static int ink(final BufferedImage image) {
		int count = 0;
		for (final int rgb : pixels(image)) {
			if (rgb != Color.WHITE.getRGB()) {
				count++;
			}
		}
		return count;
	}
}
