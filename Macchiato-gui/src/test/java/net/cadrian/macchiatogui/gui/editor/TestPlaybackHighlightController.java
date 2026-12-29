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

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.SwingUtilities;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestPlaybackHighlightController {

	@Test
	public void playingAtFlushesHighlightsAndStopClearsThem() throws Exception {
		final ScoreEditor editor = build();
		final StaffEditor staff = editor.getStaves().get(0);
		final long[] playTime = new long[1];
		SwingUtilities.invokeAndWait(() -> {
			for (int i = 0; i < staff.getElementsCount(); i++) {
				final MusicalElement element = staff.getElement(i);
				if (!element.isTimeless() && element.getDuration() > 0) {
					playTime[0] = element.getStartTime() + Math.max(1, element.getDuration() / 2);
					break;
				}
			}
		});
		editor.awaitLayout();

		SwingUtilities.invokeAndWait(() -> {
			editor.playingAt(playTime[0]);
			editor.playingAt(playTime[0]);
		});
		SwingUtilities.invokeAndWait(() -> {
		});
		SwingUtilities.invokeAndWait(() -> assertNotNull("queued timestamps must mark playing elements", staff.stopPlaying()));

		SwingUtilities.invokeAndWait(() -> editor.playingAt(playTime[0]));
		SwingUtilities.invokeAndWait(() -> {
		});
		final Thread stopThread = new Thread(editor::stopPlaying, "test-stop-playing");
		stopThread.start();
		stopThread.join(5_000);
		SwingUtilities.invokeAndWait(() -> assertNull("stopPlaying must clear all highlights", staff.stopPlaying()));
	}

	private static ScoreEditor build() throws Exception {
		final String body = "!NoteWorthyComposer(2.751)\n|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n|Note|Dur:4th|Pos:0\n"
				+ "!NoteWorthyComposer-End\n";
		final Path file = Files.createTempFile("macchiato-playback-highlight", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, body, StandardCharsets.UTF_8);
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
