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
package net.cadrian.macchiatogui.context;

import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.Graphics2D;
import java.awt.font.FontRenderContext;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * A music font used in the application.
 *
 * See https://www.smufl.org/fonts/ for more information about SMuFL
 */
public class MusicFont {

	private static final GlyphImpl NULL_GLYPH = new GlyphImpl('\u0000', 0.0f);

	public static final String DEFAULT_TYPEFACE = "Bravura";
	public static final String BRAVURA_TEXT_TYPEFACE = "Bravura Text";

	private final Font bravuraFont;
	private final Font bravuraTextFont;
	private final Set<String> systemFamilies = new HashSet<>();
	private Font activeFont;
	private String typeface = DEFAULT_TYPEFACE;
	private final Map<Double, Font> fontCache = new ConcurrentHashMap<>();
	private final Map<String, GlyphImpl> glyphMap = new HashMap<>();
	private final Map<String, Double> engravingDefaults = new HashMap<>();

	public MusicFont() {
		try (InputStream otf = getClass().getResourceAsStream("/fonts/bravura/redist/otf/Bravura.otf")) {
			bravuraFont = Font.createFont(Font.TRUETYPE_FONT, otf);
		} catch (FontFormatException | IOException e) {
			throw new IllegalStateException("Failed to load music font", e);
		}
		try (InputStream otf = getClass().getResourceAsStream("/fonts/bravura/redist/otf/BravuraText.otf")) {
			bravuraTextFont = Font.createFont(Font.TRUETYPE_FONT, otf);
		} catch (FontFormatException | IOException e) {
			throw new IllegalStateException("Failed to load Bravura Text font", e);
		}
		activeFont = bravuraFont;
		for (final String family : java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment()
				.getAvailableFontFamilyNames()) {
			systemFamilies.add(family.toLowerCase(Locale.ENGLISH));
		}

		final Map<String, Character> codepoints = new HashMap<>();

		try (InputStream glyphnames = getClass().getResourceAsStream("/fonts/smufl/metadata/glyphnames.json")) {
			final JsonObject root = JsonParser.parseReader(new InputStreamReader(glyphnames)).getAsJsonObject();
			for (final Map.Entry<String, JsonElement> entry : root.entrySet()) {
				final String glyphName = entry.getKey();
				final JsonObject glyphData = entry.getValue().getAsJsonObject();
				final String codepointHex = glyphData.get("codepoint").getAsString();
				final char codepoint = (char) Integer.parseInt(codepointHex.substring(2), 16);
				if (bravuraFont.canDisplay(codepoint)) {
					codepoints.put(glyphName, codepoint);
				}
			}
		} catch (final IOException e) {
			throw new IllegalStateException("Failed to load glyph names", e);
		}

		try (InputStream metadata = getClass().getResourceAsStream("/fonts/bravura/redist/bravura_metadata.json")) {
			final JsonObject root = JsonParser.parseReader(new InputStreamReader(metadata)).getAsJsonObject();

			// Get engravingDefaults
			final JsonObject engravingDefaults = root.getAsJsonObject("engravingDefaults");
			for (final String engravingDefaultName : engravingDefaults.keySet()) {
				final JsonElement engravingDefault = engravingDefaults.get(engravingDefaultName);
				if (engravingDefault.isJsonPrimitive()) {
					try {
						this.engravingDefaults.put(engravingDefaultName, engravingDefault.getAsDouble());
					} catch (final NumberFormatException nfe) {
						// ignore
					}
				}
			}

			// Get glyphAdvanceWidths
			final JsonObject glyphAdvanceWidths = root.getAsJsonObject("glyphAdvanceWidths");

			// get glyphsWithAlternates
			final JsonObject glyphsWithAlternates = root.getAsJsonObject("glyphsWithAlternates");
			for (final String glyphName : glyphsWithAlternates.keySet()) {
				final JsonObject glyph = glyphsWithAlternates.getAsJsonObject(glyphName);
				final JsonArray alternates = glyph.getAsJsonArray("alternates");
				for (int i = 0; i < alternates.size(); i++) {
					final JsonObject alternate = alternates.get(i).getAsJsonObject();
					final String alternateName = alternate.get("name").getAsString();
					final String alternateCodepointHex = alternate.get("codepoint").getAsString();
					final char alternateCodepoint = (char) Integer.parseInt(alternateCodepointHex.substring(2), 16);
					if (bravuraFont.canDisplay(alternateCodepoint)) {
						final float width = glyphAdvanceWidths.get(glyphName).getAsFloat();
						glyphMap.putIfAbsent(alternateName, new GlyphImpl(alternateCodepoint, width));
					}
				}
			}

			// get optionalGlyphs
			final JsonObject optionalGlyphs = root.getAsJsonObject("optionalGlyphs");
			for (final String glyphName : optionalGlyphs.keySet()) {
				final JsonObject glyph = optionalGlyphs.getAsJsonObject(glyphName);
				final String codepointHex = glyph.get("codepoint").getAsString();
				final char codepoint = (char) Integer.parseInt(codepointHex.substring(2), 16);
				if (bravuraFont.canDisplay(codepoint)) {
					final JsonElement alternateFor = glyph.get("alternateFor");
					final String alternateForName = alternateFor == null ? null : alternateFor.getAsString();
					final float width = glyphAdvanceWidths.get(glyphName).getAsFloat();
					glyphMap.putIfAbsent(glyphName, new GlyphImpl(codepoint, width, alternateForName));
				}
			}

			// add missing glyphs using their width
			for (final Map.Entry<String, Character> entry : codepoints.entrySet()) {
				final String glyphName = entry.getKey();
				if (!glyphMap.containsKey(glyphName)) {
					final JsonElement jsonElement = glyphAdvanceWidths.get(glyphName);
					if (jsonElement != null) {
						final float width = jsonElement.getAsFloat();
						glyphMap.put(glyphName, new GlyphImpl(entry.getValue(), width));
					}
				}
			}

			// glyph bounding boxes
			final JsonObject glyphBBoxes = root.getAsJsonObject("glyphBBoxes");
			for (final String glyphName : glyphBBoxes.keySet()) {
				final GlyphImpl glyph = glyphMap.get(glyphName);
				if (glyph != null) {
					final JsonObject bBoxes = glyphBBoxes.getAsJsonObject(glyphName);
					final JsonArray bBoxNE = bBoxes.getAsJsonArray("bBoxNE");
					final JsonArray bBoxSW = bBoxes.getAsJsonArray("bBoxSW");
					final double xNE = bBoxNE.get(0).getAsDouble();
					final double yNE = bBoxNE.get(1).getAsDouble();
					final double xSW = bBoxSW.get(0).getAsDouble();
					final double ySW = bBoxSW.get(1).getAsDouble();
					glyph.setBoundingBoxNE(xNE, yNE);
					glyph.setBoundingBoxSW(xSW, ySW);
				}
			}

			// get glyphsWithAnchors
			final JsonObject glyphsWithAnchors = root.getAsJsonObject("glyphsWithAnchors");

			// get ligatures
			final JsonObject ligatures = root.getAsJsonObject("ligatures");
			for (final String ligatureName : ligatures.keySet()) {
				final JsonObject ligature = ligatures.getAsJsonObject(ligatureName);
				// Here you could process ligatures if needed, but currently not used
			}

		} catch (final IOException e) {
			throw new IllegalStateException("Failed to load music font metadata", e);
		}
	}

	public Font getFont(final double size) {
		return fontCache.computeIfAbsent(size, s -> activeFont.deriveFont(s.floatValue()));
	}

	public String getTypeface() {
		return typeface;
	}

	/**
	 * Switch the active SMuFL notation typeface. Unknown or non-SMuFL names fall
	 * back to the bundled Bravura font.
	 *
	 * @return true if the active font changed
	 */
	public boolean setTypeface(final String requested) {
		final String target = requested == null || requested.isBlank() ? DEFAULT_TYPEFACE : requested.trim();
		if (target.equalsIgnoreCase(typeface)) {
			return false;
		}
		final Font resolved;
		if (BRAVURA_TEXT_TYPEFACE.equalsIgnoreCase(target)) {
			resolved = bravuraTextFont;
		} else if (DEFAULT_TYPEFACE.equalsIgnoreCase(target)) {
			resolved = bravuraFont;
		} else if (systemFamilies.contains(target.toLowerCase(Locale.ENGLISH))) {
			final Font candidate = new Font(target, Font.PLAIN, 1);
			resolved = candidate.canDisplay('\uE050') && candidate.canDisplay('\uE1D5') ? candidate : bravuraFont;
		} else {
			resolved = bravuraFont;
		}
		if (resolved == activeFont) {
			return false;
		}
		activeFont = resolved;
		typeface = resolved == bravuraTextFont ? BRAVURA_TEXT_TYPEFACE
				: resolved == bravuraFont ? DEFAULT_TYPEFACE : target;
		fontCache.clear();
		return true;
	}

	public Glyph getGlyph(final String glyphName) {
		return glyphMap.getOrDefault(glyphName, NULL_GLYPH);
	}

	public double getEngravingDefault(final String name, final double defaultValue) {
		return engravingDefaults.getOrDefault(name, defaultValue);
	}

	/**
	 * Pre-render the SMuFL glyphs at the sizes the editor uses so the first
	 * interactive paint does not pay the rasterization cost.
	 */
	public void warmUp() {
		for (final double size : new double[] { 14.0, 18.0, 20.0, 35.0 }) {
			final Font warmedFont = getFont(size);
			final BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
			final Graphics2D graphics = image.createGraphics();
			try {
				graphics.setFont(warmedFont);
				final FontRenderContext frc = graphics.getFontRenderContext();
				for (final Glyph glyph : glyphMap.values()) {
					final char character = glyph.getCharacter();
					if (character != 0) {
						final String text = String.valueOf(character);
						warmedFont.createGlyphVector(frc, text);
						graphics.drawString(text, 0, 48);
					}
				}
			} finally {
				graphics.dispose();
			}
		}
	}

}
