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
package net.cadrian.macchiatogui.gui.main;

import java.awt.Color;
import java.util.HashMap;
import java.util.Map;

import javax.swing.UIDefaults;
import javax.swing.UIManager;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

import net.cadrian.macchiatogui.context.ApplicationOptions;

public enum ThemeColor {

	STAFF_LABEL_PANEL("Staff Label Panel", "staffLabelPanel", "Component.accentColor", Defaults.LIGHT_GREY,
			Defaults.DARK_GREY),
	EDITOR_INACTIVE_BACKGROUND("Editor Background", "editorInactiveBackground", "Viewport.background",
			Defaults.LIGHT_GREY, Defaults.DARK_GREY),
	EDITOR_ACTIVE_BACKGROUND("Active Background", "editorActiveBackground", Color.black, Color.white),
	ACTIVE_STAFF("Active Staff", "activeStaff", Defaults.DARK_BLUE, Defaults.LIGHT_BLUE),
	INACTIVE_STAFF("Inactive Staff", "inactiveStaff", Color.white, Color.black),
	ACTIVE_HIDDEN_NOTATION("Active Hidden Notation", "activeHiddenNotation", Color.gray, Color.gray),
	INACTIVE_HIDDEN_NOTATION("Inactive Hidden Notation", "inactiveHiddenNotation", Color.darkGray, Color.lightGray),
	PLAY_HIGHLIGHT("Play Highlight", "playHighlight", Defaults.DARK_INTENSE_ORANGE, Defaults.LIGHT_INTENSE_ORANGE),
	HIGHLIGHT_1("Highlight 1", "highlight1", Defaults.DARK_RED, Defaults.LIGHT_RED),
	HIGHLIGHT_2("Highlight 2", "highlight2", Defaults.DARK_GREEN, Defaults.LIGHT_GREEN),
	HIGHLIGHT_3("Highlight 3", "highlight3", Defaults.DARK_BLUE, Defaults.LIGHT_BLUE),
	HIGHLIGHT_4("Highlight 4", "highlight4", Defaults.DARK_YELLOW, Defaults.LIGHT_YELLOW),
	HIGHLIGHT_5("Highlight 5", "highlight5", Defaults.DARK_MUTED_BLUE, Defaults.LIGHT_MUTED_BLUE),
	HIGHLIGHT_6("Highlight 6", "highlight6", Defaults.DARK_MUTED_RED, Defaults.LIGHT_MUTED_RED),
	HIGHLIGHT_7("Highlight 7", "highlight7", Defaults.DARK_GREY, Defaults.LIGHT_GREY),
	SELECTION("Selection", "selection", Defaults.DARK_SELECTION, Defaults.LIGHT_SELECTION),
	DIRTY_TAB("Dirty Tab", "dirtyTab", Defaults.DARK_DIRTY_TAB, Defaults.LIGHT_DIRTY_TAB),
	CURSOR_GUIDE("Cursor Guide", "cursorGuide", Defaults.DARK_CURSOR_GUIDE, Defaults.LIGHT_CURSOR_GUIDE);

	private static class Defaults {
		// --- LIGHT THEME VARIANTS ---
		static final Color LIGHT_INTENSE_ORANGE = new Color(0xE65100); // Deep Amber-Orange
		static final Color LIGHT_RED = new Color(0xD32F2F);
		static final Color LIGHT_GREEN = new Color(0x1B5E20);
		static final Color LIGHT_BLUE = new Color(0x0D47A1);
		static final Color LIGHT_YELLOW = new Color(0xD4A017); // Gold Leaf
		static final Color LIGHT_MUTED_BLUE = new Color(0xE3F2FD); // Light tint
		static final Color LIGHT_MUTED_RED = new Color(0xFFEBEE); // Light tint
		static final Color LIGHT_GREY = new Color(0x616161);
		static final Color LIGHT_SELECTION = new Color(25, 118, 210, 60); // Blue, ~24% alpha
		static final Color LIGHT_DIRTY_TAB = new Color(0xC62828); // readable dark red on light tabs

		// --- DARK THEME VARIANTS ---
		static final Color DARK_INTENSE_ORANGE = new Color(0xFF9100); // Vivid Mandarin
		static final Color DARK_RED = new Color(0xEF5350);
		static final Color DARK_GREEN = new Color(0x66BB6A);
		static final Color DARK_BLUE = new Color(0x42A5F5);
		static final Color DARK_YELLOW = new Color(0xFFEE58);
		static final Color DARK_MUTED_BLUE = new Color(0x1A237E); // Dark depth
		static final Color DARK_MUTED_RED = new Color(0x4A148C); // Dark deep plum
		static final Color DARK_GREY = new Color(0xBDBDBD);
		static final Color DARK_SELECTION = new Color(144, 202, 249, 80); // Light blue, ~31% alpha
		static final Color DARK_DIRTY_TAB = new Color(0xEF5350); // bright red readable on dark tabs
		static final Color LIGHT_CURSOR_GUIDE = new Color(0x007C91);
		static final Color DARK_CURSOR_GUIDE = new Color(0x26C6DA);

		static final UIDefaults darkDefaults = new UIDefaults();
		static final UIDefaults lightDefaults = new UIDefaults();

		static {
			// Force the internal FlatLaf property-loading mechanism explicitly
			// without coupling to active UIManager hooks.
			final FlatLaf lightInstance = new FlatLightLaf();
			final FlatLaf darkInstance = new FlatDarkLaf();

			// This internal method populates standard tables independently of global UI
			// locks
			lightInstance.initialize();
			darkInstance.initialize();

			// Feed the parsed themes into our safe buffers
			lightDefaults.putAll(lightInstance.getDefaults());
			darkDefaults.putAll(darkInstance.getDefaults());

			// Clean up Laf lifecycle pointers
			lightInstance.uninitialize();
			darkInstance.uninitialize();
		}

		private static Color getLightColor(final String defaultName, final Color defaultColor) {
			final Color result = lightDefaults.getColor(defaultName);
			return result == null ? defaultColor : result;
		}

		private static Color getDarkColor(final String defaultName, final Color defaultColor) {
			final Color result = darkDefaults.getColor(defaultName);
			return result == null ? defaultColor : result;
		}
	}

	private static final Logger LOGGER = LoggerFactory.getLogger(ThemeColor.class);

	private static final Map<String, ThemeColor> MAP = new HashMap<>();
	static {
		for (final ThemeColor color : ThemeColor.values()) {
			MAP.put(color.name(), color);
			if (color.nwcName != null) {
				MAP.put(color.nwcName, color);
			}
		}
	}

	public static ThemeColor highlight(final String color) {
		if (color == null) {
			return ACTIVE_STAFF;
		}
		final String number = color.startsWith("Highlight ") ? color.substring("Highlight ".length()) : color;
		return MAP.getOrDefault("HIGHLIGHT_" + number, ACTIVE_STAFF);
	}

	public static ThemeColor get(final String name) {
		return MAP.getOrDefault(name, ACTIVE_STAFF);
	}

	public static Color parseColor(final String code) {
		// code is 32-bit ARGB, Color.decode() refuses the alpha byte
		final int argb = (int) Long.parseLong(code, 16);
		return new Color(argb, true);
	}

	static void initializeColors(final ApplicationOptions options) {
		for (final ThemeColor color : ThemeColor.values()) {
			final String hexDark = options.get(color.darkName);
			if (hexDark != null) {
				try {
					final Color darkColor = parseColor(hexDark);
					UIManager.put(color.darkName, darkColor);
				} catch (final NumberFormatException e) {
					// Invalid color format, ignore and use default
					LOGGER.warn("Invalid color format for {}: {}", color.darkName, hexDark);
				}
			}
			final String hexLight = options.get(color.lightName);
			if (hexLight != null) {
				try {
					final Color lightColor = parseColor(hexLight);
					UIManager.put(color.lightName, lightColor);
				} catch (final NumberFormatException e) {
					// Invalid color format, ignore and use default
					LOGGER.warn("Invalid color format for {}: {}", color.lightName, hexLight);
				}
			}
		}
	}

	private final String nwcName;
	private final Color defaultDark;
	private final Color defaultLight;
	private final String darkName;
	private final String lightName;

	ThemeColor(final String nwcName, final String name, final String defaultName, final Color defaultDark,
			final Color defaultLight) {
		this(nwcName, name, Defaults.getDarkColor(defaultName, defaultDark),
				Defaults.getLightColor(defaultName, defaultLight));
	}

	ThemeColor(final String nwcName, final String name, final Color defaultDark, final Color defaultLight) {
		this.nwcName = nwcName;
		this.defaultDark = defaultDark;
		this.defaultLight = defaultLight;
		darkName = name + ".dark";
		lightName = name + ".light";
	}

	public String getNwcName() {
		return nwcName;
	}

	public String getPropertyName() {
		return FlatLaf.isLafDark() ? darkName : lightName;
	}

	public Color getColor() {
		Color result = FlatLaf.isLafDark() ? UIManager.getColor(darkName) : UIManager.getColor(lightName);
		if (result == null) {
			result = getDefaultColor();
		}
		return result;
	}

	public void setColor(final Color color) {
		UIManager.put(FlatLaf.isLafDark() ? darkName : lightName, color);
	}

	public Color getDefaultColor() {
		return FlatLaf.isLafDark() ? defaultDark : defaultLight;
	}

}
