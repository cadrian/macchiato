/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.gui.editor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.SwingUtilities;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.layout.ScoreLayout;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestVerticalClipping {

	@Test
	public void editorPaintsElementsOutsideStaffBandWhenClipIsAboveOrBelowStaff() throws Exception {
		final Path file = Files.createTempFile("macchiato-vertical-clip", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n"
					+ "|AddStaff|Name:\"S\"\n"
					+ "|Clef|Type:Treble\n"
					+ "|Note|Dur:4th|Pos:20|Opts:Stem=Up\n"
					+ "|Text|Text:\"HIGH TEXT\"|Font:StaffBold|Pos:25|Wide:Y\n"
					+ "|Note|Dur:4th|Pos:-20|Opts:Stem=Down\n"
					+ "|Bar\n"
					+ "!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> holder[0] = new ScoreEditor("test", score, new ApplicationContext(),
				null, null, null));
		final ScoreEditor editor = holder[0];
		editor.awaitLayout();
		SwingUtilities.invokeAndWait(() -> {
			final ScoreLayout layout = new ScoreLayout(editor, editor.getBarsHeaderComponent(),
					(ScoreEditorStavesHeader) editor.getStavesHeader(), editor.getStaves(), false, editor.getZoom());
			layout.solve(0, 0);
			layout.setSizes(0, 0);
			final StaffEditor staff = editor.getStaves().get(0);
			final double[] bounds = staff.getVerticalPaintBounds();
			assertTrue("high note/text extent must reach above staff band",
					bounds[0] < staff.getY());
			assertTrue("low note extent must reach below staff band",
					bounds[1] > staff.getY() + staff.getHeight());

			editor.setSize(editor.getPreferredSize());
			final Rectangle above = new Rectangle(0, 0, editor.getWidth(),
					Math.max(1, (int) Math.floor(staff.getY())));
			final Rectangle below = new Rectangle(0,
					Math.min(editor.getHeight() - 1, (int) Math.ceil(staff.getY() + staff.getHeight())),
					editor.getWidth(), Math.max(1, editor.getHeight() - (int) Math.ceil(staff.getY() + staff.getHeight())));
			final BufferedImage full = render(editor, null);
			assertTrue("expected ink above staff band", hasNonBackground(full, above));
			assertTrue("expected ink below staff band", hasNonBackground(full, below));
			assertClipMatches(full, render(editor, above), above);
			assertClipMatches(full, render(editor, below), below);
		});
	}

	private static BufferedImage render(final ScoreEditor editor, final Rectangle clip) {
		final BufferedImage image = new BufferedImage(editor.getWidth(), editor.getHeight(),
				BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g2 = image.createGraphics();
		try {
			if (clip != null) {
				g2.setClip(clip);
			}
			editor.paintComponent(g2);
		} finally {
			g2.dispose();
		}
		return image;
	}

	private static boolean hasNonBackground(final BufferedImage image, final Rectangle region) {
		final int bg = image.getRGB(0, 0);
		for (int y = region.y; y < region.y + region.height; y++) {
			for (int x = region.x; x < region.x + region.width; x++) {
				if (image.getRGB(x, y) != bg) {
					return true;
				}
			}
		}
		return false;
	}

	private static void assertClipMatches(final BufferedImage full, final BufferedImage clipped, final Rectangle clip) {
		for (int y = clip.y; y < clip.y + clip.height; y++) {
			for (int x = clip.x; x < clip.x + clip.width; x++) {
				assertEquals("pixel " + x + "," + y, full.getRGB(x, y), clipped.getRGB(x, y));
			}
		}
	}

}
