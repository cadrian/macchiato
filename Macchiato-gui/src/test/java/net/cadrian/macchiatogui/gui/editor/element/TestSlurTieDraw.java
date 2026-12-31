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
package net.cadrian.macchiatogui.gui.editor.element;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.gui.editor.element.NoteHeadItem.StemPosition;
import net.cadrian.macchiatogui.nwc.model.Accidental;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Marker;
import net.cadrian.macchiatogui.nwc.model.Visibility;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.StemDirection;

public class TestSlurTieDraw {

	private static Duration duration(final NoteDuration noteDuration) {
		final Duration duration = new Duration();
		duration.setDuration(noteDuration);
		return duration;
	}

	private static int countPixels(final BufferedImage image, final int x0, final int x1, final int y0, final int y1) {
		int count = 0;
		for (int x = x0; x < x1; x++) {
			for (int y = y0; y < y1; y++) {
				if (image.getRGB(x, y) != 0) {
					count++;
				}
			}
		}
		return count;
	}

	@Test
	public void slurClearsMiddleNoteheadAccidentals() {
		final ApplicationContext context = new ApplicationContext();

		final PositionedMusicalElement source = new PositionedMusicalElement(0, context.getMusicFont(), ElementStyle.DEFAULT,
				PositionedMusicalElement.LayoutSpec.DEFAULT);
		source.addItem(new NoteHeadItem(context.getMusicFont(),
				NoteHeadSpec.builder().position(3).duration(duration(NoteDuration.SIXTEENTH))
						.stemPosition(StemPosition.LEFT).stemDirection(StemDirection.DOWN).build()));
		source.setPosition(100);

		// middle of the chain: higher notehead with an accidental
		final PositionedMusicalElement middle = new PositionedMusicalElement(1260, context.getMusicFont(), ElementStyle.DEFAULT,
				PositionedMusicalElement.LayoutSpec.DEFAULT);
		middle.addItem(new NoteHeadItem(context.getMusicFont(),
				NoteHeadSpec.builder().position(8).duration(duration(NoteDuration.SIXTEENTH))
						.accidental(AccidentalMark.normal(Accidental.SHARP))
						.stemPosition(StemPosition.LEFT).stemDirection(StemDirection.DOWN).build()));
		middle.setPosition(500);

		final PositionedMusicalElement target = new PositionedMusicalElement(5040, context.getMusicFont(), ElementStyle.DEFAULT,
				PositionedMusicalElement.LayoutSpec.DEFAULT);
		target.addItem(new NoteHeadItem(context.getMusicFont(),
				NoteHeadSpec.builder().position(7).duration(duration(NoteDuration.HALF))
						.stemPosition(StemPosition.LEFT).stemDirection(StemDirection.DOWN).build()));
		target.setPosition(900);

		final SlurTieArc arc = new SlurTieArc(SlurTieArc.Type.SLUR, null, Boolean.FALSE, 3, null, source,
				List.of(source, middle, target));
		source.addOutgoingSlurTie(arc);
		target.addIncomingSlurTie(arc);

		final BufferedImage image = new BufferedImage(2000, 300, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g2 = image.createGraphics();
		g2.setClip(0, 0, 2000, 300);
		target.draw(g2, 1000, 150, false, 35.0, new ScoreDrawContext());
		g2.dispose();

		// slur must not intrude into the middle notehead + accidental zone
		final double pixelsPerStaffSpace = EditorUtils.getPixelsPerStaffSpace(context.getMusicFont(), 35.0);
		final double middleCy = 150 - EditorUtils.getPosition(12, context.getMusicFont(), 35.0);
		final int forbiddenLow = (int) (middleCy - 1.75 * pixelsPerStaffSpace);
		final int forbiddenHigh = (int) (middleCy + pixelsPerStaffSpace);
		final int intruders = countPixels(image, 590, 620, forbiddenLow, forbiddenHigh);
		assertTrue("slur collides with the middle notehead/accidental zone: " + intruders + " pixels", intruders == 0);
	}

	@Test
	public void hiddenSlurMarkerSuppressesSlurDraw() {
		final ApplicationContext context = new ApplicationContext();
		final PositionedMusicalElement source = new PositionedMusicalElement(0, context.getMusicFont(), ElementStyle.DEFAULT,
				PositionedMusicalElement.LayoutSpec.DEFAULT);
		source.addItem(new NoteHeadItem(context.getMusicFont(),
				NoteHeadSpec.builder().position(3).duration(duration(NoteDuration.QUARTER))
						.stemPosition(StemPosition.LEFT).stemDirection(StemDirection.DOWN).build()));
		source.setPosition(100);
		final Marker marker = new Marker();
		marker.setVisibility(Visibility.NEVER);
		source.setSlurMarker(marker);
		final PositionedMusicalElement target = new PositionedMusicalElement(5040, context.getMusicFont(),
				ElementStyle.DEFAULT, PositionedMusicalElement.LayoutSpec.DEFAULT);
		target.addItem(new NoteHeadItem(context.getMusicFont(),
				NoteHeadSpec.builder().position(3).duration(duration(NoteDuration.QUARTER))
						.stemPosition(StemPosition.LEFT).stemDirection(StemDirection.DOWN).build()));
		target.setPosition(900);
		final SlurTieArc arc = new SlurTieArc(SlurTieArc.Type.SLUR, null, Boolean.FALSE, 3, null, source,
				List.of(source, target));
		source.addOutgoingSlurTie(arc);
		target.addIncomingSlurTie(arc);
		final BufferedImage image = new BufferedImage(2000, 300, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g2 = image.createGraphics();
		g2.setClip(0, 0, 2000, 300);
		target.draw(g2, 1000, 150, true, 35.0, new ScoreDrawContext());
		g2.dispose();
		assertEquals(0, countPixels(image, 210, 990, 20, 140));
	}

	@Test
	public void tieDrawnBetweenSamePitchNoteheads() {
		final ApplicationContext context = new ApplicationContext();
		final PositionedMusicalElement source = new PositionedMusicalElement(0, context.getMusicFont(), ElementStyle.DEFAULT,
				PositionedMusicalElement.LayoutSpec.DEFAULT);
		source.addItem(new NoteHeadItem(context.getMusicFont(),
				NoteHeadSpec.builder().position(3).duration(duration(NoteDuration.QUARTER))
						.stemPosition(StemPosition.LEFT).stemDirection(StemDirection.DOWN).build()));
		source.setPosition(100);
		final PositionedMusicalElement target = new PositionedMusicalElement(5040, context.getMusicFont(),
				ElementStyle.DEFAULT, PositionedMusicalElement.LayoutSpec.DEFAULT);
		target.addItem(new NoteHeadItem(context.getMusicFont(),
				NoteHeadSpec.builder().position(3).duration(duration(NoteDuration.QUARTER))
						.stemPosition(StemPosition.LEFT).stemDirection(StemDirection.DOWN).build()));
		target.setPosition(900);
		final SlurTieArc arc = new SlurTieArc(SlurTieArc.Type.TIE, null, Boolean.FALSE, 3, List.of(3f), source,
				List.of(source, target));
		source.addOutgoingSlurTie(arc);
		target.addIncomingSlurTie(arc);
		final BufferedImage image = new BufferedImage(2000, 300, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g2 = image.createGraphics();
		g2.setClip(0, 0, 2000, 300);
		target.draw(g2, 1000, 150, false, 35.0, new ScoreDrawContext());
		g2.dispose();
		final int pixels = countPixels(image, 210, 990, 20, 140);
		assertTrue("expected tie pixels between matching noteheads, got " + pixels, pixels > 30);
	}

	@Test
	public void mismatchedAllPositionTieDrawsNoArc() {
		final ApplicationContext context = new ApplicationContext();
		final PositionedMusicalElement source = new PositionedMusicalElement(0, context.getMusicFont(), ElementStyle.DEFAULT,
				PositionedMusicalElement.LayoutSpec.DEFAULT);
		source.addItem(new NoteHeadItem(context.getMusicFont(),
				NoteHeadSpec.builder().position(3).duration(duration(NoteDuration.QUARTER))
						.stemPosition(StemPosition.LEFT).stemDirection(StemDirection.DOWN).build()));
		source.setPosition(100);
		final PositionedMusicalElement target = new PositionedMusicalElement(5040, context.getMusicFont(),
				ElementStyle.DEFAULT, PositionedMusicalElement.LayoutSpec.DEFAULT);
		target.addItem(new NoteHeadItem(context.getMusicFont(),
				NoteHeadSpec.builder().position(7).duration(duration(NoteDuration.QUARTER))
						.stemPosition(StemPosition.LEFT).stemDirection(StemDirection.DOWN).build()));
		target.setPosition(900);
		final SlurTieArc arc = new SlurTieArc(SlurTieArc.Type.TIE, null, Boolean.FALSE, 3, null, source,
				List.of(source, target));
		source.addOutgoingSlurTie(arc);
		target.addIncomingSlurTie(arc);
		final BufferedImage image = new BufferedImage(2000, 300, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g2 = image.createGraphics();
		g2.setClip(0, 0, 2000, 300);
		target.draw(g2, 1000, 150, false, 35.0, new ScoreDrawContext());
		g2.dispose();
		final int pixels = countPixels(image, 210, 990, 20, 140);
		assertTrue("mismatched tie must not draw, got " + pixels + " pixels", pixels == 0);
	}

	@Test
	public void slurDrawnBetweenLayoutPositions() {
		final ApplicationContext context = new ApplicationContext();

		final PositionedMusicalElement source = new PositionedMusicalElement(0, context.getMusicFont(), ElementStyle.DEFAULT,
				PositionedMusicalElement.LayoutSpec.DEFAULT);
		source.addItem(new NoteHeadItem(context.getMusicFont(),
				NoteHeadSpec.builder().position(3).duration(duration(NoteDuration.SIXTEENTH))
						.stemPosition(StemPosition.LEFT).stemDirection(StemDirection.DOWN).build()));
		source.setPosition(100);

		final PositionedMusicalElement target = new PositionedMusicalElement(5040, context.getMusicFont(), ElementStyle.DEFAULT,
				PositionedMusicalElement.LayoutSpec.DEFAULT);
		target.addItem(new NoteHeadItem(context.getMusicFont(),
				NoteHeadSpec.builder().position(7).duration(duration(NoteDuration.HALF))
						.stemPosition(StemPosition.LEFT).stemDirection(StemDirection.DOWN).build()));
		target.setPosition(900);

		final SlurTieArc arc = new SlurTieArc(SlurTieArc.Type.SLUR, null, Boolean.FALSE, 3, null, source,
				List.of(source, target));
		source.addOutgoingSlurTie(arc);
		target.addIncomingSlurTie(arc);

		// staff origin = 100 (sx = 1000 - target position 900); source x = 200
		final BufferedImage image = new BufferedImage(2000, 300, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g2 = image.createGraphics();
		g2.setClip(0, 0, 2000, 300);
		target.draw(g2, 1000, 150, false, 35.0, new ScoreDrawContext());
		g2.dispose();

		final int pixels = countPixels(image, 210, 990, 20, 140);
		assertTrue("expected slur pixels between the noteheads, got " + pixels, pixels > 50);
	}

}
