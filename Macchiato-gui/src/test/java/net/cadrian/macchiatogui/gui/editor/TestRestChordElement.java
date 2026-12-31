/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.gui.editor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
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
import net.cadrian.macchiatogui.gui.editor.element.RestChordElement;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.StemDirection;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestRestChordElement {

	@Test
	public void restChordUsesMinimumVoiceDurationAndPaints() throws Exception {
		final Path file = Files.createTempFile("macchiato-restchord-element", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n|AddStaff|Name:\"S\"\n"
					+ "|Clef|Type:Treble\n"
					+ "|RestChord|Dur:4th,Dotted|Opts:Stem=Up|Dur2:Half,Dotted|Pos2:#2\n"
					+ "|Note|Dur:4th|Pos:0\n!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(
				() -> holder[0] = new ScoreEditor("test", score, new ApplicationContext(), null, null, null));
		holder[0].awaitLayout();
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = holder[0].getStaves().get(0);
			RestChordElement restChord = null;
			for (int i = 0; i < staff.getElementsCount(); i++) {
				if (staff.getElement(i) instanceof final RestChordElement element) {
					restChord = element;
				}
			}
			assertNotNull(restChord);
			assertEquals(3 * NoteDuration.Tick.EIGHTH, restChord.getDuration());
			final int viewIndex = indexOf(staff, restChord);
			staff.restoreSelection(viewIndex, viewIndex);
			assertNotNull(holder[0].toggleStemDirectionOnSelection(StemDirection.DOWN));
			final BufferedImage image = new BufferedImage(300, 200, BufferedImage.TYPE_INT_RGB);
			final Graphics2D g2 = image.createGraphics();
			g2.setColor(Color.WHITE);
			g2.fillRect(0, 0, 300, 200);
			restChord.draw(g2, 50, 50, false, 4.0, new ScoreDrawContext());
			g2.dispose();
			int ink = 0;
			for (int y = 0; y < 200; y++) {
				for (int x = 0; x < 300; x++) {
					if (image.getRGB(x, y) != Color.WHITE.getRGB()) {
						ink++;
					}
				}
			}
			assertTrue(ink > 0);
		});
	}

	private static int indexOf(final StaffEditor staff, final RestChordElement element) {
		for (int i = 0; i < staff.getElementsCount(); i++) {
			if (staff.getElement(i) == element) {
				return i;
			}
		}
		return -1;
	}

}
