/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.gui.editor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import javax.swing.SwingUtilities;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.BarElement;
import net.cadrian.macchiatogui.nwc.model.BarNumbers;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestBarsHeaderCurrentStaff {

	@Test
	public void headerFollowsFocusedStaffWithoutRelayout() throws Exception {
		final ScoreEditor editor = buildMisalignedScore();
		final ScoreEditorBarsHeader header = editor.getBarsHeaderComponent();
		final List<Double> staff0Positions = expectedPositions(editor.getStaves().get(0));
		final List<Double> staff1Positions = expectedPositions(editor.getStaves().get(1));
		assertNotEquals(staff0Positions.size(), staff1Positions.size());
		assertPositions(staff0Positions, header);

		final long requestsBefore = editor.getLayoutRequestCount();
		SwingUtilities.invokeAndWait(() -> {
			editor.nextStaff();
			assertEquals(requestsBefore, editor.getLayoutRequestCount());
			assertPositions(staff1Positions, header);
			assertEquals(Integer.valueOf(1), header.getBarNumbers().get(1));
			assertEquals(Integer.valueOf(3), header.getBarNumbers().get(3));

			editor.previousStaff();
			assertEquals(requestsBefore, editor.getLayoutRequestCount());
			assertPositions(staff0Positions, header);
		});
	}

	@Test
	public void headerFollowsMouseClickFocus() throws Exception {
		final ScoreEditor editor = buildMisalignedScore();
		final ScoreEditorBarsHeader header = editor.getBarsHeaderComponent();
		final StaffEditor second = editor.getStaves().get(1);
		final List<Double> staff1Positions = expectedPositions(second);
		final long requestsBefore = editor.getLayoutRequestCount();
		SwingUtilities.invokeAndWait(() -> {
			final int clickX = (int) Math.round(second.getElement(1).getPosition());
			final int clickY = (int) Math.round(second.getStaffBottomY());
			editor.dispatchEvent(new MouseEvent(editor, MouseEvent.MOUSE_PRESSED, System.currentTimeMillis(), 0, clickX,
					clickY, 1, false, MouseEvent.BUTTON1));
			assertSame(second, editor.getStaves().get(editor.getFocusedStaffIndex()));
			assertTrue(second.isFocused());
			assertEquals(requestsBefore, editor.getLayoutRequestCount());
			assertPositions(staff1Positions, header);
		});
	}

	@Test
	public void gotoBarUsesFocusedStaffBars() throws Exception {
		final ScoreEditor editor = buildMisalignedScore();
		final ScoreEditorBarsHeader header = editor.getBarsHeaderComponent();
		final StaffEditor second = editor.getStaves().get(1);
		SwingUtilities.invokeAndWait(() -> {
			editor.nextStaff();
			assertSame(second, editor.getStaves().get(editor.getFocusedStaffIndex()));
			final double barPosition = header.getBarPosition(3);
			final double expected = second.getClosestPosition(second.getNextPosition(barPosition));
			assertTrue(editor.gotoBar(3));
			assertSame(second, editor.getScoreCursor().getStaff());
			assertEquals(expected, editor.getScoreCursor().getPosition(), 0.001);
		});
	}


	@Test
	public void headerAlwaysDrawsBarNumbersWhenPageSetupStyleIsNone() throws Exception {
		final ScoreEditor editor = buildMisalignedScore();
		final ScoreEditorBarsHeader header = editor.getBarsHeaderComponent();
		SwingUtilities.invokeAndWait(() -> {
			final int width = Math.max(800, editor.getPreferredSize().width + 1);
			final int height = (int) editor.getZoom();
			editor.getPageSetup().setBarNumbers(BarNumbers.NONE);
			final BufferedImage none = render(header, width, height);
			editor.getPageSetup().setBarNumbers(BarNumbers.PLAIN);
			final BufferedImage plain = render(header, width, height);
			for (int y = 0; y < height; y++) {
				for (int x = 0; x < width; x++) {
					assertEquals("pixel " + x + "," + y, plain.getRGB(x, y), none.getRGB(x, y));
				}
			}
			final int from = (int) Math.ceil(header.getBarPosition(1)) + 20;
			final int to = (int) Math.floor(header.getBarPosition(2)) - 20;
			int dark = 0;
			for (int y = 0; y < height; y++) {
				for (int x = from; x < to; x++) {
					final Color color = new Color(none.getRGB(x, y));
					if (color.getRed() + color.getGreen() + color.getBlue() < 200) {
						dark++;
					}
				}
			}
			assertTrue("expected a drawn measure number in the first measure", dark > 0);
		});
	}

	private static BufferedImage render(final ScoreEditorBarsHeader header, final int width, final int height) {
		final BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		final Graphics2D g2 = image.createGraphics();
		g2.setColor(Color.WHITE);
		g2.fillRect(0, 0, width, height);
		header.setPreferredSize(new Dimension(width, height));
		header.drawContent(g2, width, height);
		g2.dispose();
		return image;
	}

	private static void assertPositions(final List<Double> expected, final ScoreEditorBarsHeader header) {
		assertEquals(expected.size(), header.getBarCount());
		for (int i = 0; i < expected.size(); i++) {
			assertEquals(expected.get(i), header.getBarPosition(i), 0.001);
		}
	}

	private static List<Double> expectedPositions(final StaffEditor staff) {
		final List<Double> result = new ArrayList<>();
		result.add(0.0);
		double lastPosition = 0.0;
		for (final BarElement bar : staff.getBars()) {
			final double position = bar.getPosition();
			if (position > lastPosition) {
				result.add(position);
				lastPosition = position;
			}
		}
		return result;
	}

	private static ScoreEditor buildMisalignedScore() throws Exception {
		final String body = "|AddStaff|Name:\"Upper\"\n|Clef|Type:Treble\n|TimeSig|Signature:4/4\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n|Bar\n"
				+ "|Note|Dur:Half|Pos:0\n|Note|Dur:Half|Pos:0\n|Bar\n|Note|Dur:Whole|Pos:0\n"
				+ "|AddStaff|Name:\"Lower\"\n|Clef|Type:Bass\n|TimeSig|Signature:3/4\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n|Bar\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n|Bar\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n|Bar\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n";
		final Path file = Files.createTempFile("macchiato-bars-header", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n" + body + "!NoteWorthyComposer-End\n",
					StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(
				() -> holder[0] = new ScoreEditor("test", score, new ApplicationContext(), null, null, null));
		holder[0].awaitLayout();
		return holder[0];
	}

}
