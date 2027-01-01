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
package net.cadrian.macchiatogui.context;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Map;

/**
 * Resolves the application's per-user directories.
 *
 * On Unix-like systems the XDG base directories are honored; on Windows the
 * roaming and local application data directories are used.
 */
public final class ApplicationDirectories {

	private static final String APP_DIRECTORY = "macchiato";

	private final Path configDirectory;
	private final Path dataDirectory;
	private final Path stateDirectory;

	public ApplicationDirectories(final String osName, final Map<String, String> env, final Path home) {
		final String os = osName == null ? "" : osName.toLowerCase(Locale.ENGLISH);
		final Map<String, String> environment = env == null ? Map.of() : env;
		final Path userHome = home == null ? Paths.get("") : home;
		if (os.contains("win")) {
			final Path configRoot = windowsConfigRoot(environment, userHome);
			final Path localRoot = windowsLocalRoot(environment, userHome);
			configDirectory = configRoot.resolve(APP_DIRECTORY);
			dataDirectory = localRoot.resolve(APP_DIRECTORY);
			stateDirectory = localRoot.resolve(APP_DIRECTORY);
		} else {
			configDirectory = xdgRoot(environment, "XDG_CONFIG_HOME", userHome.resolve(".config"))
					.resolve(APP_DIRECTORY);
			dataDirectory = xdgRoot(environment, "XDG_DATA_HOME", userHome.resolve(".local").resolve("share"))
					.resolve(APP_DIRECTORY);
			stateDirectory = xdgRoot(environment, "XDG_STATE_HOME", userHome.resolve(".local").resolve("state"))
					.resolve(APP_DIRECTORY);
		}
	}

	public static ApplicationDirectories system() {
		return new ApplicationDirectories(System.getProperty("os.name", ""), System.getenv(),
				Paths.get(System.getProperty("user.home", ".")));
	}

	public Path getConfigDirectory() {
		return configDirectory;
	}

	public Path getDataDirectory() {
		return dataDirectory;
	}

	public Path getStateDirectory() {
		return stateDirectory;
	}

	private static Path xdgRoot(final Map<String, String> env, final String key, final Path fallback) {
		final String value = env.get(key);
		if (value == null || value.isBlank()) {
			return fallback;
		}
		return Paths.get(value);
	}

	private static Path windowsConfigRoot(final Map<String, String> env, final Path home) {
		final String appData = env.get("APPDATA");
		if (appData != null && !appData.isBlank()) {
			return Paths.get(appData);
		}
		return home.resolve("AppData").resolve("Roaming");
	}

	private static Path windowsLocalRoot(final Map<String, String> env, final Path home) {
		final String localAppData = env.get("LOCALAPPDATA");
		if (localAppData != null && !localAppData.isBlank()) {
			return Paths.get(localAppData);
		}
		final String appData = env.get("APPDATA");
		if (appData != null && !appData.isBlank()) {
			return Paths.get(appData);
		}
		return home.resolve("AppData").resolve("Local");
	}

}
