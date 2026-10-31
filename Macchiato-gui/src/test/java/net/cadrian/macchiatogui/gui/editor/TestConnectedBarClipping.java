package net.cadrian.macchiatogui.gui.editor;

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.SwingUtilities;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.layout.ScoreLayout;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestConnectedBarClipping {

	@Test
	public void clippedConnectorsMatchFullRendering() throws Exception {
		final Path file = Files.createTempFile("macchiato-connectors", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n"
					+ "|AddStaff|Name:\"Upper\"\n|StaffProperties|WithNextStaff:ConnectBars\n|Clef|Type:Treble\n"
					+ "|Note|Dur:4th|Pos:0\n|Bar|Style:Single\n|Note|Dur:4th|Pos:1\n"
					+ "|Bar|Style:BrokenSingle\n|Note|Dur:4th|Pos:2\n|Bar|Style:MasterRepeatClose\n"
					+ "|AddStaff|Name:\"Lower\"\n|Clef|Type:Bass\n|Note|Dur:Whole|Pos:0\n"
					+ "!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ScoreEditor[] editor = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> editor[0] = new ScoreEditor("test", score, new ApplicationContext(),
				null, null, null));
		SwingUtilities.invokeAndWait(() -> {
			try {
				verifyClipping(editor[0]);
			} catch (final ReflectiveOperationException exception) {
				throw new AssertionError(exception);
			}
		});
	}

	private void verifyClipping(final ScoreEditor editor) throws ReflectiveOperationException {
		final ScoreLayout layout = new ScoreLayout(editor, (ScoreEditorBarsHeader) editor.getBarsHeader(),
				(ScoreEditorStavesHeader) editor.getStavesHeader(), editor.getStaves(), false, editor.getZoom());
		layout.solve(0, 0);
		layout.setSizes(0, 0);
		final Dimension size = editor.getPreferredSize();
		final StaffGrouping grouping = StaffGrouping.compute(editor.getStaves());
		Assert.assertFalse(grouping.getConnectBarsGroups().isEmpty());
		final Method draw = ScoreEditor.class.getDeclaredMethod("drawConnectBars", Graphics2D.class,
				StaffGrouping.class, double.class, Rectangle.class);
		draw.setAccessible(true);
		final double pps = EditorUtils.getPixelsPerStaffSpace(editor.getStaves().get(0).getMusicFont(), editor.getZoom());
		final BufferedImage full = new BufferedImage(size.width, size.height, BufferedImage.TYPE_INT_ARGB);
		draw(editor, draw, grouping, pps, full, new Rectangle(0, 0, size.width, size.height));
		int ink = 0;
		for (int x = 0; x < size.width; x++) {
			final BufferedImage clipped = new BufferedImage(size.width, size.height, BufferedImage.TYPE_INT_ARGB);
			draw(editor, draw, grouping, pps, clipped, new Rectangle(x, 0, 1, size.height));
			for (int y = 0; y < size.height; y++) {
				final int expected = full.getRGB(x, y);
				if (expected != 0) {
					ink++;
				}
				Assert.assertEquals("pixel " + x + "," + y, expected, clipped.getRGB(x, y));
			}
		}
		Assert.assertTrue("connectors must be drawn", ink > 0);
	}

	private void draw(final ScoreEditor editor, final Method draw, final StaffGrouping grouping, final double pps,
			final BufferedImage image, final Rectangle clip) throws ReflectiveOperationException {
		final Graphics2D graphics = image.createGraphics();
		try {
			graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
			graphics.setClip(clip);
			draw.invoke(editor, graphics, grouping, pps, clip);
		} finally {
			graphics.dispose();
		}
	}
}
