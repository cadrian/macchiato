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

import java.awt.FontMetrics;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.gui.editor.EditorUtils;
import net.cadrian.macchiatogui.gui.editor.StaffEditor;
import net.cadrian.macchiatogui.gui.editor.StaffGrouping;
import net.cadrian.macchiatogui.gui.editor.layout.ScoreLayout;
import net.cadrian.macchiatogui.nwc.model.FontStyle;
import net.cadrian.macchiatogui.nwc.model.PageSetup;
import net.cadrian.macchiatogui.nwc.model.SongInfo;
import net.cadrian.macchiatogui.nwc.model.StaffLabels;

/**
 * Stacks printed systems into pages with title block, page numbers, staff
 * labels, separators, vertical justification, and cursor-tick page lookup.
 */
public final class PageComposer {

	private static final Logger LOGGER = LoggerFactory.getLogger(PageComposer.class);

	public static final double SYSTEM_GAP_FACTOR = 1.0;
	private static final double EPSILON = 0.01;

	private record StaffBandEntry(StaffEditor staff, double yOffset, int height) {
	}

	private record SystemBands(List<StaffBandEntry> entries, double height) {
		private SystemBands {
			entries = List.copyOf(entries);
		}
	}

	private static final class PlacedSystem {
		final PagedSystem pagedSystem;
		final SystemBands bands;
		double y;

		PlacedSystem(final PagedSystem pagedSystem, final SystemBands bands, final double y) {
			this.pagedSystem = pagedSystem;
			this.bands = bands;
			this.y = y;
		}
	}

	private static final class PageBuilder {
		final int pageNumber;
		final PageBox contentBox;
		final double width;
		final double height;
		final double effectiveTop;
		final double effectiveBottom;
		final List<PrintTextBlock> fixedBlocks;
		final List<PlacedSystem> systems = new ArrayList<>();
		double cursorY;

		PageBuilder(final int pageNumber, final PageBox contentBox, final double width, final double height,
				final double effectiveTop, final double effectiveBottom, final List<PrintTextBlock> fixedBlocks) {
			this.pageNumber = pageNumber;
			this.contentBox = contentBox;
			this.width = width;
			this.height = height;
			this.effectiveTop = effectiveTop;
			this.effectiveBottom = effectiveBottom;
			this.fixedBlocks = fixedBlocks;
			cursorY = effectiveTop;
		}

		boolean hasSystems() {
			return !systems.isEmpty();
		}
	}

	private PageComposer() {
		// utility class
	}

	public static PrintDocument compose(final PrintView view, final MeasureIndex measureIndex,
			final PrintSettings settings) {
		return compose(view, settings, PagedScoreLayout.layout(view, measureIndex, settings));
	}

	public static PrintDocument compose(final PrintView view, final PrintSettings settings,
			final PagedScoreLayout.Result pagedLayout) {
		final PageSetup pageSetup = settings.getPageSetup();
		final double zoom = settings.getStaffZoom();
		final double gap = zoom * SYSTEM_GAP_FACTOR;
		final List<PagedSystem> pagedSystems = pagedLayout.systems();
		final PrintBoundaries boundaries = PrintBoundaries.inspect(view, zoom);
		final List<Map<Integer, PrintBoundaries.BoundaryOffsets>> offsetsBySystem = boundaries
				.effectiveOffsets(pagedLayout.breakResult().systems(), view.getStaves());
		final List<SystemBands> systemBands = new ArrayList<>(pagedSystems.size());
		for (int systemIndex = 0; systemIndex < pagedSystems.size(); systemIndex++) {
			final PagedSystem pagedSystem = pagedSystems.get(systemIndex);
			systemBands.add(computeSystemBands(pagedSystem.staves(), zoom,
					offsetsBySystem.get(pagedSystem.breakInfo().index())));
		}

		final List<PageBuilder> pages = new ArrayList<>();
		PageBuilder current = createPage(1, pageSetup, view, settings, zoom);
		pages.add(current);
		for (int i = 0; i < pagedSystems.size(); i++) {
			final PagedSystem pagedSystem = pagedSystems.get(i);
			final SystemBands bands = systemBands.get(i);
			final double availableHeight = current.effectiveBottom - current.effectiveTop;
			if (current.hasSystems() && (pagedSystem.breakInfo().startNewPage()
					|| current.cursorY + bands.height() > current.effectiveBottom + EPSILON)) {
				current = createPage(current.pageNumber + 1, pageSetup, view, settings, zoom);
				pages.add(current);
			}
			if (bands.height() > availableHeight + EPSILON) {
				LOGGER.warn("Printed system {} exceeds page content height: {} > {}", i, bands.height(),
						availableHeight);
			}
			current.systems.add(new PlacedSystem(pagedSystem, bands, current.cursorY));
			current.cursorY += bands.height() + gap;
		}

		justifyVertically(pages);

		final List<PrintPage> printPages = new ArrayList<>(pages.size());
		final double musicIndent = pagedLayout.breakResult().indent();
		final double labelColumnWidth = pagedLayout.breakResult().labelIndent();
		for (final PageBuilder page : pages) {
			final List<PrintTextBlock> textBlocks = new ArrayList<>(page.fixedBlocks);
			final List<PrintSystem> printSystems = new ArrayList<>(page.systems.size());
			for (int position = 0; position < page.systems.size(); position++) {
				final PlacedSystem placed = page.systems.get(position);
				final SystemBreak breakInfo = placed.pagedSystem.breakInfo();
				final List<PrintStaffLayout> staffLayouts = new ArrayList<>(placed.bands.entries().size());
				final Map<Integer, PrintBoundaries.BoundaryOffsets> offsets = offsetsBySystem
						.get(breakInfo.index());
				for (final StaffBandEntry entry : placed.bands.entries()) {
					final double absoluteY = placed.y + entry.yOffset();
					final PrintBoundaries.BoundaryOffsets boundary = offsets.get(entry.staff().getIndex());
					entry.staff().setY(absoluteY);
					entry.staff().setHeight(entry.height());
					entry.staff().setPrintBoundary(boundary.upper(), boundary.lower());
					entry.staff().setGroupIndent(pagedLayout.breakResult().groupIndent());
					staffLayouts.add(new PrintStaffLayout(entry.staff().getIndex(), entry.staff(), absoluteY,
							entry.height(), boundary.upper(), boundary.lower()));
				}
				final boolean showLabels = showStaffLabels(pageSetup.getStaffLabels(), breakInfo.index(), position);
				if (showLabels) {
					final List<StaffEditor> systemStaves = placed.pagedSystem.staves();
					addStaffLabels(view, page.contentBox, labelColumnWidth,
							StaffGrouping.compute(systemStaves), zoom, textBlocks, systemStaves);
				}
				final boolean separatorAfter = pageSetup.isPrintSystemSeparatorMark()
						&& position < page.systems.size() - 1;
				final double contentX = page.contentBox.x() + musicIndent;
				printSystems.add(new PrintSystem(breakInfo.index(), placed.pagedSystem, contentX, placed.y,
						placed.bands.height(), placed.pagedSystem.width(), labelColumnWidth, staffLayouts,
						showLabels, separatorAfter));
			}
			printPages.add(new PrintPage(page.pageNumber, page.contentBox, page.width, page.height, printSystems,
					textBlocks));
		}
		return new PrintDocument(printPages);
	}

	private static PageBuilder createPage(final int pageNumber, final PageSetup pageSetup, final PrintView view,
			final PrintSettings settings, final double zoom) {
		final PageBox content = settings.getContentBox(pageNumber);
		final double pageWidth = settings.getPageWidthPixels();
		final double pageHeight = settings.getPageHeightPixels();
		double top = content.y();
		double bottom = content.y() + content.height();
		final List<PrintTextBlock> fixedBlocks = new ArrayList<>();

		if (pageNumber == 1) {
			if (pageSetup.isTitlePage()) {
				final SongInfo info = view.getSongInfo();
				final double headerTop = top;
				double y = top;
				if (hasText(info.getTitle())) {
					final FontMetrics fm = metrics(view, FontStyle.PAGE_TITLE_TEXT, zoom);
					addTextBlock(fixedBlocks, info.getTitle(), content.x() + content.width() / 2.0,
							y + fm.getAscent(), FontStyle.PAGE_TITLE_TEXT, TextAnchor.CENTER, PrintTextRole.TITLE);
					y += fm.getHeight();
				}
				if (hasText(info.getLyricist()) || hasText(info.getAuthor())) {
					final FontMetrics fm = metrics(view, FontStyle.PAGE_TEXT, zoom);
					if (hasText(info.getLyricist())) {
						addTextBlock(fixedBlocks, info.getLyricist(), content.x(), y + fm.getAscent(),
								FontStyle.PAGE_TEXT, TextAnchor.LEFT, PrintTextRole.LYRICIST);
					}
					if (hasText(info.getAuthor())) {
						addTextBlock(fixedBlocks, info.getAuthor(), content.x() + content.width(),
								y + fm.getAscent(), FontStyle.PAGE_TEXT, TextAnchor.RIGHT, PrintTextRole.AUTHOR);
					}
					y += fm.getHeight();
				}
				if (y > headerTop) {
					top = y + zoom * 0.5;
				}
				if (hasText(info.getCopyright1()) || hasText(info.getCopyright2())) {
					final FontMetrics fm = metrics(view, FontStyle.PAGE_SMALL_TEXT, zoom);
					final double lineHeight = fm.getHeight();
					final int lines = (hasText(info.getCopyright1()) ? 1 : 0)
							+ (hasText(info.getCopyright2()) ? 1 : 0);
					final double total = lines * lineHeight;
					final double footer = total + zoom * 0.5;
					double copyrightY = bottom - total;
					if (hasText(info.getCopyright1())) {
						addTextBlock(fixedBlocks, info.getCopyright1(), content.x() + content.width() / 2.0,
								copyrightY + fm.getAscent(), FontStyle.PAGE_SMALL_TEXT, TextAnchor.CENTER,
								PrintTextRole.COPYRIGHT1);
						copyrightY += lineHeight;
					}
					if (hasText(info.getCopyright2())) {
						addTextBlock(fixedBlocks, info.getCopyright2(), content.x() + content.width() / 2.0,
								copyrightY + fm.getAscent(), FontStyle.PAGE_SMALL_TEXT, TextAnchor.CENTER,
								PrintTextRole.COPYRIGHT2);
					}
					bottom -= footer;
				}
			}
		} else if (pageSetup.getPageNumbers() != 0) {
			final FontMetrics fm = metrics(view, FontStyle.PAGE_SMALL_TEXT, zoom);
			final int number = pageSetup.getPageNumbers() + (pageNumber - 1);
			final boolean rightSide = !pageSetup.getMargins().isMirror() || pageNumber % 2 == 1;
			final double x = rightSide ? content.x() + content.width() : content.x();
			addTextBlock(fixedBlocks, Integer.toString(number), x, content.y() + fm.getAscent(),
					FontStyle.PAGE_SMALL_TEXT, rightSide ? TextAnchor.RIGHT : TextAnchor.LEFT,
					PrintTextRole.PAGE_NUMBER);
			top = content.y() + fm.getHeight() + zoom * 0.25;
		}

		return new PageBuilder(pageNumber, content, pageWidth, pageHeight, top, Math.max(top, bottom), fixedBlocks);
	}

	private static void addTextBlock(final List<PrintTextBlock> blocks, final String text, final double x,
			final double baseline, final FontStyle style, final TextAnchor anchor, final PrintTextRole role) {
		blocks.add(new PrintTextBlock(text, x, baseline, style, 1f, anchor, role));
	}

	private static void justifyVertically(final List<PageBuilder> pages) {
		for (int p = 0; p + 1 < pages.size(); p++) {
			final PageBuilder page = pages.get(p);
			final int count = page.systems.size();
			if (count < 2) {
				continue;
			}
			final PlacedSystem last = page.systems.get(count - 1);
			final double lastBottom = last.y + last.bands.height();
			final double leftover = page.effectiveBottom - lastBottom;
			if (leftover <= EPSILON) {
				continue;
			}
			final double[] additions = HorizontalJustifier.distribute(leftover, count + 1);
			double shift = additions[0];
			page.systems.get(0).y += shift;
			for (int i = 1; i < count; i++) {
				shift += additions[i];
				page.systems.get(i).y += shift;
			}
		}
	}

	private static boolean showStaffLabels(final StaffLabels mode, final int systemIndex, final int positionOnPage) {
		return switch (mode) {
		case NONE -> false;
		case FIRST_SYSTEM -> systemIndex == 0;
		case TOP_SYSTEMS -> positionOnPage == 0;
		case ALL_SYSTEMS -> true;
		};
	}

	private static void addStaffLabels(final PrintView view, final PageBox contentBox,
			final double labelColumnWidth, final StaffGrouping grouping, final double zoom,
			final List<PrintTextBlock> textBlocks, final List<StaffEditor> staves) {
		if (labelColumnWidth <= 0) {
			return;
		}
		final FontMetrics metrics = metrics(view, FontStyle.STAFF_BOLD, zoom);
		final double cap = Math.max(0.0, labelColumnWidth - zoom * 0.5);
		if (cap <= 0) {
			return;
		}
		final int count = staves.size();
		final double[] centers = new double[count];
		for (int i = 0; i < count; i++) {
			final StaffEditor staff = staves.get(i);
			centers[i] = staff.getY() + staff.getHeight() / 2.0;
		}
		final List<StaffGrouping.Group> groups = new ArrayList<>(grouping.getBraceGroups());
		groups.addAll(grouping.getBracketGroups());
		for (final StaffGrouping.Group group : groups) {
			int labeledIndex = -1;
			int labeledCount = 0;
			for (int k = group.firstStaff(); k <= group.lastStaff() && k < count; k++) {
				if (hasText(staves.get(k).getLabel()) || hasText(staves.get(k).getLabelAbbr())) {
					labeledCount++;
					labeledIndex = k;
				}
			}
			if (labeledCount == 1) {
				double top = Double.MAX_VALUE;
				double bottom = Double.NEGATIVE_INFINITY;
				for (int k = group.firstStaff(); k <= group.lastStaff() && k < count; k++) {
					final StaffEditor member = staves.get(k);
					top = Math.min(top, member.getStaffTopY());
					bottom = Math.max(bottom, member.getStaffBottomY());
				}
				centers[labeledIndex] = (top + bottom) / 2.0;
			}
		}
		for (int i = 0; i < count; i++) {
			final String text = fitLabel(staves.get(i), metrics, cap);
			if (!hasText(text)) {
				continue;
			}
			final double baseline = centers[i] + (metrics.getAscent() - metrics.getDescent()) / 2.0;
			textBlocks.add(new PrintTextBlock(text, contentBox.x(), baseline, FontStyle.STAFF_BOLD, 1f,
					TextAnchor.LEFT, PrintTextRole.STAFF_LABEL));
		}
	}

	private static String fitLabel(final StaffEditor staff, final FontMetrics metrics, final double cap) {
		final String label = staff.getLabel();
		final String abbr = staff.getLabelAbbr();
		if (hasText(label) && metrics.stringWidth(label) < cap) {
			return label;
		}
		if (hasText(abbr) && metrics.stringWidth(abbr) < cap) {
			return abbr;
		}
		String candidate = null;
		if (hasText(label)) {
			candidate = hasText(abbr) ? abbr : label;
		} else if (hasText(abbr)) {
			candidate = abbr;
		}
		if (candidate == null) {
			return null;
		}
		if (metrics.stringWidth(candidate) <= cap) {
			return candidate;
		}
		final String ellipsis = "\u2026";
		for (int end = candidate.length() - 1; end >= 0; end--) {
			final String truncated = candidate.substring(0, end) + ellipsis;
			if (metrics.stringWidth(truncated) <= cap) {
				return truncated;
			}
		}
		return null;
	}

	private static boolean hasText(final String value) {
		return value != null && !value.isBlank();
	}

	private static FontMetrics metrics(final PrintView view, final FontStyle style, final double zoom) {
		return view.getContext().getFontMetrics(view.getContext().getScoreFonts().getFont(style, 1.0, zoom));
	}

	private static SystemBands computeSystemBands(final List<StaffEditor> staves, final double zoom,
			final Map<Integer, PrintBoundaries.BoundaryOffsets> offsets) {
		final List<StaffBandEntry> entries = new ArrayList<>(staves.size());
		double y = 0.0;
		int i = 0;
		while (i < staves.size()) {
			final int start = i;
			while (i < staves.size() - 1 && staves.get(i).isLayeredWithNext()) {
				i++;
			}
			final int end = i;
			if (start == end) {
				final StaffEditor staff = staves.get(start);
				final PrintBoundaries.BoundaryOffsets boundary = boundaryOffsets(offsets, staff);
				final int height = ScoreLayout.computeStaffHeight(staff, zoom, boundary.upper(), boundary.lower());
				entries.add(new StaffBandEntry(staff, y, height));
				y += height;
			} else {
				int top = 0;
				int prefHeight = 0;
				final Map<StaffEditor, Integer> heights = new IdentityHashMap<>();
				final Map<StaffEditor, PrintBoundaries.BoundaryOffsets> boundaries = new IdentityHashMap<>();
				for (int k = start; k <= end; k++) {
					final StaffEditor staff = staves.get(k);
					final PrintBoundaries.BoundaryOffsets boundary = boundaryOffsets(offsets, staff);
					boundaries.put(staff, boundary);
					final int boundaryTop = boundary.upper();
					top = Math.max(boundaryTop == 0 ? (int) (zoom + .5) : boundaryTop, top);
					final int height = ScoreLayout.computeStaffHeight(staff, zoom, boundary.upper(), boundary.lower());
					heights.put(staff, height);
					prefHeight = Math.max(height, prefHeight);
				}
				for (int k = start; k <= end; k++) {
					final StaffEditor staff = staves.get(k);
					final PrintBoundaries.BoundaryOffsets boundary = boundaries.get(staff);
					final double declaredHeight = EditorUtils.getPosition(top - boundary.upper(),
							staff.getMusicFont(), zoom);
					entries.add(new StaffBandEntry(staff, y + declaredHeight, heights.get(staff)));
				}
				y += prefHeight;
			}
			i++;
		}
		return new SystemBands(entries, y);
	}

	private static PrintBoundaries.BoundaryOffsets boundaryOffsets(
			final Map<Integer, PrintBoundaries.BoundaryOffsets> offsets, final StaffEditor staff) {
		final PrintBoundaries.BoundaryOffsets result = offsets.get(staff.getIndex());
		return result != null ? result
				: new PrintBoundaries.BoundaryOffsets(staff.getBoundaryTop(), staff.getBoundaryBottom());
	}

}
