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
package net.cadrian.macchiatogui.script.plugin;

import java.util.List;

import org.luaj.vm2.LuaValue;

public record PluginSpecField(String id, String type, LuaValue defaultValue, double min, double max, double step,
		List<String> list, String label) {

	public PluginSpecField {
		list = list == null ? List.of() : List.copyOf(list);
		label = label == null || label.isBlank() ? id : label;
	}

	/** Whether this boolean field represents NWC's Preserve Width property. */
	public boolean isPreserveWidth() {
		if (!"bool".equals(type)) {
			return false;
		}
		if ("Width".equalsIgnoreCase(id) || "PreserveWidth".equalsIgnoreCase(id)) {
			return true;
		}
		return label != null && label.replace("&", "").trim().equalsIgnoreCase("preserve width");
	}

}
