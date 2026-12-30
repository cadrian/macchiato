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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.PageOrientation;
import net.cadrian.macchiatogui.nwc.model.PaperFormat;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.StaffLabels;
import net.cadrian.macchiatogui.nwc.model.SongInfo;

public class TestPageComposer {

	private static final double PRINT_ZOOM = 35.0;
	private static final int DPI = 96;

	@Test
	public void pageBreaksOnVerticalSpaceAndOversizedSystemStaysAlone() {
		final Score score = forcedSystemsScore(4, 1);
		final PrintDocument tall = compose(score, 100000.0, 100000.0);
		final List<PrintSystem> tallSystems = tall.getPages().get(0).systems();
		assertEquals(4, tallSystems.size());
		final double height = tallSystems.get(0).height();
		final double gap = tallSystems.get(1).y() - (tallSystems.get(0).y() + tallSystems.get(0).height());
		assertTrue(height > 0);
		assertTrue(gap > 0);
		final double twoSystemHeight = height + gap + height + gap * 0.5;

		final PrintDocument twoPerPage = compose(score, 100000.0, twoSystemHeight);
		assertEquals(2, twoPerPage.getPages().size());
		assertEquals(2, twoPerPage.getPages().get(0).systems().size());
		assertEquals(2, twoPerPage.getPages().get(1).systems().size());
		final PrintPage second = twoPerPage.getPages().get(1);
		assertEquals(second.contentBox().y(), second.systems().get(0).y(), 0.01);

		final PrintDocument onePerPage = compose(score, 100000.0, height * 0.5);
		assertEquals(4, onePerPage.getPages().size());
		for (final PrintPage page : onePerPage.getPages()) {
			assertEquals(1, page.systems().size());
		}
	}

	@Test
	public void verticalJustificationAppliesToNonFinalPagesOnly() {
		final Score score = forcedSystemsScore(4, 1);
		final PrintDocument tall = compose(score, 100000.0, 100000.0);
		final PrintSystem firstTall = tall.getPages().get(0).systems().get(0);
		final double height = firstTall.height();
		final double gap = tall.getPages().get(0).systems().get(1).y() - (firstTall.y() + height);
		final double pageHeight = height + gap + height + gap * 0.5;

		final PrintDocument doc = compose(score, 100000.0, pageHeight);
		assertEquals(2, doc.getPages().size());
		final PrintPage firstPage = doc.getPages().get(0);
		final PrintPage lastPage = doc.getPages().get(1);
		final PrintSystem firstFirst = firstPage.systems().get(0);
		final PrintSystem firstLast = firstPage.systems().get(firstPage.systems().size() - 1);
		final double topExtra = firstFirst.y() - firstPage.contentBox().y();
		final double bottomExtra = firstPage.contentBox().y() + firstPage.contentBox().height()
				- (firstLast.y() + firstLast.height());
		assertTrue(topExtra > 0);
		assertEquals(topExtra, bottomExtra, 0.01);
		final double firstPageGap = firstPage.systems().get(1).y()
				- (firstPage.systems().get(0).y() + firstPage.systems().get(0).height());
		assertEquals(gap + topExtra, firstPageGap, 0.01);
		final PrintSystem lastLast = lastPage.systems().get(lastPage.systems().size() - 1);
		assertEquals(lastPage.contentBox().y(), lastPage.systems().get(0).y(), 0.01);
		assertTrue(lastLast.y() + lastLast.height()
				< lastPage.contentBox().y() + lastPage.contentBox().height() - 0.01);
		final double lastPageGap = lastPage.systems().get(1).y()
				- (lastPage.systems().get(0).y() + lastPage.systems().get(0).height());
		assertEquals(gap, lastPageGap, 0.01);
	}

	@Test
	public void separatorMarksOnlyAppearBetweenSystemsOnSamePage() {
		final Score score = forcedSystemsScore(3, 1);
		score.getProperties().getPageSetup().setPrintSystemSeparatorMark(true);
		final PrintDocument tall = compose(score, 100000.0, 100000.0);
		final PrintSystem first = tall.getPages().get(0).systems().get(0);
		final double height = first.height();
		final double gap = tall.getPages().get(0).systems().get(1).y() - (first.y() + height);
		final PrintDocument doc = compose(score, 100000.0, height + gap + height + gap * 0.5);
		assertEquals(2, doc.getPages().size());
		final List<PrintSystem> p1 = doc.getPages().get(0).systems();
		final List<PrintSystem> p2 = doc.getPages().get(1).systems();
		assertEquals(2, p1.size());
		assertTrue(p1.get(0).separatorAfter());
		assertFalse(p1.get(1).separatorAfter());
		assertEquals(1, p2.size());
		assertFalse(p2.get(0).separatorAfter());

		score.getProperties().getPageSetup().setPrintSystemSeparatorMark(false);
		final PrintDocument noMark = compose(score, 100000.0, 100000.0);
		for (final PrintSystem system : noMark.getPages().get(0).systems()) {
			assertFalse(system.separatorAfter());
		}
	}

	@Test
	public void staffLabelModesControlPerSystemLabelBlocks() {
		final Score score = forcedSystemsScore(4, 1);
		score.getStaff(0).setLabel("Upper Label");
		final PrintDocument tall = compose(score, 100000.0, 100000.0);
		final double height = tall.getPages().get(0).systems().get(0).height();
		final double gap = tall.getPages().get(0).systems().get(1).y() - (tall.getPages().get(0).systems().get(0).y() + height);
		final double pageHeight = height + gap + height + gap * 0.5;

		score.getProperties().getPageSetup().setStaffLabels(StaffLabels.NONE);
		final PrintDocument none = compose(score, 100000.0, pageHeight);
		for (final PrintPage page : none.getPages()) {
			assertEquals(0, countRole(page.textBlocks(), PrintTextRole.STAFF_LABEL));
		}

		score.getProperties().getPageSetup().setStaffLabels(StaffLabels.FIRST_SYSTEM);
		final PrintDocument firstOnly = compose(score, 100000.0, pageHeight);
		int labeledSystems = 0;
		for (final PrintPage page : firstOnly.getPages()) {
			for (final PrintSystem system : page.systems()) {
				if (system.staffLabelsShown()) {
					labeledSystems++;
				}
			}
		}
		assertEquals(1, labeledSystems);
		assertEquals(1, countRole(firstOnly.getPages().get(0).textBlocks(), PrintTextRole.STAFF_LABEL));

		score.getProperties().getPageSetup().setStaffLabels(StaffLabels.TOP_SYSTEMS);
		final PrintDocument topOnly = compose(score, 100000.0, pageHeight);
		for (final PrintPage page : topOnly.getPages()) {
			assertTrue(page.systems().get(0).staffLabelsShown());
			for (int i = 1; i < page.systems().size(); i++) {
				assertFalse(page.systems().get(i).staffLabelsShown());
			}
			assertEquals(page.systems().size() > 0 && page.systems().get(0).staffLabelsShown() ? 1 : 0,
					countRole(page.textBlocks(), PrintTextRole.STAFF_LABEL));
		}

		score.getProperties().getPageSetup().setStaffLabels(StaffLabels.ALL_SYSTEMS);
		final PrintDocument all = compose(score, 100000.0, pageHeight);
		for (final PrintPage page : all.getPages()) {
			for (final PrintSystem system : page.systems()) {
				assertTrue(system.staffLabelsShown());
			}
			assertEquals(page.systems().size(), countRole(page.textBlocks(), PrintTextRole.STAFF_LABEL));
		}
	}

	@Test
	public void longLabelShortensToAbbreviation() {
		final Score score = forcedSystemsScore(1, 1);
		score.getStaff(0).setLabel("A Very Long Staff Label Indeed");
		score.getStaff(0).setLabelAbbr("Pno");
		score.getProperties().getPageSetup().setStaffLabels(StaffLabels.ALL_SYSTEMS);
		final PrintDocument doc = compose(score, 100000.0, 100000.0);
		final List<PrintTextBlock> blocks = doc.getPages().get(0).textBlocks();
		final List<String> labels = texts(blocks, PrintTextRole.STAFF_LABEL);
		assertEquals(List.of("Pno"), labels);
	}

	@Test
	public void titleBlockIsOnFirstPageWithExpectedAnchorsAndNoComments() {
		final Score score = forcedSystemsScore(1, 1);
		final SongInfo info = score.getProperties().getSongInfo();
		info.setTitle("My Title");
		info.setLyricist("A Lyricist");
		info.setAuthor("A Composer");
		info.setCopyright1("Copyright 1");
		info.setCopyright2("Copyright 2");
		info.setComments("Hidden comment");
		score.getProperties().getPageSetup().setTitlePage(true);
		final PrintDocument doc = compose(score, 100000.0, 100000.0);
		final PrintPage page = doc.getPages().get(0);
		final PageBox content = page.contentBox();
		final PrintTextBlock title = block(page.textBlocks(), PrintTextRole.TITLE);
		final PrintTextBlock lyricist = block(page.textBlocks(), PrintTextRole.LYRICIST);
		final PrintTextBlock author = block(page.textBlocks(), PrintTextRole.AUTHOR);
		final PrintTextBlock copyright1 = block(page.textBlocks(), PrintTextRole.COPYRIGHT1);
		final PrintTextBlock copyright2 = block(page.textBlocks(), PrintTextRole.COPYRIGHT2);
		assertNotNull(title);
		assertNotNull(lyricist);
		assertNotNull(author);
		assertNotNull(copyright1);
		assertNotNull(copyright2);
		assertEquals(TextAnchor.CENTER, title.anchor());
		assertEquals(content.x() + content.width() / 2.0, title.x(), 0.01);
		assertEquals(TextAnchor.LEFT, lyricist.anchor());
		assertEquals(content.x(), lyricist.x(), 0.01);
		assertEquals(TextAnchor.RIGHT, author.anchor());
		assertEquals(content.x() + content.width(), author.x(), 0.01);
		assertEquals(lyricist.baseline(), author.baseline(), 0.01);
		assertTrue(title.baseline() < lyricist.baseline());
		assertEquals(TextAnchor.CENTER, copyright1.anchor());
		assertEquals(TextAnchor.CENTER, copyright2.anchor());
		assertTrue(copyright1.baseline() < copyright2.baseline());
		assertTrue(copyright2.baseline() <= content.y() + content.height());
		final PrintSystem system = page.systems().get(0);
		assertTrue(system.y() >= lyricist.baseline());
		assertTrue(system.y() + system.height() <= copyright1.baseline());
		for (final PrintTextBlock text : page.textBlocks()) {
			assertFalse(text.text().contains("Hidden comment"));
		}

		score.getProperties().getPageSetup().setTitlePage(false);
		final PrintDocument noTitle = compose(score, 100000.0, 100000.0);
		final PrintPage noTitlePage = noTitle.getPages().get(0);
		assertTrue(roles(noTitlePage.textBlocks(), PrintTextRole.TITLE).isEmpty());
		assertTrue(roles(noTitlePage.textBlocks(), PrintTextRole.COPYRIGHT1).isEmpty());
		assertEquals(noTitlePage.contentBox().y(), noTitlePage.systems().get(0).y(), 0.01);
	}

	@Test
	public void pageNumbersStartOnPageTwoAndFollowMirroredMarginSide() {
		final Score score = forcedSystemsScore(4, 1);
		score.getProperties().getPageSetup().setPageNumbers(1);
		final PrintDocument tall = compose(score, 100000.0, 100000.0);
		final PrintSystem firstTall = tall.getPages().get(0).systems().get(0);
		final double height = firstTall.height();
		final double gap = tall.getPages().get(0).systems().get(1).y() - (firstTall.y() + height);
		final double pageHeight = height + gap + height + gap * 2.0;

		final PrintDocument doc = compose(score, 100000.0, pageHeight);
		assertEquals(2, doc.getPages().size());
		assertTrue(roles(doc.getPages().get(0).textBlocks(), PrintTextRole.PAGE_NUMBER).isEmpty());
		final PrintPage page2 = doc.getPages().get(1);
		final PrintTextBlock number = block(page2.textBlocks(), PrintTextRole.PAGE_NUMBER);
		assertNotNull(number);
		assertEquals("2", number.text());
		assertEquals(TextAnchor.RIGHT, number.anchor());
		assertEquals(page2.contentBox().x() + page2.contentBox().width(), number.x(), 0.01);
		assertTrue(page2.systems().get(0).y() > page2.contentBox().y());

		score.getProperties().getPageSetup().getMargins().setMirror(true);
		final PrintDocument mirrored = compose(score, 100000.0, pageHeight);
		final PrintPage mirroredPage2 = mirrored.getPages().get(1);
		final PrintTextBlock leftNumber = block(mirroredPage2.textBlocks(), PrintTextRole.PAGE_NUMBER);
		assertNotNull(leftNumber);
		assertEquals(TextAnchor.LEFT, leftNumber.anchor());
		assertEquals(mirroredPage2.contentBox().x(), leftNumber.x(), 0.01);
	}

	@Test
	public void findPageForTickResolvesSystemsAndClamps() {
		final Score score = forcedSystemsScore(4, 1);
		final PrintDocument tall = compose(score, 100000.0, 100000.0);
		final PrintSystem firstTall = tall.getPages().get(0).systems().get(0);
		final double height = firstTall.height();
		final double gap = tall.getPages().get(0).systems().get(1).y() - (firstTall.y() + height);
		final PrintDocument doc = compose(score, 100000.0, height + gap + height + gap * 0.5);
		assertEquals(2, doc.getPages().size());
		final PrintPage page1 = doc.getPages().get(0);
		final PrintPage page2 = doc.getPages().get(1);
		final PrintSystem s0 = page1.systems().get(0);
		final PrintSystem s1 = page1.systems().get(1);
		final PrintSystem s2 = page2.systems().get(0);
		assertEquals(page1, doc.findPageForTick(-10));
		assertEquals(page1, doc.findPageForTick(s0.startTick()));
		assertEquals(page1, doc.findPageForTick(s1.startTick()));
		assertEquals(page2, doc.findPageForTick(s2.startTick()));
		assertEquals(page2, doc.findPageForTick(s2.endTick()));
		assertEquals(page2, doc.findPageForTick(s2.endTick() + 1000));
		assertNull(new PrintDocument(List.of()).findPageForTick(0));
	}

	private static PrintDocument compose(final Score score, final double widthPixels, final double heightPixels) {
		final PrintView view = new PrintViewBuilder().build(new ApplicationContext(), score, PRINT_ZOOM);
		final MeasureIndex index = MeasureIndex.build(view);
		return PageComposer.compose(view, index, settings(score, widthPixels, heightPixels));
	}

	private static PrintSettings settings(final Score score, final double widthPixels, final double heightPixels) {
		final double widthPoints = widthPixels * 72.0 / DPI;
		final double heightPoints = heightPixels * 72.0 / DPI;
		final PaperFormat paper = PaperFormat.custom("Custom", widthPoints, heightPoints,
				PageOrientation.PORTRAIT, DPI);
		return PrintSettings.forScore(score, paper, 1.0);
	}

	private static Score forcedSystemsScore(final int measures, final int staffCount) {
		final Score score = new Score("test");
		for (int s = 0; s < staffCount; s++) {
			final Staff staff = new Staff();
			staff.setName("Staff " + s);
			staff.addElement(new Clef());
			for (int m = 0; m < measures; m++) {
				staff.addElement(note());
				final Bar bar = new Bar();
				if (m < measures - 1) {
					bar.setSysBreak(true);
				}
				staff.addElement(bar);
			}
			score.addStaff(staff);
		}
		return score;
	}

	private static Note note() {
		final Note note = new Note();
		final Duration duration = new Duration();
		duration.setDuration(NoteDuration.QUARTER);
		note.setDuration(duration);
		note.setPosition(0, 0f);
		return note;
	}

	private static PrintTextBlock block(final List<PrintTextBlock> blocks, final PrintTextRole role) {
		final List<PrintTextBlock> found = roles(blocks, role);
		return found.isEmpty() ? null : found.get(0);
	}

	private static List<PrintTextBlock> roles(final List<PrintTextBlock> blocks, final PrintTextRole role) {
		final List<PrintTextBlock> result = new ArrayList<>();
		for (final PrintTextBlock block : blocks) {
			if (block.role() == role) {
				result.add(block);
			}
		}
		return result;
	}

	private static int countRole(final List<PrintTextBlock> blocks, final PrintTextRole role) {
		return roles(blocks, role).size();
	}

	private static List<String> texts(final List<PrintTextBlock> blocks, final PrintTextRole role) {
		final List<String> result = new ArrayList<>();
		for (final PrintTextBlock block : roles(blocks, role)) {
			result.add(block.text());
		}
		return result;
	}

}
