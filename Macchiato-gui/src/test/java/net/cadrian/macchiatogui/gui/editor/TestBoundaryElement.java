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

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.SwingUtilities;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.BoundaryElement;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.nwc.model.Boundary;
import net.cadrian.macchiatogui.nwc.model.BoundaryStyle;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestBoundaryElement {

	@Test
	public void boundaryMarkerIsBuiltWithoutLayoutShift() throws Exception {
		final ScoreEditor withBoundary = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Boundary|Style:Collapse\n|Note|Dur:4th|Pos:0\n");
		final ScoreEditor withoutBoundary = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n");
		withBoundary.awaitLayout();
		withoutBoundary.awaitLayout();
		SwingUtilities.invokeAndWait(() -> {
			final StaffEditor staffWith = withBoundary.getStaves().get(0);
			final StaffEditor staffWithout = withoutBoundary.getStaves().get(0);
			final BoundaryElement boundary = findBoundary(staffWith);
			assertNotNull(boundary);
			assertEquals(0.0, boundary.getPreferredWidth(false, 1.0), 0.0);
			final PositionedMusicalElement noteWith = findNote(staffWith);
			final PositionedMusicalElement noteWithout = findNote(staffWithout);
			assertNotNull(noteWith);
			assertNotNull(noteWithout);
			assertEquals(noteWithout.getPosition(), noteWith.getPosition(), 0.001);
		});
	}

	@Test
	public void boundaryMarkersPaintOnlyInEditorMode() throws Exception {
		for (final BoundaryStyle style : BoundaryStyle.values()) {
			final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
					+ "|Boundary|Style:" + token(style) + "|Upper:22|Lower:20|Width:200\n"
					+ "|Note|Dur:4th|Pos:0\n");
			editor.awaitLayout();
			SwingUtilities.invokeAndWait(() -> {
				final StaffEditor staff = editor.getStaves().get(0);
				final BoundaryElement boundary = findBoundary(staff);
				assertNotNull(boundary);
				final int inkEditor = paintInk(boundary, false);
				final int inkViewer = paintInk(boundary, true);
				assertTrue(style + " should paint an editor marker", inkEditor > 0);
				assertEquals(style + " should be hidden in viewer mode", 0, inkViewer);
			});
		}
	}

	@Test
	public void boundaryElementCanBeInsertedAndReplaced() throws Exception {
		final ScoreEditor editor = build("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n|Note|Dur:4th|Pos:0\n");
		editor.awaitLayout();
		SwingUtilities.invokeAndWait(() -> {
			final Boundary initial = new Boundary();
			initial.setStyle(BoundaryStyle.GAP);
			initial.setWidth(200);
			assertNotNull(editor.insertElement(initial));
			final StaffEditor staff = editor.getStaves().get(0);
			final BoundaryElement element = findBoundary(staff);
			assertNotNull(element);
			final Boundary updated = new Boundary();
			updated.setStyle(BoundaryStyle.NEW_SYSTEM);
			updated.setNewPage(true);
			assertNotNull(editor.replaceElement(element, updated));
			final BoundaryElement replaced = findBoundary(editor.getStaves().get(0));
			assertNotNull(replaced);
			assertEquals(BoundaryStyle.NEW_SYSTEM, replaced.getModelElement().getStyle());
			assertTrue(replaced.getModelElement().isNewPage());
		});
	}

	private static String token(final BoundaryStyle style) {
		return switch (style) {
		case COLLAPSE -> "Collapse";
		case END_COLLAPSE -> "EndCollapse";
		case GAP -> "Gap";
		case NEW_SYSTEM -> "NewSystem";
		case NEW_SIZE -> "NewSize";
		case RESET -> "Reset";
		};
	}

	private static int paintInk(final BoundaryElement boundary, final boolean viewerMode) {
		final BufferedImage image = new BufferedImage(600, 300, BufferedImage.TYPE_INT_RGB);
		final Graphics2D g2 = image.createGraphics();
		try {
			g2.setColor(Color.WHITE);
			g2.fillRect(0, 0, image.getWidth(), image.getHeight());
			boundary.draw(g2, 100, 100, viewerMode, 4.0, new ScoreDrawContext());
		} finally {
			g2.dispose();
		}
		int ink = 0;
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				if (image.getRGB(x, y) != Color.WHITE.getRGB()) {
					ink++;
				}
			}
		}
		return ink;
	}

	private static BoundaryElement findBoundary(final StaffEditor staff) {
		for (int i = 0; i < staff.getElementsCount(); i++) {
			if (staff.getElement(i) instanceof final BoundaryElement element) {
				return element;
			}
		}
		return null;
	}

	private static PositionedMusicalElement findNote(final StaffEditor staff) {
		for (int i = 0; i < staff.getElementsCount(); i++) {
			if (staff.getElement(i) instanceof final PositionedMusicalElement element) {
				return element;
			}
		}
		return null;
	}

	private static ScoreEditor build(final String body) throws Exception {
		final Path file = Files.createTempFile("macchiato-boundary-element", ".nwctxt");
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
