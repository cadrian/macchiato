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

import java.nio.file.Path;
import java.util.List;

public final class PluginDescriptor {

	private final String objectType;
	private final Path scriptPath;
	private final String version;
	private final boolean apiCompatible;
	private final List<String> apiIssues;

	public PluginDescriptor(final String objectType, final Path scriptPath, final String version,
			final boolean apiCompatible, final List<String> apiIssues) {
		this.objectType = objectType;
		this.scriptPath = scriptPath;
		this.version = version;
		this.apiCompatible = apiCompatible;
		this.apiIssues = List.copyOf(apiIssues);
	}

	public static PluginDescriptor missing(final String objectType) {
		return new PluginDescriptor(objectType, null, null, false, List.of("Plugin script not found"));
	}

	public String getObjectType() {
		return objectType;
	}

	public Path getScriptPath() {
		return scriptPath;
	}

	public boolean isAvailable() {
		return scriptPath != null;
	}

	public String getVersion() {
		return version;
	}

	public boolean isApiCompatible() {
		return apiCompatible;
	}

	public List<String> getApiIssues() {
		return apiIssues;
	}

	public String getStatus() {
		if (!isAvailable()) {
			return "Missing script";
		}
		if (apiIssues.isEmpty()) {
			return "NWC 2.75a API";
		}
		return "Non-2.75a API: " + String.join("; ", apiIssues);
	}

}
