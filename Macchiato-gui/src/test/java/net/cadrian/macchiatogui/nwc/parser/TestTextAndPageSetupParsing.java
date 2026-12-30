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
package net.cadrian.macchiatogui.nwc.parser;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.Test;

import net.cadrian.macchiatogui.nwc.model.Bar;
import net.cadrian.macchiatogui.nwc.model.BarStyle;
import net.cadrian.macchiatogui.nwc.model.FontStyle;
import net.cadrian.macchiatogui.nwc.model.MarginUnits;
import net.cadrian.macchiatogui.nwc.model.PageFormatMode;
import net.cadrian.macchiatogui.nwc.model.PageSetup;
import net.cadrian.macchiatogui.nwc.model.PaperFormat;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.Text;
import net.cadrian.macchiatogui.nwc.model.TextJustify;
import net.cadrian.macchiatogui.nwc.model.TextPlacement;
import net.cadrian.macchiatogui.nwc.model.Visibility;

public class TestTextAndPageSetupParsing {

	@Test
	public void parsesTextAndPageSetupFields() throws Exception {
		final Score score = parse("|PgSetup|StaffSize:18|Zoom:4|TitlePage:Y|JustifyVertically:Y|"
				+ "PrintSystemSepMark:Y|ExtendLastSystem:Y|DurationPadding:Y|PageNumbers:3|"
				+ "StaffLabels:All Systems|BarNumbers:Circled|StartingBar:2|AllowLayering:N|ProportionallyScaleStaffFonts:N\n"
				+ "|Font|Style:StaffItalic|Typeface:\"EB Garamond\"|Size:12.5|Bold:Y|Italic:Y|CharSet:1\n"
				+ "|PgMargins|Left:1.27|Top:2.54|Right:3.81|Bottom:0.51|Mirror:Y\n"
				+ "|AddStaff|Name:\"S\"|Label:\"S\"\n|Clef|Type:Treble\n"
				+ "|Text|Text:\"Hello\"|Font:User2|Scale:80|Pos:3|Justify:Right|Placement:AtNextNote|"
				+ "Wide:Y|Visibility:Never|Color:3\n");
		final PageSetup setup = score.getProperties().getPageSetup();
		assertEquals(PageFormatMode.NWC_COMPAT, setup.getPageFormatMode());
		assertEquals(PaperFormat.defaultFormat(), setup.getPaperFormat());
		assertEquals(18f, setup.getStaffSize(), 0.001f);
		assertEquals(4, setup.getZoom());
		assertTrue(setup.isTitlePage());
		assertTrue(setup.isJustifyVertically());
		assertTrue(setup.isPrintSystemSeparatorMark());
		assertTrue(setup.isExtendLastSystem());
		assertTrue(setup.isDurationPadding());
		assertEquals(3, setup.getPageNumbers());
		assertEquals(2, setup.getStartingBar());
		assertFalse(setup.isAllowLayering());
		assertFalse(setup.isProportionallyScaleStaffFonts());
		assertEquals("EB Garamond", setup.getFonts().getFont(FontStyle.STAFF_ITALIC).getTypeface());
		assertEquals(12.5f, setup.getFonts().getFont(FontStyle.STAFF_ITALIC).getSize(), 0.001f);
		assertTrue(setup.getFonts().getFont(FontStyle.STAFF_ITALIC).isBold());
		assertTrue(setup.getFonts().getFont(FontStyle.STAFF_ITALIC).isItalic());
		assertEquals(1, setup.getFonts().getFont(FontStyle.STAFF_ITALIC).getCharSet());
		assertEquals(2.54f, setup.getMargins().getTop(), 0.001f);
		assertTrue(setup.getMargins().isMirror());

		final Text text = (Text) score.getStaff(0).getElement(1);
		assertEquals("Hello", text.getText());
		assertEquals("User2", text.getFont());
		assertEquals(80f, text.getScale(), 0.001f);
		assertEquals(3f, text.getPosition(0), 0.001f);
		assertEquals(TextJustify.RIGHT, text.getJustify());
		assertEquals(TextPlacement.AT_NEXT_NOTE, text.getPlacement());
		assertTrue(text.isWide());
		assertEquals(Visibility.NEVER, text.getVisibility());
		assertEquals("3", text.getColor());
	}

	@Test
	public void parsesColorTokensForStaffAndItemsConsistently() throws Exception {
		final Score score = parse("|AddStaff|Name:\"S\"\n"
				+ "|StaffProperties|Color:Highlight 2\n|Clef|Type:Treble\n"
				+ "|Text|Text:\"Hi\"|Pos:4|Color:Highlight 3\n"
				+ "|Note|Dur:4th|Pos:0|Color:2\n");
		assertEquals("Highlight 2", score.getStaff(0).getProperties().getColor());
		assertEquals("Highlight 3", score.getStaff(0).getElement(1).getColor());
		assertEquals("2", score.getStaff(0).getElement(2).getColor());
	}

	@Test
	public void parsesBarSysBreakAndXBarCnt() throws Exception {
		final Score score = parse("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n"
				+ "|Note|Dur:4th|Pos:0\n|Bar|Style:Double|SysBreak:Y|XBarCnt:Y\n"
				+ "|Note|Dur:4th|Pos:0\n|Bar\n");
		final Staff staff = score.getStaff(0);
		final Bar firstBar = (Bar) staff.getElement(2);
		assertEquals(BarStyle.DOUBLE, firstBar.getStyle());
		assertTrue(firstBar.isSysBreak());
		assertTrue(firstBar.isExcludeFromBarCount());
		final Bar secondBar = (Bar) staff.getElement(4);
		assertEquals(BarStyle.SINGLE, secondBar.getStyle());
		assertFalse(secondBar.isSysBreak());
		assertFalse(secondBar.isExcludeFromBarCount());
	}

	@Test
	public void missingFontElementsGetAllBundledDefaults() throws Exception {
		final Score score = parse("|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n");
		final PageSetup setup = score.getProperties().getPageSetup();
		for (final FontStyle style : FontStyle.values()) {
			assertNotNull(style.name(), setup.getFonts().getFont(style));
			assertEquals(style.getDefaultTypeface(), setup.getFonts().getFont(style).getTypeface());
			assertEquals(style.getDefaultSize(), setup.getFonts().getFont(style).getSize(), 0.001f);
		}
		assertEquals("Linux Libertine O", FontStyle.STAFF_ITALIC.getDefaultTypeface());
		assertEquals("EB Garamond", FontStyle.PAGE_TITLE_TEXT.getDefaultTypeface());
		assertEquals(MarginUnits.CENTIMETERS, setup.getMarginUnits());
		assertTrue(setup.isDurationPadding());
	}

	@Test
	public void durationPaddingCanBeDisabledFromNwctxt() throws Exception {
		final Score score = parse("|PgSetup|DurationPadding:N\n|AddStaff|Name:\"S\"\n|Clef|Type:Treble\n");
		assertFalse(score.getProperties().getPageSetup().isDurationPadding());
	}

	private static Score parse(final String body) throws Exception {
		final Path file = Files.createTempFile("macchiato-text-page", ".nwctxt");
		try {
			Files.writeString(file, "!NoteWorthyComposer(2.751)\n" + body + "!NoteWorthyComposer-End\n",
					StandardCharsets.UTF_8);
			return new NwcModelBuilder(file.toString()).read();
		} finally {
			Files.deleteIfExists(file);
		}
	}

}
