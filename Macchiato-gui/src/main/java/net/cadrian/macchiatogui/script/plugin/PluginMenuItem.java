/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.script.plugin;

import java.util.List;

/**
 * One entry of a User object plugin's context menu, as produced by the
 * {@code menu} / {@code menuInit} hooks.
 */
public record PluginMenuItem(int index, String type, String name, boolean separator, boolean disable,
		boolean checkmark, String defaultValue, List<String> list) {

	public PluginMenuItem {
		list = List.copyOf(list);
	}

	public boolean isChoice() {
		return "choice".equalsIgnoreCase(type);
	}
}
