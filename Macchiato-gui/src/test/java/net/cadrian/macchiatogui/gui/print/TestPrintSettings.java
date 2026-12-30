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
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.model.PageFormatMode;
import net.cadrian.macchiatogui.nwc.model.PageOrientation;
import net.cadrian.macchiatogui.nwc.model.PageSetup;
import net.cadrian.macchiatogui.nwc.model.PaperFormat;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;

public class TestPrintSettings {

	private static final double CM_PER_INCH = 2.54;

	@Test
	public void paperFormatsDefaultToA4Portrait300Dpi() {
		final PaperFormat format = PaperFormat.defaultFormat();
		assertEquals(PaperFormat.A4_NAME, format.getName());
		assertEquals(PageOrientation.PORTRAIT, format.getOrientation());
		assertEquals(300, format.getPrintDpi());
		assertEquals(210.0 * 72.0 / 25.4, format.getPageWidthPoints(), 0.0001);
		assertEquals(297.0 * 72.0 / 25.4, format.getPageHeightPoints(), 0.0001);
		assertEquals(210.0 / 25.4, format.getPageWidthInches(), 0.0001);
		assertEquals(297.0 / 25.4, format.getPageHeightInches(), 0.0001);
	}

	@Test
	public void orientationAndCustomSizesDeterminePagePixels() {
		final PaperFormat letterPortrait = PaperFormat.letter(PageOrientation.PORTRAIT, 300);
		assertEquals(8.5 * 300, letterPortrait.getPageWidthInches() * 300, 0.0001);
		assertEquals(11.0 * 300, letterPortrait.getPageHeightInches() * 300, 0.0001);

		final PaperFormat letterLandscape = PaperFormat.letter(PageOrientation.LANDSCAPE, 300);
		assertEquals(11.0 * 300, letterLandscape.getPageWidthInches() * 300, 0.0001);
		assertEquals(8.5 * 300, letterLandscape.getPageHeightInches() * 300, 0.0001);

		final PaperFormat custom = PaperFormat.custom("Custom", 400.0, 500.0, PageOrientation.LANDSCAPE, 600);
		final PrintSettings settings = new PrintSettings(newPageSetup(), custom, List.of(0), 1.0);
		assertEquals(500.0 / 72.0 * 600, settings.getPageWidthPixels(), 0.0001);
		assertEquals(400.0 / 72.0 * 600, settings.getPageHeightPixels(), 0.0001);
		assertEquals(600, settings.getPrintDpi());
	}

	@Test
	public void staffZoomUsesStaffSizeDpiAndPrintScale() {
		final PageSetup setup = newPageSetup();
		setup.setStaffSize(18f);
		final PrintSettings normal = new PrintSettings(setup, PaperFormat.a4(PageOrientation.PORTRAIT, 300),
				List.of(0), 1.0);
		assertEquals(18.0 * 300.0 / 72.0, normal.getStaffZoom(), 0.0001);
		final PrintSettings scaled = new PrintSettings(setup, PaperFormat.a4(PageOrientation.PORTRAIT, 300),
				List.of(0), 0.5);
		assertEquals(18.0 * 300.0 / 72.0 * 0.5, scaled.getStaffZoom(), 0.0001);
		assertEquals(normal.getPageWidthPixels(), scaled.getPageWidthPixels(), 0.0001);

		setup.setStaffSize(0f);
		final PrintSettings defaultStaff = new PrintSettings(setup, PaperFormat.defaultFormat(), List.of(0), 1.0);
		assertEquals(26.25 * 300.0 / 72.0, defaultStaff.getStaffZoom(), 0.0001);
	}

	@Test
	public void marginsConvertFromCentimetersAndMirrorOnEvenPages() {
		final PageSetup setup = newPageSetup();
		setup.getMargins().setLeft(1f);
		setup.getMargins().setRight(2f);
		setup.getMargins().setTop(3f);
		setup.getMargins().setBottom(4f);
		setup.getMargins().setMirror(false);
		final PrintSettings settings = new PrintSettings(setup, PaperFormat.a4(PageOrientation.PORTRAIT, 300),
				List.of(0), 1.0);
		final double left = 1.0 / CM_PER_INCH * 300;
		final double right = 2.0 / CM_PER_INCH * 300;
		final double top = 3.0 / CM_PER_INCH * 300;
		final double bottom = 4.0 / CM_PER_INCH * 300;
		assertEquals(left, settings.getMarginLeftPixels(1), 0.0001);
		assertEquals(right, settings.getMarginRightPixels(1), 0.0001);
		assertEquals(left, settings.getMarginLeftPixels(2), 0.0001);
		assertEquals(right, settings.getMarginRightPixels(2), 0.0001);
		final PageBox box = settings.getContentBox(1);
		assertEquals(left, box.x(), 0.0001);
		assertEquals(top, box.y(), 0.0001);
		assertEquals(settings.getPageWidthPixels() - left - right, box.width(), 0.0001);
		assertEquals(settings.getPageHeightPixels() - top - bottom, box.height(), 0.0001);

		setup.getMargins().setMirror(true);
		final PrintSettings mirrored = new PrintSettings(setup, PaperFormat.a4(PageOrientation.PORTRAIT, 300),
				List.of(0), 1.0);
		assertEquals(left, mirrored.getMarginLeftPixels(1), 0.0001);
		assertEquals(right, mirrored.getMarginRightPixels(1), 0.0001);
		assertEquals(right, mirrored.getMarginLeftPixels(2), 0.0001);
		assertEquals(left, mirrored.getMarginRightPixels(2), 0.0001);
		assertEquals(left, mirrored.getMarginLeftPixels(3), 0.0001);
		assertEquals(right, mirrored.getMarginRightPixels(3), 0.0001);
		assertEquals(box, mirrored.getContentBox(1));
	}

	@Test
	public void oversizedMarginsClampContentBoxToZero() {
		final PageSetup setup = newPageSetup();
		setup.getMargins().setLeft(100f);
		setup.getMargins().setRight(100f);
		setup.getMargins().setTop(100f);
		setup.getMargins().setBottom(100f);
		final PrintSettings settings = new PrintSettings(setup, PaperFormat.defaultFormat(), List.of(0), 1.0);
		final PageBox box = settings.getContentBox(1);
		assertEquals(0.0, box.width(), 0.0001);
		assertEquals(0.0, box.height(), 0.0001);
	}

	@Test
	public void forScoreSelectsVisibleStavesAndSnapshotsPageSetup() {
		final Score score = new Score("test");
		final Staff visible = new Staff();
		final Staff hidden = new Staff();
		hidden.getProperties().setVisible(false);
		score.addStaff(visible);
		score.addStaff(hidden);
		final PageSetup setup = score.getProperties().getPageSetup();
		setup.setPageFormatMode(PageFormatMode.NWC_COMPAT);
		setup.setPaperFormat(PaperFormat.letter(PageOrientation.LANDSCAPE, 200));
		setup.setStaffSize(20f);
		setup.getMargins().setLeft(1.5f);

		final PrintSettings settings = PrintSettings.forScore(score, setup.getPaperFormat(), 0.75);
		assertEquals(List.of(0), settings.getVisibleStaffIndices());
		assertEquals(PageFormatMode.NWC_COMPAT, settings.getPageSetup().getPageFormatMode());
		assertEquals(PaperFormat.letter(PageOrientation.LANDSCAPE, 200), settings.getPaperFormat());
		assertEquals(200, settings.getPrintDpi());
		assertEquals(20.0 * 200.0 / 72.0 * 0.75, settings.getStaffZoom(), 0.0001);

		setup.setStaffSize(10f);
		setup.getMargins().setLeft(3f);
		assertEquals(20f, settings.getPageSetup().getStaffSize(), 0.0001f);
		assertEquals(1.5f, settings.getPageSetup().getMargins().getLeft(), 0.0001f);
	}

	@Test
	public void invalidPaperFormatAndScaleAreNormalizedOrRejected() {
		assertThrows(IllegalArgumentException.class,
				() -> new PaperFormat("bad", 0, 100, PageOrientation.PORTRAIT, 300));
		assertThrows(IllegalArgumentException.class,
				() -> new PaperFormat("bad", 100, Double.NaN, PageOrientation.PORTRAIT, 300));
		final PaperFormat normalized = new PaperFormat(null, 100, 200, null, -1);
		assertEquals(PaperFormat.CUSTOM_NAME, normalized.getName());
		assertEquals(PageOrientation.PORTRAIT, normalized.getOrientation());
		assertEquals(PaperFormat.DEFAULT_DPI, normalized.getPrintDpi());
		final PrintSettings settings = new PrintSettings(newPageSetup(), null, null, Double.NaN);
		assertEquals(PaperFormat.defaultFormat(), settings.getPaperFormat());
		assertEquals(1.0, settings.getPrintScale(), 0.0001);
		assertTrue(settings.getVisibleStaffIndices().isEmpty());
	}

	private static PageSetup newPageSetup() {
		return new Score("test").getProperties().getPageSetup();
	}

}
