package net.cadrian.macchiatogui.gui.editor;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestCursorBar {

	@Test
	public void barAndHomeEndMovement() throws Exception {
		final Path file = Files.createTempFile("macchiato-cursorbar", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
					+ "|Note|Dur:4th|Pos:0\n|Bar|Style:Single\n|TimeSig|Signature:4/4\n"
					+ "|Note|Dur:4th|Pos:2\n|Bar|Style:Double\n|Note|Dur:4th|Pos:0\n"
					+ "|Note|Dur:4th|Pos:2\n!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ApplicationContext context = new ApplicationContext();
		final ScoreEditor[] editor = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(
				() -> editor[0] = new ScoreEditor("test", score, context, null, null, null));
		editor[0].awaitLayout();

		SwingUtilities.invokeAndWait(() -> {
			final Object actionKey = editor[0].getInputMap(JComponent.WHEN_FOCUSED)
					.get(KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, InputEvent.CTRL_DOWN_MASK));
			Assert.assertEquals("cursorLeftBar", actionKey);
			Assert.assertNotNull(editor[0].getActionMap().get(actionKey));
			final StaffEditor staff = editor[0].getStaves().get(0);
			final double start = staff.getElement(0).getPosition();
			final double clef = staff.getElement(1).getPosition();
			final double noteA = staff.getElement(2).getPosition();
			final double firstBar = staff.getElement(3).getPosition();
			final double timeSignature = staff.getElement(4).getPosition();
			final double noteB = staff.getElement(5).getPosition();
			final double secondBar = staff.getElement(6).getPosition();
			final double noteC = staff.getElement(7).getPosition();
			final double noteD = staff.getElement(8).getPosition();
			final double closingBar = staff.getElement(9).getPosition();

			Assert.assertEquals(timeSignature, staff.getNextBarPosition(noteA), 0.001);
			Assert.assertEquals(noteC, staff.getPreviousBarPosition(noteD), 0.001);
			Assert.assertEquals(timeSignature, staff.getPreviousBarPosition(noteC), 0.001);
			Assert.assertEquals(timeSignature, staff.getPreviousBarPosition(secondBar), 0.001);
			Assert.assertEquals(timeSignature, staff.getPreviousBarPosition(noteB), 0.001);
			Assert.assertEquals(clef, staff.getPreviousBarPosition(timeSignature), 0.001);
			Assert.assertEquals(clef, staff.getPreviousBarPosition(firstBar), 0.001);
			Assert.assertEquals(clef, staff.getPreviousBarPosition(noteA), 0.001);
			Assert.assertEquals(start, staff.getPreviousBarPosition(clef), 0.001);
			Assert.assertEquals(start, staff.getPreviousBarPosition(start), 0.001);
			Assert.assertEquals(start, staff.getStartPosition(), 0.001);
			Assert.assertEquals(closingBar, staff.getEndPosition(), 0.001);
			Assert.assertEquals(closingBar, staff.getNextBarPosition(closingBar), 0.001);

			final Cursor cursor = new Cursor(context, editor[0]);
			cursor.setPosition(staff, noteD, editor[0].getZoom());
			cursor.leftBar(editor[0].getZoom());
			Assert.assertEquals(noteC, cursor.getPosition(), 0.001);
			assertCursorBesideBar(cursor, staff, 6, editor[0].getZoom());
			cursor.leftBar(editor[0].getZoom());
			Assert.assertEquals(timeSignature, cursor.getPosition(), 0.001);
			assertCursorBesideBar(cursor, staff, 3, editor[0].getZoom());
			cursor.leftBar(editor[0].getZoom());
			Assert.assertEquals(clef, cursor.getPosition(), 0.001);
			assertCursorBesideBar(cursor, staff, 0, editor[0].getZoom());
			cursor.setPosition(staff, noteC, editor[0].getZoom());
			assertCursorBesideBar(cursor, staff, 6, editor[0].getZoom());
			cursor.leftBar(editor[0].getZoom());
			Assert.assertEquals(timeSignature, cursor.getPosition(), 0.001);
			assertCursorBesideBar(cursor, staff, 3, editor[0].getZoom());
			cursor.right(editor[0].getZoom());
			Assert.assertEquals(noteB, cursor.getPosition(), 0.001);
			cursor.leftBar(editor[0].getZoom());
			Assert.assertEquals(timeSignature, cursor.getPosition(), 0.001);
			assertCursorBesideBar(cursor, staff, 3, editor[0].getZoom());
			cursor.left(editor[0].getZoom());
			Assert.assertEquals(firstBar, cursor.getPosition(), 0.001);
			cursor.leftBar(editor[0].getZoom());
			Assert.assertEquals(clef, cursor.getPosition(), 0.001);
			assertCursorBesideBar(cursor, staff, 0, editor[0].getZoom());
			cursor.leftBar(editor[0].getZoom());
			Assert.assertEquals(start, cursor.getPosition(), 0.001);
			cursor.leftBar(editor[0].getZoom());
			Assert.assertEquals(start, cursor.getPosition(), 0.001);

			cursor.setPosition(staff, firstBar, editor[0].getZoom());
			cursor.rightBar(editor[0].getZoom());
			Assert.assertEquals(timeSignature, cursor.getPosition(), 0.001);
			assertCursorBesideBar(cursor, staff, 3, editor[0].getZoom());
			cursor.setPosition(staff, noteA, editor[0].getZoom());
			cursor.rightBar(editor[0].getZoom());
			Assert.assertEquals(timeSignature, cursor.getPosition(), 0.001);
			assertCursorBesideBar(cursor, staff, 3, editor[0].getZoom());
			cursor.leftBar(editor[0].getZoom());
			Assert.assertEquals(clef, cursor.getPosition(), 0.001);
			assertCursorBesideBar(cursor, staff, 0, editor[0].getZoom());
			cursor.rightBar(editor[0].getZoom());
			Assert.assertEquals(timeSignature, cursor.getPosition(), 0.001);
			assertCursorBesideBar(cursor, staff, 3, editor[0].getZoom());
			cursor.rightBar(editor[0].getZoom());
			Assert.assertEquals(noteC, cursor.getPosition(), 0.001);
			assertCursorBesideBar(cursor, staff, 6, editor[0].getZoom());
			cursor.leftBar(editor[0].getZoom());
			Assert.assertEquals(timeSignature, cursor.getPosition(), 0.001);
			assertCursorBesideBar(cursor, staff, 3, editor[0].getZoom());
			cursor.setPosition(staff, noteD, editor[0].getZoom());
			cursor.rightBar(editor[0].getZoom());
			assertCursorBesideBar(cursor, staff, 9, editor[0].getZoom());
			cursor.leftBar(editor[0].getZoom());
			Assert.assertEquals(noteC, cursor.getPosition(), 0.001);
			assertCursorBesideBar(cursor, staff, 6, editor[0].getZoom());
		});
	}

	@Test
	public void consecutiveBarJumps() throws Exception {
		final Path file = Files.createTempFile("macchiato-consecutive-bars", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
					+ "|Note|Dur:4th|Pos:0\n|Bar|Style:Single\n|Bar|Style:Double\n"
					+ "|Note|Dur:4th|Pos:0\n!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ApplicationContext context = new ApplicationContext();
		final ScoreEditor[] editor = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(
				() -> editor[0] = new ScoreEditor("test", score, context, null, null, null));
		editor[0].awaitLayout();
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor[0].getStaves().get(0);
			final Cursor cursor = new Cursor(context, editor[0]);
			final double zoom = editor[0].getZoom();
			cursor.setPosition(staff, staff.getElement(2).getPosition(), zoom);
			cursor.rightBar(zoom);
			assertCursorBesideBar(cursor, staff, 3, zoom);
			cursor.rightBar(zoom);
			assertCursorBesideBar(cursor, staff, 4, zoom);
			cursor.leftBar(zoom);
			assertCursorBesideBar(cursor, staff, 3, zoom);
			cursor.setPosition(staff, staff.getElement(5).getPosition(), zoom);
			cursor.rightBar(zoom);
			assertCursorBesideBar(cursor, staff, 6, zoom);
			cursor.rightBar(zoom);
			assertCursorBesideBar(cursor, staff, 6, zoom);
		});
	}

	private static void assertCursorBesideBar(final Cursor cursor, final StaffEditor staff, final int barIndex,
			final double zoom) {
		final MusicalElement bar = staff.getElement(barIndex);
		final BufferedImage image = new BufferedImage(2000, 1000, BufferedImage.TYPE_INT_RGB);
		final Graphics2D graphics = image.createGraphics();
		graphics.setColor(Color.WHITE);
		graphics.fillRect(0, 0, image.getWidth(), image.getHeight());
		cursor.draw(graphics, zoom);
		graphics.dispose();
		int left = image.getWidth();
		int right = -1;
		for (int x = 0; x < image.getWidth(); x++) {
			for (int y = 0; y < image.getHeight(); y++) {
				if (image.getRGB(x, y) != Color.WHITE.getRGB()) {
					left = Math.min(left, x);
					right = Math.max(right, x);
				}
			}
		}
		final double barRight = staff.getX() + bar.getPosition() + bar.getPreferredWidth(false, zoom);
		Assert.assertTrue("cursor overlaps the bar", left >= Math.floor(barRight));
		Assert.assertTrue("cursor is not immediately after the bar", right <= Math.ceil(barRight) + 6);
	}

}
