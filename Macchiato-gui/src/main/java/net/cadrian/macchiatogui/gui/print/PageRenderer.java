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

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import net.cadrian.macchiatogui.context.Glyph;
import net.cadrian.macchiatogui.context.MusicFont;
import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.gui.editor.MusicalElement;
import net.cadrian.macchiatogui.gui.editor.MusicalEvent;
import net.cadrian.macchiatogui.gui.editor.ScoreDrawContext;
import net.cadrian.macchiatogui.gui.editor.ScoreFonts;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.gui.editor.StaffGrouping;
import net.cadrian.macchiatogui.gui.editor.element.BarElement;
import net.cadrian.macchiatogui.gui.editor.element.ClefElement;
import net.cadrian.macchiatogui.gui.editor.element.HairpinElement;
import net.cadrian.macchiatogui.gui.editor.element.KeySignatureElement;
import net.cadrian.macchiatogui.gui.editor.element.LyricSyllable;
import net.cadrian.macchiatogui.gui.editor.element.PositionedMusicalElement;
import net.cadrian.macchiatogui.gui.editor.element.SlurTieArc;
import net.cadrian.macchiatogui.gui.editor.element.TimeSignatureElement;
import net.cadrian.macchiatogui.gui.editor.layout.ScoreLayout;
import net.cadrian.macchiatogui.gui.editor.layout.TimeSlice;
import net.cadrian.macchiatogui.nwc.model.BarNumbers;
import net.cadrian.macchiatogui.nwc.model.BarStyle;
import net.cadrian.macchiatogui.nwc.model.FontStyle;
import net.cadrian.macchiatogui.nwc.model.Lyrics;
import net.cadrian.macchiatogui.nwc.model.LyricsAlignment;
import net.cadrian.macchiatogui.nwc.model.LyricsPlacement;

/**
 * Paints one composed print page in reader mode: white paper, black/print
 * colors, no editor overlays or theme backgrounds.
 */
public final class PageRenderer {

	private static final double BRACE_OUTER_GAP = 0.15;
	private static final double BRACE_MAX_WIDTH_SCALE = 2.0;
	private static final double BRACKET_INNER_GAP = 0.15;
	private static final double BRACKET_TERMINAL_HEIGHT = 1.18;
	private static final double GROUP_SYMBOL_LINE_WIDTH = 0.16;
	private static final double CONNECTOR_OVERLAP = 2.0;

	private record BarAt(BarElement bar, double x) {
	}

	private PageRenderer() {
		// utility class
	}

	public static void paintPage(final Graphics2D graphics, final PrintPage page, final PrintSettings settings) {
		final Graphics2D g2 = (Graphics2D) graphics.create();
		try {
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
			final int pageWidth = (int) Math.ceil(page.width());
			final int pageHeight = (int) Math.ceil(page.height());
			g2.setColor(Color.WHITE);
			g2.fillRect(0, 0, pageWidth, pageHeight);
			g2.clipRect(0, 0, pageWidth, pageHeight);

			final double zoom = settings.getStaffZoom();
			final ScoreFonts fallbackFonts = new ScoreFonts(settings.getPageSetup());
			final List<StaffEditor> allStaves = pageStaves(page);
			final StaffGrouping grouping = allStaves.isEmpty() ? StaffGrouping.compute(List.of())
					: StaffGrouping.compute(allStaves);
			final ScoreFonts fonts = allStaves.isEmpty() ? fallbackFonts
					: allStaves.get(0).getViewContext().getScoreFonts();

			final List<PrintSystem> systems = page.systems();
			for (final PrintSystem system : systems) {
				paintSystem(g2, page, system, settings, zoom, allStaves, grouping);
			}
			paintSeparators(g2, page, zoom);
			paintTextBlocks(g2, page, fonts, zoom);
		} finally {
			g2.dispose();
		}
	}

	private static void paintSystem(final Graphics2D g2, final PrintPage page, final PrintSystem system,
			final PrintSettings settings, final double zoom, final List<StaffEditor> allStaves,
			final StaffGrouping grouping) {
		if (system.staffLayouts().isEmpty()) {
			return;
		}
		final Map<Integer, PrintStaffLayout> layoutByIndex = new HashMap<>();
		final Map<StaffEditor, PrintStaffLayout> layoutByStaff = new IdentityHashMap<>();
		for (final PrintStaffLayout layout : system.staffLayouts()) {
			layoutByIndex.put(layout.printedStaffIndex(), layout);
			layoutByStaff.put(layout.staff(), layout);
			layout.staff().setX(0);
			layout.staff().setY(layout.y());
			layout.staff().setHeight((int) Math.round(layout.height()));
		}

		final SystemStartElements.Starts synthetic = SystemStartElements.build(
				systemStaffList(system), system.pagedSystem().breakInfo().startState(), system.startTick(), zoom,
				system.pagedSystem().openRepeatAtStart());
		final double maxStartWidth = synthetic.maxWidth();
		final double musicX = system.contentX() + maxStartWidth;
		final double contentRight = system.contentX() + system.width();
		final Map<StaffEditor, List<BarAt>> syntheticBars = syntheticBars(system, synthetic, musicX, zoom);

		final ScoreDrawContext sdc = new ScoreDrawContext();
		final Set<PositionedMusicalElement> systemPositioned = positionedInSystem(system);
		sdc.setArcFilter(arc -> isInternalArc(arc, systemPositioned));

		final Graphics2D sg = (Graphics2D) g2.create();
		try {
			final double clipLeft = Math.max(0.0, page.contentBox().x() - zoom * 0.1);
			final double clipWidth = Math.max(1.0, contentRight - clipLeft + zoom * 0.2);
			sg.clip(new Rectangle2D.Double(clipLeft, system.y() - zoom * 0.25, clipWidth,
					system.height() + zoom * 0.5));
			sg.setStroke(new BasicStroke((float) (zoom / 33.0), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
					1.0f));

			// Staff lines
			for (final PrintStaffLayout layout : system.staffLayouts()) {
				final StaffEditor staff = layout.staff();
				drawStaffLines(sg, staff, zoom, system.contentX(), contentRight);
				staff.setWidth((int) Math.ceil(contentRight - system.contentX()));
			}

			// Bare single barline on the far left of every system
			drawBareSystemBarline(sg, grouping, allStaves, system.contentX(), zoom, allStaves.get(0).getMusicFont());

			// Groupings (brace / bracket) and connected bars
			drawGroupings(sg, grouping, allStaves, system, zoom, musicX, systemPositioned, syntheticBars);

			// Synthetic running clef/key/time (and deferred open repeat) at system start
			for (final PrintStaffLayout layout : system.staffLayouts()) {
				final List<MusicalElement> syntheticElements = synthetic.elementsByStaff()
						.get(layout.printedStaffIndex());
				if (syntheticElements == null || syntheticElements.isEmpty()) {
					continue;
				}
				final StaffEditor staff = layout.staff();
				double x = system.contentX();
				final double ey = staff.getElementOriginY();
				for (final MusicalElement element : syntheticElements) {
					sg.setColor(staff.getColor());
					if (element instanceof final BarElement bar) {
						final double barWidth = bar.getPreferredWidth(true, zoom);
						bar.draw(sg, musicX - barWidth, ey, true, zoom, sdc);
					} else {
						element.draw(sg, x, ey, true, zoom, sdc);
						x += element.getPreferredWidth(true, zoom) + zoom * 0.1;
					}
				}
			}

			// Events
			final Map<StaffEditor, List<PositionedMusicalElement>> positionedByStaff = new IdentityHashMap<>();
			for (final TimeSlice slice : system.pagedSystem().timeSlices()) {
				for (int i = 0; i < slice.getEventsCount(); i++) {
					final MusicalEvent event = slice.getEvent(i);
					final StaffEditor staff = event.getStaff();
					if (staff == null || !layoutByStaff.containsKey(staff)) {
						continue;
					}
					if (isDeferredOpenRepeat(system, event)) {
						continue;
					}
					final double ex = musicX + event.getPosition();
					final double ey = staff.getElementOriginY();
					if (event instanceof final MusicalElement element) {
						sg.setColor(staff.getColor());
						element.draw(sg, ex, ey, true, zoom, sdc);
					}
					if (event instanceof final PositionedMusicalElement positioned) {
						positionedByStaff.computeIfAbsent(positioned.getStaff(), s -> new ArrayList<>()).add(positioned);
					}
				}
			}

			if (system.pagedSystem().openRepeatDeferredAtEnd()) {
				final MusicFont musicFont = allStaves.get(0).getMusicFont();
				final String singleGlyph = BarElement.getGlyphs(BarStyle.SINGLE, musicFont);
				final double singleWidth = EditorUtils.getWidth(singleGlyph, musicFont, zoom);
				drawBareSystemBarline(sg, grouping, allStaves, contentRight - singleWidth, zoom, musicFont);
			}

			// Hairpins and lyrics
			for (final PrintStaffLayout layout : system.staffLayouts()) {
				final StaffEditor staff = layout.staff();
				sg.setColor(staff.getColor());
				for (final HairpinElement hairpin : staff.getHairpins()) {
					if (systemPositioned.contains(hairpin.getFirst()) && systemPositioned.contains(hairpin.getLast())) {
						hairpin.draw(sg, musicX, staff.getElementOriginY(), zoom);
					}
				}
				drawLyrics(sg, staff, positionedByStaff.get(staff), system, musicX, zoom);
			}

			// Cross-system continuation stubs
			drawArcStubs(sg, systemPositioned, system, musicX, contentRight, layoutByStaff, zoom);
		} finally {
			sg.dispose();
		}

		paintBarNumbers(g2, system, layoutByIndex, zoom, musicX, settings.getPageSetup().getBarNumbers());
	}

	private static List<StaffEditor> pageStaves(final PrintPage page) {
		if (page.systems().isEmpty()) {
			return List.of();
		}
		final List<StaffEditor> result = new ArrayList<>();
		for (final PrintStaffLayout layout : page.systems().get(0).staffLayouts()) {
			result.add(layout.staff());
		}
		return result;
	}

	private static List<StaffEditor> systemStaffList(final PrintSystem system) {
		final List<StaffEditor> result = new ArrayList<>(system.staffLayouts().size());
		for (final PrintStaffLayout layout : system.staffLayouts()) {
			result.add(layout.staff());
		}
		return result;
	}

	private static Set<PositionedMusicalElement> positionedInSystem(final PrintSystem system) {
		final Set<PositionedMusicalElement> result = Collections.newSetFromMap(new IdentityHashMap<>());
		for (final TimeSlice slice : system.pagedSystem().timeSlices()) {
			for (int i = 0; i < slice.getEventsCount(); i++) {
				if (slice.getEvent(i) instanceof final PositionedMusicalElement positioned) {
					result.add(positioned);
				}
			}
		}
		return result;
	}

	private static boolean isInternalArc(final SlurTieArc arc, final Set<PositionedMusicalElement> systemElements) {
		final List<PositionedMusicalElement> chain = arc.getChainElements();
		if (chain.isEmpty()) {
			return false;
		}
		final PositionedMusicalElement source = arc.getSource();
		final PositionedMusicalElement target = chain.get(chain.size() - 1);
		return systemElements.contains(source) && systemElements.contains(target);
	}

	private static void drawStaffLines(final Graphics2D g2, final StaffEditor staff, final double zoom,
			final double left, final double right) {
		final MusicFont musicFont = staff.getMusicFont();
		g2.setFont(musicFont.getFont(zoom));
		g2.setColor(staff.getColor());
		final String glyph = Character.toString(musicFont.getGlyph(staff.getStaffGlyphName()).getCharacter());
		final double dx = EditorUtils.getWidth(glyph, musicFont, zoom) - 1;
		if (dx <= 0) {
			return;
		}
		final double y = staff.getStaffOriginY();
		double x = left;
		while (x < right - dx) {
			g2.drawString(glyph, (int) (x + .5), (int) (y + .5));
			x += dx;
		}
		final double last = right - dx;
		if (last >= left) {
			g2.drawString(glyph, (int) (last + .5), (int) (y + .5));
		}
	}

	private static void drawGroupings(final Graphics2D sg, final StaffGrouping grouping, final List<StaffEditor> staves,
			final PrintSystem system, final double zoom, final double musicX,
			final Set<PositionedMusicalElement> systemPositioned, final Map<StaffEditor, List<BarAt>> syntheticBars) {
		if (grouping == null || grouping.isEmpty() || staves.isEmpty()) {
			return;
		}
		final MusicFont musicFont = staves.get(0).getMusicFont();
		final double pps = EditorUtils.getPixelsPerStaffSpace(musicFont, zoom);
		final double contentStart = system.contentX();
		final double columnWidth = ScoreLayout.GROUP_COLUMN_WIDTH * pps;
		sg.setFont(musicFont.getFont(zoom));
		for (final StaffGrouping.Group group : grouping.getBraceGroups()) {
			drawBrace(sg, musicFont, zoom, pps, contentStart, columnWidth, staves, group);
		}
		for (final StaffGrouping.Group group : grouping.getBracketGroups()) {
			drawBracket(sg, musicFont, pps, contentStart, columnWidth, staves, group);
		}
		drawConnectBars(sg, grouping, staves, system, zoom, musicX, syntheticBars);
	}

	private static double groupTopY(final List<StaffEditor> staves, final StaffGrouping.Group group) {
		double topY = Double.MAX_VALUE;
		for (int k = group.firstStaff(); k <= group.lastStaff() && k < staves.size(); k++) {
			topY = Math.min(topY, staves.get(k).getStaffTopY());
		}
		return topY;
	}

	private static double groupBottomY(final List<StaffEditor> staves, final StaffGrouping.Group group) {
		double bottomY = Double.NEGATIVE_INFINITY;
		for (int k = group.firstStaff(); k <= group.lastStaff() && k < staves.size(); k++) {
			bottomY = Math.max(bottomY, staves.get(k).getStaffBottomY());
		}
		return bottomY;
	}

	private static void drawBrace(final Graphics2D g2, final MusicFont musicFont, final double zoom, final double pps,
			final double contentStart, final double columnWidth, final List<StaffEditor> staves,
			final StaffGrouping.Group group) {
		final double topY = groupTopY(staves, group);
		final double bottomY = groupBottomY(staves, group);
		final Glyph braceGlyph = musicFont.getGlyph("brace");
		final String brace = Character.toString(braceGlyph.getCharacter());
		final double naturalHeight = 4 * pps;
		final double scaleY = (bottomY - topY) / naturalHeight;
		final double scaleX = Math.min(scaleY, BRACE_MAX_WIDTH_SCALE);
		final double advance = EditorUtils.getWidth(brace, musicFont, zoom) * scaleX;
		final double columnInnerEdge = contentStart - (group.column() - 1) * columnWidth;
		final double braceX = columnInnerEdge - BRACE_OUTER_GAP * pps - advance;
		final Graphics2D bg = (Graphics2D) g2.create();
		try {
			bg.setColor(PrintColorPalette.INK);
			final AffineTransform at = new AffineTransform();
			at.translate(braceX, bottomY);
			at.scale(scaleX, scaleY);
			bg.transform(at);
			bg.drawString(brace, 0, 0);
		} finally {
			bg.dispose();
		}
	}

	private static void drawBracket(final Graphics2D g2, final MusicFont musicFont, final double pps,
			final double contentStart, final double columnWidth, final List<StaffEditor> staves,
			final StaffGrouping.Group group) {
		final double topY = groupTopY(staves, group);
		final double bottomY = groupBottomY(staves, group);
		final double columnOuterEdge = contentStart - group.column() * columnWidth;
		final double stemX = columnOuterEdge + BRACKET_INNER_GAP * pps;
		g2.setColor(PrintColorPalette.INK);
		g2.drawString(Character.toString(musicFont.getGlyph("bracketTop").getCharacter()), (int) (stemX + .5),
				(int) (topY + BRACKET_TERMINAL_HEIGHT * pps + .5));
		g2.drawString(Character.toString(musicFont.getGlyph("bracketBottom").getCharacter()), (int) (stemX + .5),
				(int) (bottomY - BRACKET_TERMINAL_HEIGHT * pps + .5));
		final Stroke stroke = g2.getStroke();
		g2.setStroke(new BasicStroke((float) (GROUP_SYMBOL_LINE_WIDTH * pps)));
		g2.draw(new Line2D.Double(stemX, topY, stemX, bottomY));
		g2.setStroke(stroke);
	}

	private static void drawConnectBars(final Graphics2D g2, final StaffGrouping grouping,
			final List<StaffEditor> staves, final PrintSystem system, final double zoom, final double musicX,
			final Map<StaffEditor, List<BarAt>> syntheticBars) {
		if (staves.isEmpty()) {
			return;
		}
		final MusicFont musicFont = staves.get(0).getMusicFont();
		final double pps = EditorUtils.getPixelsPerStaffSpace(musicFont, zoom);
		final Map<StaffEditor, List<BarAt>> barsByStaff = new IdentityHashMap<>();
		for (final TimeSlice slice : system.pagedSystem().timeSlices()) {
			for (int i = 0; i < slice.getEventsCount(); i++) {
				final MusicalEvent event = slice.getEvent(i);
				if (event instanceof final BarElement bar && event.getStaff() != null
						&& !isDeferredOpenRepeat(system, event)) {
					barsByStaff.computeIfAbsent(event.getStaff(), s -> new ArrayList<>())
							.add(new BarAt(bar, musicX + bar.getPosition()));
				}
			}
		}
		for (final Map.Entry<StaffEditor, List<BarAt>> extra : syntheticBars.entrySet()) {
			barsByStaff.computeIfAbsent(extra.getKey(), s -> new ArrayList<>()).addAll(extra.getValue());
		}
		final Rectangle clip = g2.getClipBounds();
		g2.setFont(musicFont.getFont(zoom));
		for (final StaffGrouping.Group group : grouping.getConnectBarsGroups()) {
			for (int k = group.firstStaff(); k < group.lastStaff() && k + 1 < staves.size(); k++) {
				final StaffEditor upper = staves.get(k);
				final StaffEditor lower = staves.get(k + 1);
				if (upper.isLayeredWithNext()) {
					continue;
				}
				final double y0 = upper.getStaffBottomY();
				final double y1 = lower.getStaffTopY();
				if (clip != null && (y1 < clip.y || y0 > clip.y + clip.height)) {
					continue;
				}
				final List<BarAt> bars = barsByStaff.get(upper);
				if (bars == null) {
					continue;
				}
				for (final BarAt barAt : bars) {
					final BarElement bar = barAt.bar();
					final Color baseColor = upper.getColor();
					final Color color = bar.getColor() == null ? baseColor : bar.getColor();
					g2.setColor(color);
					final double posx = barAt.x();
					if (bar.isBrokenBarline(zoom)) {
						final double naturalTileHeight = 4 * pps;
						final double tileScaleY = BarElement.staffHeightScale(upper.getLines());
						final double tileHeight = naturalTileHeight * tileScaleY;
						final double anchorBaseline = (int) (y0 + .5);
						final double advance = EditorUtils.getWidth(bar.getGlyphString(), musicFont, zoom);
						if (!horizontalClipIntersects(clip, posx, posx + advance)) {
							continue;
						}
						final Graphics2D bg = (Graphics2D) g2.create();
						try {
							bg.clip(new Rectangle2D.Double(posx, y0 - CONNECTOR_OVERLAP, advance,
									y1 - y0 + 2 * CONNECTOR_OVERLAP));
							bg.setFont(musicFont.getFont(zoom));
							for (double baseline = anchorBaseline; baseline < y1 + tileHeight;
									baseline += tileHeight) {
								if (tileScaleY == 1.0) {
									bg.drawString(bar.getGlyphString(), (int) (posx + .5), (int) (baseline + .5));
								} else {
									final Graphics2D tile = (Graphics2D) bg.create();
									try {
										tile.translate(posx, baseline - tileHeight / 2.0);
										tile.scale(1.0, tileScaleY);
										tile.drawString(bar.getGlyphString(), 0, (int) (2 * pps + .5));
									} finally {
										tile.dispose();
									}
								}
							}
						} finally {
							bg.dispose();
						}
					} else {
						final double spanTop = upper.getStaffTopY();
						final double spanBottom = lower.getStaffBottomY();
						final double scaleY = (spanBottom - spanTop) / (4 * pps);
						for (final double[] stroke : bar.getVerticalStrokes(zoom)) {
							final double sx = posx + stroke[0];
							final double sw = stroke[1] - stroke[0];
							if (!horizontalClipIntersects(clip, sx, sx + sw)) {
								continue;
							}
							final Graphics2D bg = (Graphics2D) g2.create();
							try {
								bg.clip(new Rectangle2D.Double(sx, y0 - CONNECTOR_OVERLAP, sw,
										y1 - y0 + 2 * CONNECTOR_OVERLAP));
								final AffineTransform at = new AffineTransform();
								at.translate(posx, spanBottom);
								at.scale(1, scaleY);
								bg.transform(at);
								bg.setFont(musicFont.getFont(zoom));
								bg.drawString(bar.getGlyphString(), 0, 0);
							} finally {
								bg.dispose();
							}
						}
					}
				}
			}
		}
	}

	private static Map<StaffEditor, List<BarAt>> syntheticBars(final PrintSystem system,
			final SystemStartElements.Starts synthetic, final double musicX, final double zoom) {
		final Map<StaffEditor, List<BarAt>> result = new IdentityHashMap<>();
		for (final PrintStaffLayout layout : system.staffLayouts()) {
			final List<MusicalElement> elements = synthetic.elementsByStaff().get(layout.printedStaffIndex());
			if (elements == null) {
				continue;
			}
			for (final MusicalElement element : elements) {
				if (element instanceof final BarElement bar) {
					final double barWidth = bar.getPreferredWidth(true, zoom);
					result.computeIfAbsent(layout.staff(), s -> new ArrayList<>())
							.add(new BarAt(bar, musicX - barWidth));
				}
			}
		}
		return result;
	}

	private static boolean isDeferredOpenRepeat(final PrintSystem system, final MusicalEvent event) {
		return system.pagedSystem().openRepeatDeferredAtEnd() && event instanceof final BarElement bar
				&& bar.getStartTime() == system.endTick() && bar.getModelElement() != null
				&& PagedScoreLayout.isOpenRepeat(bar.getModelElement().getStyle());
	}

	private static void drawBareSystemBarline(final Graphics2D g2, final StaffGrouping grouping,
			final List<StaffEditor> staves, final double x, final double zoom, final MusicFont musicFont) {
		if (staves.isEmpty()) {
			return;
		}
		final String glyph = BarElement.getGlyphs(BarStyle.SINGLE, musicFont);
		if (glyph.isEmpty()) {
			return;
		}
		final double pps = EditorUtils.getPixelsPerStaffSpace(musicFont, zoom);
		final boolean[] covered = new boolean[staves.size()];
		if (grouping != null) {
			for (final StaffGrouping.Group group : grouping.getConnectBarsGroups()) {
				if (group.lastStaff() <= group.firstStaff()) {
					continue;
				}
				drawBarSpan(g2, musicFont, zoom, glyph, x, groupTopY(staves, group), groupBottomY(staves, group), pps,
						staves.get(group.firstStaff()).getColor());
				for (int k = group.firstStaff(); k <= group.lastStaff() && k < staves.size(); k++) {
					covered[k] = true;
				}
			}
		}
		for (int k = 0; k < staves.size(); k++) {
			if (!covered[k]) {
				final StaffEditor staff = staves.get(k);
				drawBarSpan(g2, musicFont, zoom, glyph, x, staff.getStaffTopY(), staff.getStaffBottomY(), pps,
						staff.getColor());
			}
		}
	}

	private static void drawBarSpan(final Graphics2D g2, final MusicFont musicFont, final double zoom,
			final String glyph, final double x, final double topY, final double bottomY, final double pps,
			final Color color) {
		if (bottomY <= topY) {
			return;
		}
		final Graphics2D bg = (Graphics2D) g2.create();
		try {
			bg.setColor(color == null ? PrintColorPalette.INK : color);
			bg.setFont(musicFont.getFont(zoom));
			final AffineTransform at = new AffineTransform();
			at.translate(x, bottomY);
			at.scale(1, (bottomY - topY) / (4 * pps));
			bg.transform(at);
			bg.drawString(glyph, 0, 0);
		} finally {
			bg.dispose();
		}
	}

	private static boolean horizontalClipIntersects(final Rectangle clip, final double x0, final double x1) {
		return clip == null || (x1 >= clip.x && x0 <= clip.x + clip.width);
	}

	private static void drawLyrics(final Graphics2D g2, final StaffEditor staff,
			final List<PositionedMusicalElement> positionedElements, final PrintSystem system, final double musicX,
			final double zoom) {
		final Lyrics lyrics = staff.getLyrics();
		if (lyrics == null || lyrics.getLyricsCount() == 0 || positionedElements == null
				|| positionedElements.isEmpty()) {
			return;
		}
		final Font font = staff.getViewContext().getScoreFonts().getFont(FontStyle.STAFF_LYRIC, 1.0, zoom);
		final FontMetrics metrics = g2.getFontMetrics(font);
		final double lineHeight = metrics.getAscent() + metrics.getDescent() + zoom * 0.15;
		final double gap = zoom * 0.2;
		final double hyphenGap = zoom * 0.05;
		final double offset = -EditorUtils.getPosition(lyrics.getOffset(), staff.getMusicFont(), zoom);
		final boolean top = lyrics.getPlacement() == LyricsPlacement.TOP;
		final boolean startAlignment = lyrics.getAlignment() == LyricsAlignment.START;
		final boolean declaredBoundaries = staff.getBoundaryTop() != 0 || staff.getBoundaryBottom() != 0;
		final double boundaryTop;
		final double boundaryBottom;
		if (declaredBoundaries) {
			boundaryTop = staff.getY() + staff.getLyricsTopExtraHeight(zoom);
			boundaryBottom = staff.getY() + staff.getHeight() - staff.getLyricsBottomExtraHeight(zoom);
		} else {
			boundaryTop = staff.getStaffTopY();
			boundaryBottom = staff.getStaffBottomY();
		}
		record Draw(String text, double x, double baseline, boolean hyphenAfter, int line) {
		}
		final List<Draw> draws = new ArrayList<>();
		g2.setFont(font);
		g2.setColor(staff.getColor());
		for (final PositionedMusicalElement positioned : positionedElements) {
			for (final LyricSyllable syllable : positioned.getLyrics()) {
				if (syllable.skip() || syllable.text().isBlank()) {
					continue;
				}
				final double anchorX = musicX + positioned.getPosition();
				final double centerX = anchorX + positioned.getNotationWidth(true, zoom) / 2.0;
				final double textWidth = metrics.stringWidth(syllable.text());
				final double x = startAlignment ? anchorX : centerX - textWidth / 2.0;
				final double baseline;
				if (declaredBoundaries) {
					baseline = top ? boundaryTop - offset - syllable.line() * lineHeight
							: boundaryBottom + offset + syllable.line() * lineHeight;
				} else {
					baseline = top
							? boundaryTop - offset - metrics.getDescent() - gap - syllable.line() * lineHeight
							: boundaryBottom + offset + metrics.getAscent() + gap + syllable.line() * lineHeight;
				}
				draws.add(new Draw(syllable.text(), x, baseline, syllable.hyphenAfter(), syllable.line()));
			}
		}
		for (int i = 0; i < draws.size(); i++) {
			final Draw draw = draws.get(i);
			final double textWidth = metrics.stringWidth(draw.text());
			g2.drawString(draw.text(), (float) (draw.x() + .5), (float) (draw.baseline() + .5));
			if (draw.hyphenAfter()) {
				final double currentRight = draw.x() + textWidth;
				double nextLeft = currentRight + zoom * 0.4;
				for (int j = i + 1; j < draws.size(); j++) {
					final Draw candidate = draws.get(j);
					if (candidate.line() == draw.line() && candidate.x() > draw.x()) {
						nextLeft = candidate.x();
						break;
					}
				}
				final double hyphenWidth = metrics.stringWidth("-");
				final double hyphenX = Math.max(currentRight + hyphenGap,
						currentRight + (nextLeft - currentRight - hyphenWidth) / 2.0);
				g2.drawString("-", (float) (hyphenX + .5), (float) (draw.baseline() + .5));
			}
		}
	}

	private static void drawArcStubs(final Graphics2D g2, final Set<PositionedMusicalElement> systemElements,
			final PrintSystem system, final double musicX, final double contentRight,
			final Map<StaffEditor, PrintStaffLayout> layoutByStaff, final double zoom) {
		final double edgeSpan = zoom * 0.6;
		final double curve = zoom * 0.25;
		for (final PositionedMusicalElement positioned : systemElements) {
			for (final SlurTieArc arc : positioned.getOutgoingSlurTies()) {
				final List<PositionedMusicalElement> chain = arc.getChainElements();
				if (chain.isEmpty()) {
					continue;
				}
				final PositionedMusicalElement target = chain.get(chain.size() - 1);
				if (!systemElements.contains(target)) {
					final PrintStaffLayout layout = layoutByStaff.get(positioned.getStaff());
					if (layout != null) {
						final double cy = layout.staff().getStaffCenterY();
						drawStub(g2, contentRight - edgeSpan, cy, contentRight, cy, curve, layout.staff().getColor());
					}
				}
			}
			for (final SlurTieArc arc : positioned.getIncomingSlurTies()) {
				final PositionedMusicalElement source = arc.getSource();
				if (!systemElements.contains(source)) {
					final PrintStaffLayout layout = layoutByStaff.get(positioned.getStaff());
					if (layout != null) {
						final double cy = layout.staff().getStaffCenterY();
						drawStub(g2, system.contentX(), cy, system.contentX() + edgeSpan, cy, curve,
								layout.staff().getColor());
					}
				}
			}
		}
	}

	private static void drawStub(final Graphics2D g2, final double x0, final double y0, final double x1,
			final double y1, final double curve, final Color color) {
		final Path2D path = new Path2D.Double();
		path.moveTo(x0, y0);
		path.quadTo((x0 + x1) / 2.0, Math.min(y0, y1) - curve, x1, y1);
		g2.setColor(color == null ? PrintColorPalette.INK : color);
		g2.draw(path);
	}

	private static void paintBarNumbers(final Graphics2D g2, final PrintSystem system,
			final Map<Integer, PrintStaffLayout> layoutByIndex, final double zoom, final double musicX,
			final BarNumbers style) {
		if (style == null || style == BarNumbers.NONE || layoutByIndex.isEmpty()) {
			return;
		}
		final PrintStaffLayout top = layoutByIndex.get(layoutByIndex.keySet().stream().min(Integer::compareTo).get());
		if (top == null) {
			return;
		}
		final StaffEditor topStaff = top.staff();
		final Font font = topStaff.getViewContext().getScoreFonts().getFont(FontStyle.PAGE_SMALL_TEXT, 1.0, zoom);
		g2.setFont(font);
		final FontMetrics metrics = g2.getFontMetrics(font);
		final Map<Long, Double> barPositions = new TreeMap<>();
		for (final TimeSlice slice : system.pagedSystem().timeSlices()) {
			for (int i = 0; i < slice.getEventsCount(); i++) {
				final MusicalEvent event = slice.getEvent(i);
				if (event instanceof final BarElement bar && event.getStaff() == topStaff) {
					barPositions.merge(bar.getStartTime(), musicX + bar.getPosition(), Math::min);
				}
			}
		}
		final double baseline = topStaff.getStaffTopY() - zoom * 0.25 - metrics.getDescent();
		final List<Measure> measures = system.pagedSystem().breakInfo().measures();
		double previousEnd = system.contentX();
		for (int mi = 0; mi < measures.size(); mi++) {
			final Measure measure = measures.get(mi);
			final Double startPosition = barPositions.get(measure.startTick());
			final Double endPosition = barPositions.get(measure.endTick());
			final double start = mi == 0 ? system.contentX()
					: startPosition == null ? previousEnd : startPosition;
			final double end = endPosition == null ? start + zoom : endPosition;
			previousEnd = end;
			if (!measure.hasNumber()) {
				continue;
			}
			final String text = Integer.toString(measure.measureNumber());
			final double width = metrics.stringWidth(text);
			final int x = (int) Math.round(start - width / 2.0);
			final int y = (int) Math.round(baseline);
			g2.setColor(topStaff.getColor());
			g2.drawString(text, x, y);
			final int textHeight = metrics.getAscent() + metrics.getDescent();
			if (style == BarNumbers.CIRCLED) {
				g2.drawOval(x - 2, y - textHeight, (int) width + 4, textHeight + 2);
			} else if (style == BarNumbers.BOXED) {
				g2.drawRect(x - 2, y - textHeight, (int) width + 4, textHeight + 2);
			}
		}
	}

	private static void paintSeparators(final Graphics2D g2, final PrintPage page, final double zoom) {
		final List<PrintSystem> systems = page.systems();
		g2.setColor(PrintColorPalette.INK);
		for (int i = 0; i + 1 < systems.size(); i++) {
			final PrintSystem current = systems.get(i);
			if (!current.separatorAfter()) {
				continue;
			}
			final PrintSystem next = systems.get(i + 1);
			final double y = (current.y() + current.height() + next.y()) / 2.0;
			final double x0 = current.contentX();
			final double x1 = current.contentX() + current.width();
			final Stroke stroke = g2.getStroke();
			g2.setStroke(new BasicStroke((float) Math.max(1.0, zoom / 42.0)));
			g2.draw(new Line2D.Double(x0, y, x1, y));
			g2.setStroke(stroke);
		}
	}

	private static void paintTextBlocks(final Graphics2D g2, final PrintPage page, final ScoreFonts fonts,
			final double zoom) {
		g2.setColor(PrintColorPalette.INK);
		for (final PrintTextBlock block : page.textBlocks()) {
			final Font font = fonts.getFont(block.fontStyle(), block.scale(), zoom);
			g2.setFont(font);
			final double width = g2.getFontMetrics(font).stringWidth(block.text());
			final double x;
			switch (block.anchor()) {
			case CENTER -> x = block.x() - width / 2.0;
			case RIGHT -> x = block.x() - width;
			default -> x = block.x();
			}
			g2.drawString(block.text(), (float) (x + .5), (float) (block.baseline() + .5));
		}
	}

}
