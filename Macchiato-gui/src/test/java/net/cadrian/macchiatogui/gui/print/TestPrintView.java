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
package net.cadrian.macchiatogui.gui.print;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import javax.swing.SwingUtilities;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.MusicalElement;
import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.gui.editor.ScoreEditor;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.gui.editor.element.MultiBarRestStartElement;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.gui.main.ThemeColor;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.MultiRestBar;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class TestPrintView {

	private static final double ZOOM = 30.0;

	@Test
	public void buildsOnlyVisibleStavesAndUsesPrintedStaffSetForVisibility() {
		final Score score = new Score("test");
		final Staff top = staff(true);
		final Note topOnly = note(NoteDuration.QUARTER, 0f, Visibility.TOP_STAFF, null);
		final Note singleOnly = note(NoteDuration.QUARTER, 1f, Visibility.SINGLE_STAFF_PRINTS, null);
		final Note multiOnly = note(NoteDuration.QUARTER, 2f, Visibility.MULTI_STAFF_PRINTS, null);
		final Note colored = note(NoteDuration.QUARTER, 3f, Visibility.DEFAULT, "2");
		top.addElement(topOnly);
		top.addElement(singleOnly);
		top.addElement(multiOnly);
		top.addElement(colored);
		final Staff hidden = staff(false);
		hidden.addElement(note(NoteDuration.QUARTER, 0f, Visibility.DEFAULT, null));
		final Staff bottom = staff(true);
		final Note bottomTopOnly = note(NoteDuration.QUARTER, 0f, Visibility.TOP_STAFF, null);
		bottom.addElement(bottomTopOnly);
		score.addStaff(top);
		score.addStaff(hidden);
		score.addStaff(bottom);
		final ApplicationContext context = new ApplicationContext();

		final PrintView view = new PrintViewBuilder().build(context, score, ZOOM);
		assertEquals(2, view.getStaves().size());
		assertEquals(0, view.getStaves().get(0).getIndex());
		assertEquals(1, view.getStaves().get(1).getIndex());
		assertTrue(view.getContext().isViewerMode());
		assertTrue(view.getContext().isPrintMode());
		assertEquals(2, view.getContext().getStaffCount());
		assertEquals(PrintColorPalette.INK, view.getStaves().get(0).getColor());
		top.getProperties().setColor("Highlight 2");
		final PrintView coloredStaffView = new PrintViewBuilder().build(context, score, ZOOM);
		assertEquals(PrintColorPalette.resolve("2"), coloredStaffView.getStaves().get(0).getColor());

		final PositionedMusicalElement topView = positioned(view, topOnly);
		final PositionedMusicalElement singleView = positioned(view, singleOnly);
		final PositionedMusicalElement multiView = positioned(view, multiOnly);
		final PositionedMusicalElement coloredView = positioned(view, colored);
		final PositionedMusicalElement bottomView = positioned(view, bottomTopOnly);

		assertTrue(topView.isPrintVisible(true));
		assertFalse(singleView.isPrintVisible(true));
		assertTrue(multiView.isPrintVisible(true));
		assertFalse(bottomView.isPrintVisible(true));
		assertTrue(topView.getPreferredWidth(true, ZOOM) > 0);
		assertEquals(0.0, singleView.getPreferredWidth(true, ZOOM), 0.0001);
		assertTrue(multiView.getPreferredWidth(true, ZOOM) > 0);
		assertEquals(0.0, bottomView.getPreferredWidth(true, ZOOM), 0.0001);

		assertEquals(PrintColorPalette.resolve("2"), coloredView.getColor());
		assertEquals(PrintColorPalette.resolve("2"), PrintColorPalette.resolve("Highlight 2"));
		assertEquals(PrintColorPalette.resolve("3"), PrintColorPalette.resolve("Highlight 3"));
		assertEquals(null, PrintColorPalette.resolve("Default"));
		assertNotEquals(ThemeColor.HIGHLIGHT_2.getColor(), coloredView.getColor());
		assertEquals(PrintColorPalette.INK, view.getContext().getDefaultStaffColor(false));
		assertEquals(PrintColorPalette.INK, view.getContext().getHiddenNotationColor(true));
		assertEquals(PrintColorPalette.INK, view.getContext().getSelectionColor());
		assertEquals(PrintColorPalette.INK, view.getContext().getPlayHighlightColor());

		final BufferedImage hiddenImage = render(singleView);
		assertEquals(0, countPixels(hiddenImage, PrintColorPalette.INK));
		assertEquals(0, countPixels(hiddenImage, PrintColorPalette.resolve("2")));
		final BufferedImage coloredImage = render(coloredView);
		assertTrue(countPixels(coloredImage, PrintColorPalette.resolve("2")) > 0);

		// Single-staff print context: SINGLE_STAFF_PRINTS becomes visible, MULTI hides.
		shouldHide(score.getStaff(2));
		final PrintView singleViewDoc = new PrintViewBuilder().build(context, score, ZOOM);
		assertEquals(1, singleViewDoc.getStaves().size());
		assertTrue(positioned(singleViewDoc, singleOnly).isPrintVisible(true));
		assertFalse(positioned(singleViewDoc, multiOnly).isPrintVisible(true));
		assertTrue(positioned(singleViewDoc, singleOnly).getPreferredWidth(true, ZOOM) > 0);
		assertEquals(0.0, positioned(singleViewDoc, multiOnly).getPreferredWidth(true, ZOOM), 0.0001);
	}

	@Test
	public void printViewIsLayeredInReaderModeButEditorEditModeIsNot() throws Exception {
		final Score score = new Score("test");
		final Staff upper = staff(true);
		upper.getProperties().getWithNextStaff().setLayer(true);
		final Staff lower = staff(true);
		score.addStaff(upper);
		score.addStaff(lower);
		final ApplicationContext context = new ApplicationContext();
		context.getToolBarActions().setLayeringMode(false);
		context.getToolBarActions().setViewerMode(false);

		final PrintView printView = new PrintViewBuilder().build(context, score, ZOOM);
		assertTrue(printView.getStaves().get(0).isLayeredWithNext());
		assertFalse(printView.getStaves().get(1).isLayeredWithNext());

		score.getProperties().getPageSetup().setAllowLayering(false);
		final PrintView noLayerView = new PrintViewBuilder().build(context, score, ZOOM);
		assertFalse(noLayerView.getStaves().get(0).isLayeredWithNext());

		score.getProperties().getPageSetup().setAllowLayering(true);
		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(
				() -> holder[0] = new ScoreEditor("test", score, context, null, null, null));
		final ScoreEditor editor = holder[0];
		editor.awaitLayout();
		assertFalse(editor.isPrintMode());
		assertFalse(editor.isViewerMode());
		assertEquals(2, editor.getStaffCount());
		assertEquals(context.getMusicFont(), editor.getMusicFont());
		assertEquals(ThemeColor.HIGHLIGHT_2.getColor(), editor.resolveElementColor("2"));
		assertEquals(ThemeColor.HIGHLIGHT_2.getColor(), editor.resolveElementColor("Highlight 2"));
		assertEquals(ThemeColor.HIGHLIGHT_3.getColor(), editor.resolveElementColor("3"));
		assertEquals(null, editor.resolveElementColor("Default"));
		assertEquals(ThemeColor.ACTIVE_STAFF.getColor(), editor.getDefaultStaffColor(true));
		assertEquals(ThemeColor.INACTIVE_STAFF.getColor(), editor.getDefaultStaffColor(false));
		assertFalse(editor.getStaves().get(0).isLayeredWithNext());
		assertFalse(editor.getStaves().get(0).isViewerMode());
	}

	@Test
	public void multiBarRestFollowsPrintViewContextNotGlobalToolbar() {
		final Score score = new Score("test");
		final Staff staff = staff(true);
		final MultiRestBar multiRestBar = new MultiRestBar();
		multiRestBar.setBarCount(3);
		multiRestBar.setShowBars(true);
		multiRestBar.setShowRests(true);
		staff.addElement(multiRestBar);
		score.addStaff(staff);
		final ApplicationContext context = new ApplicationContext();
		context.getToolBarActions().setViewerMode(false);

		final PrintView view = new PrintViewBuilder().build(context, score, ZOOM);
		final StaffEditor printStaff = view.getStaves().get(0);
		MultiBarRestStartElement multiRestView = null;
		for (int i = 0; i < printStaff.getElementsCount(); i++) {
			if (printStaff.getElement(i) instanceof final MultiBarRestStartElement element) {
				multiRestView = element;
			}
		}
		assertNotNull(multiRestView);
		final var elementsToDraw = multiRestView.getElementsToDraw();
		assertNotNull(elementsToDraw);
		assertFalse(elementsToDraw.contains(multiRestView));
		assertFalse(elementsToDraw.isEmpty());
		assertTrue(elementsToDraw.stream().allMatch(e -> e instanceof MusicalElement));
	}

	@Test
	public void snapshotAppliesAndRestoresNotationTypefaceAndCopiesPageSetup() throws Exception {
		final Score score = new Score("test");
		score.addStaff(staff(true));
		final ApplicationContext context = new ApplicationContext();
		context.getMusicFont().setTypeface("Bravura Text");
		assertEquals("Bravura Text", context.getMusicFont().getTypeface());

		final PrintView view = new PrintViewBuilder().build(context, score, ZOOM);
		assertEquals("Bravura Text", context.getMusicFont().getTypeface());
		assertEquals("Bravura", view.getContext().getPageSetup().getNotationTypeface());
		score.getProperties().getPageSetup().setNotationTypeface("Bravura Text");
		assertEquals("Bravura", view.getContext().getPageSetup().getNotationTypeface());
	}

	private static Staff staff(final boolean visible) {
		final Staff staff = new Staff();
		staff.getProperties().setVisible(visible);
		staff.addElement(new Clef());
		return staff;
	}

	private static void shouldHide(final Staff staff) {
		staff.getProperties().setVisible(false);
	}

	private static Note note(final NoteDuration duration, final float position, final Visibility visibility,
			final String color) {
		final Note note = new Note();
		final Duration modelDuration = new Duration();
		modelDuration.setDuration(duration);
		note.setDuration(modelDuration);
		note.setPosition(0, position);
		note.setVisibility(visibility);
		note.setColor(color);
		return note;
	}

	private static PositionedMusicalElement positioned(final PrintView view, final Note note) {
		for (final StaffEditor staff : view.getStaves()) {
			for (int i = 0; i < staff.getElementsCount(); i++) {
				final MusicalElement element = staff.getElement(i);
				if (element instanceof final PositionedMusicalElement positioned
						&& positioned.getModelElement() == note) {
					return positioned;
				}
			}
		}
		throw new AssertionError("print view element not found for " + note);
	}

	private static BufferedImage render(final PositionedMusicalElement element) {
		final BufferedImage image = new BufferedImage(260, 180, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g2 = image.createGraphics();
		try {
			element.draw(g2, 100, 100, true, ZOOM, new ScoreDrawContext());
		} finally {
			g2.dispose();
		}
		return image;
	}

	private static int countPixels(final BufferedImage image, final Color color) {
		final int rgb = color.getRGB();
		int count = 0;
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				if (image.getRGB(x, y) == rgb) {
					count++;
				}
			}
		}
		return count;
	}

}
