/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.script.tool;

import java.nio.file.Path;

/**
 * One discoverable NWC user tool action: embedded in a plugin script, a
 * standalone Lua user tool file, or an external console executable.
 */
public final class UserToolDescriptor {

	public enum Kind {
		EMBEDDED, STANDALONE, CONSOLE
	}

	private final Kind kind;
	private final Path scriptPath;
	private final String pluginType;
	private final String action;
	private final String mode;
	private final String displayName;

	public UserToolDescriptor(final Kind kind, final Path scriptPath, final String pluginType, final String action,
			final String mode, final String displayName) {
		this.kind = kind;
		this.scriptPath = scriptPath;
		this.pluginType = pluginType;
		this.action = action;
		this.mode = normalizeMode(mode);
		this.displayName = displayName == null || displayName.isBlank() ? action : displayName;
	}

	public static String normalizeMode(final String mode) {
		if (mode == null) {
			return "Clip";
		}
		final String lower = mode.trim().toLowerCase(java.util.Locale.ENGLISH);
		if (lower.endsWith("file") || lower.equals("file")) {
			return "File";
		}
		return "Clip";
	}

	public Kind getKind() {
		return kind;
	}

	public Path getScriptPath() {
		return scriptPath;
	}

	public String getPluginType() {
		return pluginType;
	}

	public String getAction() {
		return action;
	}

	public String getMode() {
		return mode;
	}

	public boolean isFileMode() {
		return "File".equals(mode);
	}

	public String getDisplayName() {
		return displayName;
	}

	public String getToolKey() {
		if (kind == Kind.EMBEDDED) {
			return pluginType + ":" + action;
		}
		return scriptPath == null ? action : scriptPath.toString();
	}

	@Override
	public String toString() {
		return kind == Kind.EMBEDDED ? pluginType + " — " + action + " (" + mode + ")"
				: displayName + " (" + mode + ")";
	}
}
