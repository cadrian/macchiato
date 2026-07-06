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

	STAFF_LABEL_PANEL(null, "staffLabelPanel", "TextField.selectionBackground", Color.darkGray, Color.lightGray),
	EDITOR_INACTIVE_BACKGROUND(null, "editorInactiveBackground", "TitlePane.unifiedBackground", Color.darkGray,
			Color.lightGray),
	EDITOR_ACTIVE_BACKGROUND(null, "editorActiveBackground", Color.black, Color.white),
	ACTIVE_STAFF("Default", "activeStaff", "TextField.selectionBackground", Color.cyan, Color.blue),
	INACTIVE_STAFF(null, "inactiveStaff", Color.white, Color.black),
	ACTIVE_HIDDEN_NOTATION(null, "activeHiddenNotation", Color.gray, Color.gray),
	INACTIVE_HIDDEN_NOTATION(null, "inactiveHiddenNotation", Color.darkGray, Color.lightGray),
	PLAY_HIGHLIGHT(null, "playHighlight", Color.red, Color.red),
	HIGHLIGHT_1("Highlight 1", "highlight1", Color.pink, Color.red),
	HIGHLIGHT_2("Highlight 2", "highlight2", Color.green, Color.green),
	HIGHLIGHT_3("Highlight 3", "highlight3", Color.cyan, Color.blue),
	HIGHLIGHT_4("Highlight 4", "highlight4", Color.orange, Color.yellow),
	HIGHLIGHT_5("Highlight 5", "highlight5", Color.blue, Color.cyan),
	HIGHLIGHT_6("Highlight 6", "highlight6", Color.red, Color.pink),
	HIGHLIGHT_7("Highlight 7", "highlight7", Color.gray, Color.gray);

	private static class Defaults {

		private static final UIDefaults darkDefaults = new UIDefaults();
		private static final UIDefaults lightDefaults = new UIDefaults();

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
