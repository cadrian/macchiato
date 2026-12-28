/*
 * This file is part of Macchiato.
 *
 * Macchiato is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3 of the License.
 *
 * Macchiato is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with Macchiato.  If not, see <http://www.gnu.org/licenses/>.
 */
package net.cadrian.macchiatogui.gui.editor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

import org.junit.Assert;
import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestZoomLevels {

	@Test
	public void matchesNwcZoomLevelScale() {
		assertEquals(33, ZoomLevels.percent(1));
		assertEquals(67, ZoomLevels.percent(2));
		assertEquals(100, ZoomLevels.percent(3));
		assertEquals(133, ZoomLevels.percent(4));
		assertEquals(200, ZoomLevels.percent(6));
		assertEquals(833, ZoomLevels.percent(25));
		assertEquals("4 (133%)", ZoomLevels.label(4));
		assertEquals(1, ZoomLevels.clamp(0));
		assertEquals(25, ZoomLevels.clamp(100));
		assertEquals(4, ZoomLevels.nearest(4.0 / 3.0));
	}

	@Test
	public void zoomStepsAndResetUseDiscreteLevels() throws Exception {
		final ScoreEditor editor = build();
		SwingUtilities.invokeAndWait(() -> {
			final double base = editor.getBaseZoom();
			assertEquals(3, editor.getZoomLevel());
			assertEquals(100, editor.getZoomPercent());
			assertEquals(base, editor.getZoom(), 0.001);

			editor.zoomIn();
			assertEquals(4, editor.getZoomLevel());
			assertEquals(base * 4 / 3, editor.getZoom(), 0.001);
			editor.zoomOut();
			assertEquals(3, editor.getZoomLevel());
			editor.zoomOut();
			assertEquals(2, editor.getZoomLevel());
			assertEquals(base * 2 / 3, editor.getZoom(), 0.001);

			editor.setZoomLevel(25);
			editor.zoomIn();
			assertEquals(25, editor.getZoomLevel());
			editor.resetZoom();
			assertEquals(3, editor.getZoomLevel());
			assertEquals(base, editor.getZoom(), 0.001);
		});
	}

	@Test
	public void mouseWheelWithCtrlZoomsInAndOut() throws Exception {
		final ScoreEditor editor = build();
		SwingUtilities.invokeAndWait(() -> {
			final java.awt.event.MouseWheelEvent in = new java.awt.event.MouseWheelEvent(editor,
					java.awt.event.MouseEvent.MOUSE_WHEEL, System.currentTimeMillis(),
					java.awt.event.InputEvent.CTRL_DOWN_MASK, 10, 10, 0, false,
					java.awt.event.MouseWheelEvent.WHEEL_UNIT_SCROLL, 1, -1);
			editor.getMouseWheelListeners()[0].mouseWheelMoved(in);
			assertTrue(in.isConsumed());
			assertEquals(4, editor.getZoomLevel());
			final java.awt.event.MouseWheelEvent out = new java.awt.event.MouseWheelEvent(editor,
					java.awt.event.MouseEvent.MOUSE_WHEEL, System.currentTimeMillis(),
					java.awt.event.InputEvent.CTRL_DOWN_MASK, 10, 10, 0, false,
					java.awt.event.MouseWheelEvent.WHEEL_UNIT_SCROLL, 1, 1);
			editor.getMouseWheelListeners()[0].mouseWheelMoved(out);
			assertEquals(3, editor.getZoomLevel());
			final java.awt.event.MouseWheelEvent plain = new java.awt.event.MouseWheelEvent(editor,
					java.awt.event.MouseEvent.MOUSE_WHEEL, System.currentTimeMillis(), 0, 10, 10, 0, false,
					java.awt.event.MouseWheelEvent.WHEEL_UNIT_SCROLL, 1, -1);
			editor.getMouseWheelListeners()[0].mouseWheelMoved(plain);
			assertEquals(3, editor.getZoomLevel());
			assertTrue(!plain.isConsumed());
		});
	}

	@Test
	public void cursorStaysOnSameElementAfterZoomChange() throws Exception {
		final StringBuilder body = new StringBuilder("!NoteWorthyComposer(2.751)\n|AddStaff|Name:\"S\"\n"
				+ "|Clef|Type:Treble\n");
		for (int i = 0; i < 30; i++) {
			body.append("|Note|Dur:4th|Pos:0\n");
		}
		body.append("!NoteWorthyComposer-End\n");
		final Path file = Files.createTempFile("macchiato-zoom-cursor", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, body.toString(), StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ScoreEditor[] editor = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> editor[0] = new ScoreEditor("test", score, new ApplicationContext(), null,
				null, null));
		editor[0].awaitLayout();
		final double[] oldPosition = new double[1];
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor ed = editor[0];
			final StaffEditor staff = ed.getStaves().get(0);
			final double target = staff.getElement(20).getPosition();
			ed.getScoreCursor().setPosition(staff, target, ed.getZoom());
			oldPosition[0] = ed.getScoreCursor().getPosition();
			ed.setZoomLevel(6);
		});
		editor[0].awaitLayout();
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor ed = editor[0];
			final StaffEditor staff = ed.getStaves().get(0);
			assertTrue(ed.getScoreCursor().getPosition() > oldPosition[0] * 1.5);
			Assert.assertEquals(staff.getElement(20).getPosition(), ed.getScoreCursor().getPosition(), 0.01);
		});
	}

	@Test
	public void noteLayoutIsRecomputedAfterZoomChange() throws Exception {
		final Path file = Files.createTempFile("macchiato-zoom-chord", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
					+ "|Chord|Dur:4th|Pos:0,1\n!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ScoreEditor[] editor = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> editor[0] = new ScoreEditor("test", score, new ApplicationContext(), null,
				null, null));
		editor[0].awaitLayout();
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor ed = editor[0];
			final StaffEditor staff = ed.getStaves().get(0);
			PositionedMusicalElement chord = null;
			for (int i = 0; i < staff.getElementsCount(); i++) {
				if (staff.getElement(i) instanceof final PositionedMusicalElement p
						&& p.getModelElement() instanceof net.cadrian.macchiatogui.nwc.model.Chord) {
					chord = p;
				}
			}
			if (chord == null) {
				throw new AssertionError("chord not found");
			}
			ed.setZoomLevel(3);
			chord.getNotationWidth(false, ed.getZoom());
			final double x100 = Math.abs(chord.getNoteHeadAt(0f).getPositionX());
			ed.setZoomLevel(6);
			chord.getNotationWidth(false, ed.getZoom());
			final double x200 = Math.abs(chord.getNoteHeadAt(0f).getPositionX());
			assertTrue("x100=" + x100 + " x200=" + x200, x200 > x100 * 1.5);
		});
	}

	@Test
	public void zoomLevelIsScorePropertyDirtyAndUndoable() throws Exception {
		final ScoreEditor editor = build();
		SwingUtilities.invokeAndWait(() -> {
			Assert.assertEquals(3, editor.getScore().getProperties().getPageSetup().getZoom());
			Assert.assertFalse(editor.isDirty());
			editor.setZoomLevel(4);
			Assert.assertEquals(4, editor.getScore().getProperties().getPageSetup().getZoom());
			Assert.assertTrue(editor.isDirty());
			editor.undo();
			Assert.assertEquals(3, editor.getZoomLevel());
			Assert.assertEquals(3, editor.getScore().getProperties().getPageSetup().getZoom());
			Assert.assertFalse(editor.isDirty());
			editor.redo();
			Assert.assertEquals(4, editor.getZoomLevel());
			Assert.assertEquals(4, editor.getScore().getProperties().getPageSetup().getZoom());
			Assert.assertTrue(editor.isDirty());
		});
	}

	@Test
	public void scoreZoomIsLoadedFromScoreProperties() throws Exception {
		final Path file = Files.createTempFile("macchiato-zoom-score", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n"
					+ "|PgSetup|StaffSize:26|Zoom:6\n|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
					+ "|Note|Dur:4th|Pos:0\n!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ScoreEditor[] editor = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> editor[0] = new ScoreEditor("test", score, new ApplicationContext(), null,
				null, null));
		editor[0].awaitLayout();
		SwingUtilities.invokeAndWait(() -> {
			Assert.assertEquals(6, editor[0].getZoomLevel());
			Assert.assertEquals(6, editor[0].getScore().getProperties().getPageSetup().getZoom());
			Assert.assertFalse(editor[0].isDirty());
		});
	}

	@Test
	public void zoomKeepsCursorAndFocusedStaffVisible() throws Exception {
		final Path file = Files.createTempFile("macchiato-zoom-visible", ".nwctxt");
		final Score score;
		try {
			final StringBuilder body = new StringBuilder("!NoteWorthyComposer(2.751)\n");
			for (int s = 0; s < 4; s++) {
				body.append("|AddStaff|Name:\"S").append(s).append("\"\n|Clef|Type:Treble\n");
				for (int i = 0; i < 30; i++) {
					body.append("|Note|Dur:4th|Pos:0\n");
				}
			}
			body.append("!NoteWorthyComposer-End\n");
			Files.writeString(file, body.toString(), StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ScoreEditor[] editor = new ScoreEditor[1];
		final JScrollPane[] scroll = new JScrollPane[1];
		SwingUtilities.invokeAndWait(() -> editor[0] = new ScoreEditor("test", score, new ApplicationContext(), null,
				null, null));
		editor[0].awaitLayout();
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor ed = editor[0];
			scroll[0] = new JScrollPane(ed);
			scroll[0].setSize(240, 140);
			scroll[0].getViewport().setExtentSize(new java.awt.Dimension(222, 122));
			scroll[0].getViewport().setViewSize(ed.getPreferredSize());
			ed.setSize(ed.getPreferredSize());
			scroll[0].validate();
			ed.setFocusedStaff(ed.getStaves().get(2));
			final StaffEditor staff = ed.getStaves().get(2);
			ed.getScoreCursor().setPosition(staff, staff.getElement(25).getPosition(), ed.getZoom());
			scroll[0].getViewport().setViewPosition(new java.awt.Point(0, 0));
			scroll[0].validate();
			ed.setZoomLevel(6);
		});
		editor[0].awaitLayout();
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor ed = editor[0];
			scroll[0].getViewport().setViewSize(ed.getPreferredSize());
			ed.setSize(ed.getPreferredSize());
			final java.awt.Rectangle view = scroll[0].getViewport().getViewRect();
			final StaffEditor focused = ed.getStaves().get(2);
			final java.awt.Rectangle cursorBounds = ed.getScoreCursor().getBoundsForZoom(ed.getZoom());
			assertTrue("cursor must remain visible: " + cursorBounds + " in " + view,
					view.intersects(cursorBounds));
			assertTrue("focused staff must remain visible",
					view.y + view.height >= focused.getY()
							&& view.y <= focused.getY() + focused.getHeight());
			assertTrue("zoom scroll must highlight the cursor", ed.getScoreCursor().isHighlighted());
		});
	}

	private static ScoreEditor build() throws Exception {
		final Path file = Files.createTempFile("macchiato-zoom", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
					+ "|Note|Dur:4th|Pos:0\n!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ScoreEditor[] editor = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> editor[0] = new ScoreEditor("test", score, new ApplicationContext(), null,
				null, null));
		editor[0].awaitLayout();
		return editor[0];
	}

}
