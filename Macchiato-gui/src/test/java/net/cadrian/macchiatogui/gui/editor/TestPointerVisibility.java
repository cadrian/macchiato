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

import java.awt.Dimension;
import java.awt.Rectangle;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzUiState;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;
import net.cadrian.macchiatogui.nwc.model.Score;

public class TestPointerVisibility {

	@Test
	public void loadedScoreRestoresAndRevealsPointerBeforeLayout() throws Exception {
		final Score score = buildScore();
		final ScoreEditor[] first = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(
				() -> first[0] = new ScoreEditor("first", score, new ApplicationContext(), null, null, null));
		first[0].awaitLayout();
		final MgzUiState[] state = new MgzUiState[1];
		final double[] savedPosition = new double[1];
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = first[0];
			final StaffEditor staff = editor.getStaves().get(1);
			editor.setFocusedStaff(staff);
			final double position = staff.getElement(60).getPosition();
			editor.getScoreCursor().setPosition(staff, position, editor.getZoom());
			editor.getScoreCursor().setPos(3, editor.getZoom());
			savedPosition[0] = editor.getScoreCursor().getPosition();
			state[0] = editor.snapshotUiState();
		});

		final ScoreEditor[] second = new ScoreEditor[1];
		final JScrollPane[] scroll = new JScrollPane[1];
		SwingUtilities.invokeAndWait(() -> {
			second[0] = new ScoreEditor("second", score, new ApplicationContext(), null, null, null);
			scroll[0] = new JScrollPane(second[0]);
			scroll[0].setSize(300, 200);
			scroll[0].getViewport().setExtentSize(new Dimension(282, 182));
			second[0].restoreUiState(state[0]);
		});
		second[0].awaitLayout();
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor editor = second[0];
			assertEquals(1, editor.getFocusedStaffIndex());
			assertEquals("saved=" + savedPosition[0] + " actual=" + editor.getScoreCursor().getPosition(), savedPosition[0],
					editor.getScoreCursor().getPosition(), 0.001);
			final Rectangle view = scroll[0].getViewport().getViewRect();
			final Rectangle cursor = editor.getScoreCursor().getBoundsForZoom(editor.getZoom());
			assertTrue("pointer must be visible: " + cursor + " in " + view, view.intersects(cursor));
			assertTrue("pointer must flash-highlight on load", editor.getScoreCursor().isHighlighted());
		});
	}

	@Test
	public void nwcEditorMetadataRestoresCaretAndKeepsBarsHeader() throws Exception {
		final StringBuilder body = new StringBuilder("!NoteWorthyComposer(2.751)\n")
				.append("|Editor|ActiveStaff:2|CaretIndex:10|CaretPos:-4\n");
		for (int s = 0; s < 2; s++) {
			body.append("|AddStaff|Name:\"S").append(s).append("\"\n|Clef|Type:Treble\n");
			for (int i = 0; i < 40; i++) {
				body.append("|Note|Dur:4th|Pos:0\n");
			}
		}
		body.append("!NoteWorthyComposer-End\n");
		final Path file = Files.createTempFile("macchiato-pointer-editor", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, body.toString(), StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ScoreEditor[] editor = new ScoreEditor[1];
		final JScrollPane[] scroll = new JScrollPane[1];
		SwingUtilities.invokeAndWait(() -> {
			editor[0] = new ScoreEditor("test", score, new ApplicationContext(), null, null, null);
			scroll[0] = new JScrollPane(editor[0]);
			scroll[0].setSize(300, 200);
			scroll[0].getViewport().setExtentSize(new Dimension(282, 182));
		});
		editor[0].awaitLayout();
		SwingUtilities.invokeAndWait(() -> {
			final ScoreEditor ed = editor[0];
			final StaffEditor staff = ed.getStaves().get(1);
			assertTrue("bars header must be populated", ed.getBarsHeaderComponent().getBarCount() > 0);
			assertEquals(1, ed.getFocusedStaffIndex());
			assertEquals(staff.getElement(10).getPosition(), ed.getScoreCursor().getPosition(), 0.001);
			final Rectangle view = scroll[0].getViewport().getViewRect();
			final Rectangle cursor = ed.getScoreCursor().getBoundsForZoom(ed.getZoom());
			assertTrue("pointer must be visible: " + cursor + " in " + view, view.intersects(cursor));
			assertTrue("pointer must flash-highlight on load", ed.getScoreCursor().isHighlighted());
		});
	}

	private static Score buildScore() throws Exception {
		final StringBuilder body = new StringBuilder("!NoteWorthyComposer(2.751)\n");
		for (int s = 0; s < 3; s++) {
			body.append("|AddStaff|Name:\"S").append(s).append("\"\n|Clef|Type:Treble\n");
			for (int i = 0; i < 80; i++) {
				body.append("|Note|Dur:4th|Pos:0\n");
			}
		}
		body.append("!NoteWorthyComposer-End\n");
		final Path file = Files.createTempFile("macchiato-pointer", ".nwctxt");
		try {
			Files.writeString(file, body.toString(), StandardCharsets.UTF_8);
			return new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
	}

}
