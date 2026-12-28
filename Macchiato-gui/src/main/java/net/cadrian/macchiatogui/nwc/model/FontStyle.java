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
package net.cadrian.macchiatogui.nwc.model;

import java.util.LinkedHashMap;
import java.util.Map;

public enum FontStyle {

	STAFF_ITALIC("StaffItalic", "Staff Italic", "Linux Libertine O", 11f, false, true),
	STAFF_BOLD("StaffBold", "Staff Bold", "Linux Libertine O", 10f, true, false),
	STAFF_LYRIC("StaffLyric", "Staff Lyric", "Linux Libertine O", 10f, false, false),
	PAGE_TITLE_TEXT("PageTitleText", "Page Title Text", "EB Garamond", 24f, true, false),
	PAGE_TEXT("PageText", "Page Text", "Linux Libertine O", 12f, false, false),
	PAGE_SMALL_TEXT("PageSmallText", "Page Small Text", "Linux Libertine O", 8f, false, false),
	USER1("User1", "User 1", "Linux Libertine O", 10f, false, false),
	USER2("User2", "User 2", "Linux Libertine O", 10f, false, true),
	USER3("User3", "User 3", "Linux Libertine O", 10f, true, false),
	USER4("User4", "User 4", "Linux Libertine O", 8f, false, false),
	USER5("User5", "User 5", "Linux Libertine O", 8f, false, true),
	USER6("User6", "User 6", "Linux Libertine O", 8f, true, false);

	private final String key;
	private final String label;
	private final String defaultTypeface;
	private final float defaultSize;
	private final boolean defaultBold;
	private final boolean defaultItalic;
	private static final Map<String, FontStyle> MAP = new LinkedHashMap<>();
	static {
		for (final FontStyle style : values()) {
			MAP.put(style.key, style);
		}
	}

	FontStyle(final String key, final String label, final String defaultTypeface, final float defaultSize,
			final boolean defaultBold, final boolean defaultItalic) {
		this.key = key;
		this.label = label;
		this.defaultTypeface = defaultTypeface;
		this.defaultSize = defaultSize;
		this.defaultBold = defaultBold;
		this.defaultItalic = defaultItalic;
	}

	public String getKey() {
		return key;
	}

	public String getLabel() {
		return label;
	}

	public String getDefaultTypeface() {
		return defaultTypeface;
	}

	public float getDefaultSize() {
		return defaultSize;
	}

	public boolean isDefaultBold() {
		return defaultBold;
	}

	public boolean isDefaultItalic() {
		return defaultItalic;
	}

	public static FontStyle of(final String key) {
		return MAP.get(key);
	}

	@Override
	public String toString() {
		return label;
	}

}
