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
import net.cadrian.macchiatogui.gui.editor.element.MarkerElement;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.nwc.model.Marker;
import net.cadrian.macchiatogui.nwc.model.MarkerTarget;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestMarkerElement {

	@Test
	public void markerElementIsBuiltAndPaintsOnlyInEditorMode() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Marker|Pos:4.5|Target:Articulation,Slur\n|Note|Dur:4th|Pos:0\n");
		editor.awaitLayout();
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			final MarkerElement marker = findMarker(staff);
			assertNotNull(marker);
			assertTrue(marker.getPreferredWidth(false, 4.0) > 0);
			assertEquals(0.0, marker.getPreferredWidth(true, 4.0), 0.0);
			assertTrue(paintInk(marker, false) > 0);
			assertEquals(0, paintInk(marker, true));
			final Marker model = marker.getModelElement();
			assertEquals(4.5f, model.getPosition(), 0.001f);
			assertTrue(model.isTarget(MarkerTarget.ARTICULATION));
			assertTrue(model.isTarget(MarkerTarget.SLUR));
			final int viewIndex = indexOf(staff, marker);
			staff.restoreSelection(viewIndex, viewIndex);
			assertNotNull(editor.moveSelectionUp());
			assertEquals(5.5f, model.getPosition(), 0.001f);
		});
	}

	private static int paintInk(final MarkerElement marker, final boolean viewerMode) {
		final BufferedImage image = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
		final Graphics2D g2 = image.createGraphics();
		try {
			g2.setColor(Color.WHITE);
			g2.fillRect(0, 0, 200, 200);
			marker.draw(g2, 50, 50, viewerMode, 4.0, new ScoreDrawContext());
		} finally {
			g2.dispose();
		}
		int ink = 0;
		for (int y = 0; y < 200; y++) {
			for (int x = 0; x < 200; x++) {
				if (image.getRGB(x, y) != Color.WHITE.getRGB()) {
					ink++;
				}
			}
		}
		return ink;
	}

	@Test
	public void markerBindsToFollowingNote() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Marker|Pos:4.5|Target:Articulation,Slur,Triplet\n|Note|Dur:4th|Pos:0\n");
		editor.awaitLayout();
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staff = editor.getStaves().get(0);
			PositionedMusicalElement note = null;
			for (int i = 0; i < staff.getElementsCount(); i++) {
				if (staff.getElement(i) instanceof final PositionedMusicalElement positioned) {
					note = positioned;
				}
			}
			assertNotNull(note);
			assertEquals(MarkerTarget.ARTICULATION, note.getArticulationMarker().getTargets().iterator().next());
			assertTrue(note.getSlurMarker() != null);
			assertTrue(note.getTripletMarker() != null);
		});
	}

	private static int indexOf(final StaffEditor staff, final MarkerElement marker) {
		for (int i = 0; i < staff.getElementsCount(); i++) {
			if (staff.getElement(i) == marker) {
				return i;
			}
		}
		return -1;
	}

	private static MarkerElement findMarker(final StaffEditor staff) {
		for (int i = 0; i < staff.getElementsCount(); i++) {
			if (staff.getElement(i) instanceof final MarkerElement marker) {
				return marker;
			}
		}
		return null;
	}

	private static ScoreEditor build(final String body) throws Exception {
		final Path file = Files.createTempFile("macchiato-marker-element", ".nwctxt");
		final Score score;
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n" + body + "!NoteWorthyComposer-End\n",
					StandardCharsets.UTF_8);
			score = new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(
				() -> holder[0] = new ScoreEditor("test", score, new ApplicationContext(), null, null, null));
		return holder[0];
	}

}
