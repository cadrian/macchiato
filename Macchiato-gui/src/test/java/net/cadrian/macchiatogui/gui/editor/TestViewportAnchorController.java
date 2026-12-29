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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestViewportAnchorController {

	@Test
	public void snapshotAndRestoreKeepViewportAndCursorVisible() throws Exception {
		final ScoreEditor editor = build();
		final JScrollPane[] scroll = new JScrollPane[1];
		final Point[] before = new Point[1];
		SwingUtilities.invokeAndWait(() -> {
			scroll[0] = new JScrollPane(editor);
			scroll[0].setSize(300, 200);
			scroll[0].getViewport().setExtentSize(new Dimension(282, 182));
			scroll[0].getViewport().setViewSize(editor.getPreferredSize());
			editor.setSize(editor.getPreferredSize());
			scroll[0].validate();

			final StaffEditor staff = editor.getStaves().get(0);
			final double zoom = editor.getZoom();
			editor.getScoreCursor().setPosition(staff, staff.getElement(40).getPosition(), zoom);
			final Rectangle cursorBounds = editor.getScoreCursor().getBoundsForZoom(zoom);
			final int viewX = Math.max(0, Math.min(cursorBounds.x - 100,
					editor.getPreferredSize().width - scroll[0].getViewport().getExtentSize().width));
			assertTrue("test score must be horizontally scrollable", viewX > 0);
			scroll[0].getViewport().setViewPosition(new Point(viewX, 0));
			scroll[0].validate();

			final ViewportAnchorController controller = new ViewportAnchorController(editor);
			final ViewportAnchorController.ViewportAnchor anchor = controller.snapshot();
			assertNotNull(anchor);
			before[0] = scroll[0].getViewport().getViewPosition();

			controller.prepareZoom(1.0, 1.0, 0, 0);
			scroll[0].getViewport().setViewPosition(new Point(0, 0));
			scroll[0].validate();
			controller.restore(anchor, editor.getPreferredSize().width, editor.getPreferredSize().height);
			scroll[0].validate();

			assertEquals(before[0], scroll[0].getViewport().getViewPosition());
			final Rectangle view = scroll[0].getViewport().getViewRect();
			assertTrue("cursor must remain visible", view.intersects(editor.getScoreCursor().getBoundsForZoom(zoom)));
		});
	}

	private static ScoreEditor build() throws Exception {
		final StringBuilder body = new StringBuilder("!NoteWorthyComposer(2.751)\n|AddStaff|Name:\"S\"\n"
				+ "|Clef|Type:Treble\n");
		for (int i = 0; i < 80; i++) {
			body.append("|Note|Dur:4th|Pos:0\n");
		}
		body.append("!NoteWorthyComposer-End\n");
		final Path file = Files.createTempFile("macchiato-viewport", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, body.toString(), StandardCharsets.UTF_8);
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
