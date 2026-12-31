/*
 * This file is part of Macchiato.
 */
package net.cadrian.macchiatogui.script.tool;

import org.luaj.vm2.LuaValue;

/**
 * UI/console adapter for nwcut.prompt/msgbox/askbox. Returning nil from prompt
 * (or -1 from msgbox/askbox) cancels the tool.
 */
public interface UserToolPromptHandler {

	LuaValue prompt(String message, String datatype, LuaValue listvals, LuaValue defaultValue);

	/** Returns 0 for OK, -1 for cancel. */
	int msgbox(String message, String title);

	/** Returns 1 for Yes, 0 for No, -1 for cancel. */
	int askbox(String message, String title, int flags);

	UserToolPromptHandler DEFAULT = new UserToolPromptHandler() {
		@Override
		public LuaValue prompt(final String message, final String datatype, final LuaValue listvals,
				final LuaValue defaultValue) {
			if (defaultValue != null && !defaultValue.isnil()) {
				return defaultValue;
			}
			if (datatype != null && datatype.startsWith("|")) {
				final String[] parts = datatype.substring(1).split("\\|");
				if (parts.length > 0) {
					return LuaValue.valueOf(parts[0]);
				}
			}
			if (datatype != null && datatype.startsWith("#")) {
				return LuaValue.valueOf(0);
			}
			return LuaValue.valueOf("");
		}

		@Override
		public int msgbox(final String message, final String title) {
			return 0;
		}

		@Override
		public int askbox(final String message, final String title, final int flags) {
			return flags == 2 ? 0 : 1;
		}
	};

}
