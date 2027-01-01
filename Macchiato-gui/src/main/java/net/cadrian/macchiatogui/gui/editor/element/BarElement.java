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

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.context.Glyph;
import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.gui.editor.MusicalEventVisitor;
import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.BarStyle;

public class BarElement extends AbstractTimelessMusicalElement {

	private static final Logger LOGGER = LoggerFactory.getLogger(BarElement.class);

	private final Bar bar;
	private final MusicFont musicFont;
	private final boolean syntheticStart;

	private String glyphs;

	public BarElement(final long startTime, final MusicFont musicFont, final Bar bar) {
		this(startTime, musicFont, bar, false);
	}

	public BarElement(final long startTime, final MusicFont musicFont, final Bar bar, final boolean syntheticStart) {
		super(startTime, ElementStyle.of(bar));

		this.bar = bar;
		this.musicFont = musicFont;
		this.syntheticStart = syntheticStart;

		glyphs = getGlyphs(bar.getStyle(), musicFont).toString();
	}

	public boolean isSyntheticStart() {
		return syntheticStart;
	}

	public void updateStyle() {
		glyphs = getGlyphs(bar.getStyle(), musicFont).toString();
	}

	public static String getGlyphs(final BarStyle barStyle, final MusicFont musicFont) {
		final Glyph barGlyph;

		final StringBuilder glyphs = new StringBuilder();

		LOGGER.debug("style={}", barStyle);
		barGlyph = switch (barStyle) {
		case SINGLE -> musicFont.getGlyph("barlineSingle");
		case DOUBLE -> musicFont.getGlyph("barlineDouble");
		case BROKEN_SINGLE -> musicFont.getGlyph("barlineDashed");
		case BROKEN_DOUBLE -> /* Does not exist in SMuFL? Using dotted instead */ musicFont.getGlyph("barlineDotted");
		case MASTER_REPEAT_OPEN -> musicFont.getGlyph("repeatLeft");
		case MASTER_REPEAT_CLOSE -> musicFont.getGlyph("repeatRight");
		case LOCAL_REPEAT_OPEN -> musicFont.getGlyph("leftRepeatSmall");
		case LOCAL_REPEAT_CLOSE -> musicFont.getGlyph("rightRepeatSmall");
		case SECTION_OPEN -> musicFont.getGlyph("barlineReverseFinal");
		case SECTION_CLOSE -> musicFont.getGlyph("barlineFinal");
		case TRANSPARENT -> null;
		default -> throw new IllegalStateException("unexpected bar style");
		};
		if (barGlyph != null) {
			glyphs.append(barGlyph.getCharacter());
		}
		return glyphs.toString();
	}

	@Override
	public void accept(final MusicalEventVisitor visitor) {
		visitor.visitBarElement(this);
	}

	@Override
	public Bar getModelElement() {
		return bar;
	}

	private record StrokeDetection(boolean broken, List<double[]> strokes) {
	}

	private static final Map<MusicFont, Map<String, StrokeDetection>> VERTICAL_STROKES = new ConcurrentHashMap<>();

	/**
	 * Whether this barline has no full-height vertical stroke (dashed/dotted
	 * "broken" bars): its ConnectBars continuation is drawn as repeated glyph tiles
	 * instead of a stretched glyph.
	 */
	public boolean isBrokenBarline(final double zoom) {
		return detectVerticalStrokes(zoom).broken();
	}

	/**
	 * X extents (pixels, relative to the glyph drawing origin) of the full-height
	 * vertical strokes of this barline — the parts a ConnectBars connector must
	 * prolong. Detected by rasterizing the glyph (with the same rendering hints as
	 * the live editor, so the extents match its antialiasing) and scanning for
	 * columns whose ink covers (nearly) the whole staff height, so repeat dots and
	 * gaps between thin/thick lines are excluded.
	 */
	public List<double[]> getVerticalStrokes(final double zoom) {
		final List<double[]> strokes = detectVerticalStrokes(zoom).strokes();
		if (!strokes.isEmpty()) {
			return strokes;
		}
		// no full-height strokes (dashed/dotted barlines): prolong a thin
		// line at the glyph origin
		final double pps = EditorUtils.getPixelsPerStaffSpace(musicFont, zoom);
		return List.<double[]>of(new double[] { 0, Math.max(1, 0.144 * pps) });
	}

	private StrokeDetection detectVerticalStrokes(final double zoom) {
		return VERTICAL_STROKES.computeIfAbsent(musicFont, f -> new ConcurrentHashMap<>())
				.computeIfAbsent(zoom + ":" + glyphs, g -> {
					final double pps = EditorUtils.getPixelsPerStaffSpace(musicFont, zoom);
					final int w = (int) (EditorUtils.getWidth(glyphs, musicFont, zoom) + .5) + 2;
					final int h = (int) (4 * pps + .5) + 2;
					if (w <= 0 || h <= 0) {
						return new StrokeDetection(glyphs.isEmpty(), List.of());
					}
					final BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
					final Graphics2D g2 = image.createGraphics();
					// same rendering hints as ScoreEditor.paintComponent
					g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
							java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
					g2.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING,
							java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
					g2.setRenderingHint(java.awt.RenderingHints.KEY_RENDERING,
							java.awt.RenderingHints.VALUE_RENDER_QUALITY);
					g2.setFont(musicFont.getFont(zoom));
					g2.drawString(glyphs, 1, (int) (1 + 4 * pps));
					g2.dispose();

					// columns are scanned in image coords; the glyph origin is at x = 1.
					// A stroke column is one whose LONGEST CONTIGUOUS ink run covers
					// (nearly) the whole staff height — the tolerance absorbs the
					// antialiased top/bottom edges, while repeat dots (short runs)
					// and dashed bars (1px gaps between tall dashes) stay far below
					// it.
					final int staffTop = 1;
					final int staffBottom = (int) (1 + 4 * pps);
					final int staffRows = staffBottom - staffTop + 1;
					final int minRunRows = staffRows * 9 / 10;
					final List<double[]> result = new ArrayList<>();
					int start = -1;
					for (int x = 0; x < w; x++) {
						int run = 0;
						int bestRun = 0;
						for (int y = staffTop; y <= staffBottom; y++) {
							if (image.getRGB(x, y) >>> 24 != 0) {
								run++;
								bestRun = Math.max(bestRun, run);
							} else {
								run = 0;
							}
						}
						final boolean full = bestRun >= minRunRows;
						if (full) {
							if (start < 0) {
								start = x;
							}
						} else if (start >= 0) {
							result.add(new double[] { start - 1, x - 1 });
							start = -1;
						}
					}
					if (start >= 0) {
						result.add(new double[] { start - 1, w - 1 });
					}
					return new StrokeDetection(result.isEmpty(), List.copyOf(result));
				});
	}

	/**
	 * The barline glyph string (a single SMuFL character).
	 */
	public String getGlyphString() {
		return glyphs;
	}

	@Override
	public double getPreferredWidth(final boolean viewerMode, final double zoom) {
		return !isVisible(viewerMode) ? 0 : EditorUtils.getWidth(glyphs, musicFont, zoom);
	}

	public static double staffHeightScale(final int lines) {
		return (lines - 1) / 4.0;
	}

	@Override
	public void draw(final Graphics2D g2, final double x, final double y, final boolean viewerMode, final double zoom,
			final ScoreDrawContext sdc) {
		if (!isVisible(viewerMode) || getStaff() != null && getStaff().getLines() == 0) {
			return;
		}

		final Color color = getColor();
		if (color != null) {
			// one of the highlight colors
			g2.setColor(color);
		}

		final int posx = (int) (x + .5);
		final int posy = (int) (y + .5);
		g2.setFont(musicFont.getFont(zoom));
		final double scaleY = staffHeightScale(getStaff() != null ? getStaff().getLines() : 5);
		if (scaleY == 1.0) {
			g2.drawString(glyphs, posx, posy);
		} else {
			final double pps = EditorUtils.getPixelsPerStaffSpace(musicFont, zoom);
			final double centerY = getStaff() != null ? getStaff().getStaffCenterY() : posy - 2 * pps;
			final Graphics2D bg = (Graphics2D) g2.create();
			try {
				// SMuFL staff and barline glyphs are centered on the geometric staff
				// center at two staff spaces above the drawing origin.
				bg.translate(posx, centerY);
				bg.scale(1.0, scaleY);
				bg.drawString(glyphs, 0, (int) (2 * pps + .5));
			} finally {
				bg.dispose();
			}
		}
	}

	@Override
	public String toString() {
		return "BarElement [musicFont=" + musicFont + ", glyphs=" + glyphs + ", toString()=" + super.toString() + "]";
	}

}
