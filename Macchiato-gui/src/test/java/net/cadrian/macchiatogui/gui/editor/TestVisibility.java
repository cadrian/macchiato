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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import javax.swing.SwingUtilities;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.element.ClefElement;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.gui.main.ThemeColor;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.Rest;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class TestVisibility {

	@Test
	public void resolverTableCoversAllVisibilityModes() {
		final VisibilityResolver.Context topSingle = new VisibilityResolver.Context(true, 0, 1);
		final VisibilityResolver.Context topMulti = new VisibilityResolver.Context(true, 0, 2);
		final VisibilityResolver.Context nonTopMulti = new VisibilityResolver.Context(true, 1, 2);
		assertTrue(VisibilityResolver.isPrintVisible(Visibility.DEFAULT, topSingle));
		assertTrue(VisibilityResolver.isPrintVisible(Visibility.ALWAYS, topSingle));
		assertFalse(VisibilityResolver.isPrintVisible(Visibility.NEVER, topSingle));
		assertTrue(VisibilityResolver.isPrintVisible(Visibility.TOP_STAFF, topMulti));
		assertFalse(VisibilityResolver.isPrintVisible(Visibility.TOP_STAFF, nonTopMulti));
		assertTrue(VisibilityResolver.isPrintVisible(Visibility.SINGLE_STAFF_PRINTS, topSingle));
		assertFalse(VisibilityResolver.isPrintVisible(Visibility.SINGLE_STAFF_PRINTS, topMulti));
		assertFalse(VisibilityResolver.isPrintVisible(Visibility.MULTI_STAFF_PRINTS, topSingle));
		assertTrue(VisibilityResolver.isPrintVisible(Visibility.MULTI_STAFF_PRINTS, topMulti));
	}

	@Test
	public void editorAlwaysShowsHiddenItemsInInactiveColorAndViewerOmitsThem() throws Exception {
		final Note hidden = note(NoteDuration.QUARTER);
		hidden.setVisibility(Visibility.NEVER);
		hidden.setNoteheadColor("2");
		final Rest rest = new Rest();
		final Duration rd = new Duration();
		rd.setDuration(NoteDuration.QUARTER);
		rest.setDuration(rd);
		rest.setPosition(0, 0f);
		rest.setVisibility(Visibility.NEVER);
		final Staff staff = new Staff();
		staff.addElement(new Clef());
		staff.addElement(hidden);
		staff.addElement(rest);
		final ScoreEditor editor = build(staff);
		final BufferedImage editorImage = new BufferedImage(300, 160, BufferedImage.TYPE_INT_ARGB);
		final BufferedImage viewerImage = new BufferedImage(300, 160, BufferedImage.TYPE_INT_ARGB);
		SwingUtilities.invokeAndWait(() -> {
			final PositionedMusicalElement hiddenView = view(editor, hidden);
			assertTrue(hiddenView.isVisible(false));
			assertFalse(hiddenView.isVisible(true));
			assertFalse(hiddenView.isPrintVisible(false));
			final Color hiddenColor = ThemeColor.ACTIVE_HIDDEN_NOTATION.getColor();
			assertEquals(hiddenColor, hiddenView.getColor());
			assertTrue(hiddenView.getPreferredWidth(false, editor.getZoom()) > 0);
			assertEquals(0.0, hiddenView.getPreferredWidth(true, editor.getZoom()), 0.0001);
			final Graphics2D g = editorImage.createGraphics();
			try {
				hiddenView.draw(g, 60, 80, false, editor.getZoom(), new ScoreDrawContext());
			} finally {
				g.dispose();
			}
			final Graphics2D gv = viewerImage.createGraphics();
			try {
				hiddenView.draw(gv, 60, 80, true, editor.getZoom(), new ScoreDrawContext());
			} finally {
				gv.dispose();
			}
		});
		assertTrue(countColor(editorImage, ThemeColor.ACTIVE_HIDDEN_NOTATION.getColor()) > 0);
		assertEquals(0, countColor(editorImage, ThemeColor.HIGHLIGHT_2.getColor()));
		assertEquals(0, countNonTransparentPixels(viewerImage));
	}

	@Test
	public void printVisibilityVariantsCollapseInViewerLayout() throws Exception {
		final Note top = note(NoteDuration.QUARTER);
		top.setVisibility(Visibility.TOP_STAFF);
		final Note single = note(NoteDuration.QUARTER);
		single.setVisibility(Visibility.SINGLE_STAFF_PRINTS);
		final Note multi = note(NoteDuration.QUARTER);
		multi.setVisibility(Visibility.MULTI_STAFF_PRINTS);
		final Staff staff1 = new Staff();
		staff1.addElement(new Clef());
		staff1.addElement(top);
		staff1.addElement(single);
		staff1.addElement(multi);
		final Staff staff2 = new Staff();
		staff2.addElement(new Clef());
		final Note top2 = note(NoteDuration.QUARTER);
		top2.setVisibility(Visibility.TOP_STAFF);
		staff2.addElement(top2);
		final Score score = new Score("test");
		score.addStaff(staff1);
		score.addStaff(staff2);
		final ScoreEditor editor = build(score);
		SwingUtilities.invokeAndWait(() -> {
			final PositionedMusicalElement topView = view(editor, top);
			final PositionedMusicalElement singleView = view(editor, single);
			final PositionedMusicalElement multiView = view(editor, multi);
			final PositionedMusicalElement top2View = view(editor, top2);
			assertTrue(topView.isPrintVisible(false));
			assertFalse(singleView.isPrintVisible(false));
			assertTrue(multiView.isPrintVisible(false));
			assertFalse(top2View.isPrintVisible(false));
			assertEquals(0.0, singleView.getPreferredWidth(true, editor.getZoom()), 0.0001);
			assertTrue(multiView.getPreferredWidth(true, editor.getZoom()) > 0);
			assertEquals(0.0, top2View.getPreferredWidth(true, editor.getZoom()), 0.0001);
			assertTrue(singleView.isVisible(false));
			assertTrue(singleView.getPreferredWidth(false, editor.getZoom()) > 0);
		});
	}

	@Test
	public void hiddenTimelessElementsCollapseInViewerWidth() throws Exception {
		final Clef clef = new Clef();
		clef.setVisibility(Visibility.NEVER);
		final Staff staff = new Staff();
		staff.addElement(clef);
		staff.addElement(note(NoteDuration.QUARTER));
		final ScoreEditor editor = build(staff);
		SwingUtilities.invokeAndWait(() -> {
			final MusicalElement view = editor.getStaves().get(0).findViewElement(clef);
			assertNotNull(view);
			assertTrue(view.isVisible(false));
			assertFalse(view.isVisible(true));
			assertTrue(view.getPreferredWidth(false, editor.getZoom()) > 0);
			assertEquals(0.0, view.getPreferredWidth(true, editor.getZoom()), 0.0001);
			assertEquals(ThemeColor.ACTIVE_HIDDEN_NOTATION.getColor(), ((ClefElement) view).getColor());
		});
	}

	@Test
	public void hiddenBeamAndTupletMembersDoNotBreakViewerDrawing() throws Exception {
		final Staff staff = new Staff();
		staff.addElement(new Clef());
		final Note b1 = note(NoteDuration.EIGHTH);
		final Note b2 = note(NoteDuration.EIGHTH);
		final Note b3 = note(NoteDuration.EIGHTH);
		b1.setBeamPosition(net.cadrian.macchiatogui.nwc.model.BeamPosition.FIRST);
		b2.setBeamPosition(net.cadrian.macchiatogui.nwc.model.BeamPosition.MIDDLE);
		b3.setBeamPosition(net.cadrian.macchiatogui.nwc.model.BeamPosition.END);
		b2.setVisibility(Visibility.NEVER);
		final Note t1 = note(NoteDuration.EIGHTH);
		final Note t2 = note(NoteDuration.EIGHTH);
		final Note t3 = note(NoteDuration.EIGHTH);
		t1.getDuration().setTupletDivisor(3);
		t1.getDuration().setTupletPosition(net.cadrian.macchiatogui.nwc.model.TupletPosition.FIRST);
		t2.getDuration().setTupletDivisor(3);
		t2.getDuration().setTupletPosition(net.cadrian.macchiatogui.nwc.model.TupletPosition.MIDDLE);
		t3.getDuration().setTupletDivisor(3);
		t3.getDuration().setTupletPosition(net.cadrian.macchiatogui.nwc.model.TupletPosition.END);
		t3.setVisibility(Visibility.NEVER);
		staff.addElement(b1);
		staff.addElement(b2);
		staff.addElement(b3);
		staff.addElement(t1);
		staff.addElement(t2);
		staff.addElement(t3);
		final ScoreEditor editor = build(staff);
		final BufferedImage beamImage = new BufferedImage(320, 160, BufferedImage.TYPE_INT_ARGB);
		final BufferedImage tupletImage = new BufferedImage(320, 160, BufferedImage.TYPE_INT_ARGB);
		SwingUtilities.invokeAndWait(() -> {
			final double zoom = editor.getZoom();
			final ScoreDrawContext beamCtx = new ScoreDrawContext();
			final Graphics2D bg = beamImage.createGraphics();
			try {
				view(editor, b1).draw(bg, 40, 80, true, zoom, beamCtx);
				view(editor, b2).draw(bg, 80, 80, true, zoom, beamCtx);
				view(editor, b3).draw(bg, 120, 80, true, zoom, beamCtx);
			} finally {
				bg.dispose();
			}
			final ScoreDrawContext tupletCtx = new ScoreDrawContext();
			final Graphics2D tg = tupletImage.createGraphics();
			try {
				view(editor, t1).draw(tg, 40, 80, true, zoom, tupletCtx);
				view(editor, t2).draw(tg, 80, 80, true, zoom, tupletCtx);
				view(editor, t3).draw(tg, 120, 80, true, zoom, tupletCtx);
			} finally {
				tg.dispose();
			}
		});
		assertTrue(countNonTransparentPixels(beamImage) > 0);
		assertTrue(countNonTransparentPixels(tupletImage) > 0);
	}

	private static int countColor(final BufferedImage image, final Color color) {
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

	private static int countNonTransparentPixels(final BufferedImage image) {
		int count = 0;
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				if ((image.getRGB(x, y) >>> 24) != 0) {
					count++;
				}
			}
		}
		return count;
	}

	private static PositionedMusicalElement view(final ScoreEditor editor, final Note note) {
		for (final StaffEditor staff : editor.getStaves()) {
			final MusicalElement found = staff.findViewElement(note);
			if (found instanceof final PositionedMusicalElement positioned) {
				return positioned;
			}
		}
		throw new AssertionError("view not found for " + note);
	}

	private static ScoreEditor build(final Staff... staves) throws Exception {
		final Score score = new Score("test");
		for (final Staff staff : staves) {
			score.addStaff(staff);
		}
		return build(score);
	}

	private static ScoreEditor build(final Score score) throws Exception {
		final ScoreEditor[] holder = new ScoreEditor[1];
		SwingUtilities.invokeAndWait(
				() -> holder[0] = new ScoreEditor("test", score, new ApplicationContext(), null, null, null));
		holder[0].awaitLayout();
		return holder[0];
	}

	private static Note note(final NoteDuration duration) {
		final Note note = new Note();
		final Duration modelDuration = new Duration();
		modelDuration.setDuration(duration);
		note.setDuration(modelDuration);
		note.setPosition(0, 0f);
		return note;
	}

}
