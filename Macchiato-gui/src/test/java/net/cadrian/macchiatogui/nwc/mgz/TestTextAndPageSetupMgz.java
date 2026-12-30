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
package net.cadrian.macchiatogui.nwc.mgz;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.Test;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.cadrian.macchiatogui.nwc.mgz.dto.MgzCaret;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzFile;
import net.cadrian.macchiatogui.nwc.mgz.dto.MgzUiState;
import net.cadrian.macchiatogui.nwc.model.FontStyle;
import net.cadrian.macchiatogui.nwc.model.MarginUnits;
import net.cadrian.macchiatogui.nwc.model.PageFormatMode;
import net.cadrian.macchiatogui.nwc.model.PageOrientation;
import net.cadrian.macchiatogui.nwc.model.PageSetup;
import net.cadrian.macchiatogui.nwc.model.PaperFormat;
import net.cadrian.macchiatogui.nwc.model.Score;
import net.cadrian.macchiatogui.nwc.model.Staff;
import net.cadrian.macchiatogui.nwc.model.Text;
import net.cadrian.macchiatogui.nwc.model.TextJustify;
import net.cadrian.macchiatogui.nwc.model.TextPlacement;

public class TestTextAndPageSetupMgz {

	@Test
	public void textAndPageSetupRoundTrip() throws Exception {
		final Score score = new Score("test");
		final PageSetup setup = score.getProperties().getPageSetup();
		setup.setAllowLayering(false);
		setup.setProportionallyScaleStaffFonts(false);
		setup.setNotationTypeface("EB Garamond");
		setup.setMarginUnits(MarginUnits.INCHES);
		setup.setStaffSize(18f);
		setup.setZoom(6);
		setup.setDurationPadding(false);
		setup.setPageFormatMode(PageFormatMode.NWC_COMPAT);
		setup.setPaperFormat(PaperFormat.letter(PageOrientation.LANDSCAPE, 150));
		setup.getFonts().getFont(FontStyle.USER1).setTypeface("EB Garamond");
		setup.getFonts().getFont(FontStyle.USER1).setSize(17f);
		setup.getFonts().getFont(FontStyle.USER1).setItalic(true);

		final Staff staff = new Staff();
		staff.setName("S");
		final Text text = new Text();
		text.setText("Hello\nworld");
		text.setFont(FontStyle.USER1.getKey());
		text.setScale(80f);
		text.setJustify(TextJustify.CENTER);
		text.setPlacement(TextPlacement.AS_STAFF_SIGNATURE);
		text.setWide(true);
		text.setPosition(0, 4.5f);
		staff.addElement(text);
		score.addStaff(staff);

		final Path path = Files.createTempFile("macchiato-text-mgz", ".mgz");
		try {
			new MgzScoreWriter().write(score, new MgzUiState(false, new MgzCaret(0, 0, 0, null), List.of()), path);
			final MgzScoreReader.Result result = new MgzScoreReader().read(path);
			final PageSetup readSetup = result.score().getProperties().getPageSetup();
			assertFalse(readSetup.isAllowLayering());
			assertFalse(readSetup.isProportionallyScaleStaffFonts());
			assertEquals("EB Garamond", readSetup.getNotationTypeface());
			assertEquals(MarginUnits.INCHES, readSetup.getMarginUnits());
			assertEquals(18f, readSetup.getStaffSize(), 0.001f);
			assertEquals(6, readSetup.getZoom());
			assertFalse(readSetup.isDurationPadding());
			assertEquals(PageFormatMode.NWC_COMPAT, readSetup.getPageFormatMode());
			assertEquals(PaperFormat.letter(PageOrientation.LANDSCAPE, 150), readSetup.getPaperFormat());
			assertEquals("EB Garamond", readSetup.getFonts().getFont(FontStyle.USER1).getTypeface());
			assertEquals(17f, readSetup.getFonts().getFont(FontStyle.USER1).getSize(), 0.001f);
			assertTrue(readSetup.getFonts().getFont(FontStyle.USER1).isItalic());

			final Text readText = (Text) result.score().getStaff(0).getElement(0);
			assertEquals("Hello\nworld", readText.getText());
			assertEquals(FontStyle.USER1.getKey(), readText.getFont());
			assertEquals(80f, readText.getScale(), 0.001f);
			assertEquals(TextJustify.CENTER, readText.getJustify());
			assertEquals(TextPlacement.AS_STAFF_SIGNATURE, readText.getPlacement());
			assertTrue(readText.isWide());
			assertEquals(4.5f, readText.getPosition(0), 0.001f);
		} finally {
			Files.deleteIfExists(path);
		}
	}

	@Test
	public void oldMgzWithoutPageFormatDefaultsToExplicitA4Portrait300Dpi() throws Exception {
		final Score score = new Score("test");
		final MgzUiState uiState = new MgzUiState(false, new MgzCaret(0, 0, 0, null), List.of());
		final MgzFile file = MgzScoreCodec.toFile(score, uiState);
		final Gson gson = new Gson();
		final JsonObject root = JsonParser.parseString(gson.toJson(file)).getAsJsonObject();
		final JsonObject pageSetup = root.getAsJsonObject("score").getAsJsonObject("properties")
			.getAsJsonObject("pageSetup");
		pageSetup.remove("pageFormatMode");
		pageSetup.remove("paperFormat");
		pageSetup.remove("durationPadding");

		final Path path = Files.createTempFile("macchiato-old-mgz", ".mgz");
		try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(path))) {
			zip.putNextEntry(new ZipEntry(MgzScoreWriter.ENTRY_NAME));
			zip.write(gson.toJson(root).getBytes(StandardCharsets.UTF_8));
			zip.closeEntry();
		}
		try {
			final PageSetup readSetup = new MgzScoreReader().read(path).score().getProperties().getPageSetup();
			assertEquals(PageFormatMode.EXPLICIT, readSetup.getPageFormatMode());
			assertEquals(PaperFormat.defaultFormat(), readSetup.getPaperFormat());
			assertTrue(readSetup.isDurationPadding());
		} finally {
			Files.deleteIfExists(path);
		}
	}

}
