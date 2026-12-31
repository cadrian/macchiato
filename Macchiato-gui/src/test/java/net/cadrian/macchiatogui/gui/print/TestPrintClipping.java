/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.gui.print;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.PageRenderContext;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.PageOrientation;
import net.cadrian.macchiatogui.nwc.model.PaperFormat;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.Text;

public class TestPrintClipping {

	private static final double PRINT_ZOOM = 35.0;
	private static final int DPI = 96;

	@Test
	public void printsHighAndLowElementsOutsideSystemClip() {
		final Score score = new Score("test");
		final Staff staff = new Staff();
		staff.getProperties().setBoundaryTop(8);
		staff.getProperties().setBoundaryBottom(8);
		staff.addElement(new Clef());
		final Note high = note(12f);
		staff.addElement(high);
		final Text highText = new Text();
		highText.setText("ABOVE");
		highText.setPosition(0, 18f);
		highText.setWide(true);
		staff.addElement(highText);
		final Note low = note(-12f);
		staff.addElement(low);
		staff.addElement(new Bar());
		score.addStaff(staff);
		score.getProperties().getPageSetup().getMargins().setLeft(1f);
		score.getProperties().getPageSetup().getMargins().setRight(1f);
		score.getProperties().getPageSetup().getMargins().setTop(3f);
		score.getProperties().getPageSetup().getMargins().setBottom(3f);

		final PrintSettings settings = settings(score, 900.0, 1000.0);
		final PrintView view = new PrintViewBuilder().build(new ApplicationContext(), score, PRINT_ZOOM);
		final PrintDocument document = PageComposer.compose(view, MeasureIndex.build(view), settings);
		final PrintPage page = document.getPages().get(0);
		final PrintSystem system = page.systems().get(0);
		final BufferedImage image = render(page, settings);

		final int oldClipTop = (int) Math.floor(system.y() - PRINT_ZOOM * 0.25);
		final int oldClipBottom = (int) Math.ceil(system.y() + system.height() + PRINT_ZOOM * 0.5);
		final int aboveTop = Math.max(0, oldClipTop - 120);
		final int belowBottom = Math.min(image.getHeight(), oldClipBottom + 120);
		assertTrue("expected ink above old system clip", countNonWhite(image, 0, aboveTop, image.getWidth(),
				oldClipTop) > 0);
		assertTrue("expected ink below old system clip", countNonWhite(image, 0, oldClipBottom, image.getWidth(),
				belowBottom) > 0);

		final PageRenderContext context = PageRenderer.pageRenderContext(page, settings, 1);
		assertEquals(page.width(), context.pageWidth(), 0.001);
		assertEquals(page.height(), context.pageHeight(), 0.001);
		assertEquals(page.contentBox().x(), context.contentLeft(), 0.001);
		assertEquals(page.contentBox().y(), context.contentTop(), 0.001);
		assertEquals(1, context.pageNumber());
		assertEquals(1, context.systemNumber());
		assertFalse(context.mirrorMargins());
	}

	private static Note note(final float position) {
		final Note note = new Note();
		final Duration duration = new Duration();
		duration.setDuration(NoteDuration.QUARTER);
		note.setDuration(duration);
		note.setPosition(0, position);
		return note;
	}

	private static PrintSettings settings(final Score score, final double widthPixels, final double heightPixels) {
		final double widthPoints = widthPixels * 72.0 / DPI;
		final double heightPoints = heightPixels * 72.0 / DPI;
		final PaperFormat paper = PaperFormat.custom("Custom", widthPoints, heightPoints, PageOrientation.PORTRAIT, DPI);
		return PrintSettings.forScore(score, paper, 1.0);
	}

	private static BufferedImage render(final PrintPage page, final PrintSettings settings) {
		final BufferedImage image = new BufferedImage((int) Math.ceil(page.width()),
				(int) Math.ceil(page.height()), BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g2 = image.createGraphics();
		try {
			PageRenderer.paintPage(g2, page, settings);
		} finally {
			g2.dispose();
		}
		return image;
	}

	private static int countNonWhite(final BufferedImage image, final int x0, final int y0, final int x1,
			final int y1) {
		int count = 0;
		final int white = Color.WHITE.getRGB();
		for (int y = Math.max(0, y0); y < Math.min(image.getHeight(), y1); y++) {
			for (int x = Math.max(0, x0); x < Math.min(image.getWidth(), x1); x++) {
				if (image.getRGB(x, y) != white) {
					count++;
				}
			}
		}
		return count;
	}

}
