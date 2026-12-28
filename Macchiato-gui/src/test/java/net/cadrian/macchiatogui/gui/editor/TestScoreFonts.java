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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.awt.Font;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.model.FontStyle;
import net.cadrian.macchiatogui.nwc.model.PageSetup;
import net.cadrian.macchiatogui.nwc.model.Score;

public class TestScoreFonts {

	@Test
	public void resolvesBundledDefaultFamiliesAndStyles() {
		final Score score = new Score("test");
		final PageSetup setup = score.getProperties().getPageSetup();
		final ScoreFonts fonts = new ScoreFonts(setup);
		final Font italic = fonts.getFont(FontStyle.STAFF_ITALIC, 1.0, fonts.getBaseZoom());
		assertNotNull(italic);
		assertEquals("Linux Libertine O", italic.getFamily());
		assertTrue((italic.getStyle() & Font.ITALIC) != 0);
		final Font title = fonts.getFont(FontStyle.PAGE_TITLE_TEXT, 1.0, fonts.getBaseZoom());
		assertTrue(title.getFamily().startsWith("EB Garamond"));
		assertTrue((title.getStyle() & Font.BOLD) != 0);
	}

	@Test
	public void fontScaleAndStaffSizeAffectResolvedSize() {
		final Score score = new Score("test");
		final PageSetup setup = score.getProperties().getPageSetup();
		final ScoreFonts base = new ScoreFonts(setup);
		final float baseSize = base.getFont("User1", 1.0, base.getBaseZoom()).getSize2D();
		final float scaled = base.getFont("User1", 2.0, base.getBaseZoom()).getSize2D();
		assertEquals(baseSize * 2f, scaled, 0.01f);
		setup.setStaffSize(18f);
		final ScoreFonts smallerStaff = new ScoreFonts(setup);
		final float resized = smallerStaff.getFont("User1", 1.0, base.getBaseZoom()).getSize2D();
		assertTrue(resized > baseSize);
	}

	@Test
	public void smufflFamiliesOnlyOfferBundledBravura() {
		final String[] families = ScoreFonts.availableSmufflFamilies();
		assertEquals(1, families.length);
		assertEquals("Bravura", families[0]);
	}

	@Test
	public void missingTypefaceFallsBackToBundledLibertine() {
		final Score score = new Score("test");
		final PageSetup setup = score.getProperties().getPageSetup();
		setup.getFonts().getFont("User1").setTypeface("No Such Font Definitely Missing");
		final ScoreFonts fonts = new ScoreFonts(setup);
		final Font resolved = fonts.getFont("User1", 1.0, fonts.getBaseZoom());
		assertEquals("Linux Libertine O", resolved.getFamily());
	}

}
