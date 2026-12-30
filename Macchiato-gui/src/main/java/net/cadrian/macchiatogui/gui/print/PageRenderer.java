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

	private record SyntheticStaff(List<MusicalElement> elements, double width) {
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

		final Map<Integer, SyntheticStaff> syntheticByIndex = syntheticStarts(system, zoom);
		double maxStartWidth = 0.0;
		for (final SyntheticStaff synthetic : syntheticByIndex.values()) {
			maxStartWidth = Math.max(maxStartWidth, synthetic.width());
		}
		final double musicX = system.contentX() + maxStartWidth;
		final double contentRight = musicX + system.width();

		final ScoreDrawContext sdc = new ScoreDrawContext();
		final Set<PositionedMusicalElement> systemPositioned = positionedInSystem(system);
		sdc.setArcFilter(arc -> isInternalArc(arc, systemPositioned));

		final Graphics2D sg = (Graphics2D) g2.create();
		try {
			final double clipLeft = Math.min(system.contentX(), musicX) - zoom * 0.1;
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

			// Groupings (brace / bracket) and connected bars
			drawGroupings(sg, grouping, allStaves, system, zoom, musicX, systemPositioned);

			// Synthetic running clef/key/time at system start
			for (final PrintStaffLayout layout : system.staffLayouts()) {
				final SyntheticStaff synthetic = syntheticByIndex.get(layout.printedStaffIndex());
				if (synthetic == null || synthetic.elements().isEmpty()) {
					continue;
				}
				final StaffEditor staff = layout.staff();
				double x = system.contentX();
				final double ey = staff.getElementOriginY();
				for (final MusicalElement element : synthetic.elements()) {
					sg.setColor(staff.getColor());
					element.draw(sg, x, ey, true, zoom, sdc);
					x += element.getPreferredWidth(true, zoom) + zoom * 0.1;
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

	private static Map<Integer, SyntheticStaff> syntheticStarts(final PrintSystem system, final double zoom) {
		final Map<Integer, SyntheticStaff> result = new LinkedHashMap<>();
		final SystemStartState startState = system.pagedSystem().breakInfo().startState();
		if (startState == null) {
			return result;
		}
		final long startTick = system.startTick();
		for (final PrintStaffLayout layout : system.staffLayouts()) {
			final int index = layout.printedStaffIndex();
			if (index < 0 || index >= startState.staves().size()) {
				continue;
			}
			final StaffStartState state = startState.staves().get(index);
			final StaffEditor staff = layout.staff();
			final MusicFont musicFont = staff.getMusicFont();
			final List<MusicalElement> elements = new ArrayList<>();
			double width = 0.0;
			final ClefElement clefElement = new ClefElement(startTick, musicFont, state.clef(), false);
			clefElement.setStaff(staff);
			if (!state.clefAuthoredAtStart()) {
				elements.add(clefElement);
				width += clefElement.getPreferredWidth(true, zoom) + zoom * 0.1;
			}
			if (!state.keyAuthoredAtStart()) {
				final KeySignatureElement keyElement = new KeySignatureElement(startTick, musicFont,
						state.keySignature());
				keyElement.setStaff(staff);
				keyElement.setClef(clefElement);
				final double keyWidth = keyElement.getPreferredWidth(true, zoom);
				if (keyWidth > 0) {
					elements.add(keyElement);
					width += keyWidth + zoom * 0.1;
				}
			}
			if (startState.firstSystem() && !state.timeAuthoredAtStart()) {
				final TimeSignatureElement timeElement = new TimeSignatureElement(startTick, musicFont,
						state.timeSignature());
				timeElement.setStaff(staff);
				final double timeWidth = timeElement.getPreferredWidth(true, zoom);
				if (timeWidth > 0) {
					elements.add(timeElement);
					width += timeWidth + zoom * 0.1;
				}
			}
			if (!elements.isEmpty()) {
				result.put(index, new SyntheticStaff(elements, width));
			}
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
			final Set<PositionedMusicalElement> systemPositioned) {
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
		drawConnectBars(sg, grouping, staves, system, zoom, musicX);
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
			final List<StaffEditor> staves, final PrintSystem system, final double zoom, final double musicX) {
		final Map<StaffEditor, List<BarElement>> barsByStaff = new IdentityHashMap<>();
		for (final TimeSlice slice : system.pagedSystem().timeSlices()) {
			for (int i = 0; i < slice.getEventsCount(); i++) {
				final MusicalEvent event = slice.getEvent(i);
				if (event instanceof final BarElement bar && event.getStaff() != null) {
					barsByStaff.computeIfAbsent(event.getStaff(), s -> new ArrayList<>()).add(bar);
				}
			}
		}
		for (final StaffGrouping.Group group : grouping.getConnectBarsGroups()) {
			for (int k = group.firstStaff(); k < group.lastStaff() && k + 1 < staves.size(); k++) {
				final StaffEditor upper = staves.get(k);
				final StaffEditor lower = staves.get(k + 1);
				if (upper.isLayeredWithNext()) {
					continue;
				}
				final double y0 = upper.getStaffBottomY();
				final double y1 = lower.getStaffTopY();
				final List<BarElement> bars = barsByStaff.get(upper);
				if (bars == null) {
					continue;
				}
				g2.setColor(upper.getColor());
				for (final BarElement bar : bars) {
					final double x = musicX + bar.getPosition();
					final Stroke stroke = g2.getStroke();
					if (bar.isBrokenBarline(zoom)) {
						final double width = Math.max(1.0, zoom * 0.06);
						g2.setStroke(new BasicStroke((float) width, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f,
								new float[] { (float) (zoom * 0.12), (float) (zoom * 0.12) }, 0f));
					} else {
						g2.setStroke(new BasicStroke((float) Math.max(1.0, zoom * 0.08)));
					}
					g2.draw(new Line2D.Double(x, y0, x, y1));
					g2.setStroke(stroke);
				}
			}
		}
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
		final Font font = topStaff.getViewContext().getScoreFonts().getFont(FontStyle.STAFF_BOLD, 1.0, zoom);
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
		final double baseline = topStaff.getStaffTopY() - zoom * 0.25;
		final List<Measure> measures = system.pagedSystem().breakInfo().measures();
		double previousEnd = musicX;
		for (final Measure measure : measures) {
			final Double startPosition = barPositions.get(measure.startTick());
			final Double endPosition = barPositions.get(measure.endTick());
			final double start = startPosition == null ? previousEnd : startPosition;
			final double end = endPosition == null ? start + zoom : endPosition;
			previousEnd = end;
			if (!measure.hasNumber()) {
				continue;
			}
			final String text = Integer.toString(measure.measureNumber());
			final double center = (start + end) / 2.0;
			final double width = metrics.stringWidth(text);
			final int x = (int) Math.round(center - width / 2.0);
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
