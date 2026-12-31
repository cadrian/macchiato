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

import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.cadrian.macchiatogui.nwc.model.FontStyle;
import net.cadrian.macchiatogui.script.plugin.NwcSymbolMap;
import net.cadrian.macchiatogui.nwc.model.PageSetup;

/**
 * Resolves Page Setup font styles to AWT fonts, using bundled font files first.
 */
public final class ScoreFonts {

	private static final Logger LOGGER = LoggerFactory.getLogger(ScoreFonts.class);

	private static final double DPI_SCALE = 96.0 / 72.0;
	private static final float DEFAULT_STAFF_SIZE = 26.25f;

	private record Bundle(String family, String resource, int style) {
	}

	private static final Bundle[] BUNDLES = {
			new Bundle("Linux Libertine O", "/fonts/text/linux-libertine/LinLibertine_R.otf", Font.PLAIN),
			new Bundle("Linux Libertine O", "/fonts/text/linux-libertine/LinLibertine_RI.otf", Font.ITALIC),
			new Bundle("Linux Libertine O", "/fonts/text/linux-libertine/LinLibertine_RB.otf", Font.BOLD),
			new Bundle("Linux Libertine O", "/fonts/text/linux-libertine/LinLibertine_RBI.otf",
					Font.BOLD | Font.ITALIC),
			new Bundle("EB Garamond", "/fonts/text/ebgaramond/EBGaramond12-Regular.ttf", Font.PLAIN),
			new Bundle("EB Garamond", "/fonts/text/ebgaramond/EBGaramond12-Italic.ttf", Font.ITALIC),
			new Bundle("EB Garamond", "/fonts/text/ebgaramond/EBGaramond12-Bold.ttf", Font.BOLD) };

	private static final Map<String, Map<Integer, Font>> BUNDLED = new HashMap<>();
	private static final Font BRAVURA;
	private static final Set<String> SYSTEM_FAMILIES;
	static {
		for (final Bundle bundle : BUNDLES) {
			final String key = normalize(bundle.family());
			try (InputStream is = ScoreFonts.class.getResourceAsStream(bundle.resource())) {
				if (is == null) {
					LOGGER.warn("Missing bundled font resource {}", bundle.resource());
					continue;
				}
				final Font font = Font.createFont(Font.TRUETYPE_FONT, is);
				BUNDLED.computeIfAbsent(key, k -> new LinkedHashMap<>()).put(bundle.style(), font);
			} catch (final IOException | FontFormatException | RuntimeException e) {
				LOGGER.warn("Could not load bundled font {}", bundle.resource(), e);
			}
		}
		Font bravura = null;
		try (InputStream is = ScoreFonts.class.getResourceAsStream("/fonts/bravura/redist/otf/Bravura.otf")) {
			if (is != null) {
				bravura = Font.createFont(Font.TRUETYPE_FONT, is);
			}
		} catch (final IOException | FontFormatException | RuntimeException e) {
			LOGGER.warn("Could not load bundled Bravura font", e);
		}
		BRAVURA = bravura;
		SYSTEM_FAMILIES = new HashSet<>();
		for (final String family : GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()) {
			SYSTEM_FAMILIES.add(normalize(family));
		}
	}

	private final PageSetup pageSetup;
	private final double baseZoom;
	private final Map<String, Font> cache = new ConcurrentHashMap<>();

	public ScoreFonts(final PageSetup pageSetup) {
		this.pageSetup = pageSetup;
		this.baseZoom = getBaseZoom(pageSetup);
	}

	public static double getBaseZoom(final PageSetup pageSetup) {
		final float staffSize = pageSetup == null ? 0f : pageSetup.getStaffSize();
		if (staffSize > 0) {
			return staffSize * DPI_SCALE;
		}
		return DEFAULT_STAFF_SIZE * DPI_SCALE;
	}

	public double getBaseZoom() {
		return baseZoom;
	}

	public Font getFont(final String styleKey, final double scaleFactor, final double zoom) {
		if (NwcSymbolMap.isSymbolFontClass(styleKey)) {
			final boolean cue = "StaffCueSymbols".equals(styleKey);
			final String cacheKey = "smufl-symbol|" + cue + "|" + scaleFactor + "|" + zoom;
			return cache.computeIfAbsent(cacheKey, key -> getStaffSymbolFont(cue, scaleFactor, zoom));
		}
		final net.cadrian.macchiatogui.nwc.model.Font model = pageSetup.getFonts().getFont(styleKey);
		final String typeface;
		final float size;
		final boolean bold;
		final boolean italic;
		if (model.getTypeface() == null || model.getSize() <= 0) {
			final FontStyle fallback = FontStyle.of(styleKey);
			final FontStyle effective = fallback == null ? FontStyle.STAFF_ITALIC : fallback;
			typeface = effective.getDefaultTypeface();
			size = effective.getDefaultSize();
			bold = effective.isDefaultBold();
			italic = effective.isDefaultItalic();
		} else {
			typeface = model.getTypeface();
			size = model.getSize();
			bold = model.isBold();
			italic = model.isItalic();
		}
		final double scale = baseZoom <= 0 ? 1.0 : zoom / baseZoom;
		final float pixels = (float) (size * DPI_SCALE * scale * scaleFactor);
		final String cacheKey = typeface + "|" + bold + "|" + italic + "|" + pixels;
		return cache.computeIfAbsent(cacheKey, key -> resolve(typeface, bold, italic, pixels));
	}

	public Font getFont(final FontStyle style, final double scaleFactor, final double zoom) {
		return getFont(style.getKey(), scaleFactor, zoom);
	}

	/**
	 * Resolves the legacy StaffSymbols/StaffCueSymbols font class to bundled
	 * SMuFL glyphs. The caller translates NWC symbol characters into SMuFL
	 * codepoints via {@link NwcSymbolMap}.
	 */
	public static Font getStaffSymbolFont(final boolean cue, final double scaleFactor, final double zoom) {
		final double scale = scaleFactor <= 0 ? 1.0 : scaleFactor;
		final float pixels = (float) Math.max(1.0, zoom * (cue ? 0.70 : 1.0) * scale);
		if (BRAVURA != null) {
			return BRAVURA.deriveFont(pixels);
		}
		return new Font(Font.SERIF, Font.PLAIN, 1).deriveFont(pixels);
	}

	private static Font resolve(final String requestedFamily, final boolean bold, final boolean italic,
			final float size) {
		int style = 0;
		if (bold) {
			style |= Font.BOLD;
		}
		if (italic) {
			style |= Font.ITALIC;
		}
		final String requested = normalize(requestedFamily);
		Map<Integer, Font> bundled = BUNDLED.get(requested);
		if (bundled == null) {
			for (final Bundle bundle : BUNDLES) {
				if (normalize(bundle.family()).equals(requested)) {
					bundled = BUNDLED.get(requested);
					break;
				}
			}
		}
		if (bundled != null && !bundled.isEmpty()) {
			Font base = bundled.get(style);
			if (base == null) {
				base = bundled.get(Font.PLAIN);
			}
			if (base == null) {
				base = bundled.values().iterator().next();
			}
			return base.deriveFont(style, size);
		}
		if (SYSTEM_FAMILIES.contains(requested)) {
			return new Font(requestedFamily, style, 1).deriveFont(size);
		}
		final Map<Integer, Font> fallback = BUNDLED.get(normalize("Linux Libertine O"));
		if (fallback != null && !fallback.isEmpty()) {
			Font base = fallback.get(style);
			if (base == null) {
				base = fallback.get(Font.PLAIN);
			}
			if (base == null) {
				base = fallback.values().iterator().next();
			}
			return base.deriveFont(style, size);
		}
		return new Font(Font.SERIF, style, 1).deriveFont(size);
	}

	public static String[] availableFamilies() {
		final Set<String> result = new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER);
		for (final Bundle bundle : BUNDLES) {
			result.add(bundle.family());
		}
		result.addAll(Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
		return result.toArray(new String[0]);
	}

	/**
	 * Notation typefaces currently supported by the renderer. The renderer uses
	 * bundled SMuFL glyph codepoints and metrics, so Bravura is the only
	 * selectable notation font for now.
	 */
	public static String[] availableSmufflFamilies() {
		return new String[] { PageSetup.DEFAULT_NOTATION_TYPEFACE };
	}

	private static String normalize(final String value) {
		return value == null ? "" : value.trim().toLowerCase(Locale.ENGLISH);
	}

}
