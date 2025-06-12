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
package net.cadrian.macchiato.gui.editor.element;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.font.GlyphVector;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiato.context.ApplicationContext;
import net.cadrian.macchiato.context.Glyph;
import net.cadrian.macchiato.context.MusicFont;
import net.cadrian.macchiato.gui.editor.EditorUtils;
import net.cadrian.macchiato.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiato.gui.editor.ScoreDrawContext;
import net.cadrian.macchiato.gui.editor.constraint.PositionedMusicalElementConstraintsSolver;
import net.cadrian.macchiato.nwc.model.NoteDuration;

public class PositionedMusicalElement extends AbstractTimedMusicalElement {

	private static final Logger LOGGER = LoggerFactory.getLogger(PositionedMusicalElement.class);

	private static final boolean DEBUG_POSITION;
	static {
		DEBUG_POSITION = true;
	}

	private final List<PositionedMusicalItem> items = new ArrayList<>();
	private final List<PositionedMusicalItem> itemsUp = new ArrayList<>();
	private final AtomicReference<NoteDuration> durationUp = new AtomicReference<>();
	private final List<PositionedMusicalItem> itemsDown = new ArrayList<>();
	private final AtomicReference<NoteDuration> durationDown = new AtomicReference<>();
	private final AtomicReference<PositionedMusicalItem> itemRest = new AtomicReference<>();
	private final AtomicReference<NoteDuration> durationRest = new AtomicReference<>();
	private final MusicFont musicFont;
	private final int stemLength;
	private BeamGroup beamGroup;
	private double stemUpX;
	private double stemDownX;
	private final AtomicBoolean mustRefreshLayout = new AtomicBoolean();

	public PositionedMusicalElement(final long startTime, final ApplicationContext context, final int stemLength) {
		super(startTime);
		musicFont = context.getMusicFont();
		this.stemLength = stemLength;
	}

	@Override
	public void accept(final MusicalEventVisitor visitor) {
		visitor.visitPositionedMusicalElement(this);
	}

	public BeamGroup createBeamGroup() {
		beamGroup = new BeamGroup();
		beamGroup.addNote(this);
		return beamGroup;
	}

	public void addToBeamGroup(final BeamGroup beamGroup) {
		this.beamGroup = beamGroup;
		beamGroup.addNote(this);
	}

	public BeamGroup getBeamGroup() {
		return beamGroup;
	}

	public void addItem(final PositionedMusicalItem item) {
		items.add(item);
		refresh();
	}

	@Override
	public double getPreferredWidth(final double zoom) {
		refreshLayout(zoom);

		double result = 0;
		for (final PositionedMusicalItem item : items) {
			result = Math.max(result, item.getWidth(zoom));
		}
		return result;
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final double zoom,
			final ScoreDrawContext sdc) {
		refreshLayout(zoom);

		boolean hasStemUp = false;
		double minYup = 1000;
		double maxYup = -1000;
		PositionedMusicalItem firstItem = null;
		for (final PositionedMusicalItem itemUp : itemsUp) {
			itemUp.draw(g2, x, y, zoom);
			final double itemY = itemUp.getPositionY();
			if (firstItem == null || itemY < firstItem.getPositionY()) {
				firstItem = itemUp;
			}
			if (itemUp.hasStem()) {
				minYup = Math.min(minYup, itemY);
				maxYup = Math.max(maxYup, itemY);
				hasStemUp = true;
			}
		}

		boolean hasStemDown = false;
		double minYdown = 1000;
		double maxYdown = -1000;
		for (final PositionedMusicalItem itemDown : itemsDown) {
			itemDown.draw(g2, x, y, zoom);
			final double itemY = itemDown.getPositionY();
			if (firstItem == null || itemY < firstItem.getPositionY()) {
				firstItem = itemDown;
			}
			if (itemDown.hasStem()) {
				minYdown = Math.min(minYdown, itemY);
				maxYdown = Math.max(maxYdown, itemY);
				hasStemDown = true;
			}
		}
		if (itemRest.get() != null) {
			itemRest.get().draw(g2, x, y, zoom);
			if (firstItem == null || itemRest.get().getPositionY() < firstItem.getPositionY()) {
				firstItem = itemRest.get();
			}
		}
		if (firstItem == null) {
			throw new IllegalStateException("empty positioned musical element");
		}

		if (hasStemUp) {
			drawStem(g2, x, y, minYup, maxYup + stemLength, zoom, true, sdc);
		}
		if (hasStemDown) {
			drawStem(g2, x, y, minYdown - stemLength, maxYdown, zoom, false, sdc);
		}

		if (DEBUG_POSITION) {
			final Font defaultFont = Font.decode(null);
			g2.setFont(defaultFont);
			g2.setColor(Color.red);
			g2.drawString(Long.toString(getStartTime()), (int) (x + .5),
					(int) (y + .5 - EditorUtils.getPosition(firstItem.getPositionY(), musicFont, zoom)));
			g2.drawString(Long.toString(getDuration()), (int) (x + .5),
					(int) (y + .5 - EditorUtils.getPosition(firstItem.getPositionY() - 2, musicFont, zoom)));
			g2.drawString(Integer.toString((int) (x + .5)), (int) (x + .5),
					(int) (y + .5 - EditorUtils.getPosition(firstItem.getPositionY() - 4, musicFont, zoom)));
		}
	}

	private void drawStem(final Graphics2D g2, final double x, final double y, final double y0, final double y1,
			final double zoom, final boolean up, final ScoreDrawContext sdc) {
		assert y1 > y0;

		final double stemThickness = musicFont.getEngravingDefault("stemThickness", 0.16);
		final double stemWidth = stemThickness * EditorUtils.getPixelsPerStaffSpace(musicFont, zoom);

		final String dir;
		final double posx;
		if (up) {
			posx = x + stemUpX - stemWidth;
			dir = "Up";
		} else {
			posx = x + stemDownX;
			dir = "Down";
		}

		final double posy0 = y - EditorUtils.getPosition(y0 + 4, musicFont, zoom);
		final double posy1 = y - EditorUtils.getPosition(y1 + 4, musicFont, zoom);
		final Rectangle2D stem = new Rectangle2D.Double(posx, posy1, stemWidth, posy0 - posy1);
		g2.fill(stem);

		final NoteDuration dur = up ? durationUp.get() : durationDown.get();
		if (beamGroup != null) {
			final int nb = beamGroup.getGroupCount();
			List<BeamPosition> beamPositions = sdc.get(beamGroup);
			if (beamPositions == null) {
				beamPositions = new ArrayList<>(nb);
				sdc.set(beamGroup, beamPositions);
			}
			final int n = switch (dur == null ? NoteDuration.WHOLE : dur) {
			case WHOLE, HALF, QUARTER -> 0;
			case EIGHTH -> 1;
			case SIXTEENTH -> 2;
			case THIRTY_SECOND -> 3;
			case SIXTY_FOURTH -> 4;
			default -> throw new IllegalStateException("unexpected note duration");
			};
			final BeamPosition bp = new BeamPosition(posx, posy0, posy1, n);
			beamPositions.add(bp);
			if (beamPositions.size() == nb) {
				final BeamPosition bp0 = beamPositions.get(0);
				final double bx0 = bp0.posx;
				final double bx1 = posx + stemWidth;
				final double by0;
				final double by1;
				if (up) {
					by0 = bp0.posy1;
					by1 = posy1;
				} else {
					by0 = bp0.posy0;
					by1 = posy0;
				}
				final double w = drawBeam(g2, bx0, by0, bx1, by1, zoom) * (up ? 1.5 : -1.5);
				final double slope = (by1 - by0) / (bx1 - bx0);
				for (int b = 2; b < 5; b++) {
					BeamPosition bps = null; // start of beam
					for (int i = 0; i < nb; i++) {
						final BeamPosition bpi = beamPositions.get(i);
						if (bpi.n >= b) {
							if (bps == null) {
								bps = bpi; // start a new beam
							} else {
								// nothing to do, just going on with this beam
							}
						} else if (bps != null) {
							final double xs = bps.posx;
							final double ys = (up ? bps.posy1 : bps.posy0) + (bpi.posx - bps.posx) * slope + w * b;
							final double xi = bpi.posx;
							final double yi = (up ? bpi.posy1 : bpi.posy0) + (bpi.posx - bps.posx) * slope + w * b;
							drawBeam(g2, xs, ys, xi, yi, zoom);
							bps = null;
						}
					}
					if (bps != null) {
						final double xs = bps.posx;
						final double ys = (up ? bps.posy1 : bps.posy0) + (posx - bps.posx) * slope + w * b;
						final double xi = posx;
						final double yi = (up ? posy1 : posy0) + (posx - bps.posx) * slope + w * b;
						drawBeam(g2, xs, ys, xi, yi, zoom);
					}
				}
			}
		} else {
			final Glyph flagGlyph = switch (dur == null ? NoteDuration.WHOLE : dur) {
			case WHOLE, HALF, QUARTER -> null;
			case EIGHTH -> musicFont.getGlyph("flag8th" + dir);
			case SIXTEENTH -> musicFont.getGlyph("flag16th" + dir);
			case THIRTY_SECOND -> musicFont.getGlyph("flag32nd" + dir);
			case SIXTY_FOURTH -> musicFont.getGlyph("flag64th" + dir);
			default -> throw new IllegalStateException("unexpected note duration");
			};
			if (flagGlyph != null) {
				LOGGER.debug("flag");
				final String flag = Character.toString(flagGlyph.getCharacter());
				final double stemY = up ? posy1 : posy0;
				final GlyphVector gv = musicFont.getFont(zoom).createGlyphVector(g2.getFontRenderContext(), flag);
				final Shape flagShape = gv.getOutline((float) posx, (float) stemY);
				g2.fill(flagShape);
			}
		}
	}

	private double drawBeam(final Graphics2D g2, final double x1, final double y1, final double x2, final double y2,
			final double zoom) {
		final double beamThickness = musicFont.getEngravingDefault("beamThickness", 0.16);
		final double beamWidth = beamThickness * EditorUtils.getPixelsPerStaffSpace(musicFont, zoom);

		// Bottom points of the beam (shift down by thickness)
		final double y1b = y1 + beamWidth;
		final double y2b = y2 + beamWidth;

		final Path2D.Double beam = new Path2D.Double();
		beam.moveTo(x1, y1); // top left
		beam.lineTo(x2, y2); // top right
		beam.lineTo(x2, y2b); // bottom right
		beam.lineTo(x1, y1b); // bottom left
		beam.closePath();

		g2.fill(beam);

		return beamWidth;
	}

	private void refresh() {
		final DurationGetter durationGetter = new DurationGetter();
		for (final PositionedMusicalItem item : items) {
			item.accept(durationGetter);
		}
		setDuration(durationGetter.getDuration());
		mustRefreshLayout.set(true);
	}

	private void refreshLayout(final double zoom) {
		if (mustRefreshLayout.getAndSet(false)) {
			itemsUp.clear();
			itemsDown.clear();
			itemRest.set(null);
			final PositionedMusicalElementConstraintsSolver solver = new PositionedMusicalElementConstraintsSolver(
					items, zoom, itemsUp::add, durationUp::set, itemsDown::add, durationDown::set, itemRest::set,
					durationRest::set);
			boolean changed = false;
			while (solver.solve()) {
				changed = true;
			}
			stemUpX = solver.getStemUpX();
			stemDownX = solver.getStemDownX();
			if (changed) {
				LOGGER.debug("stem: upx={} downx={}", stemUpX, stemDownX);
				LOGGER.debug("duration: up={} down={}", durationUp.get(), durationDown.get());
			}
		}
	}

	private static class DurationGetter implements PositionedMusicalItemVisitor {

		private long duration = Integer.MAX_VALUE;
		private boolean stop;

		public long getDuration() {
			return duration;
		}

		@Override
		public void visitNoteHeadItem(final NoteHeadItem noteHeadItem) {
			if (!stop) {
				duration = Math.min(duration, noteHeadItem.getDuration());
			}
		}

		@Override
		public void visitRestItem(final RestItem restItem) {
			duration = restItem.getDuration();
			stop = true;
		}

	}

	private static class BeamPosition {
		final double posx;
		final double posy0;
		final double posy1;
		final int n;

		BeamPosition(final double posx, final double posy0, final double posy1, final int n) {
			this.posx = posx;
			this.posy0 = posy0;
			this.posy1 = posy1;
			this.n = n;
		}
	}

}
