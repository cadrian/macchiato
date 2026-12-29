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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.awt.Dimension;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.SwingUtilities;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestLayoutScheduler {

	@Test
	public void lockDefersRelayoutUntilUnlock() throws Exception {
		final ScoreEditor editor = build();
		final AtomicReference<Dimension> before = new AtomicReference<>();
		SwingUtilities.invokeAndWait(() -> {
			before.set(new Dimension(editor.getPreferredSize()));
			editor.lockCompute();
			editor.zoomIn();
			assertEquals("locked relayout must not apply", before.get(), editor.getPreferredSize());
			editor.unlockCompute();
		});
		editor.awaitLayout();
		SwingUtilities.invokeAndWait(() -> assertNotEquals(before.get(), editor.getPreferredSize()));
	}

	@Test
	public void warmUpLayoutFromWorkerSettles() throws Exception {
		final ScoreEditor editor = build();
		SwingUtilities.invokeAndWait(editor::zoomIn);
		final Thread warmUp = new Thread(editor::warmUpLayout, "test-layout-warmup");
		warmUp.start();
		warmUp.join(10_000);
		assertFalse("warm-up must settle", warmUp.isAlive());
		SwingUtilities.invokeAndWait(() -> assertTrue(editor.getPreferredSize().width > 0));
	}

	private static ScoreEditor build() throws Exception {
		final StringBuilder body = new StringBuilder("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n");
		for (int i = 0; i < 20; i++) {
			body.append("|Note|Dur:4th|Pos:0\n");
		}
		final Path file = Files.createTempFile("macchiato-layout", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n" + body + "!NoteWorthyComposer-End\n",
					StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ApplicationContext context = new ApplicationContext();
		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> holder[0] = new ScoreEditor("test", score, context, null, null, null));
		holder[0].awaitLayout();
		return holder[0];
	}

}
