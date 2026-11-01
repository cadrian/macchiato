package net.cadrian.macchiatogui.gui.editor;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.JViewport;
import javax.swing.SwingUtilities;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestCursorMouse {

	@Test
	public void clickSelectsStaffAndNearestPosition() throws Exception {
		final ScoreEditor editor = build();
		final Cursor cursor = cursor(editor);
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor first = editor.getStaves().get(0);
			final StaffEditor second = editor.getStaves().get(1);
			second.setX(40);
			final int clickX = (int) Math.round(second.getX() + second.getElement(3).getPosition() - 2);
			final int clickY = (int) Math.round(second.getStaffBottomY()
					- EditorUtils.getPosition(7, second.getMusicFont(), editor.getZoom()));
			click(editor, clickX, clickY, MouseEvent.BUTTON1, 0);
			Assert.assertTrue(second.isFocused());
			Assert.assertFalse(first.isFocused());
			Assert.assertEquals(second.getClosestPosition(clickX - second.getX()), cursor.getPosition(), 0.001);
			Assert.assertEquals(3, cursor.getPos());

			final int firstX = (int) Math.round(first.getElement(2).getPosition());
			final int firstY = (int) Math.round(first.getStaffBottomY()
					- EditorUtils.getPosition(2, first.getMusicFont(), editor.getZoom()));
			click(editor, firstX, firstY, MouseEvent.BUTTON1, 0);
			Assert.assertTrue(first.isFocused());
			Assert.assertFalse(second.isFocused());
			Assert.assertEquals(first.getClosestPosition(firstX - first.getX()), cursor.getPosition(), 0.001);
			Assert.assertEquals(-2, cursor.getPos());

			click(editor, clickX, clickY, MouseEvent.BUTTON3, 0);
			Assert.assertTrue(first.isFocused());
			click(editor, clickX, clickY, MouseEvent.BUTTON1, InputEvent.SHIFT_DOWN_MASK);
			Assert.assertTrue(first.isFocused());
			click(editor, firstX, (int) (second.getY() + second.getHeight() + 20), MouseEvent.BUTTON1, 0);
			Assert.assertTrue(first.isFocused());
		});
	}

	@Test
	public void clickDoesNotJumpViewportAndClearsBarAnchor() throws Exception {
		final ScoreEditor editor = build();
		final Cursor cursor = cursor(editor);
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			final double zoom = editor.getZoom();
			cursor.setPosition(staff, staff.getElement(2).getPosition(), zoom);
			cursor.rightBar(zoom);
			final int x = (int) Math.round(staff.getElement(4).getPosition());
			final int y = (int) Math.round(staff.getStaffBottomY());
			final JViewport viewport = new JViewport();
			viewport.setView(editor);
			viewport.setSize(60, 100);
			viewport.setViewSize(new Dimension(500, 200));
			viewport.setViewPosition(new Point(Math.max(0, x - 50), 0));
			final Point before = viewport.getViewPosition();
			click(editor, x, y, MouseEvent.BUTTON1, 0);
			Assert.assertEquals(before, viewport.getViewPosition());
			Assert.assertEquals(staff.getClosestPosition(x), cursor.getPosition(), 0.001);
			cursor.leftBar(zoom);
			Assert.assertEquals(staff.getElement(4).getPosition(), cursor.getPosition(), 0.001);
		});
	}

	@Test
	public void clickPositionIsUsedForDrawingAndInsertion() throws Exception {
		final ScoreEditor editor = build();
		final Cursor cursor = cursor(editor);
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(1);
			staff.setX(40);
			final MusicalElement successor = staff.getElement(3);
			final int x = (int) Math.round(staff.getX() + successor.getPosition());
			final int y = (int) Math.round(staff.getStaffBottomY()
					- EditorUtils.getPosition(9, staff.getMusicFont(), editor.getZoom()));
			click(editor, x, y, MouseEvent.BUTTON1, 0);
			Assert.assertEquals(5, cursor.getPos());
			final BufferedImage image = new BufferedImage(600, 300, BufferedImage.TYPE_INT_RGB);
			final Graphics2D graphics = image.createGraphics();
			graphics.setColor(Color.WHITE);
			graphics.fillRect(0, 0, image.getWidth(), image.getHeight());
			cursor.draw(graphics, editor.getZoom());
			graphics.dispose();
			Assert.assertNotEquals(Color.WHITE.getRGB(), image.getRGB(x, y));
			staff.enterNote(cursor, NoteDuration.QUARTER, null, editor.getZoom());
			Assert.assertSame(successor, staff.getElement(4));
			final PositionedMusicalElement inserted = (PositionedMusicalElement) staff.getElement(3);
			Assert.assertTrue(inserted.hasNoteHeadAt(5));
		});
	}

	@Test
	public void overlappingStavesKeepTheCurrentSelection() throws Exception {
		final ScoreEditor editor = build();
		final Cursor cursor = cursor(editor);
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor first = editor.getStaves().get(0);
			final StaffEditor second = editor.getStaves().get(1);
			final int secondY = (int) Math.round(second.getStaffBottomY());
			click(editor, 0, secondY, MouseEvent.BUTTON1, 0);
			Assert.assertTrue(second.isFocused());
			first.setY(second.getY());
			click(editor, 0, secondY, MouseEvent.BUTTON1, 0);
			Assert.assertTrue(second.isFocused());
			Assert.assertEquals(second.getStartPosition(), cursor.getPosition(), 0.001);
		});
	}

	private static void click(final ScoreEditor editor, final int x, final int y, final int button,
			final int modifiers) {
		editor.dispatchEvent(new MouseEvent(editor, MouseEvent.MOUSE_PRESSED, System.currentTimeMillis(), modifiers,
				x, y, 1, false, button));
	}

	private static Cursor cursor(final ScoreEditor editor) throws Exception {
		final Field field = ScoreEditor.class.getDeclaredField("cursor");
		field.setAccessible(true);
		return (Cursor) field.get(editor);
	}

	private static ScoreEditor build() throws Exception {
		final Path file = Files.createTempFile("macchiato-cursor-mouse", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n|AddStaff|Name:\"S1\"\n|Clef|Type:Treble\n"
					+ "|Note|Dur:4th|Pos:0\n|Bar|Style:Single\n|Note|Dur:4th|Pos:2\n"
					+ "|AddStaff|Name:\"S2\"\n|Clef|Type:Bass\n|Note|Dur:4th|Pos:0\n"
					+ "|Note|Dur:4th|Pos:2\n!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ScoreEditor[] editor = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> editor[0] = new ScoreEditor("test", score, new ApplicationContext(),
				null, null, null));
		editor[0].awaitLayout();
		return editor[0];
	}
}
