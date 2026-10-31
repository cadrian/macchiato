package net.cadrian.macchiatogui.gui.editor;

import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;

import org.junit.Assert;
import org.junit.Test;

public class TestCursorScrolling {

	private JViewport viewport(final int width, final int height, final int viewWidth, final int viewHeight,
			final int x, final int y) {
		final JViewport viewport = new JViewport();
		final JPanel editor = new JPanel();
		editor.setPreferredSize(new Dimension(viewWidth, viewHeight));
		viewport.setView(editor);
		viewport.setSize(width, height);
		viewport.setViewSize(new Dimension(viewWidth, viewHeight));
		viewport.setViewPosition(new Point(x, y));
		return viewport;
	}

	private void scroll(final JViewport viewport, final Rectangle oldBounds, final Rectangle newBounds) {
		Cursor.scrollViewportEarly((JComponent) viewport.getView(), oldBounds, newBounds);
	}

	@Test
	public void movingRightJumpsAtLastSixth() throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			final JViewport viewport = viewport(300, 200, 1000, 800, 100, 100);
			scroll(viewport, new Rectangle(349, 150, 4, 10), new Rectangle(350, 150, 4, 10));
			Assert.assertEquals(new Point(100, 100), viewport.getViewPosition());
			scroll(viewport, new Rectangle(350, 150, 4, 10), new Rectangle(351, 150, 4, 10));
			Assert.assertEquals(new Point(200, 100), viewport.getViewPosition());
		});
	}

	@Test
	public void movingLeftJumpsAtFirstSixth() throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			final JViewport viewport = viewport(300, 200, 1000, 800, 300, 100);
			scroll(viewport, new Rectangle(347, 150, 4, 10), new Rectangle(346, 150, 4, 10));
			Assert.assertEquals(new Point(300, 100), viewport.getViewPosition());
			scroll(viewport, new Rectangle(346, 150, 4, 10), new Rectangle(345, 150, 4, 10));
			Assert.assertEquals(new Point(200, 100), viewport.getViewPosition());
		});
	}

	@Test
	public void jumpUsesOneThirdForNonDivisibleViewportWidth() throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			final JViewport viewport = viewport(305, 200, 1000, 800, 100, 100);
			scroll(viewport, new Rectangle(354, 150, 4, 10), new Rectangle(355, 150, 4, 10));
			Assert.assertEquals(new Point(100, 100), viewport.getViewPosition());
			scroll(viewport, new Rectangle(355, 150, 4, 10), new Rectangle(356, 150, 4, 10));
			Assert.assertEquals(new Point(201, 100), viewport.getViewPosition());
			scroll(viewport, new Rectangle(247, 150, 4, 10), new Rectangle(246, 150, 4, 10));
			Assert.assertEquals(new Point(100, 100), viewport.getViewPosition());
		});
	}

	@Test
	public void reportsOnlyActualEarlyHorizontalJumps() throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			final JViewport viewport = viewport(300, 200, 1000, 800, 100, 100);
			final JComponent editor = (JComponent) viewport.getView();
			Assert.assertFalse(Cursor.scrollViewportEarly(editor, new Rectangle(349, 150, 4, 10),
					new Rectangle(350, 150, 4, 10)));
			Assert.assertTrue(Cursor.scrollViewportEarly(editor, new Rectangle(350, 150, 4, 10),
					new Rectangle(351, 150, 4, 10)));
			Assert.assertFalse(Cursor.scrollViewportEarly(editor, new Rectangle(351, 150, 4, 10),
					new Rectangle(351, 400, 4, 10)));
			viewport.setViewPosition(new Point(700, 100));
			Assert.assertFalse(Cursor.scrollViewportEarly(editor, new Rectangle(970, 150, 4, 10),
					new Rectangle(980, 150, 4, 10)));
		});
	}

	@Test
	public void scrollsVerticallyWithoutAnEarlyHorizontalJump() throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			final JViewport viewport = viewport(300, 200, 1000, 800, 300, 100);
			scroll(viewport, new Rectangle(350, 150, 4, 10), new Rectangle(350, 320, 4, 10));
			Assert.assertEquals(new Point(300, 130), viewport.getViewPosition());
			scroll(viewport, new Rectangle(350, 320, 4, 10), new Rectangle(350, 90, 4, 10));
			Assert.assertEquals(new Point(300, 90), viewport.getViewPosition());
		});
	}

	@Test
	public void clampsAtScoreEdges() throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			final JViewport viewport = viewport(300, 200, 1000, 800, 650, 100);
			scroll(viewport, new Rectangle(900, 150, 4, 10), new Rectangle(980, 150, 4, 10));
			Assert.assertEquals(new Point(700, 100), viewport.getViewPosition());
			viewport.setViewPosition(new Point(50, 100));
			scroll(viewport, new Rectangle(100, 150, 4, 10), new Rectangle(10, 150, 4, 10));
			Assert.assertEquals(new Point(0, 100), viewport.getViewPosition());
		});
	}

	@Test
	public void initialAndOffscreenBoundsUseNormalVisibilityScrolling() throws Exception {
		SwingUtilities.invokeAndWait(() -> {
			final JViewport viewport = viewport(300, 200, 1000, 800, 100, 100);
			scroll(viewport, new Rectangle(), new Rectangle(350, 150, 4, 10));
			Assert.assertEquals(new Point(100, 100), viewport.getViewPosition());
			scroll(viewport, new Rectangle(350, 150, 4, 10), new Rectangle(350, 400, 4, 10));
			Assert.assertEquals(new Point(100, 210), viewport.getViewPosition());
			viewport.setViewPosition(new Point(0, 0));
			scroll(viewport, new Rectangle(350, 400, 4, 10), new Rectangle(350, 400, 4, 10));
			Assert.assertEquals(new Point(54, 210), viewport.getViewPosition());
		});
	}
}
