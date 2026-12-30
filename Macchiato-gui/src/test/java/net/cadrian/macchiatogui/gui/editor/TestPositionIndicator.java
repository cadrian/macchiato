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

import static org.junit.Assert.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.SwingUtilities;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.main.ThemeColor;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestPositionIndicator {

	@Test
	public void indicatorBoundsStayInActiveStaffMarginAndTrackPitch() throws Exception {
		final Path file = Files.createTempFile("macchiato-indicator", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n"
					+ "|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n|Note|Dur:4th|Pos:0\n"
					+ "!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ApplicationContext context = new ApplicationContext();
		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(() -> holder[0] = new ScoreEditor("test", score, context, null, null, null));
		final ScoreEditor editor = holder[0];
		editor.awaitLayout();
		final StaffEditor staff = editor.getStaves().get(0);
		final var low = editor.positionIndicatorBounds(staff, -8, editor.getZoom());
		final var inside = editor.positionIndicatorBounds(staff, 0, editor.getZoom());
		final var high = editor.positionIndicatorBounds(staff, 8, editor.getZoom());
		assertTrue(low.y > inside.y && inside.y > high.y);
		assertTrue(inside.x >= 0 && inside.x < staff.getX() + staff.getLeftMarginStart(editor.getZoom()) + 20);
		SwingUtilities.invokeAndWait(() -> {
			editor.setSize(editor.getPreferredSize());
			editor.doLayout();
			final BufferedImage image = new BufferedImage(Math.max(1, editor.getWidth()),
					Math.max(1, editor.getHeight()), BufferedImage.TYPE_INT_ARGB);
			final Graphics2D g2 = image.createGraphics();
			editor.paint(g2);
			g2.dispose();
			int matched = 0;
			final Color expected = ThemeColor.EDITOR_ACTIVE_BACKGROUND.getColor();
			for (int x = inside.x; x < inside.x + inside.width; x++) {
				for (int y = inside.y; y < inside.y + inside.height; y++) {
					if (x >= 0 && y >= 0 && x < image.getWidth() && y < image.getHeight()) {
						final Color color = new Color(image.getRGB(x, y), true);
						if (color.getRGB() != expected.getRGB()) {
							matched++;
						}
					}
				}
			}
			assertTrue("indicator should paint in margin, pixels=" + matched, matched > 20);
		});
	}

}
