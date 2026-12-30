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

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.Test;

import net.cadrian.macchiatogui.context.ApplicationContext;
import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.Clef;
import net.cadrian.macchiatogui.nwc.model.Duration;
import net.cadrian.macchiatogui.nwc.model.Note;
import net.cadrian.macchiatogui.nwc.model.NoteDuration;
import net.cadrian.macchiatogui.nwc.model.PageFormatMode;
import net.cadrian.macchiatogui.nwc.model.PageOrientation;
import net.cadrian.macchiatogui.nwc.model.PaperFormat;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.parser.NwcModelBuilder;

public class TestPrintPreviewModel {

	@Test
	public void nwctxtImportDefaultsToNwcCompatibleA4Portrait300Dpi() throws Exception {
		final Path file = Files.createTempFile("macchiato-preview", ".nwctxt");
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n|PgSetup|StaffSize:26|StartingBar:1\n"
					+ "|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n|Note|Dur:4th|Pos:0\n"
					+ "!NoteWorthyComposer-End\n", StandardCharsets.UTF_8);
			final Score score = new NwcModelBuilder(file.toString()).read();
			final PrintPreviewModel model = new PrintPreviewModel(score, new ApplicationContext(), 0);
			assertEquals(PageFormatMode.NWC_COMPAT, model.getPageFormatMode());
			assertEquals(PaperFormat.defaultFormat(), model.getPaperFormat());
			assertEquals(300, model.getSettings().getPrintDpi());
			assertEquals(PaperFormat.defaultFormat(), model.getSettings().getPaperFormat());
		} finally {
			Files.deleteIfExists(file);
		}
	}

	@Test
	public void explicitDefaultsAndControlsUpdateSettings() {
		final Score score = new Score("test");
		final PrintPreviewModel model = new PrintPreviewModel(score, new ApplicationContext(), 0);
		assertEquals(PageFormatMode.EXPLICIT, model.getPageFormatMode());
		assertEquals(PaperFormat.defaultFormat(), model.getPaperFormat());
		assertEquals(1.0, model.getPrintScale(), 0.0001);

		model.setPageFormatMode(PageFormatMode.NWC_COMPAT);
		final PaperFormat custom = PaperFormat.custom("Custom", 300.0, 400.0,
				PageOrientation.LANDSCAPE, 150);
		model.setPaperFormat(custom);
		model.setPrintScale(0.5);
		final PrintSettings settings = model.getSettings();
		assertEquals(PageFormatMode.NWC_COMPAT, settings.getPageSetup().getPageFormatMode());
		assertEquals(custom, settings.getPaperFormat());
		assertEquals(0.5, settings.getPrintScale(), 0.0001);
		assertEquals(150, settings.getPrintDpi());
		assertTrue(model.hasPageFormatChange());
		model.reloadFrom(score.getProperties().getPageSetup());
		assertFalse(model.hasPageFormatChange());
	}

	@Test
	public void printScaleChangesPaginationWithoutMutatingScoreStaffSize() {
		final Score score = forcedSystemsScore(10);
		score.getProperties().getPageSetup().setStaffSize(18f);
		final PrintPreviewModel model = new PrintPreviewModel(score, new ApplicationContext(), 0);
		model.setPaperFormat(PaperFormat.custom("Custom", 600.0, 220.0, PageOrientation.PORTRAIT, 96));
		model.setPrintScale(1.0);
		final PrintSettings fullSettings = model.getSettings();
		final PrintDocument full = model.buildSynchronously();
		final int fullPages = full.getPageCount();
		model.setPrintScale(0.5);
		final PrintSettings halfSettings = model.getSettings();
		final PrintDocument half = model.buildSynchronously();
		assertTrue(half.getPageCount() < fullPages);
		assertEquals(fullSettings.getStaffZoom() * 0.5, halfSettings.getStaffZoom(), 0.0001);
		assertEquals(fullSettings.getPageWidthPixels(), halfSettings.getPageWidthPixels(), 0.0001);
		assertEquals(18f, score.getProperties().getPageSetup().getStaffSize(), 0.0001f);
	}

	@Test
	public void pageNavigationZoomAndCursorTickMapping() throws Exception {
		final Score score = forcedSystemsScore(4);
		final PrintPreviewModel model = new PrintPreviewModel(score, new ApplicationContext(), 0);
		final double widthPixels = 1200.0;
		final double heightPixels = 80.0;
		model.setPaperFormat(PaperFormat.custom("Custom", widthPixels * 72.0 / 96.0,
				heightPixels * 72.0 / 96.0, PageOrientation.PORTRAIT, 96));
		final PrintDocument document = model.buildSynchronously();
		assertNotNull(document);
		assertTrue(document.getPageCount() >= 2);
		model.setSelectedPageIndex(-10);
		assertEquals(0, model.getSelectedPageIndex());
		model.setSelectedPageIndex(9999);
		assertEquals(document.getPageCount() - 1, model.getSelectedPageIndex());
		model.setSelectedPageIndex(0);

		final PrintPage third = document.getPages().get(Math.min(2, document.getPageCount() - 1));
		model.setCursorTick(third.startTick());
		model.applyDocument(document);
		assertEquals(document.getPages().indexOf(third), model.getSelectedPageIndex());
		model.setCursorTick(third.endTick() + 100000);
		model.applyDocument(document);
		assertEquals(document.getPageCount() - 1, model.getSelectedPageIndex());
		model.setCursorTick(-100);
		model.applyDocument(document);
		assertEquals(0, model.getSelectedPageIndex());

		model.setZoom(0.5);
		assertEquals(0.5, model.getZoom(), 0.0001);
		model.setZoom(100.0);
		assertEquals(4.0, model.getZoom(), 0.0001);
		model.setZoom(0.001);
		assertEquals(0.05, model.getZoom(), 0.0001);
		model.clearDocument();
		assertEquals(0, model.getPageCount());
		assertEquals(-1, model.getSelectedPageIndex());
		assertNull(model.getSelectedPage());
	}

	@Test
	public void paginatorRespectsCancellationAndRunsOffEdtWithoutBlocking() throws Exception {
		final Score score = forcedSystemsScore(4);
		final PrintPreviewModel model = new PrintPreviewModel(score, new ApplicationContext(), 0);
		model.setPaperFormat(PaperFormat.custom("Custom", 900.0, 60.0, PageOrientation.PORTRAIT, 96));
		final PrintSettings settings = model.getSettings();
		final PrintView view = model.buildView();
		assertNull(PrintDocumentPaginator.paginate(view, settings, () -> true));
		final AtomicInteger checks = new AtomicInteger();
		assertNull(PrintDocumentPaginator.paginate(view, settings, () -> checks.incrementAndGet() >= 2));
		assertTrue(checks.get() >= 2);

		final ExecutorService executor = Executors.newSingleThreadExecutor();
		try {
			final Future<PrintDocument> future = executor.submit(
					() -> PrintDocumentPaginator.paginate(model.buildView(), model.getSettings(), () -> false));
			final PrintDocument document = future.get(5, TimeUnit.SECONDS);
			assertNotNull(document);
			assertTrue(document.getPageCount() > 0);
		} finally {
			executor.shutdownNow();
		}
	}

	private static Score forcedSystemsScore(final int measures) {
		final Score score = new Score("test");
		final Staff staff = new Staff();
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

}
