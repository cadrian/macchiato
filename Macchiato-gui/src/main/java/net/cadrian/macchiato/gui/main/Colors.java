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
package net.cadrian.macchiato.gui.main;

import java.awt.Color;
import java.util.HashMap;
import java.util.Map;

import javax.swing.UIDefaults;
import javax.swing.UIManager;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

public enum Colors {

	STAFF_LABEL_PANEL(null, "staffLabelPanel", "TextField.selectionBackground", Defaults.LIGHT_GREY,
			Defaults.DARK_GREY),
	EDITOR_INACTIVE_BACKGROUND(null, "editorInactiveBackground", "TitlePane.unifiedBackground", Defaults.LIGHT_GREY,
			Defaults.DARK_GREY),
	EDITOR_ACTIVE_BACKGROUND(null, "editorActiveBackground", Color.black, Color.white),
	ACTIVE_STAFF("Default", "activeStaff", "TextField.selectionBackground", Defaults.DARK_BLUE, Defaults.LIGHT_BLUE),
	INACTIVE_STAFF(null, "inactiveStaff", Color.white, Color.black),
	ACTIVE_HIDDEN_NOTATION(null, "activeHiddenNotation", Color.gray, Color.gray),
	INACTIVE_HIDDEN_NOTATION(null, "inactiveHiddenNotation", Color.darkGray, Color.lightGray),
	PLAY_HIGHLIGHT(null, "playHighlight", Defaults.DARK_INTENSE_RED, Defaults.LIGHT_INTENSE_RED),
	HIGHLIGHT_1("Highlight 1", "highlight1", Defaults.DARK_RED, Defaults.LIGHT_RED),
	HIGHLIGHT_2("Highlight 2", "highlight2", Defaults.DARK_GREEN, Defaults.LIGHT_GREEN),
	HIGHLIGHT_3("Highlight 3", "highlight3", Defaults.DARK_BLUE, Defaults.LIGHT_BLUE),
	HIGHLIGHT_4("Highlight 4", "highlight4", Defaults.DARK_YELLOW, Defaults.LIGHT_YELLOW),
	HIGHLIGHT_5("Highlight 5", "highlight5", Defaults.DARK_MUTED_BLUE, Defaults.LIGHT_MUTED_BLUE),
	HIGHLIGHT_6("Highlight 6", "highlight6", Defaults.DARK_MUTED_RED, Defaults.LIGHT_MUTED_RED),
	HIGHLIGHT_7("Highlight 7", "highlight7", Defaults.DARK_GREY, Defaults.LIGHT_GREY);

	private static class Defaults {
		// --- LIGHT THEME VARIANTS ---
		static final Color LIGHT_INTENSE_RED = new Color(0xC2185B);
		static final Color LIGHT_RED = new Color(0xD32F2F);
		static final Color LIGHT_GREEN = new Color(0x1B5E20);
		static final Color LIGHT_BLUE = new Color(0x0D47A1);
		static final Color LIGHT_YELLOW = new Color(0xE65100); // Amber for legibility
		static final Color LIGHT_MUTED_BLUE = new Color(0xE3F2FD); // Light tint
		static final Color LIGHT_MUTED_RED = new Color(0xFFEBEE); // Light tint
		static final Color LIGHT_GREY = new Color(0x616161);

		// --- DARK THEME VARIANTS ---
		static final Color DARK_INTENSE_RED = new Color(0xFF5252);
		static final Color DARK_RED = new Color(0xEF5350);
		static final Color DARK_GREEN = new Color(0x66BB6A);
		static final Color DARK_BLUE = new Color(0x42A5F5);
		static final Color DARK_YELLOW = new Color(0xFFEE58);
		static final Color DARK_MUTED_BLUE = new Color(0x1A237E); // Dark depth
		static final Color DARK_MUTED_RED = new Color(0x4A148C); // Dark deep plum
		static final Color DARK_GREY = new Color(0xBDBDBD);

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
			final Color result = darkDefaults.getColor(defaultName);
			return result == null ? defaultColor : result;
		}

		private static Color getDarkColor(final String defaultName, final Color defaultColor) {
			final Color result = lightDefaults.getColor(defaultName);
			return result == null ? defaultColor : result;
		}
	}

	private final String nwcName;
	private final Color defaultDark;
	private final Color defaultLight;
	private final String darkName;
	private final String lightName;

	private Colors(final String nwcName, final String name, final String defaultName, final Color defaultDark,
			final Color defaultLight) {
		this(nwcName, name, Defaults.getDarkColor(defaultName, defaultDark),
				Defaults.getLightColor(defaultName, defaultLight));
	}

	private Colors(final String nwcName, final String name, final Color defaultDark, final Color defaultLight) {
		this.nwcName = nwcName;
		this.defaultDark = defaultDark;
		this.defaultLight = defaultLight;
		darkName = name + ".dark";
		lightName = name + ".light";
	}

	public Color getColor() {
		Color result;
		if (FlatLaf.isLafDark()) {
			result = UIManager.getColor(darkName);
			if (result == null) {
				result = defaultDark;
			}
		} else {
			result = UIManager.getColor(lightName);
			if (result == null) {
				result = defaultLight;
			}
		}
		return result;
	}

	public void setColor(final Color color) {
		if (FlatLaf.isLafDark()) {
			UIManager.put(darkName, color);
		} else {
			UIManager.put(lightName, color);
		}
	}

	private static final Map<String, Colors> colorMap = new HashMap<>();
	static {
		for (final Colors color : Colors.values()) {
			colorMap.put(color.name(), color);
			if (color.nwcName != null) {
				colorMap.put(color.nwcName, color);
			}
		}
	}

	public static Colors highlight(final String color) {
		return colorMap.getOrDefault("HIGHLIGHT_" + color, ACTIVE_STAFF);
	}

	public static Colors get(final String name) {
		return colorMap.getOrDefault(name, ACTIVE_STAFF);
	}

}
